package view;

import java.awt.Color;
import java.awt.Cursor;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

/**
 * Simple placeholder login window. Only the registration flow is functional;
 * the LOGIN button shows a "not implemented" message.
 */
public class LoginFrame extends JFrame {

    private final JTextField txtUsername = new JTextField();
    private final JPasswordField txtPassword = new JPasswordField();

    public LoginFrame() {
        setTitle("Echoes of Shattered Dimensions - Login");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setResizable(false);

        JPanel root = new JPanel(null);
        root.setBackground(Theme.VOID);
        setContentPane(root);

        JLabel title = new JLabel("LOGIN", SwingConstants.CENTER);
        title.setFont(Theme.cinzel(22f, 0.22));
        title.setForeground(Theme.GOLD);
        title.setBounds(40, 28, 400, 34);
        root.add(title);

        JLabel userLabel = new JLabel("USERNAME");
        userLabel.setFont(Theme.cinzel(11f, 0.28));
        userLabel.setForeground(Theme.LABEL);
        userLabel.setBounds(40, 92, 400, 14);
        root.add(userLabel);

        styleField(txtUsername);
        txtUsername.setBounds(40, 112, 400, 42);
        root.add(txtUsername);

        JLabel passLabel = new JLabel("PASSWORD");
        passLabel.setFont(Theme.cinzel(11f, 0.28));
        passLabel.setForeground(Theme.LABEL);
        passLabel.setBounds(40, 166, 400, 14);
        root.add(passLabel);

        styleField(txtPassword);
        txtPassword.setEchoChar('\u2022');
        txtPassword.setBounds(40, 186, 400, 42);
        root.add(txtPassword);

        JButton login = new JButton("LOGIN");
        styleButton(login);
        login.setBounds(40, 252, 190, 44);
        login.addActionListener(e -> JOptionPane.showMessageDialog(this,
                "Login is not implemented yet.", "Login",
                JOptionPane.INFORMATION_MESSAGE));
        root.add(login);

        JButton register = new JButton("CREATE ACCOUNT");
        styleButton(register);
        register.setBounds(250, 252, 190, 44);
        register.addActionListener(e -> openRegistration());
        root.add(register);

        JLabel note = new JLabel("Placeholder login screen", SwingConstants.CENTER);
        note.setFont(Theme.cormorant(14f));
        note.setForeground(Theme.PLACEHOLDER);
        note.setBounds(40, 312, 400, 20);
        root.add(note);

        setSize(480, 370);
        setLocationRelativeTo(null);
    }

    private void styleField(JTextField field) {
        field.setBackground(Theme.FIELD_BG);
        field.setForeground(Theme.TEXT);
        field.setCaretColor(Theme.GOLD_BRIGHT);
        field.setFont(Theme.cormorant(18f));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(109, 88, 54)),
                BorderFactory.createEmptyBorder(0, 12, 0, 12)));
    }

    private void styleButton(JButton button) {
        button.setFont(Theme.cinzel(12f, 0.20));
        button.setForeground(Theme.GOLD_BRIGHT);
        button.setBackground(new Color(30, 20, 18));
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBorder(BorderFactory.createLineBorder(Theme.GOLD_DIM));
    }

    private void openRegistration() {
        dispose();
        new RegistrationFrame().setVisible(true);
    }

    public static void main(String[] args) {
        java.awt.EventQueue.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}
