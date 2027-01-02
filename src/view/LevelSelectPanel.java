package view;

import controller.ui.LevelSelectPresenter;

/**
 * Swing view for "The Descent" level-selection screen.
 * The panel is a passive view: it only forwards button presses to its bound
 * {@link controller.ui.LevelSelectPresenter}. All component construction lives
 * in the NetBeans-generated {@code initComponents} block, so handwritten logic
 * stays outside the generated region.
 */
public class LevelSelectPanel extends javax.swing.JPanel {
    private LevelSelectPresenter presenter;

    public LevelSelectPanel() {
        initComponents();
    }

    /** Attaches the presenter that handles navigation and level entry. */
    public void bind(LevelSelectPresenter presenter) {
        this.presenter = presenter;
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        topBarPanel = new javax.swing.JPanel();
        backButton = new javax.swing.JButton();
        screenTitleLabel = new javax.swing.JLabel();
        sealsLabel = new javax.swing.JLabel();
        cardsRowPanel = new javax.swing.JPanel();
        detailBarPanel = new javax.swing.JPanel();
        loreBoxPanel = new javax.swing.JPanel();
        selectedTitleLabel = new javax.swing.JLabel();
        selectedMetaLabel = new javax.swing.JLabel();
        selectedLoreLabel = new javax.swing.JLabel();
        objectivesBoxPanel = new javax.swing.JPanel();
        objectivesHeaderLabel = new javax.swing.JLabel();
        obj1Label = new javax.swing.JLabel();
        obj2Label = new javax.swing.JLabel();
        obj3Label = new javax.swing.JLabel();
        actionBoxPanel = new javax.swing.JPanel();
        bestRunHeaderLabel = new javax.swing.JLabel();
        bestRunValueLabel = new javax.swing.JLabel();
        enterLevelButton = new javax.swing.JButton();

        setBackground(new java.awt.Color(11, 10, 14));
        setPreferredSize(new java.awt.Dimension(1200, 720));
        setLayout(new java.awt.BorderLayout());

        topBarPanel.setBackground(new java.awt.Color(16, 14, 20));
        topBarPanel.setLayout(new java.awt.BorderLayout());

        backButton.setText("← BACK TO MENU");
        backButton.addActionListener(this::backButtonActionPerformed);
        topBarPanel.add(backButton, java.awt.BorderLayout.WEST);

        screenTitleLabel.setFont(new java.awt.Font("Serif", 1, 24)); // NOI18N
        screenTitleLabel.setForeground(new java.awt.Color(236, 228, 218));
        screenTitleLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        screenTitleLabel.setText("THE DESCENT");
        topBarPanel.add(screenTitleLabel, java.awt.BorderLayout.CENTER);

        sealsLabel.setFont(new java.awt.Font("SansSerif", 1, 12)); // NOI18N
        sealsLabel.setForeground(new java.awt.Color(212, 74, 84));
        sealsLabel.setText("SEALS BROKEN: 0 / 4");
        topBarPanel.add(sealsLabel, java.awt.BorderLayout.EAST);

        add(topBarPanel, java.awt.BorderLayout.NORTH);

        cardsRowPanel.setBackground(new java.awt.Color(11, 10, 14));
        cardsRowPanel.setLayout(new java.awt.GridLayout(1, 4, 18, 0));
        add(cardsRowPanel, java.awt.BorderLayout.CENTER);

        detailBarPanel.setBackground(new java.awt.Color(17, 15, 23));
        detailBarPanel.setPreferredSize(new java.awt.Dimension(1200, 185));
        detailBarPanel.setLayout(new java.awt.GridLayout(1, 3, 22, 0));

        loreBoxPanel.setOpaque(false);
        loreBoxPanel.setLayout(new java.awt.GridLayout(3, 1));

        selectedTitleLabel.setFont(new java.awt.Font("Serif", 1, 20)); // NOI18N
        selectedTitleLabel.setForeground(new java.awt.Color(236, 228, 218));
        selectedTitleLabel.setText("ANCIENT DUNGEON");
        loreBoxPanel.add(selectedTitleLabel);

        selectedMetaLabel.setFont(new java.awt.Font("SansSerif", 1, 11)); // NOI18N
        selectedMetaLabel.setForeground(new java.awt.Color(214, 178, 114));
        selectedMetaLabel.setText("THE FIRST SEAL · DIFFICULTY II");
        loreBoxPanel.add(selectedMetaLabel);

        selectedLoreLabel.setFont(new java.awt.Font("SansSerif", 0, 12)); // NOI18N
        selectedLoreLabel.setForeground(new java.awt.Color(148, 138, 138));
        selectedLoreLabel.setText("<html>Description</html>");
        loreBoxPanel.add(selectedLoreLabel);

        detailBarPanel.add(loreBoxPanel);

        objectivesBoxPanel.setOpaque(false);
        objectivesBoxPanel.setLayout(new java.awt.GridLayout(4, 1));

        objectivesHeaderLabel.setFont(new java.awt.Font("SansSerif", 1, 11)); // NOI18N
        objectivesHeaderLabel.setForeground(new java.awt.Color(148, 138, 138));
        objectivesHeaderLabel.setText("OBJECTIVES");
        objectivesBoxPanel.add(objectivesHeaderLabel);

        obj1Label.setForeground(new java.awt.Color(236, 228, 218));
        obj1Label.setText("○ Objective 1");
        objectivesBoxPanel.add(obj1Label);

        obj2Label.setForeground(new java.awt.Color(236, 228, 218));
        obj2Label.setText("○ Objective 2");
        objectivesBoxPanel.add(obj2Label);

        obj3Label.setForeground(new java.awt.Color(236, 228, 218));
        obj3Label.setText("○ Objective 3");
        objectivesBoxPanel.add(obj3Label);

        detailBarPanel.add(objectivesBoxPanel);

        actionBoxPanel.setOpaque(false);
        actionBoxPanel.setLayout(new java.awt.GridLayout(3, 1, 0, 8));

        bestRunHeaderLabel.setFont(new java.awt.Font("SansSerif", 1, 11)); // NOI18N
        bestRunHeaderLabel.setForeground(new java.awt.Color(148, 138, 138));
        bestRunHeaderLabel.setText("BEST RUN");
        actionBoxPanel.add(bestRunHeaderLabel);

        bestRunValueLabel.setFont(new java.awt.Font("Serif", 1, 22)); // NOI18N
        bestRunValueLabel.setForeground(new java.awt.Color(236, 228, 218));
        bestRunValueLabel.setText("NO RECORD YET");
        actionBoxPanel.add(bestRunValueLabel);

        enterLevelButton.setText("ENTER LEVEL");
        enterLevelButton.addActionListener(this::enterLevelButtonActionPerformed);
        actionBoxPanel.add(enterLevelButton);

        detailBarPanel.add(actionBoxPanel);

        add(detailBarPanel, java.awt.BorderLayout.SOUTH);
    }// </editor-fold>//GEN-END:initComponents

