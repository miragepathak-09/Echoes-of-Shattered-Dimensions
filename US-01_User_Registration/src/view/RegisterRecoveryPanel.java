package view;

import controller.AuthController;
import java.awt.Font;
import javax.swing.BorderFactory;

/**
 * US-01 (User Registration) Swing view combining the registration and
 * password-recovery cards. Delegates all business logic to
 * {@link controller.AuthController} through its {@link Listener} callback.
 */
public class RegisterRecoveryPanel extends javax.swing.JPanel {
    public interface Listener {
        void onBackToLogin();
    }

    private final AuthController authController;
    private final Listener listener;
    private boolean regPassVisible = false;
    private final char defaultEchoChar;

    public RegisterRecoveryPanel(AuthController authController, Listener listener) {
        this.authController = authController;
        this.listener = listener;
        initComponents();
        this.defaultEchoChar = regPasswordField.getEchoChar();
        applyThemePolish();
    }

    /**
     * Applies the shared dark theme to the generated components. Kept as a
     * separate method so the NetBeans-generated initComponents block stays
     * untouched while still allowing the view to be restyled.
     */
    private void applyThemePolish() {
        headerTitleLabel.setFont(ThemePalette.displayFont(Font.BOLD, 20));
        regTitleLabel.setFont(ThemePalette.displayFont(Font.BOLD, 22));
        recTitleLabel.setFont(ThemePalette.displayFont(Font.BOLD, 22));
        topBarPanel.setBorder(BorderFactory.createEmptyBorder(14, 24, 14, 24));
        columnsPanel.setBorder(BorderFactory.createEmptyBorder(28, 60, 40, 60));
        registerCard.setBorder(BorderFactory.createLineBorder(ThemePalette.BORDER_SUBTLE, 1));
        recoverCard.setBorder(BorderFactory.createLineBorder(ThemePalette.BORDER_SUBTLE, 1));

        ThemePalette.styleSecondaryButton(backButton);
        ThemePalette.styleInput(regUsernameField);
        ThemePalette.stylePassword(regPasswordField);
        ThemePalette.stylePassword(regConfirmField);
        ThemePalette.styleCombo(regQuestionCombo);
        ThemePalette.styleInput(regAnswerField);
        ThemePalette.styleSecondaryButton(regToggleVisButton);
        ThemePalette.stylePrimaryButton(createAccountButton);

        ThemePalette.styleInput(recUsernameField);
        ThemePalette.styleInput(recAnswerField);
        ThemePalette.stylePassword(recNewPassField);
        ThemePalette.styleSecondaryButton(findQuestionButton);
        ThemePalette.stylePrimaryButton(resetPasswordButton);

        recQuestionDisplayLabel.setBorder(ThemePalette.createInputBorder());
    }

