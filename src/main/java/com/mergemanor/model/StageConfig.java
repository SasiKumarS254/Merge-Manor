package com.mergemanor.model;

import java.util.List;

/**
 * Configuration for a single stage (5 levels).
 */
public class StageConfig {

    private final int stageNum;
    private final String stageName;
    private final ItemFamily primaryFamily;
    private final List<LevelConfig> levels;
    private final String themeDescription;
    private final int[] themeColor;       // [R, G, B] primary theme color
    private final int[] accentColor;      // [R, G, B] accent
    private final String backgroundKey;   // key for AssetManager background

    public StageConfig(int stageNum, String stageName, ItemFamily primaryFamily,
                       List<LevelConfig> levels, String themeDescription,
                       int[] themeColor, int[] accentColor, String backgroundKey) {
        this.stageNum = stageNum;
        this.stageName = stageName;
        this.primaryFamily = primaryFamily;
        this.levels = levels;
        this.themeDescription = themeDescription;
        this.themeColor = themeColor;
        this.accentColor = accentColor;
        this.backgroundKey = backgroundKey;
    }

    public int getStageNum()                { return stageNum; }
    public String getStageName()            { return stageName; }
    public ItemFamily getPrimaryFamily()    { return primaryFamily; }
    public List<LevelConfig> getLevels()    { return levels; }
    public String getThemeDescription()     { return themeDescription; }
    public int[] getThemeColor()            { return themeColor; }
    public int[] getAccentColor()           { return accentColor; }
    public String getBackgroundKey()        { return backgroundKey; }

    public LevelConfig getLevel(int levelNum) {
        if (levelNum < 1 || levelNum > levels.size()) return null;
        return levels.get(levelNum - 1);
    }
}
