/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JFrame.java to edit this template
 */
package view;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.sql.SQLException;
import dao.UserDAO;
import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.plaf.basic.BasicComboBoxUI;

/**
 *
 * @author demon
 */
public class RegistrationFrame extends javax.swing.JFrame {
    
    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(RegistrationFrame.class.getName());

    private static final String[] SECURITY_QUESTIONS = {
        "First relic you ever found?",
        "Name of your first companion?",
        "Place where your journey began?",
        "Your favorite weapon?"
    };

    private static final int CARD_W = 467;
    private static final int CARD_H = 584;
    private static final int FIELD_X = 40;
    private static final int FIELD_W = 387;

    /**
     * Creates new form RegistraionFrame
     */
    public RegistrationFrame() {
        initComponents();
        applyCustomStyle();
        wireActions();
        setResizable(false);
        pack();
        setLocationRelativeTo(null);
        // Create the users table once the window is actually showing.
        SwingUtilities.invokeLater(this::initDatabase);
    }

    /**
     * All custom styling lives here so the generated form code is never touched.
     */
    private void applyCustomStyle() {
        setTitle("Echoes of Shattered Dimensions");

        jPanel1.removeAll();
        jPanel1.setLayout(null);
        jPanel1.setOpaque(true);
        jPanel1.setBackground(Theme.VOID);

        GothicBackground background = new GothicBackground();
        background.setBounds(0, 0, 1280, 720);
        jPanel1.add(background);

        prepareCard(jPanel2, 156);
        prepareCard(jPanel3, 654);
        buildRegisterCard(jPanel2);
        buildRecoverCard(jPanel3);
        addOrnaments(jPanel2);
        addOrnaments(jPanel3);
        buildTopBar();
        jPanel1.setComponentZOrder(background, jPanel1.getComponentCount() - 1);

        jPanel1.revalidate();
        jPanel1.repaint();
    }

    private void prepareCard(JPanel card, int x) {
        card.removeAll();
        card.setLayout(null);
        card.setBorder(BorderFactory.createEmptyBorder());
        card.setOpaque(false);
        card.setBounds(x, 106, CARD_W, CARD_H);
        jPanel1.add(card);
    }

    private void addOrnaments(JPanel card) {
        OrnateCardOverlay overlay = new OrnateCardOverlay();
        overlay.setBounds(0, 0, CARD_W, CARD_H);
        card.add(overlay);
    }

    private void buildRegisterCard(JPanel card) {
        styleCardTitle(card, lblRegisterTitle, "REGISTER");
        styleLabel(card, lblUsername, "USERNAME", 90);
        styleLabel(card, lblPassword, "PASSWORD", 164);
        styleLabel(card, lblConfirm, "CONFIRM PASSWORD", 238);
        styleLabel(card, lblQuestion, "SECURITY QUESTION", 312);
        styleLabel(card, new JLabel(), "SECURITY ANSWER", 386);

        txtUsername.setText("");
        styleField(card, txtUsername, FieldBorder.Glyph.USER, "e.g. ash_pilgrim", 110);

        txtPassword.setText("");
        txtPassword.setEchoChar('\u2022');
        styleField(card, txtPassword, FieldBorder.Glyph.LOCK, "Create password", 184);

        txtConfirm.setText("");
        txtConfirm.setEchoChar('\u2022');
        styleField(card, txtConfirm, FieldBorder.Glyph.LOCK, "Repeat password", 258);

        cmbQuestion.setModel(new DefaultComboBoxModel<>(SECURITY_QUESTIONS));
        styleCombo(card, cmbQuestion, 332);

        fAnswer = new JTextField();
        styleField(card, fAnswer, FieldBorder.Glyph.SHIELD, "Case-sensitive", 406);

        styleButton(btnCreate, "CREATE ACCOUNT", true);
        btnCreate.setBounds(FIELD_X, 500, FIELD_W, 52);
        card.add(btnCreate);
    }

