package burpsuite.restful.core;

import burp.api.montoya.MontoyaApi;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import javax.swing.SwingUtilities;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * In-memory repository plus persistence. Settings, captured items and path
 * patterns all live in the current Burp project through extension data.
 */
public final class DataStore {
    private static final String SETTINGS_KEY = "restful.settings.v1";
    private static final String DATA_KEY = "restful.data.v1";
    private static final long SAVE_DELAY_MS = 500L;

    private final MontoyaApi api;
    private final Gson gson = new GsonBuilder().create();
    private final Settings settings;
    private final List<Item> items = new ArrayList<>();
    private final List<PathPattern> pathPatterns = new ArrayList<>();

    private long nextItemId = 1;
    private long nextPathPatternId = 1;

    private final Object saveLock = new Object();
    private final ScheduledExecutorService saveExecutor;
    private ScheduledFuture<?> pendingSave;
    private volatile boolean closed;
    private volatile Runnable changeListener;

    public DataStore(MontoyaApi api) {
        this.api = api;
        this.settings = loadSettings();
        this.settings.normalize();
        this.saveExecutor = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "RESTful-project-saver");
            thread.setDaemon(true);
            return thread;
        });
        loadData();
    }

    public Settings getSettings() {
        return settings;
    }

    public synchronized List<Item> getItems() {
        return new ArrayList<>(items);
    }

    public synchronized List<PathPattern> getPathPatterns() {
        return new ArrayList<>(pathPatterns);
    }

    public synchronized Item findById(long id) {
        for (Item item : items) {
            if (item.getId() == id) {
                return item;
            }
        }
        return null;
    }

    public synchronized List<Item> visibleItems() {
        List<Item> visible = new ArrayList<>();
        for (Item item : items) {
            if (isVisible(item)) {
                visible.add(item);
            }
        }
        return visible;
    }

    public void setChangeListener(Runnable changeListener) {
        this.changeListener = changeListener;
    }

    /**
     * Adds a captured response after duplicate handling. Must be called on the
     * Swing event dispatch thread.
     */
    public synchronized void capture(Item candidate) {
        if (candidate == null || closed) {
            return;
        }
        List<Item> duplicates = findDuplicates(candidate);
        if (!duplicates.isEmpty()) {
            if (!settings.isOverwriteDuplicateItems()) {
                return;
            }
            Item newest = duplicates.get(duplicates.size() - 1);
            candidate.copyStateFrom(newest);
            items.removeAll(duplicates);
        }
        candidate.setId(nextItemId++);
        items.add(candidate);
        dataChanged();
    }

    /**
     * Registers a path pattern and collapses all matching items except the item
     * from which the pattern was created. Returns false for a duplicate pattern.
     */
    public synchronized boolean addPathPattern(PathPattern pathPattern, long originItemId) {
        if (pathPattern == null) {
            return false;
        }
        for (PathPattern existing : pathPatterns) {
            if (existing.getUniqueKey().equals(pathPattern.getUniqueKey())) {
                return false;
            }
        }
        pathPattern.setId(nextPathPatternId++);
        pathPatterns.add(pathPattern);
        items.removeIf(item -> item.getId() != originItemId && pathPattern.matches(item));
        dataChanged();
        return true;
    }

    public synchronized void deleteItems(Collection<Long> ids) {
        Set<Long> selected = new HashSet<>(ids);
        if (items.removeIf(item -> selected.contains(item.getId()))) {
            dataChanged();
        }
    }

    public synchronized void deletePathPatterns(Collection<Long> ids) {
        Set<Long> selected = new HashSet<>(ids);
        if (pathPatterns.removeIf(pattern -> selected.contains(pattern.getId()))) {
            dataChanged();
        }
    }

    public synchronized void updateStatus(Collection<Long> ids, String status) {
        if (status == null || status.isBlank()) {
            return;
        }
        if (updateProperty(ids, item -> item.setStatus(status))) {
            dataChanged();
        }
    }

    public void saveSettings() {
        try {
            settings.normalize();
            api.persistence().extensionData().setString(SETTINGS_KEY, gson.toJson(settings));
        } catch (RuntimeException e) {
            logError("Could not save RESTful settings", e);
        }
    }

    /** Writes any pending data immediately. */
    public void flush() {
        synchronized (saveLock) {
            if (pendingSave != null) {
                pendingSave.cancel(false);
                pendingSave = null;
            }
        }
        try {
            saveExecutor.submit(this::saveDataQuietly).get(15, TimeUnit.SECONDS);
        } catch (TimeoutException e) {
            logError("Timed out while saving RESTful data", e);
        } catch (Exception e) {
            logError("Could not flush RESTful data", e);
        }
    }

    public void close() {
        synchronized (this) {
            if (closed) {
                return;
            }
            closed = true;
        }
        saveSettings();
        flush();
        saveExecutor.shutdownNow();
    }

    private boolean isVisible(Item item) {
        return settings.getVisibleStatuses().contains(item.getStatus());
    }

    private List<Item> findDuplicates(Item candidate) {
        List<Item> exact = new ArrayList<>();
        for (Item item : items) {
            if (item.getUniqueKey().equals(candidate.getUniqueKey())) {
                exact.add(item);
            }
        }
        if (!exact.isEmpty()) {
            exact.sort((left, right) -> Long.compare(left.getId(), right.getId()));
            return exact;
        }

        List<PathPattern> matchingPatterns = new ArrayList<>();
        for (PathPattern pathPattern : pathPatterns) {
            if (pathPattern.matches(candidate)) {
                matchingPatterns.add(pathPattern);
            }
        }
        if (matchingPatterns.isEmpty()) {
            return List.of();
        }

        List<Item> matchedItems = new ArrayList<>();
        for (Item item : items) {
            for (PathPattern pathPattern : matchingPatterns) {
                if (pathPattern.matches(item)) {
                    matchedItems.add(item);
                    break;
                }
            }
        }
        matchedItems.sort((left, right) -> Long.compare(left.getId(), right.getId()));
        return matchedItems;
    }

    private interface ItemUpdate {
        void apply(Item item);
    }

    private boolean updateProperty(Collection<Long> ids, ItemUpdate update) {
        Set<Long> selected = new HashSet<>(ids);
        boolean changed = false;
        for (Item item : items) {
            if (selected.contains(item.getId())) {
                update.apply(item);
                changed = true;
            }
        }
        return changed;
    }

    private void dataChanged() {
        scheduleDataSave();
        Runnable listener = changeListener;
        if (listener != null) {
            SwingUtilities.invokeLater(listener);
        }
    }

    private void scheduleDataSave() {
        if (closed) {
            return;
        }
        synchronized (saveLock) {
            if (pendingSave != null) {
                pendingSave.cancel(false);
            }
            try {
                pendingSave = saveExecutor.schedule(
                        this::saveDataQuietly, SAVE_DELAY_MS, TimeUnit.MILLISECONDS);
            } catch (RejectedExecutionException ignored) {
                // The extension is unloading; close()/flush() handles the final write.
            }
        }
    }

    private void saveDataQuietly() {
        try {
            String json;
            synchronized (this) {
                PersistedData data = new PersistedData();
                data.items = new ArrayList<>(items);
                data.pathPatterns = new ArrayList<>(pathPatterns);
                data.nextItemId = nextItemId;
                data.nextPathPatternId = nextPathPatternId;
                json = gson.toJson(data);
            }
            api.persistence().extensionData().setString(DATA_KEY, json);
        } catch (RuntimeException e) {
            logError("Could not save RESTful data in the Burp project", e);
        }
    }

    private Settings loadSettings() {
        try {
            String json = api.persistence().extensionData().getString(SETTINGS_KEY);
            if (json != null && !json.isBlank()) {
                Settings loaded = gson.fromJson(json, Settings.class);
                if (loaded != null) {
                    return loaded;
                }
            }
        } catch (RuntimeException e) {
            logError("Could not load RESTful settings; defaults will be used", e);
        }
        return new Settings();
    }

    private void loadData() {
        try {
            String json = api.persistence().extensionData().getString(DATA_KEY);
            if (json == null || json.isBlank()) {
                return;
            }
            PersistedData data = gson.fromJson(json, PersistedData.class);
            if (data == null) {
                throw new JsonParseException("Empty persisted data");
            }

            items.clear();
            pathPatterns.clear();
            if (data.items != null) {
                for (Item item : data.items) {
                    if (item != null) {
                        items.add(item);
                    }
                }
            }
            if (data.pathPatterns != null) {
                for (PathPattern pathPattern : data.pathPatterns) {
                    if (pathPattern != null) {
                        pathPatterns.add(pathPattern);
                    }
                }
            }

            long maxItemId = 0;
            for (Item item : items) {
                if (item.getId() <= 0) {
                    item.setId(maxItemId + 1);
                }
                maxItemId = Math.max(maxItemId, item.getId());
            }
            long maxPatternId = 0;
            for (PathPattern pathPattern : pathPatterns) {
                if (pathPattern.getId() <= 0) {
                    pathPattern.setId(maxPatternId + 1);
                }
                maxPatternId = Math.max(maxPatternId, pathPattern.getId());
            }
            items.sort((left, right) -> Long.compare(left.getId(), right.getId()));
            pathPatterns.sort((left, right) -> Long.compare(left.getId(), right.getId()));
            nextItemId = Math.max(data.nextItemId, maxItemId + 1);
            nextPathPatternId = Math.max(data.nextPathPatternId, maxPatternId + 1);

            api.logging().logToOutput("RESTful: loaded " + items.size() + " items and "
                    + pathPatterns.size() + " path patterns from the Burp project");
        } catch (RuntimeException e) {
            logError("Could not load RESTful data from the Burp project; starting empty", e);
        }
    }

    private void logError(String message) {
        try {
            api.logging().logToError(message);
        } catch (RuntimeException ignored) {
            // Logging must never break the extension.
        }
    }

    private void logError(String message, Throwable throwable) {
        try {
            api.logging().logToError(message, throwable);
        } catch (RuntimeException ignored) {
            // Logging must never break the extension.
        }
    }
}