    private void backButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_backButtonActionPerformed
        if (presenter != null) presenter.onBackClicked();
    }//GEN-LAST:event_backButtonActionPerformed

    private void enterLevelButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_enterLevelButtonActionPerformed
        if (presenter != null) presenter.onEnterClicked();
    }//GEN-LAST:event_enterLevelButtonActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    public javax.swing.JPanel actionBoxPanel;
    public javax.swing.JButton backButton;
    public javax.swing.JLabel bestRunHeaderLabel;
    public javax.swing.JLabel bestRunValueLabel;
    public javax.swing.JPanel cardsRowPanel;
    public javax.swing.JPanel detailBarPanel;
    public javax.swing.JButton enterLevelButton;
    public javax.swing.JPanel loreBoxPanel;
    public javax.swing.JLabel obj1Label;
    public javax.swing.JLabel obj2Label;
    public javax.swing.JLabel obj3Label;
    public javax.swing.JPanel objectivesBoxPanel;
    public javax.swing.JLabel objectivesHeaderLabel;
    public javax.swing.JLabel screenTitleLabel;
    public javax.swing.JLabel sealsLabel;
    public javax.swing.JLabel selectedLoreLabel;
    public javax.swing.JLabel selectedMetaLabel;
    public javax.swing.JLabel selectedTitleLabel;
    public javax.swing.JPanel topBarPanel;
    // End of variables declaration//GEN-END:variables
}
