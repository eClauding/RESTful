package burpsuite.restful.ui;

import burpsuite.restful.core.Item;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;

/**
 * Table model for the Logger tab.
 */
public final class ItemsTableModel extends AbstractTableModel {
    public static final int COL_ID = 0;
    public static final int COL_HOST = 1;
    public static final int COL_PATH = 2;
    public static final int COL_METHOD = 3;
    public static final int COL_STATUS = 4;

    private static final String[] COLUMNS = {
            "#", "Host", "Path", "Method", "Status"
    };

    private List<Item> rows = new ArrayList<>();

    @Override
    public int getRowCount() {
        return rows.size();
    }

    @Override
    public int getColumnCount() {
        return COLUMNS.length;
    }

    @Override
    public String getColumnName(int column) {
        return COLUMNS[column];
    }

    @Override
    public Class<?> getColumnClass(int columnIndex) {
        return columnIndex == COL_ID ? Long.class : String.class;
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        Item item = rows.get(rowIndex);
        return switch (columnIndex) {
            case COL_ID -> item.getId();
            case COL_HOST -> item.getHost();
            case COL_PATH -> item.getPath();
            case COL_METHOD -> item.getMethod();
            case COL_STATUS -> item.getStatus();
            default -> "";
        };
    }

    public void display(List<Item> items) {
        rows = new ArrayList<>(items);
        fireTableDataChanged();
    }

    public Item getItemAt(int modelRow) {
        if (modelRow < 0 || modelRow >= rows.size()) {
            return null;
        }
        return rows.get(modelRow);
    }

    public long getIdAt(int modelRow) {
        return rows.get(modelRow).getId();
    }
}
