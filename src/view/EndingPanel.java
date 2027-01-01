package view;

import controller.ui.EndingPresenter;

public class EndingPanel extends controller.ui.BackdropPanel {
    private EndingPresenter presenter;

    public EndingPanel() {
        super("l3", 0.68f);
        initComponents();
    }

    public void bind(EndingPresenter presenter) {
        this.presenter = presenter;
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {
        java.awt.GridBagConstraints gridBagConstraints;

        epilogueCard = new javax.swing.JPanel();
        headerBox = new javax.swing.JPanel();
        epilogueOverlineLabel = new javax.swing.JLabel();
        thankYouLabel = new javax.swing.JLabel();
        narrativeLabel = new javax.swing.JLabel();
        runSummaryLabel = new javax.swing.JLabel();
        creditsColumnsPanel = new javax.swing.JPanel();
        colTeamLabel = new javax.swing.JLabel();
        colSupervisorLabel = new javax.swing.JLabel();
        colStackLabel = new javax.swing.JLabel();
        footerActions = new javax.swing.JPanel();
        returnLobbyButton = new javax.swing.JButton();
        exitGameButton = new javax.swing.JButton();

        setBackground(new java.awt.Color(11, 10, 14));
        setPreferredSize(new java.awt.Dimension(1200, 720));
        setLayout(new java.awt.GridBagLayout());

        epilogueCard.setBackground(new java.awt.Color(17, 15, 23));
        epilogueCard.setPreferredSize(new java.awt.Dimension(780, 520));
        epilogueCard.setLayout(new java.awt.BorderLayout(0, 18));

        headerBox.setOpaque(false);
        headerBox.setLayout(new java.awt.GridLayout(4, 1, 0, 6));

        epilogueOverlineLabel.setFont(new java.awt.Font("SansSerif", 1, 11));
        epilogueOverlineLabel.setForeground(new java.awt.Color(214, 178, 114));
        epilogueOverlineLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        epilogueOverlineLabel.setText("EPILOGUE");
        headerBox.add(epilogueOverlineLabel);

        thankYouLabel.setFont(new java.awt.Font("Serif", 1, 38));
        thankYouLabel.setForeground(new java.awt.Color(236, 228, 218));
        thankYouLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        thankYouLabel.setText("THANK YOU");
        headerBox.add(thankYouLabel);

        narrativeLabel.setFont(new java.awt.Font("SansSerif", 0, 13));
        narrativeLabel.setForeground(new java.awt.Color(148, 138, 138));
        narrativeLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        narrativeLabel.setText("<html><center>THE DIMENSIONS ARE QUIET NOW. WHATEVER ECHO IS LEFT BELONGS TO YOU.<br>You walked the cloisters, crossed the starfall nave, and faced your own reflection beyond the throne.</center></html>");
        headerBox.add(narrativeLabel);

        runSummaryLabel.setFont(new java.awt.Font("SansSerif", 1, 13));
        runSummaryLabel.setForeground(new java.awt.Color(102, 198, 126));
        runSummaryLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        runSummaryLabel.setText("FINAL RUN SCORE: 0  ·  TIME: 00:00");
        headerBox.add(runSummaryLabel);

        epilogueCard.add(headerBox, java.awt.BorderLayout.NORTH);

        creditsColumnsPanel.setOpaque(false);
        creditsColumnsPanel.setLayout(new java.awt.GridLayout(1, 3, 20, 0));

        colTeamLabel.setForeground(new java.awt.Color(236, 228, 218));
        colTeamLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        colTeamLabel.setText("<html><center><b>A GAME BY</b><br><br>MIRAJ PATHAK<br>HEMANSU KHADKA<br>KRISHNA BIKRAM KARKI<br>KARMA GURUNG<br>SABAL DAHAL</center></html>");
        creditsColumnsPanel.add(colTeamLabel);

        colSupervisorLabel.setForeground(new java.awt.Color(236, 228, 218));
        colSupervisorLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        colSupervisorLabel.setText("<html><center><b>SUPERVISED BY</b><br><br>PRABISHA KHADKA<br><br>SOFTWARICA COLLEGE<br>COVENTRY UNIVERSITY<br>MODULE ST4005CMD</center></html>");
        creditsColumnsPanel.add(colSupervisorLabel);

        colStackLabel.setForeground(new java.awt.Color(236, 228, 218));
        colStackLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        colStackLabel.setText("<html><center><b>BUILT WITH</b><br><br>JAVA SWING · CARDLAYOUT<br>JAVA 2D · GRAPHICS2D<br>MYSQL · LOCAL JSON<br>SHA-256 SALTED HASH</center></html>");
        creditsColumnsPanel.add(colStackLabel);

        epilogueCard.add(creditsColumnsPanel, java.awt.BorderLayout.CENTER);

        footerActions.setOpaque(false);
        footerActions.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.CENTER, 16, 5));

        returnLobbyButton.setText("RETURN TO LOBBY");
        returnLobbyButton.addActionListener(this::returnLobbyButtonActionPerformed);
        footerActions.add(returnLobbyButton);

        exitGameButton.setText("EXIT GAME");
        exitGameButton.addActionListener(this::exitGameButtonActionPerformed);
        footerActions.add(exitGameButton);

        epilogueCard.add(footerActions, java.awt.BorderLayout.SOUTH);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.insets = new java.awt.Insets(20, 20, 20, 20);
        add(epilogueCard, gridBagConstraints);
    }// </editor-fold>//GEN-END:initComponents

    private void returnLobbyButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_returnLobbyButtonActionPerformed
        if (presenter != null) presenter.onReturnToLobbyClicked();
    }//GEN-LAST:event_returnLobbyButtonActionPerformed

    private void exitGameButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_exitGameButtonActionPerformed
        if (presenter != null) presenter.onExitGameClicked();
    }//GEN-LAST:event_exitGameButtonActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    public javax.swing.JLabel colStackLabel;
    public javax.swing.JLabel colSupervisorLabel;
    public javax.swing.JLabel colTeamLabel;
    public javax.swing.JPanel creditsColumnsPanel;
    public javax.swing.JPanel epilogueCard;
    public javax.swing.JLabel epilogueOverlineLabel;
    public javax.swing.JButton exitGameButton;
    public javax.swing.JPanel footerActions;
    public javax.swing.JPanel headerBox;
    public javax.swing.JLabel narrativeLabel;
    public javax.swing.JButton returnLobbyButton;
    public javax.swing.JLabel runSummaryLabel;
    public javax.swing.JLabel thankYouLabel;
    // End of variables declaration//GEN-END:variables
}
