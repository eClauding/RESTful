package burpsuite.restful.ui;

import burpsuite.restful.core.DataStore;
import burpsuite.restful.core.Item;
import burpsuite.restful.core.Settings;
import burpsuite.restful.core.TextUtil;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.time.LocalTime;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Settings page styled like GraphQLTracker's Settings tab: one white block
 * holding every setting, with a full-width Save settings button.
 */
public final class OptionsPanel extends JPanel {
    private static final Color BG_COLOR = new Color(248, 249, 250);
    private static final Color PANEL_BG = Color.WHITE;
    private static final Color BORDER_LIGHT = new Color(222, 226, 230);
    private static final Color TEXT_PRIMARY = new Color(33, 37, 41);
    private static final Color TEXT_SECONDARY = new Color(108, 117, 125);
    private static final Color ACCENT_BLUE = new Color(13, 110, 253);
    private static final Color ACCENT_HOVER = new Color(11, 94, 215);
    private static final Color INPUT_BORDER = new Color(206, 212, 218);

    private final DataStore store;
    private final Settings settings;
    private final Runnable onSaved;

    private final JTextField excludedExtensionsField = new JTextField();
    private final JTextField excludedStatusCodesField = new JTextField();
    private final Map<String, JCheckBox> statusBoxes = new LinkedHashMap<>();
    private final Map<String, JCheckBox> scopeBoxes = new LinkedHashMap<>();
    private final JCheckBox capturing = new JCheckBox("Capture new endpoints");
    private final JCheckBox overwrite = new JCheckBox(
            "Overwrite duplicate items (status is preserved)");
    private final JCheckBox inScope = new JCheckBox("Process only in-scope requests");
    private final JCheckBox inProgress = new JCheckBox(
            "Set In progress status when sending an item to a tool");
    private final JLabel saveStatus = new JLabel(" ");

    public OptionsPanel(DataStore store, Runnable onSaved) {
        super(new BorderLayout());
        this.store = store;
        this.settings = store.getSettings();
        this.onSaved = onSaved;
        setBackground(BG_COLOR);

        JPanel mainContainer = new JPanel(new BorderLayout());
        mainContainer.setBackground(BG_COLOR);
        mainContainer.setBorder(new EmptyBorder(30, 40, 30, 40));

        JPanel column = new JPanel(new GridBagLayout());
        column.setBackground(BG_COLOR);
        column.setBorder(new EmptyBorder(20, 20, 20, 20));

        GridBagConstraints layout = new GridBagConstraints();
        layout.gridx = 0;
        layout.gridy = 0;
        layout.weightx = 1.0;
        layout.fill = GridBagConstraints.HORIZONTAL;
        layout.anchor = GridBagConstraints.NORTHWEST;
        column.add(createSettingsCard(), layout);
        layout.gridy++;
        layout.weighty = 1.0;
        layout.fill = GridBagConstraints.BOTH;
        column.add(javax.swing.Box.createGlue(), layout);

        JScrollPane scrollPane = new JScrollPane(column);
        scrollPane.setBorder(null);
        scrollPane.setBackground(BG_COLOR);
        scrollPane.getViewport().setBackground(BG_COLOR);
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);

