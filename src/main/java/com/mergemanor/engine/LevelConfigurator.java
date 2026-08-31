package com.mergemanor.engine;

import com.mergemanor.model.*;

import java.util.*;

/**
 * Configures all 50 levels across 10 stages.
 * Each level has a unique board setup, goal, time limit, and star thresholds.
 * Difficulty increases progressively.
 */
public class LevelConfigurator {

    private static LevelConfigurator instance;
    private final List<StageConfig> stages = new ArrayList<>();

    private LevelConfigurator() {
        buildAllStages();
    }

    public static synchronized LevelConfigurator getInstance() {
        if (instance == null) instance = new LevelConfigurator();
        return instance;
    }

    // ─── Public API ──────────────────────────────────────────────────────────

    public List<StageConfig> getAllStages() {
        return Collections.unmodifiableList(stages);
    }

    public StageConfig getStage(int stageNum) {
        if (stageNum < 1 || stageNum > stages.size()) return null;
        return stages.get(stageNum - 1);
    }

    public LevelConfig getLevel(int stageNum, int levelNum) {
        StageConfig stage = getStage(stageNum);
        return stage != null ? stage.getLevel(levelNum) : null;
    }

    public LevelConfig getGlobalLevel(int globalLevel) {
        int stageNum = (globalLevel - 1) / 5 + 1;
        int levelNum = (globalLevel - 1) % 5 + 1;
        return getLevel(stageNum, levelNum);
    }

    // ─── Stage + Level builders ──────────────────────────────────────────────