    public void resetForms(boolean focusRecovery) {
        regUsernameField.setText("");
        regPasswordField.setText("");
        regConfirmField.setText("");
        regAnswerField.setText("");
        regStatusLabel.setText(" ");

        recUsernameField.setText("");
        recQuestionDisplayLabel.setText("Enter username and click FIND");
        recAnswerField.setText("");
        recNewPassField.setText("");
        recStatusLabel.setText(" ");

        if (focusRecovery) {
            recUsernameField.requestFocusInWindow();
        } else {
            regUsernameField.requestFocusInWindow();
        }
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

        headerTitleLabel.setFont(new java.awt.Font("Serif", 1, 18));
        headerTitleLabel.setForeground(new java.awt.Color(236, 228, 218));
        headerTitleLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        headerTitleLabel.setText("ECHOES OF SHATTERED DIMENSIONS");
        topBarPanel.add(headerTitleLabel, java.awt.BorderLayout.CENTER);

        add(topBarPanel, java.awt.BorderLayout.NORTH);

        columnsPanel.setBackground(new java.awt.Color(11, 10, 14));
        columnsPanel.setLayout(new java.awt.GridLayout(1, 2, 28, 0));

        registerCard.setBackground(new java.awt.Color(23, 19, 28));

        regTitleLabel.setFont(new java.awt.Font("Serif", 1, 20));
        regTitleLabel.setForeground(new java.awt.Color(236, 228, 218));
        regTitleLabel.setText("REGISTER");

        regUserLabel.setFont(new java.awt.Font("SansSerif", 1, 11));
        regUserLabel.setForeground(new java.awt.Color(148, 138, 138));
        regUserLabel.setText("USERNAME");

        regPassLabel.setFont(new java.awt.Font("SansSerif", 1, 11));
        regPassLabel.setForeground(new java.awt.Color(148, 138, 138));
        regPassLabel.setText("PASSWORD");

        regToggleVisButton.setText("SHOW");
        regToggleVisButton.addActionListener(this::regToggleVisButtonActionPerformed);

        regConfirmLabel.setFont(new java.awt.Font("SansSerif", 1, 11));
        regConfirmLabel.setForeground(new java.awt.Color(148, 138, 138));
        regConfirmLabel.setText("CONFIRM PASSWORD");

        regQuestionLabel.setFont(new java.awt.Font("SansSerif", 1, 11));
        regQuestionLabel.setForeground(new java.awt.Color(148, 138, 138));
        regQuestionLabel.setText("SECURITY QUESTION");

        regQuestionCombo.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "First relic you ever found?", "Name of your first programming teacher?", "Favorite dark fantasy realm?", "Childhood nickname?" }));

        regAnswerLabel.setFont(new java.awt.Font("SansSerif", 1, 11));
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
                    .addComponent(regQuestionCombo, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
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
                .addContainerGap(20, Short.MAX_VALUE))
        );

        columnsPanel.add(registerCard);

        recoverCard.setBackground(new java.awt.Color(23, 19, 28));

        recTitleLabel.setFont(new java.awt.Font("Serif", 1, 20));
        recTitleLabel.setForeground(new java.awt.Color(236, 228, 218));
        recTitleLabel.setText("RECOVER ACCESS");

        recUserLabel.setFont(new java.awt.Font("SansSerif", 1, 11));
        recUserLabel.setForeground(new java.awt.Color(148, 138, 138));
        recUserLabel.setText("USERNAME");

        findQuestionButton.setText("FIND");
        findQuestionButton.addActionListener(this::findQuestionButtonActionPerformed);

        recQuestionHeaderLabel.setFont(new java.awt.Font("SansSerif", 1, 11));
        recQuestionHeaderLabel.setForeground(new java.awt.Color(148, 138, 138));
        recQuestionHeaderLabel.setText("YOUR QUESTION");

        recQuestionDisplayLabel.setFont(new java.awt.Font("SansSerif", 0, 13));
        recQuestionDisplayLabel.setForeground(new java.awt.Color(236, 228, 218));
        recQuestionDisplayLabel.setText("Enter username and click FIND");

        recAnswerLabel.setFont(new java.awt.Font("SansSerif", 1, 11));
        recAnswerLabel.setForeground(new java.awt.Color(148, 138, 138));
        recAnswerLabel.setText("SECURITY ANSWER");

        recNewPassLabel.setFont(new java.awt.Font("SansSerif", 1, 11));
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
                    .addComponent(recQuestionDisplayLabel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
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
                .addContainerGap(70, Short.MAX_VALUE))
        );

        columnsPanel.add(recoverCard);

        add(columnsPanel, java.awt.BorderLayout.CENTER);
    }// </editor-fold>//GEN-END:initComponents

    private void backButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_backButtonActionPerformed
        if (listener != null) listener.onBackToLogin();
    }//GEN-LAST:event_backButtonActionPerformed

    private void regToggleVisButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_regToggleVisButtonActionPerformed
        regPassVisible = !regPassVisible;
        char c = regPassVisible ? (char) 0 : defaultEchoChar;
        regPasswordField.setEchoChar(c);
        regConfirmField.setEchoChar(c);
        regToggleVisButton.setText(regPassVisible ? "HIDE" : "SHOW");
    }//GEN-LAST:event_regToggleVisButtonActionPerformed

    private void createAccountButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_createAccountButtonActionPerformed
        String q = String.valueOf(regQuestionCombo.getSelectedItem());
        AuthController.AuthResult res = authController.register(
                regUsernameField.getText(),
                new String(regPasswordField.getPassword()),
                new String(regConfirmField.getPassword()),
                q,
                regAnswerField.getText()
        );
        regStatusLabel.setForeground(res.isSuccess() ? ThemePalette.SUCCESS_GREEN : ThemePalette.ERROR_RED);
        regStatusLabel.setText(res.getMessage());
    }//GEN-LAST:event_createAccountButtonActionPerformed

    private void findQuestionButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_findQuestionButtonActionPerformed
        var q = authController.lookupSecurityQuestion(recUsernameField.getText());
        if (q.isPresent()) {
            recQuestionDisplayLabel.setText(q.get());
            recStatusLabel.setText(" ");
        } else {
            recQuestionDisplayLabel.setText("Account not found.");
            recStatusLabel.setForeground(ThemePalette.ERROR_RED);
            recStatusLabel.setText("No account matches that username.");
        }
    }//GEN-LAST:event_findQuestionButtonActionPerformed

    private void resetPasswordButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_resetPasswordButtonActionPerformed
        AuthController.AuthResult res = authController.recoverPassword(
                recUsernameField.getText(),
                recAnswerField.getText(),
                new String(recNewPassField.getPassword())
        );
        recStatusLabel.setForeground(res.isSuccess() ? ThemePalette.SUCCESS_GREEN : ThemePalette.ERROR_RED);
        recStatusLabel.setText(res.getMessage());
    }//GEN-LAST:event_resetPasswordButtonActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton backButton;
    private javax.swing.JPanel columnsPanel;
    private javax.swing.JButton createAccountButton;
    private javax.swing.JButton findQuestionButton;
    private javax.swing.JLabel headerTitleLabel;
    private javax.swing.JTextField recAnswerField;
    private javax.swing.JLabel recAnswerLabel;
    private javax.swing.JPasswordField recNewPassField;
    private javax.swing.JLabel recNewPassLabel;
    private javax.swing.JLabel recQuestionDisplayLabel;
    private javax.swing.JLabel recQuestionHeaderLabel;
    private javax.swing.JLabel recStatusLabel;
    private javax.swing.JLabel recTitleLabel;
    private javax.swing.JLabel recUserLabel;
    private javax.swing.JTextField recUsernameField;
    private javax.swing.JPanel recoverCard;
    private javax.swing.JTextField regAnswerField;
    private javax.swing.JLabel regAnswerLabel;
    private javax.swing.JPasswordField regConfirmField;
    private javax.swing.JLabel regConfirmLabel;
    private javax.swing.JLabel regPassLabel;
    private javax.swing.JPasswordField regPasswordField;
    private javax.swing.JComboBox<String> regQuestionCombo;
    private javax.swing.JLabel regQuestionLabel;
    private javax.swing.JLabel regStatusLabel;
    private javax.swing.JLabel regTitleLabel;
    private javax.swing.JButton regToggleVisButton;
    private javax.swing.JLabel regUserLabel;
    private javax.swing.JTextField regUsernameField;
    private javax.swing.JPanel registerCard;
    private javax.swing.JButton resetPasswordButton;
    private javax.swing.JPanel topBarPanel;
    // End of variables declaration//GEN-END:variables
}
