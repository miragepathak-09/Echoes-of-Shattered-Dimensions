package view;

import controller.ProgressionController;
import model.LevelDefinition;
import model.PlayerProgress;

import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.List;

public class LevelSelectPanel extends javax.swing.JPanel {
    public interface Listener {
        void onBackToLobby();
        void onEnterLevel(LevelDefinition level);
    }

    private final ProgressionController progressionController;
    private final Listener listener;
    private PlayerProgress currentProgress;
    private LevelDefinition selectedLevel;

    public LevelSelectPanel(ProgressionController progressionController, Listener listener) {
        this.progressionController = progressionController;
        this.listener = listener;
        initComponents();
        applyThemePolish();
    }

    private void applyThemePolish() {
        screenTitleLabel.setFont(ThemePalette.displayFont(Font.BOLD, 26));
        sealsLabel.setFont(ThemePalette.uiFont(Font.BOLD, 12));
        selectedTitleLabel.setFont(ThemePalette.displayFont(Font.BOLD, 22));
        selectedMetaLabel.setFont(ThemePalette.uiFont(Font.BOLD, 11));
        selectedLoreLabel.setFont(ThemePalette.uiFont(Font.PLAIN, 12));
        bestRunValueLabel.setFont(ThemePalette.displayFont(Font.BOLD, 22));

        topBarPanel.setBorder(BorderFactory.createEmptyBorder(14, 24, 14, 24));
        cardsRowPanel.setBorder(BorderFactory.createEmptyBorder(26, 36, 26, 36));
        detailBarPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, ThemePalette.BORDER_SUBTLE),
                BorderFactory.createEmptyBorder(18, 36, 18, 36)
        ));
        ThemePalette.styleSecondaryButton(backButton);
        ThemePalette.stylePrimaryButton(enterLevelButton);
    }

    public void refreshLevels(PlayerProgress progress) {
        this.currentProgress = progress != null ? progress : new PlayerProgress("guest");
        List<LevelDefinition> levels = progressionController.getAllLevelsInDisplayOrder();
        if (selectedLevel == null) {
            selectedLevel = progressionController.getLevel(progressionController.getRecommendedNextLevelId(currentProgress));
        }

        sealsLabel.setText("SEALS BROKEN: " + currentProgress.getSealsBrokenCount() + " / 4");
        cardsRowPanel.removeAll();

        for (LevelDefinition def : levels) {
            boolean unlocked = currentProgress.isLevelUnlocked(def.getLevelId());
            boolean completed = currentProgress.isLevelCompleted(def.getLevelId());
            boolean hiddenSealed = def.isHiddenByDefault() && !unlocked;
            boolean isSelected = selectedLevel != null && selectedLevel.getLevelId().equals(def.getLevelId());

            cardsRowPanel.add(buildLevelCard(def, unlocked, completed, hiddenSealed, isSelected));
        }

        updateDetailFooter();
        cardsRowPanel.revalidate();
        cardsRowPanel.repaint();
    }

    private JPanel buildLevelCard(
            LevelDefinition def,
            boolean unlocked,
            boolean completed,
            boolean hiddenSealed,
            boolean isSelected) {
        JPanel card = new JPanel(new BorderLayout(0, 10));
        Color bg = hiddenSealed ? new Color(15, 13, 19) : ThemePalette.CARD_DARK;
        Color border = isSelected
                ? ThemePalette.CRIMSON_BRIGHT
                : (unlocked ? ThemePalette.BORDER_SUBTLE : new Color(36, 30, 38));
        card.setBackground(bg);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(border, isSelected ? 2 : 1),
                BorderFactory.createEmptyBorder(18, 18, 18, 18)
        ));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        String key = AssetLoader.levelKey(def.getLevelId());
        BufferedImage sigilImg = AssetLoader.get("sigil_" + key + ".png");
        if (sigilImg != null && !hiddenSealed) {
            JLabel sigilLbl = new JLabel(new ImageIcon(sigilImg.getScaledInstance(32, 32, Image.SCALE_SMOOTH)));
            header.add(sigilLbl, BorderLayout.WEST);
        }
        JLabel numeral = new JLabel("LEVEL " + def.getRomanNumeral(), SwingConstants.RIGHT);
        numeral.setFont(ThemePalette.displayFont(Font.BOLD, 15));
        numeral.setForeground(unlocked ? ThemePalette.GOLD : ThemePalette.TEXT_MUTED);
        header.add(numeral, BorderLayout.EAST);
        card.add(header, BorderLayout.NORTH);

        BufferedImage bannerImg = AssetLoader.get("card_" + key + ".png");
        BufferedImage heroImg = AssetLoader.get("hero_front_" + key + ".png");
        JPanel previewPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g;
                int pw = getWidth();
                int ph = getHeight();
                if (hiddenSealed) {
                    g2.setColor(new Color(14, 12, 18));
                    g2.fillRect(0, 0, pw, ph);
                    g2.setColor(new Color(95, 85, 115));
                    g2.setFont(ThemePalette.displayFont(Font.BOLD, 34));
                    var fm = g2.getFontMetrics();
                    g2.drawString("???", (pw - fm.stringWidth("???")) / 2, ph / 2 + 10);
                } else {
                    if (bannerImg != null) {
                        g2.drawImage(bannerImg, 0, 0, pw, ph, null);
                    }
                    g2.setColor(new Color(10, 8, 14, unlocked ? 75 : 175));
                    g2.fillRect(0, 0, pw, ph);
                    if (heroImg != null) {
                        int hh = (int) (ph * 0.88);
                        int hw = (int) Math.round(hh * (heroImg.getWidth() / (double) heroImg.getHeight()));
                        g2.drawImage(heroImg, (pw - hw) / 2, ph - hh - 4, hw, hh, null);
                    }
                }
            }
        };
        previewPanel.setOpaque(false);
        previewPanel.setBorder(BorderFactory.createLineBorder(ThemePalette.BORDER_SUBTLE, 1));
        card.add(previewPanel, BorderLayout.CENTER);

        JPanel footer = new JPanel(new GridLayout(3, 1, 0, 4));
        footer.setOpaque(false);

        JLabel title = new JLabel(hiddenSealed ? "???" : def.getTitle(), SwingConstants.LEFT);
        title.setFont(ThemePalette.displayFont(Font.BOLD, 17));
        title.setForeground(unlocked ? ThemePalette.TEXT_PRIMARY : ThemePalette.TEXT_MUTED);

        JLabel sub = new JLabel(hiddenSealed ? "Hidden Level · Locked" : "Level " + def.getRomanNumeral() + " · " + def.getSubtitle());
        sub.setFont(ThemePalette.uiFont(Font.PLAIN, 11));
        sub.setForeground(ThemePalette.TEXT_MUTED);

        String stateText = completed ? "CLEARED" : (unlocked ? "UNSEALED" : "SEALED");
        JLabel badge = new JLabel(stateText, SwingConstants.RIGHT);
        badge.setFont(ThemePalette.uiFont(Font.BOLD, 11));
        badge.setForeground(completed ? ThemePalette.SUCCESS_GREEN : (unlocked ? ThemePalette.GOLD : ThemePalette.ERROR_RED));

        footer.add(title);
        footer.add(sub);
        footer.add(badge);
        card.add(footer, BorderLayout.SOUTH);

        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        card.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                selectedLevel = def;
                refreshLevels(currentProgress);
            }
        });
        return card;
    }

    private String getThemeGlyph(LevelDefinition.DimensionTheme theme) {
        return switch (theme) {
            case DUNGEON -> "⚔";
            case COSMIC -> "✦";
            case ASH_THRONE -> "♛";
            case TESSERACT -> "◈";
        };
    }

    private void updateDetailFooter() {
        if (selectedLevel == null) return;
        boolean unlocked = currentProgress.isLevelUnlocked(selectedLevel.getLevelId());
        boolean completed = currentProgress.isLevelCompleted(selectedLevel.getLevelId());
        boolean hiddenSealed = selectedLevel.isHiddenByDefault() && !unlocked;

        if (hiddenSealed) {
            selectedTitleLabel.setText("??? · SEALED REALM");
            selectedMetaLabel.setText("HIDDEN LEVEL · COMPLETE LEVEL IV TO UNSEAL");
            selectedLoreLabel.setText("<html><i>\"Only when the False Finale falls will the hidden echo reveal itself.\"</i></html>");
            obj1Label.setText("○ Complete Level IV (False Finale)");
            obj2Label.setText("○ Unseal the hidden dimension");
            obj3Label.setText("○ Face what belongs to no world");
        } else {
            selectedTitleLabel.setText(selectedLevel.getRomanNumeral() + " · " + selectedLevel.getTitle());
            selectedMetaLabel.setText(selectedLevel.getSealLabel() + " · " + selectedLevel.getDifficultyLabel());
            selectedLoreLabel.setText("<html>" + selectedLevel.getLoreDescription() + "</html>");
            String mark = completed ? "✓ " : "○ ";
            List<String> objs = selectedLevel.getObjectives();
            obj1Label.setText(mark + (objs.size() > 0 ? objs.get(0) : ""));
            obj2Label.setText(mark + (objs.size() > 1 ? objs.get(1) : ""));
            obj3Label.setText(mark + (objs.size() > 2 ? objs.get(2) : ""));
        }

        Integer bestScore = currentProgress.getBestScoresByLevel().get(selectedLevel.getLevelId());
        Double bestTime = currentProgress.getBestTimesByLevel().get(selectedLevel.getLevelId());
        if (bestScore != null && bestScore > 0) {
            int sec = bestTime != null ? (int) Math.round(bestTime) : 0;
            bestRunValueLabel.setText(String.format("%,d PTS  (%02d:%02d)", bestScore, sec / 60, sec % 60));
        } else {
            bestRunValueLabel.setText(unlocked ? "READY FOR DESCENT" : "LOCKED");
        }

        enterLevelButton.setEnabled(unlocked);
        enterLevelButton.setText(unlocked ? "ENTER LEVEL" : "SEALED (LOCKED)");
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

        screenTitleLabel.setFont(new java.awt.Font("Serif", 1, 24));
        screenTitleLabel.setForeground(new java.awt.Color(236, 228, 218));
        screenTitleLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        screenTitleLabel.setText("THE DESCENT");
        topBarPanel.add(screenTitleLabel, java.awt.BorderLayout.CENTER);

        sealsLabel.setFont(new java.awt.Font("SansSerif", 1, 12));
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

        selectedTitleLabel.setFont(new java.awt.Font("Serif", 1, 20));
        selectedTitleLabel.setForeground(new java.awt.Color(236, 228, 218));
        selectedTitleLabel.setText("ANCIENT DUNGEON");
        loreBoxPanel.add(selectedTitleLabel);

        selectedMetaLabel.setFont(new java.awt.Font("SansSerif", 1, 11));
        selectedMetaLabel.setForeground(new java.awt.Color(214, 178, 114));
        selectedMetaLabel.setText("THE FIRST SEAL · DIFFICULTY II");
        loreBoxPanel.add(selectedMetaLabel);

        selectedLoreLabel.setFont(new java.awt.Font("SansSerif", 0, 12));
        selectedLoreLabel.setForeground(new java.awt.Color(148, 138, 138));
        selectedLoreLabel.setText("<html>Description</html>");
        loreBoxPanel.add(selectedLoreLabel);

        detailBarPanel.add(loreBoxPanel);

        objectivesBoxPanel.setOpaque(false);
        objectivesBoxPanel.setLayout(new java.awt.GridLayout(4, 1));

        objectivesHeaderLabel.setFont(new java.awt.Font("SansSerif", 1, 11));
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

        bestRunHeaderLabel.setFont(new java.awt.Font("SansSerif", 1, 11));
        bestRunHeaderLabel.setForeground(new java.awt.Color(148, 138, 138));
        bestRunHeaderLabel.setText("BEST RUN");
        actionBoxPanel.add(bestRunHeaderLabel);

        bestRunValueLabel.setFont(new java.awt.Font("Serif", 1, 22));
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
        if (listener != null) listener.onBackToLobby();
    }//GEN-LAST:event_backButtonActionPerformed

    private void enterLevelButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_enterLevelButtonActionPerformed
        if (selectedLevel != null && currentProgress.isLevelUnlocked(selectedLevel.getLevelId())) {
            if (listener != null) listener.onEnterLevel(selectedLevel);
        }
    }//GEN-LAST:event_enterLevelButtonActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JPanel actionBoxPanel;
    private javax.swing.JButton backButton;
    private javax.swing.JLabel bestRunHeaderLabel;
    private javax.swing.JLabel bestRunValueLabel;
    private javax.swing.JPanel cardsRowPanel;
    private javax.swing.JPanel detailBarPanel;
    private javax.swing.JButton enterLevelButton;
    private javax.swing.JPanel loreBoxPanel;
    private javax.swing.JLabel obj1Label;
    private javax.swing.JLabel obj2Label;
    private javax.swing.JLabel obj3Label;
    private javax.swing.JPanel objectivesBoxPanel;
    private javax.swing.JLabel objectivesHeaderLabel;
    private javax.swing.JLabel screenTitleLabel;
    private javax.swing.JLabel sealsLabel;
    private javax.swing.JLabel selectedLoreLabel;
    private javax.swing.JLabel selectedMetaLabel;
    private javax.swing.JLabel selectedTitleLabel;
    private javax.swing.JPanel topBarPanel;
    // End of variables declaration//GEN-END:variables
}