    private void buildRecoverCard(JPanel card) {
        styleCardTitle(card, new JLabel(), "RECOVER ACCESS");
        styleLabel(card, new JLabel(), "USERNAME", 90);
        styleLabel(card, new JLabel(), "YOUR QUESTION", 189);
        styleLabel(card, new JLabel(), "SECURITY ANSWER", 287);
        styleLabel(card, new JLabel(), "NEW PASSWORD", 386);

        rUser = new JTextField();
        styleField(card, rUser, FieldBorder.Glyph.USER, "Enter survivor name", 110);

        rQuestion = new JTextField();
        rQuestion.setEditable(false);
        rQuestion.setFocusable(false);
        rQuestion.setCursor(Cursor.getDefaultCursor());
        styleField(card, rQuestion, FieldBorder.Glyph.QUESTION, null, 209);

        rAnswer = new JTextField();
        styleField(card, rAnswer, FieldBorder.Glyph.SHIELD, "Case-sensitive", 307);

        rNew = new JPasswordField();
        rNew.setEchoChar('\u2022');
        styleField(card, rNew, FieldBorder.Glyph.LOCK, "New password", 406);

        bReset = new JButton();
        styleButton(bReset, "RESET PASSWORD", false);
        bReset.setBounds(FIELD_X, 500, FIELD_W, 52);
        card.add(bReset);
    }

    private void buildTopBar() {
        TopBarPainter bar = new TopBarPainter();
        bar.setBounds(0, 0, 1280, 100);
        jPanel1.add(bar);

        GlowLabel title = new GlowLabel("ECHOES OF SHATTERED DIMENSIONS");
        title.setFont(Theme.cinzel(21f, 0.22));
        title.setForeground(Theme.GOLD_BRIGHT);
        title.setHorizontalAlignment(SwingConstants.CENTER);
        title.setBounds(250, 16, 780, 36);
        jPanel1.add(title);

        btnBack = new JButton("BACK TO LOGIN");
        btnBack.setBounds(126, 20, 200, 30);
        btnBack.setFont(Theme.cinzel(11f, 0.26));
        btnBack.setForeground(new Color(185, 169, 135));
        btnBack.setContentAreaFilled(false);
        btnBack.setBorderPainted(false);
        btnBack.setFocusPainted(false);
        btnBack.setOpaque(false);
        btnBack.setHorizontalAlignment(SwingConstants.LEFT);
        btnBack.setMargin(new Insets(0, 0, 0, 0));
        btnBack.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        jPanel1.add(btnBack);

        ArrowGlyph arrow = new ArrowGlyph();
        arrow.setBounds(70, 26, 50, 18);
        jPanel1.add(arrow);
    }

    private void styleCardTitle(JPanel card, JLabel label, String text) {
        label.setText(text);
        label.setFont(Theme.cinzel(17f, 0.20));
        label.setForeground(Theme.GOLD);
        label.setBounds(68, 21, 360, 30);
        card.add(label);
    }

    private void styleLabel(JPanel card, JLabel label, String text, int y) {
        label.setText(text);
        label.setFont(Theme.cinzel(11f, 0.28));
        label.setForeground(Theme.LABEL);
        label.setBounds(FIELD_X, y, 380, 14);
        card.add(label);
    }

    private void styleField(JPanel card, JTextField field, FieldBorder.Glyph glyph, String hint, int y) {
        field.setBounds(FIELD_X, y, FIELD_W, 44);
        field.setOpaque(true);
        field.setBackground(Theme.FIELD_BG);
        field.setForeground(Theme.TEXT);
        field.setCaretColor(Theme.GOLD_BRIGHT);
        field.setSelectionColor(new Color(80, 22, 20));
        field.setSelectedTextColor(new Color(240, 231, 210));
        field.setFont(Theme.cormorant(19f));
        field.setBorder(new FieldBorder(glyph, hint));
        card.add(field);
    }

