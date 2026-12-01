package burpsuite.restful.ui;

import burp.api.montoya.MontoyaApi;
import burpsuite.restful.core.DataStore;

import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;

/**
 * Top-level RESTful tab.
 */
public final class RestfulTab extends JTabbedPane {
    private final DataStore store;
    private final ItemsPanel itemsPanel;
    private final PathPatternsPanel pathPatternsPanel;
    private final OptionsPanel optionsPanel;

    private boolean refreshQueued;

    public RestfulTab(MontoyaApi api, DataStore store) {
        this.store = store;
        this.itemsPanel = new ItemsPanel(api, store);
        this.pathPatternsPanel = new PathPatternsPanel(store);
        this.optionsPanel = new OptionsPanel(store, itemsPanel::refresh);

        addTab("Logger", itemsPanel);
        addTab("Patterns", pathPatternsPanel);
        addTab("Settings", optionsPanel);

        store.setChangeListener(this::refreshAll);
        try {
            api.userInterface().applyThemeToComponent(this);
        } catch (RuntimeException ignored) {
            // Burp themes are cosmetic; never fail to load because of them.
        }
    }

    public void refreshAll() {
        if (refreshQueued) {
            return;
        }
        refreshQueued = true;
        SwingUtilities.invokeLater(() -> {
            refreshQueued = false;
            itemsPanel.refresh();
            pathPatternsPanel.refresh();
        });
    }

    public void onUnload() {
        itemsPanel.onUnload();
        pathPatternsPanel.onUnload();
        optionsPanel.onUnload();
        store.saveSettings();
    }
}
