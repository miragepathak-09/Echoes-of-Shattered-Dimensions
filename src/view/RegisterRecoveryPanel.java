package view;

import controller.ui.RegisterRecoveryPresenter;

/**
 * Swing view for the registration and password-recovery screen.
 * <p>
 * The panel stays passive: it forwards every button click to a
 * {@code RegisterRecoveryPresenter} and exposes its widgets as public fields so
 * the presenter can read input values and update status labels.
 */
public class RegisterRecoveryPanel extends javax.swing.JPanel {
    private RegisterRecoveryPresenter presenter;

    public RegisterRecoveryPanel() {
        initComponents();
    }

    /**
     * Connects this view to its presenter; buttons become live only after binding.
     */
    public void bind(RegisterRecoveryPresenter presenter) {
        this.presenter = presenter;
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        topBarPanel = new javax.swing.JPanel();
        backButton = new javax.swing.JButton();
        headerTitleLabel = new javax.swing.JLabel();
        columnsPanel = new javax.swing.JPanel();
        registerCard = new javax.swing.JPanel();
        regTitleLabel = new javax.swing.JLabel();
        regEmailLabel = new javax.swing.JLabel();
        regEmailField = new javax.swing.JTextField();
        regUserLabel = new javax.swing.JLabel();
        regUsernameField = new javax.swing.JTextField();
        regPassLabel = new javax.swing.JLabel();
        regPasswordField = new javax.swing.JPasswordField();
        regToggleVisButton = new javax.swing.JButton();
        regConfirmLabel = new javax.swing.JLabel();
        regConfirmField = new javax.swing.JPasswordField();
        regQuestionLabel = new javax.swing.JLabel();
        regQuestionCombo = new javax.swing.JComboBox<>();
        regAnswerLabel = new javax.swing.JLabel();
        regAnswerField = new javax.swing.JTextField();
        createAccountButton = new javax.swing.JButton();
        regStatusLabel = new javax.swing.JLabel();
        recoverCard = new javax.swing.JPanel();
        recTitleLabel = new javax.swing.JLabel();
        recUserLabel = new javax.swing.JLabel();
        recUsernameField = new javax.swing.JTextField();
        findQuestionButton = new javax.swing.JButton();
        recQuestionHeaderLabel = new javax.swing.JLabel();
        recQuestionDisplayLabel = new javax.swing.JLabel();
        recAnswerLabel = new javax.swing.JLabel();
        recAnswerField = new javax.swing.JTextField();
        recNewPassLabel = new javax.swing.JLabel();
        recNewPassField = new javax.swing.JPasswordField();
        resetPasswordButton = new javax.swing.JButton();
        recStatusLabel = new javax.swing.JLabel();

        setBackground(new java.awt.Color(11, 10, 14));
        setPreferredSize(new java.awt.Dimension(1200, 720));
        setLayout(new java.awt.BorderLayout());

        topBarPanel.setBackground(new java.awt.Color(16, 14, 20));
        topBarPanel.setLayout(new java.awt.BorderLayout());

        backButton.setText("← BACK TO LOGIN");
        backButton.addActionListener(this::backButtonActionPerformed);
        topBarPanel.add(backButton, java.awt.BorderLayout.WEST);

        headerTitleLabel.setFont(new java.awt.Font("Serif", 1, 18)); // NOI18N
        headerTitleLabel.setForeground(new java.awt.Color(236, 228, 218));
        headerTitleLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        headerTitleLabel.setText("ECHOES OF SHATTERED DIMENSIONS");
        topBarPanel.add(headerTitleLabel, java.awt.BorderLayout.CENTER);

        add(topBarPanel, java.awt.BorderLayout.NORTH);

        columnsPanel.setBackground(new java.awt.Color(11, 10, 14));
        columnsPanel.setLayout(new java.awt.GridLayout(1, 2, 28, 0));

        registerCard.setBackground(new java.awt.Color(23, 19, 28));

        regTitleLabel.setFont(new java.awt.Font("Serif", 1, 20)); // NOI18N
        regTitleLabel.setForeground(new java.awt.Color(236, 228, 218));
        regTitleLabel.setText("REGISTER");

        regEmailLabel.setFont(new java.awt.Font("SansSerif", 1, 11)); // NOI18N
        regEmailLabel.setForeground(new java.awt.Color(148, 138, 138));
        regEmailLabel.setText("EMAIL");

        regUserLabel.setFont(new java.awt.Font("SansSerif", 1, 11)); // NOI18N
        regUserLabel.setForeground(new java.awt.Color(148, 138, 138));
        regUserLabel.setText("USERNAME");

        regPassLabel.setFont(new java.awt.Font("SansSerif", 1, 11)); // NOI18N
        regPassLabel.setForeground(new java.awt.Color(148, 138, 138));
        regPassLabel.setText("PASSWORD");

        regToggleVisButton.setText("SHOW");
        regToggleVisButton.addActionListener(this::regToggleVisButtonActionPerformed);

        regConfirmLabel.setFont(new java.awt.Font("SansSerif", 1, 11)); // NOI18N
        regConfirmLabel.setForeground(new java.awt.Color(148, 138, 138));
        regConfirmLabel.setText("CONFIRM PASSWORD");

        regQuestionLabel.setFont(new java.awt.Font("SansSerif", 1, 11)); // NOI18N
        regQuestionLabel.setForeground(new java.awt.Color(148, 138, 138));
        regQuestionLabel.setText("SECURITY QUESTION");

        regQuestionCombo.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "First relic you ever found?", "Name of your first programming teacher?", "Favorite dark fantasy realm?", "Childhood nickname?" }));

        regAnswerLabel.setFont(new java.awt.Font("SansSerif", 1, 11)); // NOI18N
        regAnswerLabel.setForeground(new java.awt.Color(148, 138, 138));
        regAnswerLabel.setText("SECURITY ANSWER");

        createAccountButton.setText("CREATE ACCOUNT");
        createAccountButton.addActionListener(this::createAccountButtonActionPerformed);

        regStatusLabel.setText(" ");

        javax.swing.GroupLayout registerCardLayout = new javax.swing.GroupLayout(registerCard);
        registerCard.setLayout(registerCardLayout);
        registerCardLayout.setHorizontalGroup(
            registerCardLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(registerCardLayout.createSequentialGroup()
                .addGap(28, 28, 28)
                .addGroup(registerCardLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(regTitleLabel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(regEmailLabel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(regEmailField)
                    .addComponent(regUserLabel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(regUsernameField)
                    .addComponent(regPassLabel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(registerCardLayout.createSequentialGroup()
                        .addComponent(regPasswordField)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(regToggleVisButton, javax.swing.GroupLayout.PREFERRED_SIZE, 68, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addComponent(regConfirmLabel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(regConfirmField)
                    .addComponent(regQuestionLabel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(regQuestionCombo, 0, 266, Short.MAX_VALUE)
                    .addComponent(regAnswerLabel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(regAnswerField)
                    .addComponent(createAccountButton, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(regStatusLabel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addGap(28, 28, 28))
        );
        registerCardLayout.setVerticalGroup(
            registerCardLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(registerCardLayout.createSequentialGroup()
                .addGap(22, 22, 22)
                .addComponent(regTitleLabel)
                .addGap(16, 16, 16)
                .addComponent(regEmailLabel)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(regEmailField, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(10, 10, 10)
                .addComponent(regUserLabel)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(regUsernameField, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(10, 10, 10)
                .addComponent(regPassLabel)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(registerCardLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(regPasswordField, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(regToggleVisButton, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addComponent(regConfirmLabel)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(regConfirmField, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(10, 10, 10)
                .addComponent(regQuestionLabel)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(regQuestionCombo, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(10, 10, 10)
                .addComponent(regAnswerLabel)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(regAnswerField, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(16, 16, 16)
                .addComponent(createAccountButton, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(regStatusLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 24, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(171, Short.MAX_VALUE))
        );

        columnsPanel.add(registerCard);

        recoverCard.setBackground(new java.awt.Color(23, 19, 28));

        recTitleLabel.setFont(new java.awt.Font("Serif", 1, 20)); // NOI18N
        recTitleLabel.setForeground(new java.awt.Color(236, 228, 218));
        recTitleLabel.setText("RECOVER ACCESS");

        recUserLabel.setFont(new java.awt.Font("SansSerif", 1, 11)); // NOI18N
        recUserLabel.setForeground(new java.awt.Color(148, 138, 138));
        recUserLabel.setText("USERNAME OR EMAIL");

        findQuestionButton.setText("FIND");
        findQuestionButton.addActionListener(this::findQuestionButtonActionPerformed);

        recQuestionHeaderLabel.setFont(new java.awt.Font("SansSerif", 1, 11)); // NOI18N
        recQuestionHeaderLabel.setForeground(new java.awt.Color(148, 138, 138));
        recQuestionHeaderLabel.setText("YOUR QUESTION");

        recQuestionDisplayLabel.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        recQuestionDisplayLabel.setForeground(new java.awt.Color(236, 228, 218));
        recQuestionDisplayLabel.setText("Enter username or email and click FIND");

        recAnswerLabel.setFont(new java.awt.Font("SansSerif", 1, 11)); // NOI18N
        recAnswerLabel.setForeground(new java.awt.Color(148, 138, 138));
        recAnswerLabel.setText("SECURITY ANSWER");

        recNewPassLabel.setFont(new java.awt.Font("SansSerif", 1, 11)); // NOI18N
        recNewPassLabel.setForeground(new java.awt.Color(148, 138, 138));
        recNewPassLabel.setText("NEW PASSWORD");

        resetPasswordButton.setText("RESET PASSWORD");
        resetPasswordButton.addActionListener(this::resetPasswordButtonActionPerformed);

        recStatusLabel.setText(" ");

        javax.swing.GroupLayout recoverCardLayout = new javax.swing.GroupLayout(recoverCard);
        recoverCard.setLayout(recoverCardLayout);
        recoverCardLayout.setHorizontalGroup(
            recoverCardLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(recoverCardLayout.createSequentialGroup()
                .addGap(28, 28, 28)
                .addGroup(recoverCardLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(recTitleLabel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(recUserLabel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(recoverCardLayout.createSequentialGroup()
                        .addComponent(recUsernameField)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(findQuestionButton, javax.swing.GroupLayout.PREFERRED_SIZE, 110, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addComponent(recQuestionHeaderLabel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(recQuestionDisplayLabel, javax.swing.GroupLayout.DEFAULT_SIZE, 266, Short.MAX_VALUE)
                    .addComponent(recAnswerLabel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(recAnswerField)
                    .addComponent(recNewPassLabel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(recNewPassField)
                    .addComponent(resetPasswordButton, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(recStatusLabel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addGap(28, 28, 28))
        );
        recoverCardLayout.setVerticalGroup(
            recoverCardLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(recoverCardLayout.createSequentialGroup()
                .addGap(22, 22, 22)
                .addComponent(recTitleLabel)
                .addGap(16, 16, 16)
                .addComponent(recUserLabel)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(recoverCardLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(recUsernameField, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(findQuestionButton, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(14, 14, 14)
                .addComponent(recQuestionHeaderLabel)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(recQuestionDisplayLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(14, 14, 14)
                .addComponent(recAnswerLabel)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(recAnswerField, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(14, 14, 14)
                .addComponent(recNewPassLabel)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(recNewPassField, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(20, 20, 20)
                .addComponent(resetPasswordButton, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(recStatusLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 24, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(289, Short.MAX_VALUE))
        );

        columnsPanel.add(recoverCard);

        add(columnsPanel, java.awt.BorderLayout.CENTER);
    }// </editor-fold>//GEN-END:initComponents

    /**
     * Navigates back to the login screen.
     */
    private void backButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_backButtonActionPerformed
        if (presenter != null) presenter.onBackClicked();
    }//GEN-LAST:event_backButtonActionPerformed

    /**
     * Toggles plain-text visibility of the password and confirm-password fields.
     */
    private void regToggleVisButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_regToggleVisButtonActionPerformed
        if (presenter != null) presenter.onToggleVisibilityClicked();
    }//GEN-LAST:event_regToggleVisButtonActionPerformed

    /**
     * Submits the registration form to the presenter.
     */
    private void createAccountButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_createAccountButtonActionPerformed
        if (presenter != null) presenter.onCreateAccountClicked();
    }//GEN-LAST:event_createAccountButtonActionPerformed

    /**
     * Asks the presenter to look up the security question for the entered username/email.
     */
    private void findQuestionButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_findQuestionButtonActionPerformed
        if (presenter != null) presenter.onFindQuestionClicked();
    }//GEN-LAST:event_findQuestionButtonActionPerformed

    /**
     * Submits the security answer and new password to the presenter.
     */
    private void resetPasswordButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_resetPasswordButtonActionPerformed
        if (presenter != null) presenter.onResetPasswordClicked();
    }//GEN-LAST:event_resetPasswordButtonActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    public javax.swing.JButton backButton;
    public javax.swing.JPanel columnsPanel;
    public javax.swing.JButton createAccountButton;
    public javax.swing.JButton findQuestionButton;
    public javax.swing.JLabel headerTitleLabel;
    public javax.swing.JTextField recAnswerField;
    public javax.swing.JLabel recAnswerLabel;
    public javax.swing.JPasswordField recNewPassField;
    public javax.swing.JLabel recNewPassLabel;
    public javax.swing.JLabel recQuestionDisplayLabel;
    public javax.swing.JLabel recQuestionHeaderLabel;
    public javax.swing.JLabel recStatusLabel;
    public javax.swing.JLabel recTitleLabel;
    public javax.swing.JLabel recUserLabel;
    public javax.swing.JTextField recUsernameField;
    public javax.swing.JPanel recoverCard;
    public javax.swing.JTextField regAnswerField;
    public javax.swing.JLabel regAnswerLabel;
    public javax.swing.JPasswordField regConfirmField;
    public javax.swing.JLabel regConfirmLabel;
    public javax.swing.JTextField regEmailField;
    public javax.swing.JLabel regEmailLabel;
    public javax.swing.JLabel regPassLabel;
    public javax.swing.JPasswordField regPasswordField;
    public javax.swing.JComboBox<String> regQuestionCombo;
    public javax.swing.JLabel regQuestionLabel;
    public javax.swing.JLabel regStatusLabel;
    public javax.swing.JLabel regTitleLabel;
    public javax.swing.JButton regToggleVisButton;
    public javax.swing.JLabel regUserLabel;
    public javax.swing.JTextField regUsernameField;
    public javax.swing.JPanel registerCard;
    public javax.swing.JButton resetPasswordButton;
    public javax.swing.JPanel topBarPanel;
    // End of variables declaration//GEN-END:variables
}
