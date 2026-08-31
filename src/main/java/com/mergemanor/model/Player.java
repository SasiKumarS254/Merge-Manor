package com.mergemanor.model;

/**
 * Persistent player data — mirrors the 'players' database table.
 */
public class Player {

    private int    id;
    private String name;
    private int    avatarIndex;
    private long   totalScore;
    private int    totalStars;
    private int    totalMerges;
    private int    currentStage;
    private int    currentLevel;
    private int    levelsCompleted;
    private int    bestCompletionTime;  // seconds (fastest level time)

    // In-memory transient fields (not directly stored as single columns)
    private int achievementCount;

    public Player() {
        this.currentStage = 1;
        this.currentLevel = 1;
        this.totalScore = 0;
        this.totalStars = 0;
        this.totalMerges = 0;
        this.levelsCompleted = 0;
        this.bestCompletionTime = Integer.MAX_VALUE;
    }

    // ─── Getters & Setters ───────────────────────────────────────────────────

    public int    getId()                     { return id; }
    public void   setId(int id)               { this.id = id; }

    public String getName()                   { return name; }
    public void   setName(String name)        { this.name = name; }

    public int    getAvatarIndex()            { return avatarIndex; }
    public void   setAvatarIndex(int i)       { this.avatarIndex = i; }

    public long   getTotalScore()             { return totalScore; }
    public void   setTotalScore(long s)       { this.totalScore = s; }
    public void   addScore(int s)             { this.totalScore += s; }

    public int    getTotalStars()             { return totalStars; }
    public void   setTotalStars(int s)        { this.totalStars = s; }
    public void   addStars(int s)             { this.totalStars += s; }

    public int    getTotalMerges()            { return totalMerges; }
    public void   setTotalMerges(int m)       { this.totalMerges = m; }
    public void   incrementMerges()           { this.totalMerges++; }

    public int    getCurrentStage()           { return currentStage; }
    public void   setCurrentStage(int s)      { this.currentStage = s; }

    public int    getCurrentLevel()           { return currentLevel; }
    public void   setCurrentLevel(int l)      { this.currentLevel = l; }

    public int    getLevelsCompleted()        { return levelsCompleted; }
    public void   setLevelsCompleted(int l)   { this.levelsCompleted = l; }
    public void   incrementLevelsCompleted()  { this.levelsCompleted++; }

    public int    getBestCompletionTime()     { return bestCompletionTime; }
    public void   setBestCompletionTime(int t){ this.bestCompletionTime = t; }

    public int    getAchievementCount()       { return achievementCount; }
    public void   setAchievementCount(int c)  { this.achievementCount = c; }

    @Override
    public String toString() {
        return "Player{id=" + id + ", name='" + name + "', stage=" + currentStage +
               ", level=" + currentLevel + ", stars=" + totalStars + "}";
    }
}
