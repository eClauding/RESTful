package burpsuite.restful.ui;

import burpsuite.restful.core.DataStore;
import burpsuite.restful.core.Settings;

import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.BorderLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Patterns tab. Patterns are created from the Logger context menu and can be
 * deleted here.
 */
public final class PathPatternsPanel extends JPanel {
    private final DataStore store;
    private final Settings settings;
    private final PathPatternsTableModel model = new PathPatternsTableModel();
    private final JTable table;

    public PathPatternsPanel(DataStore store) {
        super(new BorderLayout());
        this.store = store;
        this.settings = store.getSettings();
        this.table = new JTable(model);
        table.setAutoCreateRowSorter(true);
        table.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        table.setFillsViewportHeight(true);
        table.setRowHeight(30);
        table.getTableHeader().setReorderingAllowed(false);
        table.getRowSorter().toggleSortOrder(0);

        DefaultTableCellRenderer centered = new DefaultTableCellRenderer();
        centered.setHorizontalAlignment(SwingConstants.CENTER);
        for (int column = 0; column < model.getColumnCount(); column++) {
            table.getColumnModel().getColumn(column).setCellRenderer(centered);
        }

        int[] defaults = {50, 420, 80, 280};
        for (int column = 0; column < model.getColumnCount(); column++) {
            Integer width = settings.getPathPatternColumnWidths().get(model.getColumnName(column));
            table.getColumnModel().getColumn(column).setPreferredWidth(
                    Math.max(30, width == null ? defaults[column] : width));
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

        add(new JScrollPane(table), BorderLayout.CENTER);
        refresh();
    }

    public void refresh() {
        model.display(store.getPathPatterns());
    }

    public void onUnload() {
        Map<String, Integer> widths = new LinkedHashMap<>();
        for (int column = 0; column < model.getColumnCount(); column++) {
            widths.put(model.getColumnName(column), table.getColumnModel().getColumn(column).getWidth());
        }
        settings.setPathPatternColumnWidths(widths);
        store.saveSettings();
    }

    private void maybeShowPopup(MouseEvent event) {
        if (!event.isPopupTrigger()) {
            return;
        }
        int row = table.rowAtPoint(event.getPoint());
        if (row >= 0 && !table.isRowSelected(row)) {
            table.setRowSelectionInterval(row, row);
        }
        JPopupMenu menu = new JPopupMenu();
        JMenuItem delete = new JMenuItem("Delete");
        delete.addActionListener(action -> deleteSelected());
        menu.add(delete);
        menu.show(event.getComponent(), event.getX(), event.getY());
    }

    private void deleteSelected() {
        List<Long> ids = new ArrayList<>();
        for (int viewRow : table.getSelectedRows()) {
            int modelRow = table.convertRowIndexToModel(viewRow);
            ids.add(model.getIdAt(modelRow));
        }
        if (ids.isEmpty()) {
            return;
        }
        if (UiSupport.confirm(this, "Delete " + ids.size() + " selected pattern(s)?")) {
            store.deletePathPatterns(ids);
        }
    }
}
