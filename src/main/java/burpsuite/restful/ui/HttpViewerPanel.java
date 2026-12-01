package burpsuite.restful.ui;

import burp.api.montoya.MontoyaApi;
import burp.api.montoya.ui.editor.EditorOptions;
import burp.api.montoya.ui.editor.HttpRequestEditor;
import burp.api.montoya.ui.editor.HttpResponseEditor;
import burpsuite.restful.core.Item;

import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;

/**
 * Request/Response viewer laid out like GraphQLTracker's Logger tab: two
 * single-tab panes side by side, each holding Burp's native HTTP editor.
 */
public final class HttpViewerPanel extends JSplitPane {
    private final MontoyaApi api;
    private final HttpRequestEditor requestEditor;
    private final HttpResponseEditor responseEditor;
    private boolean requestSet;
    private boolean responseSet;
    private boolean dividerSet;

    public HttpViewerPanel(MontoyaApi api) {
        super(JSplitPane.HORIZONTAL_SPLIT);
        this.api = api;
        this.requestEditor = api.userInterface().createHttpRequestEditor(EditorOptions.READ_ONLY);
        this.responseEditor = api.userInterface().createHttpResponseEditor(EditorOptions.READ_ONLY);

        JTabbedPane requestTab = new JTabbedPane();
        requestTab.addTab("Request", requestEditor.uiComponent());
        JTabbedPane responseTab = new JTabbedPane();
        responseTab.addTab("Response", responseEditor.uiComponent());

        setLeftComponent(requestTab);
        setRightComponent(responseTab);
        setResizeWeight(0.5);
        setBorder(null);
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent event) {
                applyEvenSplit();
            }

            @Override
            public void componentResized(ComponentEvent event) {
                applyEvenSplit();
            }
        });
    }

    @Override
    public void doLayout() {
        super.doLayout();
        if (applyEvenSplit()) {
            super.doLayout();
        }
    }

    private boolean applyEvenSplit() {
        if (dividerSet || getWidth() < 100) {
            return false;
        }
        setDividerLocation(0.5);
        dividerSet = true;
        return true;
    }

    public void display(Item item) {
        if (item == null) {
            clearRequest();
            clearResponse();
            return;
        }

        try {
            if (item.getRequestBytes().length > 0) {
                requestEditor.setRequest(item.toHttpRequest());
                requestSet = true;
            } else {
                clearRequest();
            }
            if (item.getResponseBytes().length > 0) {
                responseEditor.setResponse(item.toHttpResponse());
                responseSet = true;
            } else {
                clearResponse();
            }
        } catch (RuntimeException e) {
            api.logging().logToError("RESTful: could not display HTTP message", e);
        }
    }

    private void clearRequest() {
        if (!requestSet) {
            return;
        }
        try {
            requestEditor.setRequest(null);
        } catch (RuntimeException ignored) {
            // Burp's editor can reject clearing; the previous view is harmless.
        }
        requestSet = false;
    }

    private void clearResponse() {
        if (!responseSet) {
            return;
        }
        try {
            responseEditor.setResponse(null);
        } catch (RuntimeException ignored) {
            // Burp's editor can reject clearing; the previous view is harmless.
        }
        responseSet = false;
    }
}
