package model;

// Stores the display and gameplay metadata for one campaign level.

import java.util.List;

public class LevelDefinition {
    public enum DimensionTheme {
        DUNGEON,
        COSMIC,
        ASH_THRONE,
        TESSERACT
    }

    private final String levelId;
    private final String romanNumeral;
    private final String title;
    private final String subtitle;
    private final String sealLabel;
    private final String difficultyLabel;
    private final String loreDescription;
    private final String bossName;
    private final List<String> objectives;
    private final DimensionTheme theme;
    private final boolean hiddenByDefault;
    private final int displayOrder;

    public LevelDefinition(
            String levelId,
            String romanNumeral,
            String title,
            String subtitle,
            String sealLabel,
            String difficultyLabel,
            String loreDescription,
            String bossName,
            List<String> objectives,
            DimensionTheme theme,
            boolean hiddenByDefault,
            int displayOrder) {
        this.levelId = levelId;
        this.romanNumeral = romanNumeral;
        this.title = title;
        this.subtitle = subtitle;
        this.sealLabel = sealLabel;
        this.difficultyLabel = difficultyLabel;
        this.loreDescription = loreDescription;
        this.bossName = bossName;
        this.objectives = objectives == null ? List.of() : List.copyOf(objectives);
        this.theme = theme;
        this.hiddenByDefault = hiddenByDefault;
        this.displayOrder = displayOrder;
    }

    public String getLevelId() { return levelId; }
    public String getRomanNumeral() { return romanNumeral; }
    public String getTitle() { return title; }
    public String getSubtitle() { return subtitle; }
    public String getSealLabel() { return sealLabel; }
    public String getDifficultyLabel() { return difficultyLabel; }
    public String getLoreDescription() { return loreDescription; }
    public String getBossName() { return bossName; }
    public List<String> getObjectives() { return objectives; }
    public DimensionTheme getTheme() { return theme; }
    public boolean isHiddenByDefault() { return hiddenByDefault; }
    public int getDisplayOrder() { return displayOrder; }
}