    private void buildAllStages() {
        ItemFamily[] allFamilies = {
            ItemFamily.WOOD,
            ItemFamily.GARDEN,
            ItemFamily.KITCHEN,
            ItemFamily.WORKSHOP,
            ItemFamily.LIBRARY,
            ItemFamily.GREENHOUSE,
            ItemFamily.COURTYARD,
            ItemFamily.GUEST,
            ItemFamily.TREASURE,
            ItemFamily.GRAND
        };

        String[] stageNames = {
            "Manor Entrance",
            "Quiet Garden",
            "Manor Kitchen",
            "Dusty Workshop",
            "Grand Library",
            "Old Greenhouse",
            "Courtyard",
            "Guest Rooms",
            "Treasure Room",
            "Grand Manor"
        };

        String[] stageDescs = {
            "The grand entrance to the manor, filled with raw timber and aged oak.",
            "A serene botanical garden blooming with vibrant roses and lavender bushes.",
            "The heart of the manor. Clean the rustic copper pots and prepare a grand feast.",
            "An old maintenance room filled with rusty iron wrenches, nails and steel anvils.",
            "Towering shelves of leather-bound spell books, dusty parchment scrolls and maps.",
            "A glass conservatory built to cultivate rare orchid species and fragile ferns.",
            "A paved courtyard featuring detailed stone masonry, fountain pools and statue pedestals.",
            "Luxury bedrooms containing gold candlestick holders, wall sconces and crystal chandeliers.",
            "The secret basement vault housing ancient gold coins, glistening gems and royal crowns.",
            "The legendary Grand Manor — the ultimate challenge for a true Merge Master."
        };

        int[][] textColors = {
            {101, 67, 33}, {60, 120, 60}, {120, 60, 60}, {90, 90, 90}, {60, 80, 120},
            {60, 110, 110}, {100, 100, 110}, {120, 60, 120}, {120, 100, 40}, {120, 90, 30}
        };

        int[][] shadowColors = {
            {160, 110, 60}, {100, 180, 100}, {200, 100, 100}, {160, 160, 160}, {100, 130, 200},
            {100, 170, 170}, {160, 160, 180}, {200, 100, 200}, {200, 160, 80}, {200, 160, 60}
        };

        String[] backgrounds = {
            "wood_bg", "garden_bg", "kitchen_bg", "workshop_bg", "library_bg",
            "greenhouse_bg", "courtyard_bg", "guest_bg", "treasure_bg", "grand_bg"
        };

        for (int s = 1; s <= 10; s++) {
            List<LevelConfig> levels = new ArrayList<>();
            ItemFamily primaryFamily = allFamilies[s - 1];
            
            // Families active in this stage: families from index 0 to s (min 2, max 10)
            int activeFamilyCount = Math.max(2, s); 
            List<ItemFamily> activeFamilies = new ArrayList<>();
            for (int i = 0; i < activeFamilyCount; i++) {
                activeFamilies.add(allFamilies[i]);
            }

            for (int l = 1; l <= 5; l++) {
                int globalLevel = (s - 1) * 5 + l;

                // 1. Determine Difficulty Label
                String difficulty;
                if (globalLevel <= 12) {
                    difficulty = "Easy";
                } else if (globalLevel <= 25) {
                    difficulty = "Medium";
                } else if (globalLevel <= 38) {
                    difficulty = "Hard";
                } else {
                    difficulty = "Expert";
                }

                // 2. Generate Goal (items from primary family plus previous families)
                int tierOffset = (s - 1) / 3; // s=1..3: 0, s=4..6: 1, s=7..9: 2, s=10: 2
                int primaryTargetTier = (l == 1 ? 2 : l == 2 || l == 3 ? 3 : l == 4 ? 4 : 5) + tierOffset;
                primaryTargetTier = Math.min(5, Math.max(2, primaryTargetTier));
                
                int secondaryTargetTier = (l == 1 || l == 2 ? 2 : l == 3 || l == 4 ? 3 : 4) + tierOffset;
                secondaryTargetTier = Math.min(5, Math.max(2, secondaryTargetTier));

                List<SubGoal> subGoals = new ArrayList<>();
                ItemRegistry reg = ItemRegistry.getInstance();
                
                // Primary sub-goal (from primaryFamily)
                int primaryQty = (l == 5) ? 2 : 1;
                subGoals.add(new SubGoal(reg.getById(primaryFamily.name() + "_" + primaryTargetTier), primaryQty));
                
                // Secondary/additional sub-goals from other active families
                List<ItemFamily> otherFamilies = new ArrayList<>(activeFamilies);
                otherFamilies.remove(primaryFamily);
                
                int additionalGoalsCount;
                if (s == 1) {
                    additionalGoalsCount = 1; // 2 sub-goals total
                } else if (s == 2 || s == 3) {
                    additionalGoalsCount = 2; // 3 sub-goals total
                } else if (s == 4 || s == 5) {
                    additionalGoalsCount = 3; // 4 sub-goals total
                } else {
                    additionalGoalsCount = 4; // 5 sub-goals total
                }
                additionalGoalsCount = Math.min(additionalGoalsCount, otherFamilies.size());

                for (int i = 0; i < additionalGoalsCount; i++) {
                    int famIndex = (l - 1 + i) % otherFamilies.size();
                    ItemFamily secFamily = otherFamilies.get(famIndex);
                    
                    int secTier = (i == 0) ? secondaryTargetTier : Math.max(2, secondaryTargetTier - 1);
                    int secQty = (l == 5 && i == 0) ? 2 : 1;
                    subGoals.add(new SubGoal(reg.getById(secFamily.name() + "_" + secTier), secQty));
                }

                Goal goal = new Goal("Restore " + stageNames[s - 1] + " — Area " + l, subGoals);

                // 3. Generate Starting Items (guaranteeing exact base ingredients are spawned to solve goals)
                List<String> startingItems = new ArrayList<>();
                for (SubGoal sub : subGoals) {
                    Item goalItem = sub.getTargetItem();
                    int qty = sub.getRequiredQty();
                    int tier = goalItem.getTier();
                    ItemFamily family = goalItem.getFamily();
                    
                    // Number of tier 1 items needed to make one tier T item is 2^(T - 1)
                    int baseNeeded = (1 << (tier - 1)) * qty;
                    
                    // Mix of component tiers to make the board interesting and solvable without clutter
                    int remainingValue = baseNeeded;
                    while (remainingValue > 0) {
                        if (remainingValue >= 8 && Math.random() < 0.4) {
                            startingItems.add(family.name() + "_3");
                            remainingValue -= 4;
                        } else if (remainingValue >= 4 && Math.random() < 0.5) {
                            startingItems.add(family.name() + "_2");
                            remainingValue -= 2;
                        } else {
                            startingItems.add(family.name() + "_1");
                            remainingValue -= 1;
                        }
                    }
                }
                
                // Add distraction / extra items from active families to expand gameplay options
                int extraCount = 2 + (globalLevel / 5);
                for (int i = 0; i < extraCount; i++) {
                    ItemFamily fam = activeFamilies.get(i % activeFamilies.size());
                    int tier = (Math.random() < 0.15) ? 2 : 1;
                    startingItems.add(fam.name() + "_" + tier);
                }
                
                // Shuffle items so they are distributed randomly across the starting board
                Collections.shuffle(startingItems);

                // 4. Generate Limits & Thresholds
                // Time limit scales: starts generous, gets tighter relative to goals
                int timeLimit = 120 + (globalLevel * 5); // 120s to 370s
                int moveLimit = 0; // Unlimited moves
                
                // Time bonus threshold: must finish with at least 30% of time remaining
                int timeBonusThreshold = (int)(timeLimit * 0.3); 
                
                // Move efficiency threshold: scales with globalLevel complexity
                int moveEfficiency = 4 + (globalLevel * 2); // 6 moves to 104 moves

                levels.add(new LevelConfig(
                    s, l, globalLevel,
                    startingItems, null,
                    goal, timeLimit, moveLimit,
                    timeBonusThreshold, moveEfficiency,
                    difficulty
                ));
            }

            stages.add(new StageConfig(
                s, stageNames[s - 1], primaryFamily, levels,
                stageDescs[s - 1],
                textColors[s - 1], shadowColors[s - 1], backgrounds[s - 1]
            ));
        }
    }
}
