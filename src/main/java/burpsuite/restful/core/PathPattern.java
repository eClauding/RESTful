package burpsuite.restful.core;

import burp.api.montoya.http.message.requests.HttpRequest;

import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * A regex that groups multiple concrete paths under one logical endpoint.
 * Matching is anchored at the beginning of the path, like Python's re.match in
 * the original extension.
 */
public class PathPattern {
    private long id;
    private String method = "";
    private String pathRegexp = "";
    private String target = "";
    private transient volatile Pattern compiled;

    /** Required by Gson when loading project-persisted state. */
    public PathPattern() {
    }

    public PathPattern(long id, String method, String pathRegexp, String target) {
        this.id = id;
        this.method = method;
        this.pathRegexp = pathRegexp;
        this.target = target;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getMethod() {
        return method == null ? "" : method;
    }

    public void setMethod(String method) {
        this.method = method == null ? "" : method;
    }

    public String getPathRegexp() {
        return pathRegexp == null ? "" : pathRegexp;
    }

    public void setPathRegexp(String pathRegexp) {
        this.pathRegexp = pathRegexp == null ? "" : pathRegexp;
        this.compiled = null;
    }

    public String getTarget() {
        return target == null ? "" : target;
    }

    public void setTarget(String target) {
        this.target = target == null ? "" : target;
    }

    public String getUniqueKey() {
        return getTarget() + getMethod() + getPathRegexp();
    }

    public boolean matches(Item item) {
        if (item == null) {
            return false;
        }
        return getTarget().equals(item.getTarget())
                && getMethod().equals(item.getMethod())
                && pattern().matcher(item.getPath()).lookingAt();
    }

    public boolean matches(HttpRequest request) {
        if (request == null || request.httpService() == null) {
            return false;
        }
        String protocol = request.httpService().secure() ? "https" : "http";
        String itemTarget = protocol + "://" + request.httpService().host() + ":" + request.httpService().port();
        String path = request.pathWithoutQuery();
        return path != null
                && getTarget().equals(itemTarget)
                && getMethod().equals(request.method())
                && pattern().matcher(path).lookingAt();
    }

    private Pattern pattern() {
        if (compiled == null) {
            try {
                compiled = Pattern.compile(getPathRegexp());
            } catch (PatternSyntaxException e) {
                compiled = Pattern.compile("(?!)");
            }
        }
        return compiled;
    }
}
