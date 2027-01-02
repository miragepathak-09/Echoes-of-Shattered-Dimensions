package view;

import controller.ui.ProfilePresenter;

public class ProfileLeaderboardPanel extends javax.swing.JPanel {
    private ProfilePresenter presenter;

    public ProfileLeaderboardPanel() {
        initComponents();
    }

    public void bind(ProfilePresenter presenter) {
        this.presenter = presenter;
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
        if (presenter != null) presenter.onBackClicked();
    }//GEN-LAST:event_backButtonActionPerformed

    private void filterComboActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_filterComboActionPerformed
        if (presenter != null) presenter.onFilterChanged();
    }//GEN-LAST:event_filterComboActionPerformed

    private void changePasswordButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_changePasswordButtonActionPerformed
        if (presenter != null) presenter.onChangePasswordClicked();
    }//GEN-LAST:event_changePasswordButtonActionPerformed

    private void logoutButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_logoutButtonActionPerformed
        if (presenter != null) presenter.onLogoutClicked();
    }//GEN-LAST:event_logoutButtonActionPerformed

    private void deleteProfileButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_deleteProfileButtonActionPerformed
        if (presenter != null) presenter.onDeleteProfileClicked();
    }//GEN-LAST:event_deleteProfileButtonActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    public javax.swing.JButton backButton;
    public javax.swing.JButton changePasswordButton;
    public javax.swing.JPanel contentSplitPanel;
    public javax.swing.JButton deleteProfileButton;
    public javax.swing.JComboBox<String> filterCombo;
    public javax.swing.JPanel lbHeaderPanel;
    public javax.swing.JScrollPane lbScrollPane;
    public javax.swing.JLabel lbTitleLabel;
    public javax.swing.JPanel leaderboardCard;
    public javax.swing.JTable leaderboardTable;
    public javax.swing.JButton logoutButton;
    public javax.swing.JPanel profileActionsPanel;
    public javax.swing.JPanel profileCard;
    public javax.swing.JLabel profileHeaderLabel;
    public javax.swing.JPanel profileTopInfo;
    public javax.swing.JTextArea progressDetailsArea;
    public javax.swing.JScrollPane progressScrollPane;
    public javax.swing.JLabel rankLabel;
    public javax.swing.JLabel screenTitleLabel;
    public javax.swing.JLabel statsSummaryLabel;
    public javax.swing.JPanel topBarPanel;
    public javax.swing.JLabel usernameLabel;
    // End of variables declaration//GEN-END:variables
}