        mainContainer.add(scrollPane, BorderLayout.CENTER);
        add(mainContainer, BorderLayout.CENTER);
        load();
    }

    private JPanel createSettingsCard() {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(PANEL_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(BORDER_LIGHT, 1),
                new EmptyBorder(20, 25, 20, 25)));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));

        JPanel content = createContent();
        GridBagConstraints c = newConstraints();

        styleCheckBox(capturing);
        addRow(content, capturing, c);

        styleTextField(excludedExtensionsField);
        addRow(content, createFieldRow("Excluding extensions", excludedExtensionsField), c);

        styleTextField(excludedStatusCodesField);
        addRow(content, createFieldRow("Excluding status codes", excludedStatusCodesField), c);

        styleCheckBox(inScope);
        addRow(content, inScope, c);

        JPanel scopeRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        scopeRow.setOpaque(false);
        for (String tool : Settings.SCOPE_TOOLS) {
            JCheckBox checkBox = new JCheckBox(tool);
            styleCheckBox(checkBox);
            checkBox.setBorder(new EmptyBorder(2, 0, 2, 8));
            scopeBoxes.put(tool, checkBox);
            scopeRow.add(checkBox);
        }
        addRow(content, createFieldRow("Scope tools", scopeRow), c);

        JPanel statusRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        statusRow.setOpaque(false);
        for (String status : Item.STATUSES) {
            JCheckBox checkBox = new JCheckBox(status);
            styleCheckBox(checkBox);
            checkBox.setBorder(new EmptyBorder(2, 0, 2, 8));
            statusBoxes.put(status, checkBox);
            statusRow.add(checkBox);
        }
        addRow(content, createFieldRow("Visible statuses", statusRow), c);

        styleCheckBox(overwrite);
        addRow(content, overwrite, c);

        styleCheckBox(inProgress);
        addRow(content, inProgress, c);

        saveStatus.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        saveStatus.setForeground(TEXT_SECONDARY);
        c.insets = new Insets(6, 0, 8, 0);
        addRow(content, saveStatus, c);

        JButton save = createButton("Save settings");
        save.addActionListener(event -> saveAndNotify());
        c.insets = new Insets(0, 0, 0, 0);
        addRow(content, save, c);

        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private JPanel createContent() {
        JPanel content = new JPanel(new GridBagLayout());
        content.setOpaque(false);
        return content;
    }

    private GridBagConstraints newConstraints() {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.weightx = 1.0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(0, 0, 10, 0);
        return c;
    }

    private void addRow(JPanel content, Component row, GridBagConstraints c) {
        content.add(row, c);
        c.gridy++;
    }

    private Component createFieldRow(String label, Component field) {
        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setOpaque(false);
        JLabel labelComponent = new JLabel(label);
        labelComponent.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        labelComponent.setForeground(TEXT_SECONDARY);
        labelComponent.setBorder(new EmptyBorder(0, 0, 5, 0));
        row.add(labelComponent, BorderLayout.NORTH);
        row.add(field, BorderLayout.CENTER);
        return row;
    }

    private void styleTextField(JTextField field) {
        field.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        field.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(INPUT_BORDER, 1),
                new EmptyBorder(8, 10, 8, 10)));
        field.setBackground(PANEL_BG);
        field.setForeground(TEXT_PRIMARY);
        field.setCaretColor(ACCENT_BLUE);
        field.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent event) {
                field.setBorder(BorderFactory.createCompoundBorder(
                        new LineBorder(ACCENT_BLUE, 2),
                        new EmptyBorder(7, 9, 7, 9)));
            }

            @Override
            public void focusLost(FocusEvent event) {
                field.setBorder(BorderFactory.createCompoundBorder(
                        new LineBorder(INPUT_BORDER, 1),
                        new EmptyBorder(8, 10, 8, 10)));
            }
        });
    }

    private void styleCheckBox(JCheckBox checkBox) {
        checkBox.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        checkBox.setBackground(PANEL_BG);
        checkBox.setOpaque(true);
        checkBox.setFocusPainted(false);
        checkBox.setBorder(new EmptyBorder(2, 0, 2, 0));
    }

    private JButton createButton(String text) {
        JButton button = new JButton(text);
        button.setFont(new Font("Segoe UI", Font.BOLD, 12));
        button.setBackground(ACCENT_BLUE);
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(ACCENT_BLUE, 1),
                new EmptyBorder(8, 20, 8, 20)));
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        button.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent event) {
                button.setBackground(ACCENT_HOVER);
                button.setBorder(BorderFactory.createCompoundBorder(
                        new LineBorder(ACCENT_HOVER, 1),
                        new EmptyBorder(8, 20, 8, 20)));
            }

            @Override
            public void mouseExited(java.awt.event.MouseEvent event) {
                button.setBackground(ACCENT_BLUE);
                button.setBorder(BorderFactory.createCompoundBorder(
                        new LineBorder(ACCENT_BLUE, 1),
                        new EmptyBorder(8, 20, 8, 20)));
            }
        });
        return button;
    }

    private void load() {
        excludedExtensionsField.setText(TextUtil.join(settings.getExcludedExtensions()));
        excludedStatusCodesField.setText(TextUtil.join(settings.getExcludedStatusCodes()));

        for (Map.Entry<String, JCheckBox> entry : statusBoxes.entrySet()) {
            entry.getValue().setSelected(settings.getVisibleStatuses().contains(entry.getKey()));
        }
        for (Map.Entry<String, JCheckBox> entry : scopeBoxes.entrySet()) {
            entry.getValue().setSelected(settings.getScopeTools().contains(entry.getKey()));
        }

        capturing.setSelected(settings.isCapturing());
        overwrite.setSelected(settings.isOverwriteDuplicateItems());
        inScope.setSelected(settings.isProcessOnlyInScopeRequests());
        inProgress.setSelected(settings.isSetInProgressStatusWhenSendingItemToTool());
    }

    private void applyToSettings() {
        Set<String> statuses = new LinkedHashSet<>();
        for (Map.Entry<String, JCheckBox> entry : statusBoxes.entrySet()) {
            if (entry.getValue().isSelected()) {
                statuses.add(entry.getKey());
            }
        }
        settings.setVisibleStatuses(statuses);
        settings.setCapturing(capturing.isSelected());

        Set<String> tools = new LinkedHashSet<>();
        for (Map.Entry<String, JCheckBox> entry : scopeBoxes.entrySet()) {
            if (entry.getValue().isSelected()) {
                tools.add(entry.getKey());
            }
        }
        settings.setScopeTools(tools);
        settings.setExcludedExtensions(TextUtil.split(excludedExtensionsField.getText()));
        settings.setExcludedStatusCodes(TextUtil.split(excludedStatusCodesField.getText()));
        settings.setOverwriteDuplicateItems(overwrite.isSelected());
        settings.setProcessOnlyInScopeRequests(inScope.isSelected());
        settings.setSetInProgressStatusWhenSendingItemToTool(inProgress.isSelected());
    }

    private void saveAndNotify() {
        applyToSettings();
        store.saveSettings();
        if (onSaved != null) {
            onSaved.run();
        }
        saveStatus.setText("Saved at " + LocalTime.now().withNano(0));
        JOptionPane.showMessageDialog(
                this,
                "Settings saved",
                "Settings",
                JOptionPane.INFORMATION_MESSAGE);
    }

    public void onUnload() {
        applyToSettings();
        store.saveSettings();
    }
}
