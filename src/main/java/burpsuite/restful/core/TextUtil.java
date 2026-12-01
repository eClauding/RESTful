package burpsuite.restful.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

/**
 * Small text helpers shared by the capture engine and the UI.
 */
public final class TextUtil {
    private TextUtil() {
    }

    /**
     * Splits comma and/or whitespace separated values. This mirrors the
     * original Progress extension: leading and trailing spaces are ignored and
     * all commas are treated as separators.
     */
    public static List<String> split(String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }
        String[] parts = value.replace(',', ' ').trim().split("\\s+");
        List<String> values = new ArrayList<>(parts.length);
        for (String part : parts) {
            if (!part.isEmpty()) {
                values.add(part);
            }
        }
        return values;
    }

    public static String join(Collection<String> values) {
        if (values == null || values.isEmpty()) {
            return "";
        }
        return String.join(",", values);
    }

    /**
     * Returns the lower-case file extension of a URL path, or an empty string
     * when the last path segment has no extension.
     */
    public static String extensionOf(String path) {
        if (path == null || path.isEmpty()) {
            return "";
        }
        int slash = path.lastIndexOf('/');
        int dot = path.lastIndexOf('.');
        if (dot <= slash) {
            return "";
        }
        return path.substring(dot + 1).toLowerCase(Locale.ROOT);
    }
}
