package view;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

public class EndingPanel extends javax.swing.JPanel {
    public interface Listener {
        void onReturnToLobby();
        void onExitGame();
    }

    private final Listener listener;
    private final LiveBackdropPanel backdrop;
    private final JLabel overlineLabel = new JLabel("ECHOES OF SHATTERED DIMENSIONS", SwingConstants.CENTER);
    private final JLabel titleLabel = new JLabel("CREDITS", SwingConstants.CENTER);
    private final JLabel subtitleLabel = new JLabel(" ", SwingConstants.CENTER);
    private final JLabel statsLabel = new JLabel(" ", SwingConstants.CENTER);
    private final JLabel bodyLabel = new JLabel(" ", SwingConstants.CENTER);

    public EndingPanel(Listener listener) {
        this.listener = listener;
        this.backdrop = new LiveBackdropPanel("l3", 0.55f);
        buildUi();
    }

    private void buildUi() {
        setBackground(ThemePalette.BG_OBSIDIAN);
        setPreferredSize(new Dimension(1200, 720));
        setLayout(new BorderLayout());

        backdrop.setLayout(new GridBagLayout());

        JPanel card = new JPanel(new GridBagLayout());
        ThemePalette.styleCard(card);
        card.setPreferredSize(new Dimension(680, 460));

        overlineLabel.setFont(ThemePalette.uiFont(Font.BOLD, 11));
        overlineLabel.setForeground(ThemePalette.TEXT_MUTED);
        addCentered(card, overlineLabel, 0, new Insets(0, 0, 10, 0));

        titleLabel.setFont(ThemePalette.displayFont(Font.BOLD, 34));
        titleLabel.setForeground(ThemePalette.TEXT_PRIMARY);
        addCentered(card, titleLabel, 1, new Insets(0, 0, 8, 0));

        subtitleLabel.setFont(ThemePalette.displayFont(Font.BOLD, 16));
        subtitleLabel.setForeground(ThemePalette.CRIMSON_BRIGHT);
        addCentered(card, subtitleLabel, 2, new Insets(0, 0, 14, 0));

        statsLabel.setFont(ThemePalette.uiFont(Font.BOLD, 14));
        statsLabel.setForeground(ThemePalette.GOLD);
        addCentered(card, statsLabel, 3, new Insets(0, 0, 14, 0));

        bodyLabel.setFont(ThemePalette.uiFont(Font.PLAIN, 13));
        bodyLabel.setForeground(ThemePalette.TEXT_MUTED);
        addCentered(card, bodyLabel, 4, new Insets(0, 0, 24, 0));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 0));
        actions.setOpaque(false);
        JButton returnButton = new JButton("RETURN TO LOBBY");
        ThemePalette.stylePrimaryButton(returnButton);
        returnButton.addActionListener(e -> {
            if (listener != null) listener.onReturnToLobby();
        });
        actions.add(returnButton);
        JButton exitButton = new JButton("EXIT GAME");
        ThemePalette.styleDangerButton(exitButton);
        exitButton.addActionListener(e -> {
            if (listener != null) listener.onExitGame();
        });
        actions.add(exitButton);
        addCentered(card, actions, 5, new Insets(0, 0, 0, 0));

        backdrop.add(card);
        add(backdrop, BorderLayout.CENTER);
        showCredits();
    }

    private static void addCentered(JPanel card, java.awt.Component component, int row, Insets insets) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.insets = insets;
        card.add(component, gbc);
    }

    public void showEnding(boolean victory, int score, double elapsedSeconds) {
        if (victory) {
            overlineLabel.setText("THE FINAL SEAL IS BROKEN");
            titleLabel.setText("THE DESCENT ENDS");
            subtitleLabel.setText("The final echo falls silent beneath a quiet sky.");
            int total = (int) Math.round(elapsedSeconds);
            statsLabel.setText(String.format("SCORE %,d PTS  ·  TIME %02d:%02d", score, total / 60, total % 60));
            bodyLabel.setText("<html><div style='text-align:center;'>All four realms have been cleansed.<br/>"
                    + "The Echoes of Shattered Dimensions are at peace — for now.</div></html>");
        } else {
            showCredits();
        }
        revalidate();
        repaint();
    }

    private void showCredits() {
        overlineLabel.setText("ECHOES OF SHATTERED DIMENSIONS");
        titleLabel.setText("CREDITS");
        subtitleLabel.setText("A 2D dungeon crawler forged by Team 5");
        statsLabel.setText(" ");
        bodyLabel.setText("<html><div style='text-align:center;'>"
                + "<b>Softwareica College · Coventry University · ST4005CMD</b><br/><br/>"
                + "User Accounts, Sessions &amp; Profiles · Progression &amp; Leaderboards<br/>"
                + "Player Movement, Combat &amp; Abilities · Level Selection<br/>"
                + "User Registration, Main Menu &amp; Lobby<br/><br/>"
                + "Thank you for descending into the Echoes.</div></html>");
    }
}
