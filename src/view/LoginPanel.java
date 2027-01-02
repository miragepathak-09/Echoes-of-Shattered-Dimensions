package view;

import controller.ui.LoginPresenter;

public class LoginPanel extends javax.swing.JPanel {
    private LoginPresenter presenter;

    public LoginPanel() {
        initComponents();
    }

    public void bind(LoginPresenter presenter) {
        this.presenter = presenter;
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {
        java.awt.GridBagConstraints gridBagConstraints;

        brandArtPanel = new controller.ui.BackdropPanel("l4", 0.42f);
        brandTextBox = new javax.swing.JPanel();
        titleLabel = new javax.swing.JLabel();
        subtitleLabel = new javax.swing.JLabel();
        collegeLabel = new javax.swing.JLabel();
        formHostPanel = new javax.swing.JPanel();
        signInCard = new javax.swing.JPanel();
        overlineLabel = new javax.swing.JLabel();
        headingLabel = new javax.swing.JLabel();
        captionLabel = new javax.swing.JLabel();
        usernameHeaderLabel = new javax.swing.JLabel();
        usernameField = new javax.swing.JTextField();
        passwordHeaderLabel = new javax.swing.JLabel();
        passwordField = new javax.swing.JPasswordField();
        togglePasswordButton = new javax.swing.JButton();
        rememberCheckBox = new javax.swing.JCheckBox();
        forgotPasswordButton = new javax.swing.JButton();
        loginButton = new javax.swing.JButton();
        createAccountButton = new javax.swing.JButton();
        statusLabel = new javax.swing.JLabel();

        setBackground(new java.awt.Color(11, 10, 14));
        setPreferredSize(new java.awt.Dimension(1200, 720));
        setLayout(new java.awt.GridLayout(1, 2));

        brandArtPanel.setBackground(new java.awt.Color(14, 12, 18));
        brandArtPanel.setLayout(new java.awt.GridBagLayout());

        brandTextBox.setOpaque(false);
        brandTextBox.setLayout(new javax.swing.BoxLayout(brandTextBox, javax.swing.BoxLayout.Y_AXIS));

        titleLabel.setFont(new java.awt.Font("Serif", 1, 34)); // NOI18N
        titleLabel.setForeground(new java.awt.Color(236, 228, 218));
        titleLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        titleLabel.setText("ECHOES");
        titleLabel.setAlignmentX(0.5F);
        brandTextBox.add(titleLabel);

        subtitleLabel.setFont(new java.awt.Font("Serif", 1, 15)); // NOI18N
        subtitleLabel.setForeground(new java.awt.Color(212, 74, 84));
        subtitleLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        subtitleLabel.setText("OF SHATTERED DIMENSIONS");
        subtitleLabel.setAlignmentX(0.5F);
        brandTextBox.add(subtitleLabel);

        collegeLabel.setFont(new java.awt.Font("SansSerif", 0, 11)); // NOI18N
        collegeLabel.setForeground(new java.awt.Color(148, 138, 138));
        collegeLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        collegeLabel.setText("SOFTWARICA COLLEGE · COVENTRY UNIVERSITY · ST4005CMD");
        collegeLabel.setAlignmentX(0.5F);
        brandTextBox.add(collegeLabel);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.weighty = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(280, 20, 20, 20);
        brandArtPanel.add(brandTextBox, gridBagConstraints);

        add(brandArtPanel);

        formHostPanel.setBackground(new java.awt.Color(16, 14, 18));
        formHostPanel.setLayout(new java.awt.GridBagLayout());

        signInCard.setBackground(new java.awt.Color(23, 19, 28));
        signInCard.setPreferredSize(new java.awt.Dimension(430, 470));

        overlineLabel.setFont(new java.awt.Font("SansSerif", 1, 10)); // NOI18N
        overlineLabel.setForeground(new java.awt.Color(148, 138, 138));
        overlineLabel.setText("PLAYER ACCESS · LOCAL ACCOUNT");

        headingLabel.setFont(new java.awt.Font("Serif", 1, 26)); // NOI18N
        headingLabel.setForeground(new java.awt.Color(236, 228, 218));
        headingLabel.setText("SIGN IN");

        captionLabel.setFont(new java.awt.Font("SansSerif", 0, 12)); // NOI18N
        captionLabel.setForeground(new java.awt.Color(148, 138, 138));
        captionLabel.setText("Your descent is saved to this machine and synced locally.");

        usernameHeaderLabel.setFont(new java.awt.Font("SansSerif", 1, 11)); // NOI18N
        usernameHeaderLabel.setForeground(new java.awt.Color(148, 138, 138));
        usernameHeaderLabel.setText("EMAIL OR USERNAME");

        passwordHeaderLabel.setFont(new java.awt.Font("SansSerif", 1, 11)); // NOI18N
        passwordHeaderLabel.setForeground(new java.awt.Color(148, 138, 138));
        passwordHeaderLabel.setText("PASSWORD");

        togglePasswordButton.setText("SHOW");
        togglePasswordButton.addActionListener(this::togglePasswordButtonActionPerformed);

        rememberCheckBox.setText("Remember this device");

        forgotPasswordButton.setText("Forgot password?");
        forgotPasswordButton.addActionListener(this::forgotPasswordButtonActionPerformed);

        loginButton.setText("LOGIN");
        loginButton.addActionListener(this::loginButtonActionPerformed);

        createAccountButton.setText("CREATE LOCAL ACCOUNT");
        createAccountButton.addActionListener(this::createAccountButtonActionPerformed);

        statusLabel.setFont(new java.awt.Font("SansSerif", 0, 12)); // NOI18N
        statusLabel.setForeground(new java.awt.Color(224, 92, 92));
        statusLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        statusLabel.setText(" ");

        javax.swing.GroupLayout signInCardLayout = new javax.swing.GroupLayout(signInCard);
        signInCard.setLayout(signInCardLayout);
        signInCardLayout.setHorizontalGroup(
            signInCardLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(signInCardLayout.createSequentialGroup()
                .addGap(28, 28, 28)
                .addGroup(signInCardLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(overlineLabel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(headingLabel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(captionLabel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(usernameHeaderLabel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(usernameField)
                    .addComponent(passwordHeaderLabel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(signInCardLayout.createSequentialGroup()
                        .addComponent(passwordField)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(togglePasswordButton, javax.swing.GroupLayout.PREFERRED_SIZE, 68, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(signInCardLayout.createSequentialGroup()
                        .addComponent(rememberCheckBox)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(forgotPasswordButton))
                    .addComponent(loginButton, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(createAccountButton, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(statusLabel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addGap(28, 28, 28))
        );
        signInCardLayout.setVerticalGroup(
            signInCardLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(signInCardLayout.createSequentialGroup()
                .addGap(24, 24, 24)
                .addComponent(overlineLabel)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(headingLabel)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(captionLabel)
                .addGap(22, 22, 22)
                .addComponent(usernameHeaderLabel)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(usernameField, javax.swing.GroupLayout.PREFERRED_SIZE, 38, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(14, 14, 14)
                .addComponent(passwordHeaderLabel)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(signInCardLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(passwordField, javax.swing.GroupLayout.PREFERRED_SIZE, 38, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(togglePasswordButton, javax.swing.GroupLayout.PREFERRED_SIZE, 38, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(signInCardLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(rememberCheckBox)
                    .addComponent(forgotPasswordButton))
                .addGap(18, 18, 18)
                .addComponent(loginButton, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(createAccountButton, javax.swing.GroupLayout.PREFERRED_SIZE, 38, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(statusLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(20, Short.MAX_VALUE))
        );

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.ipadx = 10;
        gridBagConstraints.ipady = 10;
        gridBagConstraints.insets = new java.awt.Insets(20, 20, 20, 20);
        formHostPanel.add(signInCard, gridBagConstraints);

        add(formHostPanel);
    }// </editor-fold>//GEN-END:initComponents

    private void togglePasswordButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_togglePasswordButtonActionPerformed
        if (presenter != null) presenter.onTogglePasswordClicked();
    }//GEN-LAST:event_togglePasswordButtonActionPerformed

    private void loginButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_loginButtonActionPerformed
        if (presenter != null) presenter.onLoginClicked();
    }//GEN-LAST:event_loginButtonActionPerformed

    private void createAccountButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_createAccountButtonActionPerformed
        if (presenter != null) presenter.onCreateAccountClicked();
    }//GEN-LAST:event_createAccountButtonActionPerformed

    private void forgotPasswordButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_forgotPasswordButtonActionPerformed
        if (presenter != null) presenter.onForgotPasswordClicked();
    }//GEN-LAST:event_forgotPasswordButtonActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    public javax.swing.JPanel brandArtPanel;
    public javax.swing.JPanel brandTextBox;
    public javax.swing.JLabel captionLabel;
    public javax.swing.JLabel collegeLabel;
    public javax.swing.JButton createAccountButton;
    public javax.swing.JButton forgotPasswordButton;
    public javax.swing.JPanel formHostPanel;
    public javax.swing.JLabel headingLabel;
    public javax.swing.JButton loginButton;
    public javax.swing.JLabel overlineLabel;
    public javax.swing.JPasswordField passwordField;
    public javax.swing.JLabel passwordHeaderLabel;
    public javax.swing.JCheckBox rememberCheckBox;
    public javax.swing.JPanel signInCard;
    public javax.swing.JLabel statusLabel;
    public javax.swing.JLabel subtitleLabel;
    public javax.swing.JLabel titleLabel;
    public javax.swing.JButton togglePasswordButton;
    public javax.swing.JTextField usernameField;
    public javax.swing.JLabel usernameHeaderLabel;
    // End of variables declaration//GEN-END:variables
}
