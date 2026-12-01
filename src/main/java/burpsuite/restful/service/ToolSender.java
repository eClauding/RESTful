package burpsuite.restful.service;

import burp.api.montoya.MontoyaApi;
import burp.api.montoya.scanner.AuditConfiguration;
import burp.api.montoya.scanner.BuiltInAuditConfiguration;
import burp.api.montoya.scanner.audit.Audit;
import burpsuite.restful.core.Item;

import java.util.List;

/**
 * Sends selected endpoints to Burp's Repeater, Intruder or Scanner.
 */
public final class ToolSender {
    public static final String REPEATER = "Repeater";
    public static final String INTRUDER = "Intruder";
    public static final String SCANNER = "Scanner";
    public static final List<String> TOOLS = List.of(INTRUDER, REPEATER, SCANNER);

    private final MontoyaApi api;

    public ToolSender(MontoyaApi api) {
        this.api = api;
    }

    public void send(List<Item> items, String tool) {
        if (items == null || items.isEmpty()) {
            return;
        }
        switch (tool) {
            case REPEATER -> {
                for (Item item : items) {
                    api.repeater().sendToRepeater(item.toHttpRequest());
                }
            }
            case INTRUDER -> {
                for (Item item : items) {
                    api.intruder().sendToIntruder(item.toHttpRequest());
                }
            }
            case SCANNER -> {
                Audit audit = api.scanner().startAudit(
                        AuditConfiguration.auditConfiguration(
                                BuiltInAuditConfiguration.LEGACY_ACTIVE_AUDIT_CHECKS));
                for (Item item : items) {
                    audit.addRequest(item.toHttpRequest());
                }
            }
            default -> throw new IllegalArgumentException("Unknown tool: " + tool);
        }
    }
}
