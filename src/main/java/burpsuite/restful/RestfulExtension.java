package burpsuite.restful;

import burp.api.montoya.BurpExtension;
import burp.api.montoya.MontoyaApi;
import burpsuite.restful.capture.EndpointCaptureHandler;
import burpsuite.restful.core.DataStore;
import burpsuite.restful.ui.RestfulTab;

/**
 * RESTful Tracker - a Montoya API port of the Progress unique-endpoint tracker.
 */
public class RestfulExtension implements BurpExtension {
    public static final String NAME = "RESTful Tracker";
    public static final String TAB_NAME = "RESTful";

    @Override
    public void initialize(MontoyaApi api) {
        api.extension().setName(NAME);
        DataStore store = new DataStore(api);
        RestfulTab tab = new RestfulTab(api, store);

        api.userInterface().registerSuiteTab(TAB_NAME, tab);
        api.http().registerHttpHandler(new EndpointCaptureHandler(api, store));
        api.extension().registerUnloadingHandler(() -> {
            try {
                tab.onUnload();
            } catch (RuntimeException e) {
                api.logging().logToError("RESTful: could not save state while unloading", e);
            } finally {
                store.close();
            }
        });

        api.logging().logToOutput(NAME + " loaded. Captured endpoints are available in the " + TAB_NAME + " tab.");
    }
}
