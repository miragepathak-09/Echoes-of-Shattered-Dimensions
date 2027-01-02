package view;

import controller.ui.SettingsPresenter;

/**
 * Swing view for the settings screen (gameplay, audio and HUD options).
 * The panel presents sliders and check boxes and reports save/exit intent to
 * its {@link controller.ui.SettingsPresenter}; it does not persist anything itself.
 */
public class SettingsPanel extends javax.swing.JPanel {
    private SettingsPresenter presenter;

    public SettingsPanel() {
        initComponents();
    }

    /** Binds the presenter that loads, applies and persists the chosen settings. */
    public void bind(SettingsPresenter presenter) {
        this.presenter = presenter;
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {
        java.awt.GridBagConstraints gridBagConstraints;

        settingsCard = new javax.swing.JPanel();
        headerPanel = new javax.swing.JPanel();
        titleLabel = new javax.swing.JLabel();
        subLabel = new javax.swing.JLabel();
        columnsPanel = new javax.swing.JPanel();
        leftSlidersPanel = new javax.swing.JPanel();
        movementHeaderLabel = new javax.swing.JLabel();
        speedValueLabel = new javax.swing.JLabel();
        speedSlider = new javax.swing.JSlider();
        mouseValueLabel = new javax.swing.JLabel();
        mouseSlider = new javax.swing.JSlider();
        audioHeaderLabel = new javax.swing.JLabel();
        masterValueLabel = new javax.swing.JLabel();
        masterSlider = new javax.swing.JSlider();
        musicValueLabel = new javax.swing.JLabel();
        musicSlider = new javax.swing.JSlider();
        sfxValueLabel = new javax.swing.JLabel();
        sfxSlider = new javax.swing.JSlider();
        muteCheckBox = new javax.swing.JCheckBox();
        rightConfigPanel = new javax.swing.JPanel();
        configHeaderLabel = new javax.swing.JLabel();
        hudOpacityLabel = new javax.swing.JLabel();
        hudOpacitySlider = new javax.swing.JSlider();
        damageNumbersCheckBox = new javax.swing.JCheckBox();
        screenShakeCheckBox = new javax.swing.JCheckBox();
        controlsTitleLabel = new javax.swing.JLabel();
        controlsInfoLabel = new javax.swing.JLabel();
        saveStatusLabel = new javax.swing.JLabel();
        footerPanel = new javax.swing.JPanel();
        exitButton = new javax.swing.JButton();
        saveButton = new javax.swing.JButton();

        setBackground(new java.awt.Color(11, 10, 14));
        setPreferredSize(new java.awt.Dimension(1200, 720));
        setLayout(new java.awt.GridBagLayout());

        settingsCard.setBackground(new java.awt.Color(23, 19, 28));
        settingsCard.setPreferredSize(new java.awt.Dimension(860, 560));
        settingsCard.setLayout(new java.awt.BorderLayout());

        headerPanel.setOpaque(false);
        headerPanel.setLayout(new java.awt.BorderLayout());

        titleLabel.setFont(new java.awt.Font("Serif", 1, 22));
        titleLabel.setForeground(new java.awt.Color(236, 228, 218));
        titleLabel.setText("SETTINGS");
        headerPanel.add(titleLabel, java.awt.BorderLayout.WEST);

        subLabel.setFont(new java.awt.Font("SansSerif", 1, 11));
        subLabel.setForeground(new java.awt.Color(148, 138, 138));
        subLabel.setText("GAMEPLAY · AUDIO · HUD");
        headerPanel.add(subLabel, java.awt.BorderLayout.EAST);

        settingsCard.add(headerPanel, java.awt.BorderLayout.NORTH);

        columnsPanel.setOpaque(false);
        columnsPanel.setLayout(new java.awt.GridLayout(1, 2, 28, 0));

        leftSlidersPanel.setOpaque(false);
        leftSlidersPanel.setLayout(new java.awt.GridLayout(14, 1, 0, 4));

        movementHeaderLabel.setFont(new java.awt.Font("SansSerif", 1, 11));
        movementHeaderLabel.setForeground(new java.awt.Color(214, 178, 114));
        movementHeaderLabel.setText("CHARACTER MOVEMENT");
        leftSlidersPanel.add(movementHeaderLabel);

        speedValueLabel.setForeground(new java.awt.Color(236, 228, 218));
        speedValueLabel.setText("Movement Speed: 70%");
        leftSlidersPanel.add(speedValueLabel);

        speedSlider.setMaximum(120);
        speedSlider.setMinimum(40);
        speedSlider.setValue(70);
        leftSlidersPanel.add(speedSlider);

        mouseValueLabel.setForeground(new java.awt.Color(236, 228, 218));
        mouseValueLabel.setText("Mouse Aim Sensitivity: 50%");
        leftSlidersPanel.add(mouseValueLabel);

        mouseSlider.setMinimum(10);
        leftSlidersPanel.add(mouseSlider);

        audioHeaderLabel.setFont(new java.awt.Font("SansSerif", 1, 11));
        audioHeaderLabel.setForeground(new java.awt.Color(214, 178, 114));
        audioHeaderLabel.setText("AUDIO");
        leftSlidersPanel.add(audioHeaderLabel);

        masterValueLabel.setForeground(new java.awt.Color(236, 228, 218));
        masterValueLabel.setText("Master Volume: 80%");
        leftSlidersPanel.add(masterValueLabel);

        masterSlider.setValue(80);
        leftSlidersPanel.add(masterSlider);

        musicValueLabel.setForeground(new java.awt.Color(236, 228, 218));
        musicValueLabel.setText("Music Volume: 55%");
        leftSlidersPanel.add(musicValueLabel);

        musicSlider.setValue(55);
        leftSlidersPanel.add(musicSlider);

        sfxValueLabel.setForeground(new java.awt.Color(236, 228, 218));
        sfxValueLabel.setText("Sound Effects Volume: 70%");
        leftSlidersPanel.add(sfxValueLabel);

        sfxSlider.setValue(70);
        leftSlidersPanel.add(sfxSlider);

        muteCheckBox.setText("Mute All Game Audio");
        leftSlidersPanel.add(muteCheckBox);

        columnsPanel.add(leftSlidersPanel);

        rightConfigPanel.setOpaque(false);
        rightConfigPanel.setLayout(new java.awt.GridLayout(9, 1, 0, 8));

        configHeaderLabel.setFont(new java.awt.Font("SansSerif", 1, 11));
        configHeaderLabel.setForeground(new java.awt.Color(214, 178, 114));
        configHeaderLabel.setText("HUD & VISUAL CONFIGURATION");
        rightConfigPanel.add(configHeaderLabel);

        hudOpacityLabel.setForeground(new java.awt.Color(236, 228, 218));
        hudOpacityLabel.setText("HUD Opacity: 85%");
        rightConfigPanel.add(hudOpacityLabel);

        hudOpacitySlider.setMinimum(35);
        hudOpacitySlider.setValue(85);
        rightConfigPanel.add(hudOpacitySlider);

        damageNumbersCheckBox.setSelected(true);
        damageNumbersCheckBox.setText("Show floating damage numbers");
        rightConfigPanel.add(damageNumbersCheckBox);

        screenShakeCheckBox.setSelected(true);
        screenShakeCheckBox.setText("Enable combat screen shake");
        rightConfigPanel.add(screenShakeCheckBox);

        controlsTitleLabel.setFont(new java.awt.Font("SansSerif", 1, 11));
        controlsTitleLabel.setForeground(new java.awt.Color(214, 178, 114));
        controlsTitleLabel.setText("CONTROL BINDINGS");
        rightConfigPanel.add(controlsTitleLabel);

        controlsInfoLabel.setForeground(new java.awt.Color(148, 138, 138));
        controlsInfoLabel.setText("<html>Move: W A S D &nbsp;|&nbsp; Aim: Mouse Cursor<br>Attack: Left Click &nbsp;|&nbsp; Dash: Space &nbsp;|&nbsp; Relic: Q &nbsp;|&nbsp; Pause: Esc</html>");
        rightConfigPanel.add(controlsInfoLabel);

        saveStatusLabel.setForeground(new java.awt.Color(102, 198, 126));
        saveStatusLabel.setText(" ");
        rightConfigPanel.add(saveStatusLabel);

        columnsPanel.add(rightConfigPanel);

        settingsCard.add(columnsPanel, java.awt.BorderLayout.CENTER);

        footerPanel.setOpaque(false);
        footerPanel.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 12, 5));

