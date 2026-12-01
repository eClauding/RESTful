package burpsuite.restful.core;

import burp.api.montoya.core.ByteArray;
import burp.api.montoya.http.HttpService;
import burp.api.montoya.http.message.requests.HttpRequest;
import burp.api.montoya.http.message.responses.HttpResponse;

import java.util.List;
import java.util.Objects;

/**
 * A captured, unique endpoint. The unique key is target + method + path, like
 * the original Progress tracker.
 */
public class Item {
    public static final String STATUS_BLOCKED = "Blocked";
    public static final String STATUS_DONE = "Done";
    public static final String STATUS_IGNORED = "Ignored";
    public static final String STATUS_IN_PROGRESS = "In progress";
    public static final String STATUS_NEW = "New";
    public static final String STATUS_POSTPONED = "Postponed";

    public static final List<String> STATUSES = List.of(
            STATUS_BLOCKED, STATUS_DONE, STATUS_IGNORED,
            STATUS_IN_PROGRESS, STATUS_NEW, STATUS_POSTPONED
    );

    private long id;
    private String host = "";
    private int port;
    private String protocol = "http";
    private String method = "";
    private String path = "/";
    private String status = STATUS_NEW;
    private String time = "";
    private String tool = "";
    private byte[] request = new byte[0];
    private byte[] response = new byte[0];

    /** Required by Gson when loading project-persisted state. */
    public Item() {
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getHost() {
        return host == null ? "" : host;
    }

    public void setHost(String host) {
        this.host = host == null ? "" : host;
    }

    public int getPort() {
        return port;
    }

    public void setPort(int port) {
        this.port = port;
    }

    public String getProtocol() {
        return protocol == null ? "http" : protocol;
    }

    public void setProtocol(String protocol) {
        this.protocol = protocol == null ? "http" : protocol;
    }

    public String getMethod() {
        return method == null ? "" : method;
    }

    public void setMethod(String method) {
        this.method = method == null ? "" : method;
    }

    public String getPath() {
        return path == null || path.isEmpty() ? "/" : path;
    }

    public void setPath(String path) {
        this.path = path == null || path.isEmpty() ? "/" : path;
    }

    public String getStatus() {
        return status == null ? STATUS_NEW : status;
    }

    public void setStatus(String status) {
        this.status = status == null ? STATUS_NEW : status;
    }

    public String getTime() {
        return time == null ? "" : time;
    }

    public void setTime(String time) {
        this.time = time == null ? "" : time;
    }

    public String getTool() {
        return tool == null ? "" : tool;
    }

    public void setTool(String tool) {
        this.tool = tool == null ? "" : tool;
    }

    public byte[] getRequestBytes() {
        return request == null ? new byte[0] : request;
    }

    public void setRequestBytes(byte[] request) {
        this.request = request == null ? new byte[0] : request;
    }

    public byte[] getResponseBytes() {
        return response == null ? new byte[0] : response;
    }

    public void setResponseBytes(byte[] response) {
        this.response = response == null ? new byte[0] : response;
    }

    public String getTarget() {
        return getProtocol() + "://" + getHost() + ":" + getPort();
    }

    public String getUniqueKey() {
        return getTarget() + getMethod() + getPath();
    }

    public boolean hasStatus(String value) {
        return Objects.equals(getStatus(), value);
    }

    public void copyStateFrom(Item other) {
        if (other == null) {
            return;
        }
        setStatus(other.getStatus());
    }

    public HttpService getHttpService() {
        return HttpService.httpService(getHost(), getPort(), "https".equalsIgnoreCase(getProtocol()));
    }

    public HttpRequest toHttpRequest() {
        return HttpRequest.httpRequest(getHttpService(), ByteArray.byteArray(getRequestBytes()));
    }

    public HttpResponse toHttpResponse() {
        return HttpResponse.httpResponse(ByteArray.byteArray(getResponseBytes()));
    }
}
