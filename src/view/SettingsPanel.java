package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.SwingConstants;
import model.GameSettings;

public class SettingsPanel extends javax.swing.JPanel {
    public interface Listener {
        void onSaveSettings(GameSettings updated);
        void onCloseSettings();
    }

    private final Listener listener;
    private final JSlider masterSlider = new JSlider(0, 100);
    private final JSlider musicSlider = new JSlider(0, 100);
    private final JSlider sfxSlider = new JSlider(0, 100);
    private final JLabel masterValueLabel = new JLabel("80", SwingConstants.RIGHT);
    private final JLabel musicValueLabel = new JLabel("70", SwingConstants.RIGHT);
    private final JLabel sfxValueLabel = new JLabel("80", SwingConstants.RIGHT);
    private final JCheckBox muteCheckBox = new JCheckBox("MUTE ALL AUDIO");
    private final JLabel statusLabel = new JLabel(" ");

    public SettingsPanel(Listener listener) {
        this.listener = listener;
        buildUi();
    }

    private void buildUi() {
        setBackground(new Color(11, 10, 14));
        setPreferredSize(new Dimension(1200, 720));
        setLayout(new BorderLayout());

        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(new Color(16, 14, 20));
        topBar.setBorder(BorderFactory.createEmptyBorder(14, 24, 14, 24));

        JButton backButton = new JButton("← BACK");
        ThemePalette.styleSecondaryButton(backButton);
        backButton.addActionListener(e -> {
            if (listener != null) listener.onCloseSettings();
        });
        topBar.add(backButton, BorderLayout.WEST);

        JLabel titleLabel = new JLabel("SETTINGS", SwingConstants.CENTER);
        titleLabel.setFont(ThemePalette.displayFont(Font.BOLD, 20));
        titleLabel.setForeground(ThemePalette.TEXT_PRIMARY);
        topBar.add(titleLabel, BorderLayout.CENTER);

        add(topBar, BorderLayout.NORTH);

        JPanel centerHost = new JPanel(new GridBagLayout());
        centerHost.setOpaque(false);

        JPanel card = new JPanel(new GridBagLayout());
        ThemePalette.styleCard(card);
        card.setPreferredSize(new Dimension(560, 470));

        int row = 0;
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = row++;
        gbc.gridwidth = 3;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.insets = new Insets(0, 0, 6, 0);
        JLabel heading = new JLabel("AUDIO & EXPERIENCE");
        heading.setFont(ThemePalette.displayFont(Font.BOLD, 24));
        heading.setForeground(ThemePalette.TEXT_PRIMARY);
        card.add(heading, gbc);

        gbc.gridx = 0;
        gbc.gridy = row++;
        gbc.gridwidth = 3;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.insets = new Insets(0, 0, 22, 0);
        JLabel overline = new JLabel("Changes are saved to your local profile.");
        overline.setFont(ThemePalette.uiFont(Font.PLAIN, 12));
        overline.setForeground(ThemePalette.TEXT_MUTED);
        card.add(overline, gbc);

        row = addSliderRow(card, row, "MASTER VOLUME", masterSlider, masterValueLabel);
        row = addSliderRow(card, row, "MUSIC VOLUME", musicSlider, musicValueLabel);
        row = addSliderRow(card, row, "SFX VOLUME", sfxSlider, sfxValueLabel);

        ThemePalette.styleCheckBox(muteCheckBox);
        gbc.gridx = 0;
        gbc.gridy = row++;
        gbc.gridwidth = 3;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.insets = new Insets(8, 0, 18, 0);
        card.add(muteCheckBox, gbc);

        JLabel controlsHint = new JLabel(
                "<html><b>CONTROLS</b><br>A/D Move · W/S Vertical · Mouse Aim · LMB Slash + Wave · Space Dash · Q Relic</html>");
        controlsHint.setFont(ThemePalette.uiFont(Font.PLAIN, 12));
        controlsHint.setForeground(ThemePalette.TEXT_MUTED);
        gbc.gridx = 0;
        gbc.gridy = row++;
        gbc.gridwidth = 3;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.insets = new Insets(0, 0, 18, 0);
        card.add(controlsHint, gbc);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        actions.setOpaque(false);
        JButton saveButton = new JButton("SAVE SETTINGS");
        ThemePalette.stylePrimaryButton(saveButton);
        saveButton.addActionListener(e -> saveSettings());
        actions.add(saveButton);
        JButton closeButton = new JButton("CLOSE");
        ThemePalette.styleSecondaryButton(closeButton);
        closeButton.addActionListener(e -> {
            if (listener != null) listener.onCloseSettings();
        });
        actions.add(closeButton);
        gbc.gridx = 0;
        gbc.gridy = row++;
        gbc.gridwidth = 3;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(0, 0, 8, 0);
        card.add(actions, gbc);

        statusLabel.setFont(ThemePalette.uiFont(Font.BOLD, 12));
        statusLabel.setForeground(ThemePalette.SUCCESS_GREEN);
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.gridwidth = 3;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.NONE;
        gbc.insets = new Insets(0, 0, 0, 0);
        card.add(statusLabel, gbc);

        wireSlider(masterSlider, masterValueLabel);
        wireSlider(musicSlider, musicValueLabel);
        wireSlider(sfxSlider, sfxValueLabel);

        centerHost.add(card);
        add(centerHost, BorderLayout.CENTER);
    }

    private int addSliderRow(JPanel card, int row, String caption, JSlider slider, JLabel valueLabel) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.insets = new Insets(0, 0, 12, 14);
        JLabel label = new JLabel(caption);
        ThemePalette.styleSectionLabel(label);
        card.add(label, gbc);

        ThemePalette.styleSlider(slider);
        slider.setMajorTickSpacing(25);
        slider.setPreferredSize(new Dimension(250, 32));
        gbc.gridx = 1;
        gbc.anchor = GridBagConstraints.CENTER;
        gbc.insets = new Insets(0, 0, 12, 12);
        card.add(slider, gbc);

        valueLabel.setFont(ThemePalette.uiFont(Font.BOLD, 12));
        valueLabel.setForeground(ThemePalette.GOLD);
        valueLabel.setPreferredSize(new Dimension(34, 20));
        gbc.gridx = 2;
        gbc.anchor = GridBagConstraints.EAST;
        gbc.insets = new Insets(0, 0, 12, 0);
        card.add(valueLabel, gbc);
        return row + 1;
    }

    private void wireSlider(JSlider slider, JLabel valueLabel) {
        slider.addChangeListener(e -> valueLabel.setText(Integer.toString(slider.getValue())));
    }

    public void loadSettings(GameSettings settings) {
        GameSettings safe = settings != null ? settings : new GameSettings();
        masterSlider.setValue(safe.getMasterVolume());
        musicSlider.setValue(safe.getMusicVolume());
        sfxSlider.setValue(safe.getSfxVolume());
        masterValueLabel.setText(Integer.toString(safe.getMasterVolume()));
        musicValueLabel.setText(Integer.toString(safe.getMusicVolume()));
        sfxValueLabel.setText(Integer.toString(safe.getSfxVolume()));
        muteCheckBox.setSelected(safe.isMuted());
        statusLabel.setText(" ");
    }

    private void saveSettings() {
        GameSettings updated = new GameSettings(
                muteCheckBox.isSelected(),
                masterSlider.getValue(),
                musicSlider.getValue(),
                sfxSlider.getValue());
        if (listener != null) listener.onSaveSettings(updated);
        statusLabel.setText("Settings saved.");
    }
}