        exitButton.setText("EXIT");
        exitButton.addActionListener(this::exitButtonActionPerformed);
        footerPanel.add(exitButton);

        saveButton.setText("SAVE SETTINGS");
        saveButton.addActionListener(this::saveButtonActionPerformed);
        footerPanel.add(saveButton);

        settingsCard.add(footerPanel, java.awt.BorderLayout.SOUTH);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.insets = new java.awt.Insets(20, 20, 20, 20);
        add(settingsCard, gridBagConstraints);
    }// </editor-fold>//GEN-END:initComponents

    private void exitButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_exitButtonActionPerformed
        if (presenter != null) presenter.onExitClicked();
    }//GEN-LAST:event_exitButtonActionPerformed

    private void saveButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_saveButtonActionPerformed
        if (presenter != null) presenter.onSaveClicked();
    }//GEN-LAST:event_saveButtonActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    public javax.swing.JLabel audioHeaderLabel;
    public javax.swing.JPanel columnsPanel;
    public javax.swing.JLabel configHeaderLabel;
    public javax.swing.JLabel controlsInfoLabel;
    public javax.swing.JLabel controlsTitleLabel;
    public javax.swing.JCheckBox damageNumbersCheckBox;
    public javax.swing.JButton exitButton;
    public javax.swing.JPanel footerPanel;
    public javax.swing.JPanel headerPanel;
    public javax.swing.JLabel hudOpacityLabel;
    public javax.swing.JSlider hudOpacitySlider;
    public javax.swing.JPanel leftSlidersPanel;
    public javax.swing.JSlider masterSlider;
    public javax.swing.JLabel masterValueLabel;
    public javax.swing.JSlider mouseSlider;
    public javax.swing.JLabel mouseValueLabel;
    public javax.swing.JLabel movementHeaderLabel;
    public javax.swing.JSlider musicSlider;
    public javax.swing.JLabel musicValueLabel;
    public javax.swing.JCheckBox muteCheckBox;
    public javax.swing.JPanel rightConfigPanel;
    public javax.swing.JButton saveButton;
    public javax.swing.JLabel saveStatusLabel;
    public javax.swing.JCheckBox screenShakeCheckBox;
    public javax.swing.JPanel settingsCard;
    public javax.swing.JSlider sfxSlider;
    public javax.swing.JLabel sfxValueLabel;
    public javax.swing.JSlider speedSlider;
    public javax.swing.JLabel speedValueLabel;
    public javax.swing.JLabel subLabel;
    public javax.swing.JLabel titleLabel;
    // End of variables declaration//GEN-END:variables
}
