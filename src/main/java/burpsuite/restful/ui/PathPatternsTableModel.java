package burpsuite.restful.ui;

import burpsuite.restful.core.PathPattern;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;

/**
 * Table model for regex path patterns.
 */
public final class PathPatternsTableModel extends AbstractTableModel {
    private static final String[] COLUMNS = {"#", "Pattern", "Method", "Target"};

    private List<PathPattern> rows = new ArrayList<>();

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
        return columnIndex == 0 ? Long.class : String.class;
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        PathPattern pathPattern = rows.get(rowIndex);
        return switch (columnIndex) {
            case 0 -> pathPattern.getId();
            case 1 -> pathPattern.getPathRegexp();
            case 2 -> pathPattern.getMethod();
            case 3 -> pathPattern.getTarget();
            default -> "";
        };
    }

    public void display(List<PathPattern> pathPatterns) {
        rows = new ArrayList<>(pathPatterns);
        fireTableDataChanged();
    }

    public long getIdAt(int modelRow) {
        return rows.get(modelRow).getId();
    }
}
