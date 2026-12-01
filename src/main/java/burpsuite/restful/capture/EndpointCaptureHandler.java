package burpsuite.restful.capture;

import burp.api.montoya.MontoyaApi;
import burp.api.montoya.core.ToolType;
import burp.api.montoya.http.HttpService;
import burp.api.montoya.http.handler.HttpHandler;
import burp.api.montoya.http.handler.HttpRequestToBeSent;
import burp.api.montoya.http.handler.HttpResponseReceived;
import burp.api.montoya.http.handler.RequestToBeSentAction;
import burp.api.montoya.http.handler.ResponseReceivedAction;
import burp.api.montoya.http.message.requests.HttpRequest;
import burpsuite.restful.core.DataStore;
import burpsuite.restful.core.Item;
import burpsuite.restful.core.Settings;
import burpsuite.restful.core.TextUtil;

import javax.swing.SwingUtilities;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Captures responses from Proxy, Repeater and Target and turns them into unique
 * endpoints. Filtering happens on the Burp worker thread; the repository is
 * only touched on the Swing event dispatch thread.
 */
public final class EndpointCaptureHandler implements HttpHandler {
    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("HH:mm:ss dd MMM yyyy", Locale.ENGLISH);

    private final MontoyaApi api;
    private final DataStore store;

    public EndpointCaptureHandler(MontoyaApi api, DataStore store) {
        this.api = api;
        this.store = store;
    }

    @Override
    public RequestToBeSentAction handleHttpRequestToBeSent(HttpRequestToBeSent request) {
        return RequestToBeSentAction.continueWith(request);
    }

    @Override
    public ResponseReceivedAction handleHttpResponseReceived(HttpResponseReceived response) {
        try {
            if (response.toolSource() == null) {
                return ResponseReceivedAction.continueWith(response);
            }
            ToolType toolType = response.toolSource().toolType();
            if (toolType == null || !isCapturedTool(toolType)) {
                return ResponseReceivedAction.continueWith(response);
            }

            Settings settings = store.getSettings();
            if (!settings.isCapturing() || !settings.isToolEnabled(toolType.toolName())) {
                return ResponseReceivedAction.continueWith(response);
            }

            HttpRequest request = response.initiatingRequest();
            if (request == null || request.httpService() == null) {
                return ResponseReceivedAction.continueWith(response);
            }

            String path = request.pathWithoutQuery();
            if (path == null || path.isEmpty()) {
                path = "/";
            }

            if (settings.isExtensionExcluded(TextUtil.extensionOf(path))) {
                return ResponseReceivedAction.continueWith(response);
            }
            if (settings.isStatusCodeExcluded(response.statusCode())) {
                return ResponseReceivedAction.continueWith(response);
            }
            if (settings.isProcessOnlyInScopeRequests() && !api.scope().isInScope(request.url())) {
                return ResponseReceivedAction.continueWith(response);
            }

            HttpService service = request.httpService();
            Item item = new Item();
            item.setHost(service.host());
            item.setPort(service.port());
            item.setProtocol(service.secure() ? "https" : "http");
            item.setMethod(request.method());
            item.setPath(path);
            item.setTool(toolType.toolName());
            item.setTime(LocalDateTime.now().format(TIME_FORMAT));
            item.setRequestBytes(request.toByteArray().getBytes());
            item.setResponseBytes(response.toByteArray().getBytes());

            SwingUtilities.invokeLater(() -> store.capture(item));
        } catch (RuntimeException e) {
            api.logging().logToError("RESTful: could not capture response", e);
        }
        return ResponseReceivedAction.continueWith(response);
    }

    private static boolean isCapturedTool(ToolType toolType) {
        return toolType == ToolType.PROXY
                || toolType == ToolType.REPEATER
                || toolType == ToolType.TARGET;
    }
}
