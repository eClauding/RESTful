package burpsuite.restful.ui;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Frame;
import java.awt.Window;

/**
 * Thin wrappers around Swing dialogs so every panel uses the same parent window.
 */
public final class UiSupport {
    private UiSupport() {
    }

    public static Window parent(Component component) {
        Window window = SwingUtilities.getWindowAncestor(component);
        if (window != null) {
            return window;
        }
        for (Window candidate : Window.getWindows()) {
            if (candidate.isVisible() && candidate instanceof Frame) {
                return candidate;
            }
        }
        return null;
    }

    public static String ask(Component parent, String title, String message, String initialValue) {
        Object value = JOptionPane.showInputDialog(
                parent(parent),
                message,
                title,
                JOptionPane.QUESTION_MESSAGE,
                null,
                null,
                initialValue
        );
        return value == null ? null : value.toString();
    }

    public static boolean confirm(Component parent, String question) {
        return JOptionPane.showConfirmDialog(
                parent(parent),
                question,
                "RESTful",
                JOptionPane.YES_NO_OPTION
        ) == JOptionPane.YES_OPTION;
    }

    public static void error(Component parent, String message) {
        JOptionPane.showMessageDialog(parent(parent), message, "RESTful", JOptionPane.ERROR_MESSAGE);
    }

    public static void info(Component parent, String message) {
        JOptionPane.showMessageDialog(parent(parent), message, "RESTful", JOptionPane.INFORMATION_MESSAGE);
    }
}