    private void styleCombo(JPanel card, JComboBox<String> combo, int y) {
        combo.setBounds(FIELD_X, y, FIELD_W, 44);
        combo.setBackground(Theme.FIELD_BG);
        combo.setForeground(Theme.TEXT);
        combo.setFont(Theme.cormorant(19f));
        combo.setBorder(new FieldBorder(FieldBorder.Glyph.QUESTION, null));
        combo.setUI(new BasicComboBoxUI() {
            @Override
            protected JButton createArrowButton() {
                JButton arrow = new JButton() {
                    @Override
                    protected void paintComponent(Graphics g) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                                RenderingHints.VALUE_ANTIALIAS_ON);
                        g2.setColor(Theme.GOLD_DIM);
                        g2.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                        int cx = getWidth() / 2 - 2;
                        int cy = getHeight() / 2;
                        g2.drawLine(cx - 4, cy - 2, cx + 1, cy + 3);
                        g2.drawLine(cx + 1, cy + 3, cx + 6, cy - 2);
                        g2.dispose();
                    }
                };
                arrow.setOpaque(false);
                arrow.setContentAreaFilled(false);
                arrow.setBorder(BorderFactory.createEmptyBorder());
                arrow.setPreferredSize(new Dimension(32, 20));
                return arrow;
            }

            @Override
            public void paintCurrentValueBackground(Graphics g, Rectangle r, boolean hasFocus) {
                g.setColor(Theme.FIELD_BG);
                g.fillRect(r.x, r.y, r.width, r.height);
            }

            @Override
            public void paintCurrentValue(Graphics g, Rectangle r, boolean hasFocus) {
                Object value = comboBox.getSelectedItem();
                if (value == null) {
                    return;
                }
                g.setFont(comboBox.getFont());
                g.setColor(Theme.TEXT);
                FontMetrics fm = g.getFontMetrics();
                int ty = r.y + (r.height + fm.getAscent() - fm.getDescent()) / 2;
                g.drawString(value.toString(), r.x + 4, ty);
            }
        });
        combo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public java.awt.Component getListCellRendererComponent(JList<?> list, Object value,
                    int index, boolean selected, boolean focus) {
                super.getListCellRendererComponent(list, value, index, selected, focus);
                setBackground(selected ? new Color(74, 18, 17) : Theme.FIELD_BG);
                setForeground(selected ? Theme.GOLD_BRIGHT : Theme.TEXT);
                setFont(Theme.cormorant(17f));
                setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
                return this;
            }
        });
        card.add(combo);
    }

    private void styleButton(JButton button, String text, boolean crimson) {
        button.setText(text);
        button.setUI(new GothicButtonUI(crimson));
        button.setFont(Theme.cinzel(14f, 0.22));
        button.setForeground(new Color(229, 209, 169));
        button.setBorder(BorderFactory.createEmptyBorder());
        button.setBorderPainted(false);
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        button.setOpaque(false);
        button.setRolloverEnabled(true);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    private void wireActions() {
        btnCreate.addActionListener(e -> handleRegister());
        bReset.addActionListener(e -> handleReset());
        btnBack.addActionListener(e -> backToLogin());

        // Load the saved question when the user leaves or presses Enter in the username field.
        rUser.addActionListener(e -> loadSecurityQuestion());
        rUser.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                loadSecurityQuestion();
            }
        });
    }

    private void initDatabase() {
        try {
            UserDAO.ensureTable();
        } catch (SQLException ex) {
            showError("Database connection failed:\n" + ex.getMessage());
        }
    }

    private void handleRegister() {
        String username = txtUsername.getText().trim();
        String password = new String(txtPassword.getPassword());
        String confirm = new String(txtConfirm.getPassword());
        String question = (String) cmbQuestion.getSelectedItem();
        String answer = fAnswer.getText();

        if (username.isEmpty() || password.isEmpty() || confirm.isEmpty()
                || question == null || answer.trim().isEmpty()) {
            showError("Please fill in all required fields.");
            return;
        }
        if (username.length() < 3) {
            showError("Username must be at least 3 characters.");
            return;
        }
        if (password.length() < 6) {
            showError("Password must be at least 6 characters.");
            return;
        }
        if (!password.equals(confirm)) {
            showError("Passwords do not match.");
            return;
        }

        try {
            if (!UserDAO.registerUser(username, password, question, answer)) {
                showError("Username already taken");
                return;
            }
            showInfo("Account created successfully!");
            clearRegisterFields();
        } catch (SQLException ex) {
            showError("Registration failed:\n" + ex.getMessage());
        }
    }

    private void handleReset() {
        String username = rUser.getText().trim();
        String answer = rAnswer.getText();
        String newPassword = new String(rNew.getPassword());

        if (username.isEmpty() || answer.isEmpty() || newPassword.isEmpty()) {
            showError("Please fill in all required fields.");
            return;
        }
        if (rQuestion.getText().trim().isEmpty()) {
            // The lookup on focus lost already reported an unknown user or a DB error.
            return;
        }
        if (newPassword.length() < 6) {
            showError("New password must be at least 6 characters.");
            return;
        }

        try {
            // Same message for a missing user and a wrong answer on purpose.
            if (!UserDAO.resetPassword(username, answer, newPassword)) {
                showError("Username or security answer is incorrect.");
                return;
            }
            showInfo("Password reset successfully!");
            clearRecoverFields();
        } catch (SQLException ex) {
            showError("Password reset failed:\n" + ex.getMessage());
        }
    }

    private void loadSecurityQuestion() {
        String username = rUser.getText().trim();
        if (username.isEmpty()) {
            rQuestion.setText("");
            return;
        }
        try {
            String question = UserDAO.findSecurityQuestion(username);
            if (question == null) {
                rQuestion.setText("");
                showError("No account found with that username.");
            } else {
                rQuestion.setText(question);
            }
        } catch (SQLException ex) {
            showError("Could not load security question:\n" + ex.getMessage());
        }
    }

    private void clearRegisterFields() {
        txtUsername.setText("");
        txtPassword.setText("");
        txtConfirm.setText("");
        fAnswer.setText("");
        cmbQuestion.setSelectedIndex(0);
        txtUsername.requestFocusInWindow();
    }

    private void clearRecoverFields() {
        rUser.setText("");
        rQuestion.setText("");
        rAnswer.setText("");
        rNew.setText("");
        rUser.requestFocusInWindow();
    }

    private void backToLogin() {
        dispose();
        new LoginFrame().setVisible(true);
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message,
                "Echoes of Shattered Dimensions", JOptionPane.ERROR_MESSAGE);
    }

    private void showInfo(String message) {
        JOptionPane.showMessageDialog(this, message,
                "Echoes of Shattered Dimensions", JOptionPane.INFORMATION_MESSAGE);
    }

    private JTextField fAnswer;
    private JTextField rUser;
    private JTextField rQuestion;
    private JTextField rAnswer;
    private JPasswordField rNew;
    private JButton bReset;
    private JButton btnBack;
  
    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jPanel1 = new javax.swing.JPanel();
        jPanel2 = new javax.swing.JPanel() {
            { setOpaque(false); }
            @Override protected void paintComponent(java.awt.Graphics g) {
                g.setColor(new java.awt.Color(10, 8, 8, 150));
                g.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        lblRegisterTitle = new javax.swing.JLabel();
        lblUsername = new javax.swing.JLabel();
        txtUsername = new javax.swing.JTextField();
        lblPassword = new javax.swing.JLabel();
        txtPassword = new javax.swing.JPasswordField();
        lblConfirm = new javax.swing.JLabel();
        txtConfirm = new javax.swing.JPasswordField();
        lblQuestion = new javax.swing.JLabel();
        cmbQuestion = new javax.swing.JComboBox<>();
        btnCreate = new javax.swing.JButton();
        jPanel3 = new javax.swing.JPanel() {
            { setOpaque(false); }
            @Override protected void paintComponent(java.awt.Graphics g) {
                g.setColor(new java.awt.Color(10, 8, 8, 150));
                g.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        jLabel1 = new javax.swing.JLabel();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        getContentPane().setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jPanel1.setBackground(new java.awt.Color(20, 15, 15));
        jPanel1.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jPanel2.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(201, 164, 92)));
        jPanel2.setLayout(null);

        lblRegisterTitle.setText("REGISTER");
        jPanel2.add(lblRegisterTitle);
        lblRegisterTitle.setBounds(30, 30, 50, 16);

        lblUsername.setText("Username");
        jPanel2.add(lblUsername);
        lblUsername.setBounds(50, 60, 53, 16);

        txtUsername.addActionListener(this::txtUsernameActionPerformed);
        jPanel2.add(txtUsername);
        txtUsername.setBounds(50, 80, 64, 22);

        lblPassword.setText("jLabel2");
        jPanel2.add(lblPassword);
        lblPassword.setBounds(50, 110, 37, 16);

        txtPassword.setText("jPasswordField1");
        jPanel2.add(txtPassword);
        txtPassword.setBounds(50, 130, 90, 22);

        lblConfirm.setText("jLabel3");
        jPanel2.add(lblConfirm);
        lblConfirm.setBounds(50, 160, 37, 16);

        txtConfirm.setText("jPasswordField2");
        jPanel2.add(txtConfirm);
        txtConfirm.setBounds(50, 190, 90, 22);

        lblQuestion.setText("jLabel2");
        jPanel2.add(lblQuestion);
        lblQuestion.setBounds(50, 230, 37, 16);

        cmbQuestion.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Item 1", "Item 2", "Item 3", "Item 4" }));
        jPanel2.add(cmbQuestion);
        cmbQuestion.setBounds(50, 260, 72, 22);

        btnCreate.setText("jButton1");
        jPanel2.add(btnCreate);
        btnCreate.setBounds(50, 300, 75, 23);

        jPanel1.add(jPanel2, new org.netbeans.lib.awtextra.AbsoluteConstraints(140, 110, 490, 500));

        jPanel3.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(201, 164, 92)));
        jPanel3.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());
        jPanel1.add(jPanel3, new org.netbeans.lib.awtextra.AbsoluteConstraints(650, 110, 490, 500));

        jLabel1.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/Gothic_cathedral_ruins_and_red_fec627ba_2K.jpg"))); // NOI18N
        jPanel1.add(jLabel1, new org.netbeans.lib.awtextra.AbsoluteConstraints(0, 0, -1, -1));

        getContentPane().add(jPanel1, new org.netbeans.lib.awtextra.AbsoluteConstraints(0, 0, 1280, 720));

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void txtUsernameActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtUsernameActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_txtUsernameActionPerformed

    /**
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        /* Set the Nimbus look and feel */
        //<editor-fold defaultstate="collapsed" desc=" Look and feel setting code (optional) ">
        /* If Nimbus (introduced in Java SE 6) is not available, stay with the default look and feel.
         * For details see http://download.oracle.com/javase/tutorial/uiswing/lookandfeel/plaf.html 
         */
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException ex) {
            logger.log(java.util.logging.Level.SEVERE, null, ex);
        }
        //</editor-fold>

        /* Create and display the form */
        java.awt.EventQueue.invokeLater(() -> new RegistrationFrame().setVisible(true));
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnCreate;
    private javax.swing.JComboBox<String> cmbQuestion;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JPanel jPanel2;
    private javax.swing.JPanel jPanel3;
    private javax.swing.JLabel lblConfirm;
    private javax.swing.JLabel lblPassword;
    private javax.swing.JLabel lblQuestion;
    private javax.swing.JLabel lblRegisterTitle;
    private javax.swing.JLabel lblUsername;
    private javax.swing.JPasswordField txtConfirm;
    private javax.swing.JPasswordField txtPassword;
    private javax.swing.JTextField txtUsername;
    // End of variables declaration//GEN-END:variables
}
