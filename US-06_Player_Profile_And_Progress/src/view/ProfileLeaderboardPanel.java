package view;

import controller.AuthController;
import controller.ProgressionController;
import model.LeaderboardEntry;
import model.PlayerProgress;
import model.UserAccount;

import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JOptionPane;
import javax.swing.JPasswordField;
import javax.swing.table.DefaultTableModel;
import java.awt.Font;
import java.awt.Image;
import java.util.List;

public class ProfileLeaderboardPanel extends javax.swing.JPanel {
    public interface Listener {
        void onBackToLobby();
        void onAccountLoggedOutOrDeleted();
    }

    private final AuthController authController;
    private final ProgressionController progressionController;
    private final Listener listener;

    public ProfileLeaderboardPanel(
            AuthController authController,
            ProgressionController progressionController,
            Listener listener) {
        this.authController = authController;
        this.progressionController = progressionController;
        this.listener = listener;
        initComponents();
        applyThemePolish();
    }

    private void applyThemePolish() {
        screenTitleLabel.setFont(ThemePalette.displayFont(Font.BOLD, 26));
        usernameLabel.setFont(ThemePalette.displayFont(Font.BOLD, 24));
        rankLabel.setFont(ThemePalette.uiFont(Font.BOLD, 11));
        statsSummaryLabel.setFont(ThemePalette.uiFont(Font.PLAIN, 12));
        lbTitleLabel.setFont(ThemePalette.uiFont(Font.BOLD, 11));

        topBarPanel.setBorder(BorderFactory.createEmptyBorder(14, 24, 14, 24));
        contentSplitPanel.setBorder(BorderFactory.createEmptyBorder(24, 36, 36, 36));
        profileCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ThemePalette.BORDER_SUBTLE, 1),
                BorderFactory.createEmptyBorder(18, 20, 18, 20)
        ));
        leaderboardCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ThemePalette.BORDER_SUBTLE, 1),
                BorderFactory.createEmptyBorder(18, 20, 18, 20)
        ));

        ThemePalette.styleSecondaryButton(backButton);
        ThemePalette.styleSecondaryButton(changePasswordButton);
        ThemePalette.styleSecondaryButton(logoutButton);
        ThemePalette.styleDangerButton(deleteProfileButton);
        ThemePalette.styleCombo(filterCombo);

        progressDetailsArea.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        progressDetailsArea.setFont(ThemePalette.uiFont(Font.PLAIN, 12));

        leaderboardTable.setFont(ThemePalette.uiFont(Font.PLAIN, 12));
        leaderboardTable.setBackground(ThemePalette.INPUT_BG);
        leaderboardTable.setForeground(ThemePalette.TEXT_PRIMARY);
        leaderboardTable.setRowHeight(28);
        leaderboardTable.setGridColor(ThemePalette.BORDER_SUBTLE);
        leaderboardTable.getTableHeader().setBackground(ThemePalette.PANEL_DARK);
        leaderboardTable.getTableHeader().setForeground(ThemePalette.GOLD);
        lbScrollPane.getViewport().setBackground(ThemePalette.INPUT_BG);
    }

    public void refreshData() {
        UserAccount user = authController.getCurrentUser();
        if (user == null) return;
        PlayerProgress progress = progressionController.loadProgress(user);

        usernameLabel.setText(user.getUsername().toUpperCase());
        String key = AssetLoader.levelKey(progressionController.getRecommendedNextLevelId(progress));
        var portrait = AssetLoader.get("portrait_" + key + ".png");
        if (portrait != null) {
            usernameLabel.setIcon(new ImageIcon(portrait.getScaledInstance(48, 48, Image.SCALE_SMOOTH)));
            usernameLabel.setIconTextGap(12);
        }
        rankLabel.setText(user.getRankTitle());

        long mins = progress.getTimePlayedSeconds() / 60;
        long secs = progress.getTimePlayedSeconds() % 60;
        statsSummaryLabel.setText(String.format(
                "Time: %dm %ds · Deaths: %d · Essences: %d · Seals: %d/4",
                mins, secs, progress.getDeaths(), progress.getEssences(), progress.getSealsBrokenCount()));

        StringBuilder sb = new StringBuilder();
        sb.append("COMPLETED LEVELS:\n");
        if (progress.getCompletedLevels().isEmpty()) {
            sb.append("  • None yet — enter Level I to begin.\n");
        } else {
            for (String lvlId : progress.getCompletedLevels()) {
                var def = progressionController.getLevel(lvlId);
                int best = progress.getBestScoresByLevel().getOrDefault(lvlId, 0);
                sb.append("  ✓ ").append(def.getRomanNumeral()).append(" · ").append(def.getTitle())
                        .append(" (Best: ").append(best).append(" pts)\n");
            }
        }
        sb.append("\nDEFEATED BOSSES:\n");
        if (progress.getDefeatedBosses().isEmpty()) {
            sb.append("  • None defeated yet.\n");
        } else {
            for (String b : progress.getDefeatedBosses()) {
                sb.append("  ⚔ ").append(b).append("\n");
            }
        }
        progressDetailsArea.setText(sb.toString());
        progressDetailsArea.setCaretPosition(0);

        populateLeaderboard();
    }

    private void populateLeaderboard() {
        int idx = filterCombo.getSelectedIndex();
        String filter = switch (idx) {
            case 1 -> "LEVEL_1";
            case 2 -> "LEVEL_2";
            case 3 -> "LEVEL_4";
            case 4 -> "LEVEL_3";
            default -> "ALL";
        };
        List<LeaderboardEntry> rows = progressionController.getLeaderboard(filter);
        DefaultTableModel model = (DefaultTableModel) leaderboardTable.getModel();
        model.setRowCount(0);
        String activeName = authController.getCurrentUser() != null
                ? authController.getCurrentUser().getUsername()
                : "";
        int rank = 1;
        for (LeaderboardEntry e : rows) {
            String playerLabel = e.getUsername().equalsIgnoreCase(activeName)
                    ? e.getUsername() + "  (YOU)"
                    : e.getUsername();
            model.addRow(new Object[]{
                    String.format("%02d", rank++),
                    playerLabel,
                    e.getLevelName(),
                    e.getFormattedTime(),
                    String.format("%,d", e.getScore())
            });
        }
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        topBarPanel = new javax.swing.JPanel();
        backButton = new javax.swing.JButton();
        screenTitleLabel = new javax.swing.JLabel();
        contentSplitPanel = new javax.swing.JPanel();
        profileCard = new javax.swing.JPanel();
        profileTopInfo = new javax.swing.JPanel();
        profileHeaderLabel = new javax.swing.JLabel();
        usernameLabel = new javax.swing.JLabel();
        rankLabel = new javax.swing.JLabel();
        statsSummaryLabel = new javax.swing.JLabel();
        progressScrollPane = new javax.swing.JScrollPane();
        progressDetailsArea = new javax.swing.JTextArea();
        profileActionsPanel = new javax.swing.JPanel();
        changePasswordButton = new javax.swing.JButton();
        logoutButton = new javax.swing.JButton();
        deleteProfileButton = new javax.swing.JButton();
        leaderboardCard = new javax.swing.JPanel();
        lbHeaderPanel = new javax.swing.JPanel();
        lbTitleLabel = new javax.swing.JLabel();
        filterCombo = new javax.swing.JComboBox<>();
        lbScrollPane = new javax.swing.JScrollPane();
        leaderboardTable = new javax.swing.JTable();

        setBackground(new java.awt.Color(11, 10, 14));
        setPreferredSize(new java.awt.Dimension(1200, 720));
        setLayout(new java.awt.BorderLayout());

        topBarPanel.setBackground(new java.awt.Color(16, 14, 20));
        topBarPanel.setLayout(new java.awt.BorderLayout());

        backButton.setText("← BACK TO MENU");
        backButton.addActionListener(this::backButtonActionPerformed);
        topBarPanel.add(backButton, java.awt.BorderLayout.WEST);

        screenTitleLabel.setFont(new java.awt.Font("Serif", 1, 24));
        screenTitleLabel.setForeground(new java.awt.Color(236, 228, 218));
        screenTitleLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        screenTitleLabel.setText("THE RECORDED");
        topBarPanel.add(screenTitleLabel, java.awt.BorderLayout.CENTER);

        add(topBarPanel, java.awt.BorderLayout.NORTH);

        contentSplitPanel.setBackground(new java.awt.Color(11, 10, 14));
        contentSplitPanel.setLayout(new java.awt.BorderLayout(24, 0));

        profileCard.setBackground(new java.awt.Color(23, 19, 28));
        profileCard.setPreferredSize(new java.awt.Dimension(360, 560));
        profileCard.setLayout(new java.awt.BorderLayout(0, 14));

        profileTopInfo.setOpaque(false);
        profileTopInfo.setLayout(new java.awt.GridLayout(4, 1, 0, 4));

        profileHeaderLabel.setFont(new java.awt.Font("SansSerif", 1, 11));
        profileHeaderLabel.setForeground(new java.awt.Color(148, 138, 138));
        profileHeaderLabel.setText("PROFILE");
        profileTopInfo.add(profileHeaderLabel);

        usernameLabel.setFont(new java.awt.Font("Serif", 1, 24));
        usernameLabel.setForeground(new java.awt.Color(236, 228, 218));
        usernameLabel.setText("MIRAJ PATHAK");
        profileTopInfo.add(usernameLabel);

        rankLabel.setFont(new java.awt.Font("SansSerif", 1, 11));
        rankLabel.setForeground(new java.awt.Color(214, 178, 114));
        rankLabel.setText("PENITENT · RANK I");
        profileTopInfo.add(rankLabel);

        statsSummaryLabel.setFont(new java.awt.Font("SansSerif", 0, 12));
        statsSummaryLabel.setForeground(new java.awt.Color(148, 138, 138));
        statsSummaryLabel.setText("Time Played: 0m · Deaths: 0 · Seals: 0/4");
        profileTopInfo.add(statsSummaryLabel);

        profileCard.add(profileTopInfo, java.awt.BorderLayout.NORTH);

        progressDetailsArea.setEditable(false);
        progressDetailsArea.setBackground(new java.awt.Color(16, 14, 20));
        progressDetailsArea.setColumns(20);
        progressDetailsArea.setForeground(new java.awt.Color(236, 228, 218));
        progressDetailsArea.setRows(5);
        progressScrollPane.setViewportView(progressDetailsArea);

        profileCard.add(progressScrollPane, java.awt.BorderLayout.CENTER);

        profileActionsPanel.setOpaque(false);
        profileActionsPanel.setLayout(new java.awt.GridLayout(3, 1, 0, 8));

        changePasswordButton.setText("CHANGE PASSWORD");
        changePasswordButton.addActionListener(this::changePasswordButtonActionPerformed);
        profileActionsPanel.add(changePasswordButton);

        logoutButton.setText("LOG OUT");
        logoutButton.addActionListener(this::logoutButtonActionPerformed);
        profileActionsPanel.add(logoutButton);

        deleteProfileButton.setText("DELETE PROFILE");
        deleteProfileButton.addActionListener(this::deleteProfileButtonActionPerformed);
        profileActionsPanel.add(deleteProfileButton);

        profileCard.add(profileActionsPanel, java.awt.BorderLayout.SOUTH);

        contentSplitPanel.add(profileCard, java.awt.BorderLayout.WEST);

        leaderboardCard.setBackground(new java.awt.Color(23, 19, 28));
        leaderboardCard.setLayout(new java.awt.BorderLayout(0, 12));

        lbHeaderPanel.setOpaque(false);
        lbHeaderPanel.setLayout(new java.awt.BorderLayout());

        lbTitleLabel.setFont(new java.awt.Font("SansSerif", 1, 11));
        lbTitleLabel.setForeground(new java.awt.Color(148, 138, 138));
        lbTitleLabel.setText("LEADERBOARD");
        lbHeaderPanel.add(lbTitleLabel, java.awt.BorderLayout.WEST);

        filterCombo.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "ALL RUNS", "LEVEL I · ANCIENT DUNGEON", "LEVEL II · COSMIC SPACE", "LEVEL IV · FALSE FINALE", "LEVEL III · SHATTERED TESSERACT" }));
        filterCombo.addActionListener(this::filterComboActionPerformed);
        lbHeaderPanel.add(filterCombo, java.awt.BorderLayout.EAST);

        leaderboardCard.add(lbHeaderPanel, java.awt.BorderLayout.NORTH);

        leaderboardTable.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "RANK", "PLAYER", "LEVEL", "TIME", "SCORE"
            }
        ) {
            Class[] types = new Class [] {
                java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class
            };
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false
            };

            public Class getColumnClass(int columnIndex) {
                return types [columnIndex];
            }

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        lbScrollPane.setViewportView(leaderboardTable);

        leaderboardCard.add(lbScrollPane, java.awt.BorderLayout.CENTER);

        contentSplitPanel.add(leaderboardCard, java.awt.BorderLayout.CENTER);

        add(contentSplitPanel, java.awt.BorderLayout.CENTER);
    }// </editor-fold>//GEN-END:initComponents

    private void backButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_backButtonActionPerformed
        if (listener != null) listener.onBackToLobby();
    }//GEN-LAST:event_backButtonActionPerformed

    private void filterComboActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_filterComboActionPerformed
        populateLeaderboard();
    }//GEN-LAST:event_filterComboActionPerformed

    private void changePasswordButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_changePasswordButtonActionPerformed
        JPasswordField oldPf = new JPasswordField();
        JPasswordField newPf = new JPasswordField();
        Object[] msg = {"Current password:", oldPf, "New password:", newPf};
        int opt = JOptionPane.showConfirmDialog(this, msg, "Change Password", JOptionPane.OK_CANCEL_OPTION);
        if (opt == JOptionPane.OK_OPTION) {
            var res = authController.changePasswordForCurrentUser(
                    new String(oldPf.getPassword()),
                    new String(newPf.getPassword()));
            JOptionPane.showMessageDialog(this, res.getMessage());
        }
    }//GEN-LAST:event_changePasswordButtonActionPerformed

    private void logoutButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_logoutButtonActionPerformed
        authController.logout();
        if (listener != null) listener.onAccountLoggedOutOrDeleted();
    }//GEN-LAST:event_logoutButtonActionPerformed

    private void deleteProfileButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_deleteProfileButtonActionPerformed
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Delete your local profile and saved progress permanently?",
                "Confirm Delete",
                JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            authController.deleteCurrentUser();
            if (listener != null) listener.onAccountLoggedOutOrDeleted();
        }
    }//GEN-LAST:event_deleteProfileButtonActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton backButton;
    private javax.swing.JButton changePasswordButton;
    private javax.swing.JPanel contentSplitPanel;
    private javax.swing.JButton deleteProfileButton;
    private javax.swing.JComboBox<String> filterCombo;
    private javax.swing.JPanel lbHeaderPanel;
    private javax.swing.JScrollPane lbScrollPane;
    private javax.swing.JLabel lbTitleLabel;
    private javax.swing.JPanel leaderboardCard;
    private javax.swing.JTable leaderboardTable;
    private javax.swing.JButton logoutButton;
    private javax.swing.JPanel profileActionsPanel;
    private javax.swing.JPanel profileCard;
    private javax.swing.JLabel profileHeaderLabel;
    private javax.swing.JPanel profileTopInfo;
    private javax.swing.JTextArea progressDetailsArea;
    private javax.swing.JScrollPane progressScrollPane;
    private javax.swing.JLabel rankLabel;
    private javax.swing.JLabel screenTitleLabel;
    private javax.swing.JLabel statsSummaryLabel;
    private javax.swing.JPanel topBarPanel;
    private javax.swing.JLabel usernameLabel;
    // End of variables declaration//GEN-END:variables
}
