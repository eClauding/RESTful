package burpsuite.restful.ui;

import javax.swing.JSplitPane;
import java.awt.Component;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;

/**
 * Table/viewer split used by the Logger tab. The divider is set
 * proportionally after the component has a real size, so the Burp HTTP
 * editors keep their native Pretty/Raw/Hex toolbar instead of being squeezed.
 */
final class TableViewerSplit extends JSplitPane {
    private boolean dividerSet;

    TableViewerSplit(Component table, Component viewers) {
        super(JSplitPane.VERTICAL_SPLIT, table, viewers);
        setResizeWeight(0.5);
        setBorder(null);
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent event) {
                apply();
            }

            @Override
            public void componentResized(ComponentEvent event) {
                apply();
            }
        });
    }

    @Override
    public void doLayout() {
        super.doLayout();
        if (apply()) {
            super.doLayout();
        }
    }

    private boolean apply() {
        if (dividerSet || getHeight() < 120) {
            return false;
        }
        setDividerLocation(0.5);
        dividerSet = true;
        return true;
    }
}
