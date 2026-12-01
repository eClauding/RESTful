package burpsuite.restful.ui;

import burpsuite.restful.core.Item;

import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.Color;
import java.awt.Component;
import java.util.HashMap;
import java.util.Map;

/**
 * Colours the Status column using the same palette as the Progress extension.
 */
public final class StatusRenderer extends DefaultTableCellRenderer {
    private record Palette(Color background, Color foreground) {
    }

    private static final Map<String, Palette> COLORS = new HashMap<>();

    public StatusRenderer() {
        setHorizontalAlignment(SwingConstants.CENTER);
    }

    static {
        // Same palette as the original Progress extension.
        COLORS.put(Item.STATUS_BLOCKED, new Palette(new Color(0x1B1C1D), new Color(0xF0F0F0)));
        COLORS.put(Item.STATUS_DONE, new Palette(new Color(0x21BA45), new Color(0x1B1C1D)));
        COLORS.put(Item.STATUS_IGNORED, new Palette(new Color(0x767676), new Color(0x1B1C1D)));
        COLORS.put(Item.STATUS_IN_PROGRESS, new Palette(new Color(0xFBBD08), new Color(0x1B1C1D)));
        COLORS.put(Item.STATUS_NEW, new Palette(new Color(0xDB2828), new Color(0x1B1C1D)));
        COLORS.put(Item.STATUS_POSTPONED, new Palette(new Color(0xF2711C), new Color(0x1B1C1D)));
    }

    @Override
    public Component getTableCellRendererComponent(
            JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
        Component component = super.getTableCellRendererComponent(
                table, value, isSelected, hasFocus, row, column);
        if (!isSelected && value != null) {
            Palette palette = COLORS.get(value.toString());
            if (palette != null) {
                component.setBackground(palette.background());
                component.setForeground(palette.foreground());
            }
        }
        return component;
    }
}
