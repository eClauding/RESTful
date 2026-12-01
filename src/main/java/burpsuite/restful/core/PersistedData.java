package burpsuite.restful.core;

import java.util.ArrayList;
import java.util.List;

/**
 * Project-persisted shape of the RESTful state. It is serialized as a JSON
 * string inside Burp's extension data.
 */
final class PersistedData {
    public int formatVersion = 1;
    public List<Item> items = new ArrayList<>();
    public List<PathPattern> pathPatterns = new ArrayList<>();
    public long nextItemId = 1;
    public long nextPathPatternId = 1;
}
