package view;

import controller.ui.LobbyPresenter;

public class LobbyPanel extends javax.swing.JPanel {
    private LobbyPresenter presenter;

    public LobbyPanel() {
        initComponents();
    }

    public void bind(LobbyPresenter presenter) {
        this.presenter = presenter;
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {
        java.awt.GridBagConstraints gridBagConstraints;

        topStatusBar = new javax.swing.JPanel();
        syncStatusLabel = new javax.swing.JLabel();
        topIconBox = new javax.swing.JPanel();
        muteToggleButton = new javax.swing.JButton();
        profileQuickButton = new javax.swing.JButton();
        centerHostPanel = new controller.ui.BackdropPanel("l1", 0.58f);
        menuStackPanel = new javax.swing.JPanel();
        gameTitleLabel = new javax.swing.JLabel();
        chapterSubtitleLabel = new javax.swing.JLabel();
        continueButton = new javax.swing.JButton();
        newGameButton = new javax.swing.JButton();
        levelSelectButton = new javax.swing.JButton();
        leaderboardButton = new javax.swing.JButton();
        settingsButton = new javax.swing.JButton();
        creditsButton = new javax.swing.JButton();
        quitButton = new javax.swing.JButton();
        hintLabel = new javax.swing.JLabel();
        bottomBarPanel = new javax.swing.JPanel();
        playerBadgePanel = new javax.swing.JPanel();
        playerNameLabel = new javax.swing.JLabel();
        playerStatsLabel = new javax.swing.JLabel();
        logoutButton = new javax.swing.JButton();

        setBackground(new java.awt.Color(11, 10, 14));
        setPreferredSize(new java.awt.Dimension(1200, 720));
        setLayout(new java.awt.BorderLayout());

        topStatusBar.setBackground(new java.awt.Color(16, 14, 20));
        topStatusBar.setLayout(new java.awt.BorderLayout());

        syncStatusLabel.setFont(new java.awt.Font("SansSerif", 1, 11));
        syncStatusLabel.setForeground(new java.awt.Color(148, 138, 138));
        syncStatusLabel.setText("● PROFILE SYNCED");
        topStatusBar.add(syncStatusLabel, java.awt.BorderLayout.WEST);

        topIconBox.setOpaque(false);
        topIconBox.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 8, 5));

        muteToggleButton.setText("AUDIO: ON");
        muteToggleButton.addActionListener(this::muteToggleButtonActionPerformed);
        topIconBox.add(muteToggleButton);

        profileQuickButton.setText("PROFILE");
        profileQuickButton.addActionListener(this::profileQuickButtonActionPerformed);
        topIconBox.add(profileQuickButton);

        topStatusBar.add(topIconBox, java.awt.BorderLayout.EAST);

        add(topStatusBar, java.awt.BorderLayout.NORTH);

        centerHostPanel.setBackground(new java.awt.Color(11, 10, 14));
        centerHostPanel.setLayout(new java.awt.GridBagLayout());

        menuStackPanel.setBackground(new java.awt.Color(17, 15, 23));
        menuStackPanel.setPreferredSize(new java.awt.Dimension(410, 490));
        menuStackPanel.setLayout(new java.awt.GridLayout(10, 1, 0, 8));

        gameTitleLabel.setFont(new java.awt.Font("Serif", 1, 30));
        gameTitleLabel.setForeground(new java.awt.Color(236, 228, 218));
        gameTitleLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        gameTitleLabel.setText("ECHOES");
        menuStackPanel.add(gameTitleLabel);

        chapterSubtitleLabel.setFont(new java.awt.Font("SansSerif", 1, 11));
        chapterSubtitleLabel.setForeground(new java.awt.Color(212, 74, 84));
        chapterSubtitleLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        chapterSubtitleLabel.setText("SHATTERED DIMENSIONS · THE DESCENT AWAITS");
        menuStackPanel.add(chapterSubtitleLabel);

        continueButton.setText("CONTINUE DESCENT");
        continueButton.addActionListener(this::continueButtonActionPerformed);
        menuStackPanel.add(continueButton);

        newGameButton.setText("NEW GAME (LEVEL I)");
        newGameButton.addActionListener(this::newGameButtonActionPerformed);
        menuStackPanel.add(newGameButton);

        levelSelectButton.setText("LEVEL SELECT");
        levelSelectButton.addActionListener(this::levelSelectButtonActionPerformed);
        menuStackPanel.add(levelSelectButton);

        leaderboardButton.setText("PROFILE & LEADERBOARD");
        leaderboardButton.addActionListener(this::leaderboardButtonActionPerformed);
        menuStackPanel.add(leaderboardButton);

        settingsButton.setText("SETTINGS");
        settingsButton.addActionListener(this::settingsButtonActionPerformed);
        menuStackPanel.add(settingsButton);

        creditsButton.setText("CREDITS");
        creditsButton.addActionListener(this::creditsButtonActionPerformed);
        menuStackPanel.add(creditsButton);

