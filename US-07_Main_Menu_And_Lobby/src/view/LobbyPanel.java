package view;

import controller.ProgressionController;
import model.GameSettings;
import model.LevelDefinition;
import model.PlayerProgress;
import model.UserAccount;

import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import java.awt.Font;
import java.awt.Image;

/**
 * Main menu / lobby screen for US-07. Displays the player's identity and
 * campaign progress, and forwards every menu action to its {@link Listener}
 * so the screen controller can drive navigation.
 */
public class LobbyPanel extends javax.swing.JPanel {
    public interface Listener {
        void onContinueDescent();
        void onNewGame();
        void onOpenLevelSelect();
        void onOpenProfileLeaderboard();
        void onOpenSettings();
        void onOpenCredits();
        void onToggleMute();
        void onLogout();
        void onQuit();
    }

    private final Listener listener;

    public LobbyPanel(Listener listener) {
        this.listener = listener;
        initComponents();
        applyThemePolish();
    }

    private void applyThemePolish() {
        topStatusBar.setBorder(BorderFactory.createEmptyBorder(10, 22, 10, 22));
        bottomBarPanel.setBorder(BorderFactory.createEmptyBorder(12, 22, 12, 22));
        menuStackPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ThemePalette.BORDER_SUBTLE, 1),
                BorderFactory.createEmptyBorder(16, 24, 16, 24)
        ));
        playerBadgePanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ThemePalette.BORDER_SUBTLE, 1),
                BorderFactory.createEmptyBorder(6, 14, 6, 14)
        ));

        gameTitleLabel.setFont(ThemePalette.displayFont(Font.BOLD, 34));
        chapterSubtitleLabel.setFont(ThemePalette.uiFont(Font.BOLD, 11));
        hintLabel.setFont(ThemePalette.uiFont(Font.PLAIN, 11));
        playerNameLabel.setFont(ThemePalette.displayFont(Font.BOLD, 15));
        playerStatsLabel.setFont(ThemePalette.uiFont(Font.PLAIN, 11));

        ThemePalette.stylePrimaryButton(continueButton);
        ThemePalette.styleSecondaryButton(newGameButton);
        ThemePalette.styleSecondaryButton(levelSelectButton);
        ThemePalette.styleSecondaryButton(leaderboardButton);
        ThemePalette.styleSecondaryButton(settingsButton);
        ThemePalette.styleSecondaryButton(creditsButton);
        ThemePalette.styleDangerButton(quitButton);
        ThemePalette.styleSecondaryButton(logoutButton);
        ThemePalette.styleSecondaryButton(muteToggleButton);
        ThemePalette.styleSecondaryButton(profileQuickButton);
    }

    /**
     * Re-populates the lobby from the logged-in user's state: name and rank,
     * recommended next level, campaign completion, portrait and mute state.
     */
    public void refreshData(
            UserAccount user,
            PlayerProgress progress,
            GameSettings settings,
            ProgressionController progression) {
        if (user == null) return;
        syncStatusLabel.setText("● PROFILE SYNCED · " + user.getUsername().toUpperCase());
        playerNameLabel.setText(user.getUsername().toUpperCase());
        playerStatsLabel.setText(user.getRankTitle()
                + " · " + progress.getEssences() + " essences"
                + " · " + progress.getDeaths() + " deaths");

        String nextId = progression.getRecommendedNextLevelId(progress);
        LevelDefinition nextDef = progression.getLevel(nextId);
        int pct = progression.getCampaignCompletionPercent(progress);
        continueButton.setText("CONTINUE DESCENT  (" + nextDef.getRomanNumeral() + " · " + pct + "%)");

        String key = AssetLoader.levelKey(nextId);
        if (centerHostPanel instanceof LobbyBackdropPanel lbp) {
            lbp.setVistaKey(key);
        }
        var portrait = AssetLoader.get("portrait_" + key + ".png");
        if (portrait != null) {
            playerNameLabel.setIcon(new ImageIcon(portrait.getScaledInstance(34, 34, Image.SCALE_SMOOTH)));
            playerNameLabel.setIconTextGap(10);
        }

        boolean muted = settings != null && settings.isMuted();
        muteToggleButton.setText(muted ? "AUDIO: MUTED" : "AUDIO: ON");
    }

    private static class LobbyBackdropPanel extends LiveBackdropPanel {
        LobbyBackdropPanel() {
            super("l1", 0.58f);
        }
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
        centerHostPanel = new LobbyBackdropPanel();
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
        hintLabel.setText("A/D Move · W Jump · S Drop · Mouse Aim · LMB Slash+Wave · Space Dash · Q Relic");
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
        playerStatsLabel.setText("PENITENT · 0 essences · 0 deaths");
        playerBadgePanel.add(playerStatsLabel);

        bottomBarPanel.add(playerBadgePanel, java.awt.BorderLayout.WEST);

        logoutButton.setText("LOG OUT");
        logoutButton.addActionListener(this::logoutButtonActionPerformed);
        bottomBarPanel.add(logoutButton, java.awt.BorderLayout.EAST);

        add(bottomBarPanel, java.awt.BorderLayout.SOUTH);
    }// </editor-fold>//GEN-END:initComponents

    private void continueButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_continueButtonActionPerformed
        if (listener != null) listener.onContinueDescent();
    }//GEN-LAST:event_continueButtonActionPerformed

    private void newGameButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_newGameButtonActionPerformed
        if (listener != null) listener.onNewGame();
    }//GEN-LAST:event_newGameButtonActionPerformed

    private void levelSelectButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_levelSelectButtonActionPerformed
        if (listener != null) listener.onOpenLevelSelect();
    }//GEN-LAST:event_levelSelectButtonActionPerformed

    private void leaderboardButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_leaderboardButtonActionPerformed
        if (listener != null) listener.onOpenProfileLeaderboard();
    }//GEN-LAST:event_leaderboardButtonActionPerformed

    private void settingsButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_settingsButtonActionPerformed
        if (listener != null) listener.onOpenSettings();
    }//GEN-LAST:event_settingsButtonActionPerformed

    private void creditsButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_creditsButtonActionPerformed
        if (listener != null) listener.onOpenCredits();
    }//GEN-LAST:event_creditsButtonActionPerformed

    private void quitButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_quitButtonActionPerformed
        if (listener != null) listener.onQuit();
    }//GEN-LAST:event_quitButtonActionPerformed

    private void logoutButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_logoutButtonActionPerformed
        if (listener != null) listener.onLogout();
    }//GEN-LAST:event_logoutButtonActionPerformed

    private void muteToggleButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_muteToggleButtonActionPerformed
        if (listener != null) listener.onToggleMute();
    }//GEN-LAST:event_muteToggleButtonActionPerformed

    private void profileQuickButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_profileQuickButtonActionPerformed
        if (listener != null) listener.onOpenProfileLeaderboard();
    }//GEN-LAST:event_profileQuickButtonActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JPanel bottomBarPanel;
    private javax.swing.JPanel centerHostPanel;
    private javax.swing.JLabel chapterSubtitleLabel;
    private javax.swing.JButton continueButton;
    private javax.swing.JButton creditsButton;
    private javax.swing.JLabel gameTitleLabel;
    private javax.swing.JLabel hintLabel;
    private javax.swing.JButton leaderboardButton;
    private javax.swing.JButton levelSelectButton;
    private javax.swing.JButton logoutButton;
    private javax.swing.JPanel menuStackPanel;
    private javax.swing.JButton muteToggleButton;
    private javax.swing.JButton newGameButton;
    private javax.swing.JPanel playerBadgePanel;
    private javax.swing.JLabel playerNameLabel;
    private javax.swing.JLabel playerStatsLabel;
    private javax.swing.JButton profileQuickButton;
    private javax.swing.JButton quitButton;
    private javax.swing.JButton settingsButton;
    private javax.swing.JLabel syncStatusLabel;
    private javax.swing.JPanel topIconBox;
    private javax.swing.JPanel topStatusBar;
    // End of variables declaration//GEN-END:variables
}
