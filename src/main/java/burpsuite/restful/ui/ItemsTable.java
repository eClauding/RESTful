package burpsuite.restful.ui;

import burpsuite.restful.core.DataStore;
import burpsuite.restful.core.Item;

import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Endpoint table with multi-selection and id-preserving refreshes.
 */
public final class ItemsTable extends JTable {
    private final ItemsTableModel itemsModel;

    public ItemsTable(ItemsTableModel model) {
        super(model);
        this.itemsModel = model;
        setAutoCreateRowSorter(true);
        setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        setRowHeight(30);
        setFillsViewportHeight(true);
        getTableHeader().setReorderingAllowed(false);
        getColumnModel().getColumn(ItemsTableModel.COL_STATUS).setCellRenderer(new StatusRenderer());

        DefaultTableCellRenderer centered = new DefaultTableCellRenderer();
        centered.setHorizontalAlignment(SwingConstants.CENTER);
        getColumnModel().getColumn(ItemsTableModel.COL_ID).setCellRenderer(centered);
        getColumnModel().getColumn(ItemsTableModel.COL_METHOD).setCellRenderer(centered);
        getRowSorter().toggleSortOrder(ItemsTableModel.COL_ID);
    }

    public long getIdAtViewRow(int viewRow) {
        return itemsModel.getIdAt(convertRowIndexToModel(viewRow));
    }

    public Item getItemAtViewRow(int viewRow) {
        return itemsModel.getItemAt(convertRowIndexToModel(viewRow));
    }

    public List<Long> getSelectedIds() {
        Set<Long> ids = new LinkedHashSet<>();
        for (int viewRow : getSelectedRows()) {
            ids.add(getIdAtViewRow(viewRow));
        }
        return new ArrayList<>(ids);
    }

    public Long getMainSelectedId() {
        int viewRow = getSelectionModel().getLeadSelectionIndex();
        if (viewRow < 0 || !isRowSelected(viewRow)) {
            viewRow = getSelectedRow();
        }
        return viewRow < 0 ? null : getIdAtViewRow(viewRow);
    }

    public List<Item> getSelectedItems(DataStore store) {
        List<Item> selected = new ArrayList<>();
        for (Long id : getSelectedIds()) {
            Item item = store.findById(id);
            if (item != null) {
                selected.add(item);
            }
        }
        return selected;
    }

    public void restoreSelection(Collection<Long> ids, Long mainId) {
        clearSelection();
        Set<Long> wanted = new LinkedHashSet<>(ids);
        for (int viewRow = 0; viewRow < getRowCount(); viewRow++) {
            if (wanted.contains(getIdAtViewRow(viewRow))) {
                addRowSelectionInterval(viewRow, viewRow);
            }
        }
        if (mainId != null) {
            int viewRow = findViewRow(mainId);
            if (viewRow >= 0) {
                if (!isRowSelected(viewRow)) {
                    addRowSelectionInterval(viewRow, viewRow);
                }
                getSelectionModel().setLeadSelectionIndex(viewRow);
            }
        }
    }

    private int findViewRow(long id) {
        for (int viewRow = 0; viewRow < getRowCount(); viewRow++) {
            if (getIdAtViewRow(viewRow) == id) {
                return viewRow;
            }
        }
        return -1;
    }
}
