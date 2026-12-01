package burpsuite.restful.ui;

import burp.api.montoya.MontoyaApi;
import burpsuite.restful.core.DataStore;
import burpsuite.restful.core.Item;
import burpsuite.restful.core.PathPattern;
import burpsuite.restful.core.Settings;
import burpsuite.restful.service.ToolSender;

import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * Main Logger view, laid out like GraphQLTracker's Logger tab: the endpoint
 * table above the side-by-side native Request/Response viewers.
 */
public final class ItemsPanel extends JPanel {
    private final MontoyaApi api;
    private final DataStore store;
    private final Settings settings;
    private final ToolSender toolSender;
    private final ItemsTableModel model;
    private final ItemsTable table;
    private final HttpViewerPanel viewer;

    private boolean refreshing;

    public ItemsPanel(MontoyaApi api, DataStore store) {
        super(new BorderLayout());
        this.api = api;
        this.store = store;
        this.settings = store.getSettings();
        this.toolSender = new ToolSender(api);

        this.model = new ItemsTableModel();
        this.table = new ItemsTable(model);
        this.viewer = new HttpViewerPanel(api);

        configureTable();
        JScrollPane tableScroll = new JScrollPane(table);
        TableViewerSplit split = new TableViewerSplit(tableScroll, viewer);
        add(split, BorderLayout.CENTER);

        table.getSelectionModel().addListSelectionListener(event -> {
            if (event.getValueIsAdjusting() || refreshing) {
                return;
            }
            Long mainId = table.getMainSelectedId();
            viewer.display(mainId == null ? null : store.findById(mainId));
        });
        refresh();
    }

    public void refresh() {
        if (refreshing) {
            return;
        }
        refreshing = true;
        try {
            Long mainId = table.getMainSelectedId();
            List<Long> selectedIds = table.getSelectedIds();
            model.display(store.visibleItems());
            table.restoreSelection(selectedIds, mainId);
            Long visibleMainId = table.getMainSelectedId();
            viewer.display(visibleMainId == null ? null : store.findById(visibleMainId));
        } finally {
            refreshing = false;
        }
    }

    public void onUnload() {
        Map<String, Integer> widths = new LinkedHashMap<>();
        for (int column = 0; column < model.getColumnCount(); column++) {
            widths.put(model.getColumnName(column), table.getColumnModel().getColumn(column).getWidth());
        }
        settings.setColumnWidths(widths);
        store.saveSettings();
    }

    private void configureTable() {
        int[] defaults = {50, 220, 320, 80, 100};
        for (int column = 0; column < model.getColumnCount(); column++) {
            String name = model.getColumnName(column);
            Integer width = settings.getColumnWidths().get(name);
            int preferred = width == null ? defaults[column] : width;
            table.getColumnModel().getColumn(column).setPreferredWidth(Math.max(30, preferred));
        }

        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent event) {
                maybeShowPopup(event);
            }

            @Override
            public void mouseReleased(MouseEvent event) {
                maybeShowPopup(event);
            }
        });
    }

    private void maybeShowPopup(MouseEvent event) {
        if (!event.isPopupTrigger()) {
            return;
        }
        int row = table.rowAtPoint(event.getPoint());
        if (row >= 0 && !table.isRowSelected(row)) {
            table.setRowSelectionInterval(row, row);
        }
        createPopupMenu().show(event.getComponent(), event.getX(), event.getY());
    }

    private JPopupMenu createPopupMenu() {
        JPopupMenu menu = new JPopupMenu();

        JMenuItem addPathPattern = new JMenuItem("Add pattern");
        addPathPattern.addActionListener(event -> addPathPattern());
        menu.add(addPathPattern);

        JMenuItem delete = new JMenuItem("Delete");
        delete.addActionListener(event -> deleteSelectedItems());
        menu.add(delete);

        JMenu sendTo = new JMenu("Send to");
        for (String tool : ToolSender.TOOLS) {
            JMenuItem send = new JMenuItem(tool);
            send.addActionListener(event -> sendSelectedItems(tool));
            sendTo.add(send);
        }
        menu.add(sendTo);

        JMenu setStatus = new JMenu("Set status");
        for (String status : Item.STATUSES) {
            JMenuItem statusItem = new JMenuItem(status);
            statusItem.addActionListener(event -> setStatus(status));
            setStatus.add(statusItem);
        }
        menu.add(setStatus);

        return menu;
    }

    private void addPathPattern() {
        Long mainId = table.getMainSelectedId();
        if (mainId == null) {
            return;
        }
        Item origin = store.findById(mainId);
        if (origin == null) {
            return;
        }
        String regexp = UiSupport.ask(
                this,
                "Path pattern",
                "Enter path regexp (e.g. /article/\\d+/comments)",
                origin.getPath()
        );
        if (regexp == null || regexp.isBlank()) {
            return;
        }
        try {
            Pattern.compile(regexp);
        } catch (PatternSyntaxException e) {
            UiSupport.error(this, "Invalid regular expression");
            return;
        }

        PathPattern pathPattern = new PathPattern(0, origin.getMethod(), regexp, origin.getTarget());
        if (!store.addPathPattern(pathPattern, origin.getId())) {
            UiSupport.error(this, "Path pattern already exists");
        }
    }

    private void deleteSelectedItems() {
        List<Long> ids = table.getSelectedIds();
        if (ids.isEmpty()) {
            return;
        }
        if (UiSupport.confirm(this, "Delete " + ids.size() + " selected item(s)?")) {
            store.deleteItems(ids);
        }
    }

    private void sendSelectedItems(String tool) {
        List<Item> items = table.getSelectedItems(store);
        if (items.isEmpty()) {
            return;
        }
        List<Long> ids = table.getSelectedIds();
        try {
            toolSender.send(items, tool);
            if (settings.isSetInProgressStatusWhenSendingItemToTool()) {
                store.updateStatus(ids, Item.STATUS_IN_PROGRESS);
            }
        } catch (RuntimeException e) {
            api.logging().logToError("RESTful: could not send items to " + tool, e);
            UiSupport.error(this, "Could not send item(s) to " + tool + ": " + e.getMessage());
        }
    }

    private void setStatus(String status) {
        List<Long> ids = table.getSelectedIds();
        if (!ids.isEmpty()) {
            store.updateStatus(ids, status);
        }
    }
}
