package com.mergemanor.model;

import java.time.LocalDateTime;

/**
 * A single leaderboard entry — mirrors the 'leaderboard' database table row.
 */
public class LeaderboardEntry {

    private int           id;
    private int           playerId;
    private String        playerName;
    private int           stageNum;
    private int           levelNum;
    private int           completionTime;  // seconds
    private int           score;
    private int           moves;
    private int           stars;
    private LocalDateTime completedAt;

    // ─── Constructors ─────────────────────────────────────────────────────────

    public LeaderboardEntry() {}

    public LeaderboardEntry(int playerId, String playerName, int stageNum, int levelNum,
                            int completionTime, int score, int moves, int stars) {
        this.playerId       = playerId;
        this.playerName     = playerName;
        this.stageNum       = stageNum;
        this.levelNum       = levelNum;
        this.completionTime = completionTime;
        this.score          = score;
        this.moves          = moves;
        this.stars          = stars;
    }

    // ─── Getters & Setters ───────────────────────────────────────────────────

    public int    getId()                      { return id; }
    public void   setId(int id)                { this.id = id; }

    public int    getPlayerId()                { return playerId; }
    public void   setPlayerId(int pid)         { this.playerId = pid; }

    public String getPlayerName()              { return playerName; }
    public void   setPlayerName(String name)   { this.playerName = name; }

    public int    getStageNum()                { return stageNum; }
    public void   setStageNum(int s)           { this.stageNum = s; }

    public int    getLevelNum()                { return levelNum; }
    public void   setLevelNum(int l)           { this.levelNum = l; }

    public int    getCompletionTime()          { return completionTime; }
    public void   setCompletionTime(int t)     { this.completionTime = t; }

    public int    getScore()                   { return score; }
    public void   setScore(int s)              { this.score = s; }

    public int    getMoves()                   { return moves; }
    public void   setMoves(int m)              { this.moves = m; }

    public int    getStars()                   { return stars; }
    public void   setStars(int s)              { this.stars = s; }

    public LocalDateTime getCompletedAt()      { return completedAt; }
    public void setCompletedAt(LocalDateTime d){ this.completedAt = d; }

    /** Formatted time string, e.g. "1:23" */
    public String getFormattedTime() {
        int m = completionTime / 60;
        int s = completionTime % 60;
        return String.format("%d:%02d", m, s);
    }

    @Override
    public String toString() {
        return String.format("LB{%s Stage%d-L%d time=%ds score=%d}", playerName, stageNum, levelNum, completionTime, score);
    }
}