        quitButton.setText("QUIT TO DESKTOP");
        quitButton.addActionListener(this::quitButtonActionPerformed);
        menuStackPanel.add(quitButton);

        hintLabel.setFont(new java.awt.Font("SansSerif", 0, 11));
        hintLabel.setForeground(new java.awt.Color(148, 138, 138));
        hintLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        hintLabel.setText("A/D Move · W Jump · SS Backstep · Mouse Aim · LMB Slash+Wave · Space Dash · Q Relic");
        menuStackPanel.add(hintLabel);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.insets = new java.awt.Insets(10, 20, 10, 20);
        centerHostPanel.add(menuStackPanel, gridBagConstraints);

        add(centerHostPanel, java.awt.BorderLayout.CENTER);

        bottomBarPanel.setBackground(new java.awt.Color(16, 14, 20));
        bottomBarPanel.setLayout(new java.awt.BorderLayout());

        playerBadgePanel.setBackground(new java.awt.Color(23, 19, 28));
        playerBadgePanel.setLayout(new java.awt.GridLayout(2, 1));

        playerNameLabel.setFont(new java.awt.Font("SansSerif", 1, 13));
        playerNameLabel.setForeground(new java.awt.Color(236, 228, 218));
        playerNameLabel.setText("WARRIOR");
        playerBadgePanel.add(playerNameLabel);

        playerStatsLabel.setFont(new java.awt.Font("SansSerif", 0, 11));
        playerStatsLabel.setForeground(new java.awt.Color(148, 138, 138));
        playerStatsLabel.setText("PENITENT · LV 1 · 0 XP · 0 deaths");
        playerBadgePanel.add(playerStatsLabel);

        bottomBarPanel.add(playerBadgePanel, java.awt.BorderLayout.WEST);

        logoutButton.setText("LOG OUT");
        logoutButton.addActionListener(this::logoutButtonActionPerformed);
        bottomBarPanel.add(logoutButton, java.awt.BorderLayout.EAST);

        add(bottomBarPanel, java.awt.BorderLayout.SOUTH);
    }// </editor-fold>//GEN-END:initComponents

    private void continueButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_continueButtonActionPerformed
        if (presenter != null) presenter.onContinueClicked();
    }//GEN-LAST:event_continueButtonActionPerformed

    private void newGameButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_newGameButtonActionPerformed
        if (presenter != null) presenter.onNewGameClicked();
    }//GEN-LAST:event_newGameButtonActionPerformed

    private void levelSelectButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_levelSelectButtonActionPerformed
        if (presenter != null) presenter.onLevelSelectClicked();
    }//GEN-LAST:event_levelSelectButtonActionPerformed

    private void leaderboardButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_leaderboardButtonActionPerformed
        if (presenter != null) presenter.onLeaderboardClicked();
    }//GEN-LAST:event_leaderboardButtonActionPerformed

    private void settingsButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_settingsButtonActionPerformed
        if (presenter != null) presenter.onSettingsClicked();
    }//GEN-LAST:event_settingsButtonActionPerformed

    private void creditsButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_creditsButtonActionPerformed
        if (presenter != null) presenter.onCreditsClicked();
    }//GEN-LAST:event_creditsButtonActionPerformed

    private void quitButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_quitButtonActionPerformed
        if (presenter != null) presenter.onQuitClicked();
    }//GEN-LAST:event_quitButtonActionPerformed

    private void logoutButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_logoutButtonActionPerformed
        if (presenter != null) presenter.onLogoutClicked();
    }//GEN-LAST:event_logoutButtonActionPerformed

    private void muteToggleButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_muteToggleButtonActionPerformed
        if (presenter != null) presenter.onMuteToggleClicked();
    }//GEN-LAST:event_muteToggleButtonActionPerformed

    private void profileQuickButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_profileQuickButtonActionPerformed
        if (presenter != null) presenter.onProfileQuickClicked();
    }//GEN-LAST:event_profileQuickButtonActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    public javax.swing.JPanel bottomBarPanel;
    public javax.swing.JPanel centerHostPanel;
    public javax.swing.JLabel chapterSubtitleLabel;
    public javax.swing.JButton continueButton;
    public javax.swing.JButton creditsButton;
    public javax.swing.JLabel gameTitleLabel;
    public javax.swing.JLabel hintLabel;
    public javax.swing.JButton leaderboardButton;
    public javax.swing.JButton levelSelectButton;
    public javax.swing.JButton logoutButton;
    public javax.swing.JPanel menuStackPanel;
    public javax.swing.JButton muteToggleButton;
    public javax.swing.JButton newGameButton;
    public javax.swing.JPanel playerBadgePanel;
    public javax.swing.JLabel playerNameLabel;
    public javax.swing.JLabel playerStatsLabel;
    public javax.swing.JButton profileQuickButton;
    public javax.swing.JButton quitButton;
    public javax.swing.JButton settingsButton;
    public javax.swing.JLabel syncStatusLabel;
    public javax.swing.JPanel topIconBox;
    public javax.swing.JPanel topStatusBar;
    // End of variables declaration//GEN-END:variables
}
