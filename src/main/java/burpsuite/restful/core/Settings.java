package burpsuite.restful.core;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * All configurable state. It is persisted in the Burp project file as JSON so
 * options survive extension reloads and Burp restarts.
 */
public class Settings {
    public static final List<String> SCOPE_TOOLS = List.of("Proxy", "Repeater", "Target");

    private static final List<String> DEFAULT_EXCLUDED_EXTENSIONS = List.of(
            "css", "js", "gif", "ico", "jpg", "jpeg", "png", "svg", "woff", "woff2"
    );
    private static final List<String> DEFAULT_EXCLUDED_STATUS_CODES = List.of("404");
    private static final List<String> DEFAULT_VISIBLE_STATUSES = List.of(
            Item.STATUS_IN_PROGRESS, Item.STATUS_NEW
    );

    private volatile boolean capturing = true;
    private volatile Set<String> scopeTools = unmodifiableSet(List.of("Proxy"));

    private volatile Set<String> excludedExtensions = unmodifiableSet(DEFAULT_EXCLUDED_EXTENSIONS);
    private volatile Set<String> excludedStatusCodes = unmodifiableSet(DEFAULT_EXCLUDED_STATUS_CODES);

    private volatile boolean overwriteDuplicateItems = true;
    private volatile boolean processOnlyInScopeRequests = true;
    private volatile boolean setInProgressStatusWhenSendingItemToTool = true;

    private volatile Set<String> visibleStatuses = unmodifiableSet(DEFAULT_VISIBLE_STATUSES);

    private Map<String, Integer> columnWidths = new LinkedHashMap<>();
    private Map<String, Integer> pathPatternColumnWidths = new LinkedHashMap<>();

    /**
     * Fills in defaults for fields missing from an older project and makes
     * sure every collection is safe to read from the capture thread.
     */
    public void normalize() {
        scopeTools = normalizeSet(scopeTools, List.of("Proxy"));
        excludedExtensions = normalizeLowerSet(excludedExtensions, DEFAULT_EXCLUDED_EXTENSIONS);
        excludedStatusCodes = normalizeSet(excludedStatusCodes, DEFAULT_EXCLUDED_STATUS_CODES);
        visibleStatuses = normalizeSet(visibleStatuses, DEFAULT_VISIBLE_STATUSES);
        if (columnWidths == null) {
            columnWidths = new LinkedHashMap<>();
        }
        if (pathPatternColumnWidths == null) {
            pathPatternColumnWidths = new LinkedHashMap<>();
        }
    }

    public boolean isCapturing() {
        return capturing;
    }

    public void setCapturing(boolean capturing) {
        this.capturing = capturing;
    }

    public Set<String> getScopeTools() {
        return scopeTools;
    }

    public void setScopeTools(Collection<String> tools) {
        Set<String> values = new LinkedHashSet<>();
        if (tools != null) {
            for (String tool : tools) {
                if (SCOPE_TOOLS.contains(tool)) {
                    values.add(tool);
                }
            }
        }
        scopeTools = Collections.unmodifiableSet(values);
    }

    public boolean isToolEnabled(String tool) {
        return tool != null && scopeTools.contains(tool);
    }

    public Set<String> getExcludedExtensions() {
        return excludedExtensions;
    }

    public void setExcludedExtensions(Collection<String> extensions) {
        Set<String> values = new LinkedHashSet<>();
        if (extensions != null) {
            for (String extension : extensions) {
                if (extension != null && !extension.isBlank()) {
                    values.add(extension.trim().toLowerCase(Locale.ROOT));
                }
            }
        }
        excludedExtensions = Collections.unmodifiableSet(values);
    }

    public boolean isExtensionExcluded(String extension) {
        return extension != null && excludedExtensions.contains(extension.toLowerCase(Locale.ROOT));
    }

    public Set<String> getExcludedStatusCodes() {
        return excludedStatusCodes;
    }

    public void setExcludedStatusCodes(Collection<String> codes) {
        Set<String> values = new LinkedHashSet<>();
        if (codes != null) {
            for (String code : codes) {
                if (code != null && !code.isBlank()) {
                    values.add(code.trim());
                }
            }
        }
        excludedStatusCodes = Collections.unmodifiableSet(values);
    }

    public boolean isStatusCodeExcluded(int statusCode) {
        return excludedStatusCodes.contains(Integer.toString(statusCode));
    }

    public boolean isOverwriteDuplicateItems() {
        return overwriteDuplicateItems;
    }

    public void setOverwriteDuplicateItems(boolean overwriteDuplicateItems) {
        this.overwriteDuplicateItems = overwriteDuplicateItems;
    }

    public boolean isProcessOnlyInScopeRequests() {
        return processOnlyInScopeRequests;
    }

    public void setProcessOnlyInScopeRequests(boolean processOnlyInScopeRequests) {
        this.processOnlyInScopeRequests = processOnlyInScopeRequests;
    }

    public boolean isSetInProgressStatusWhenSendingItemToTool() {
        return setInProgressStatusWhenSendingItemToTool;
    }

    public void setSetInProgressStatusWhenSendingItemToTool(boolean value) {
        this.setInProgressStatusWhenSendingItemToTool = value;
    }

    public Set<String> getVisibleStatuses() {
        return visibleStatuses;
    }

    public void setVisibleStatuses(Collection<String> statuses) {
        Set<String> values = new LinkedHashSet<>();
        if (statuses != null) {
            values.addAll(statuses);
        }
        visibleStatuses = Collections.unmodifiableSet(values);
    }

    public Map<String, Integer> getColumnWidths() {
        return columnWidths;
    }

    public void setColumnWidths(Map<String, Integer> columnWidths) {
        this.columnWidths = columnWidths == null ? new LinkedHashMap<>() : new LinkedHashMap<>(columnWidths);
    }

    public Map<String, Integer> getPathPatternColumnWidths() {
        return pathPatternColumnWidths;
    }

    public void setPathPatternColumnWidths(Map<String, Integer> widths) {
        this.pathPatternColumnWidths = widths == null ? new LinkedHashMap<>() : new LinkedHashMap<>(widths);
    }

    private static Set<String> unmodifiableSet(Collection<String> values) {
        return Collections.unmodifiableSet(new LinkedHashSet<>(values));
    }

    private static Set<String> normalizeSet(Collection<String> values, Collection<String> defaults) {
        if (values == null) {
            return unmodifiableSet(defaults);
        }
        return unmodifiableSet(values);
    }

    private static Set<String> normalizeLowerSet(Collection<String> values, Collection<String> defaults) {
        if (values == null) {
            return unmodifiableSet(defaults);
        }
        Set<String> normalized = new LinkedHashSet<>();
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                normalized.add(value.trim().toLowerCase(Locale.ROOT));
            }
        }
        return Collections.unmodifiableSet(normalized);
    }
}
