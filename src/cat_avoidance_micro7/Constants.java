package cat_avoidance_micro7;

import battlecode.common.Direction;

public class Constants {
    final static int INF = 1000000000;

    final static int DEBUG_BUGPATH = 0;
    static final boolean DEBUG_MODE = false;

    /**
     * Array containing all the possible movement directions.
     */
    static final Direction[] directions = {
            Direction.NORTH,
            Direction.NORTHEAST,
            Direction.EAST,
            Direction.SOUTHEAST,
            Direction.SOUTH,
            Direction.SOUTHWEST,
            Direction.WEST,
            Direction.NORTHWEST,
    };

    static final int MAX_POSSIBLE_KRATS = 5;
    // --- Krat building / separation ---
    static final int KRAT_EMERGENCY_ONLY_KRAT_HP = 250;
    static final int KRAT_EMERGENCY_CRITICAL_HP = 150;
    static final int KRAT_CONTRACT_TTL_ROUNDS = 35;
    static final int KRAT_MIN_SEPARATION_DIST_SQ = 64; // keep kings at least ~8 tiles apart
    static final int KRAT_BUILD_MIN_SEPARATION_DIST_SQ = 100; // stricter while choosing a new build spot

    static final int BITE_RADIUS_SQUARED = 2;
    static final int TIME_RUNNING_AWAY_FROM_CATS = 5;
    static final int TIME_CHASING_CATS_WITHOUT_SEEING = 5;
    
    static final int SECTOR_WIDTH = 5;
    static final int SECTOR_HEIGHT = 5;
    static final int SECTOR_FULLY_EXPLORED = (1 << (SECTOR_WIDTH * SECTOR_HEIGHT)) - 1;
    static final int[] SECTOR_OFF_MAP_X_MASKS = {
        0b0000000000000000000000000, // x = 0 (mapWidth % SECTOR_WIDTH == 0)
        0b0111101111011110111101111, // x = 1 (mapWidth % SECTOR_WIDTH == 1)
        0b0011100111001110011100111, // x = 2 (mapWidth % SECTOR_WIDTH == 2)
        0b0001100011000110001100011, // x = 3 (mapWidth % SECTOR_WIDTH == 3)
        0b0000100001000010000100001, // x = 4 (mapWidth % SECTOR_WIDTH == 4)
    };

    static final int[] SECTOR_OFF_MAP_Y_MASKS = {
        0b0000000000000000000000000, // y = 0 (mapHeight % SECTOR_HEIGHT == 0)
        0b0000011111111111111111111, // y = 1 (mapHeight % SECTOR_HEIGHT == 1)
        0b0000000000111111111111111, // y = 2 (mapHeight % SECTOR_HEIGHT == 2)
        0b0000000000000001111111111, // y = 3 (mapHeight % SECTOR_HEIGHT == 3)
        0b0000000000000000000011111, // y = 4 (mapHeight % SECTOR_HEIGHT == 4)
    };
    static final int EXPLORED_SECTOR_VAL = 31;

    static final int CHEESE_THRESHOLD_TO_DEPOSIT = 40;
    static final int NUM_ROUNDS_TO_IGNORE_CHEESE_MINE = 50;
    
    static final int FAR_TARGET_MIN_MOVES = 10;
    static final int MAX_DETOUR_EXTRA = 6;
    static final int MAX_MINE_MOVES = 12;
    static final int MIN_MINE_AGE = 35;

    static final int MINE_AGE_MULTIPLIER = 2;
    static final int DETOUR_MULTIPLIER = 10;
    static final int MINE_DISTANCE_MULTIPLIER = 1;

    static final double EWMA_ALPHA = 0.25;
    static final int LOW_STREAK_LIMIT = 6;

    // Reserve policy: only spawn if you can still afford 7 rats after the spawn
    static final int RESERVE_RATS = 5;

    // Bootstrap: ignore income gating early when you start with 2500
    static final int EARLY_ROUNDS = 24;
    static final int EARLY_BANK_THRESHOLD = 1900;

    // Define “low income”
    static final double LOW_INCOME_FRACTION = 0.15; // 15% of rat cost per round
    static final int NUM_ROUNDS_TO_GIVE_UP_EXPLORATION = 2000;

    // Combat squeaking / coordination hyperparameters (tune freely)
    static final int COMBAT_STATUS_SUPPORT_MAX_MOVES = 4; // support counted within this Chebyshev distance
    static final int COMBAT_CONTACT_USE_MAX_ANCHOR_MOVES = 2; // only treat focus as "local" within this range
    static final int COMBAT_CONTACT_FOCUS_DIR_TOLERANCE = 1; // octants
    static final int COMBAT_FOCUS_OVERRIDE_MIN_NEED = 4; // only override turning if ally is likely in trouble
    static final int COMBAT_CHEESE_MED = 6; // raw cheese threshold: more reticent above this
    static final int COMBAT_CHEESE_HIGH = 13; // very reticent above this
    static final int COMBAT_MINE_CONTEST_MIN_SUPPORT = 1; // additional committed allies needed to contest enemy mine when outnumbered
    static final int COMBAT_MINE_CONTEST_HARD_LOSE_GAP = 2; // if enemy-friend >= this, don't charge even at mine

    static final int COMBAT_DESPERATION_HP = 30;
    static final int COMBAT_DESPERATION_MAX_ENEMY_MOVES = 4;
    static final int COMBAT_DESPERATION_MIN_RAW_CHEESE = 15;
    static final int COMBAT_TRAP_MIN_CLUSTER_DIST_SQ = 5;
    static final int COMBAT_TRAP_MEMORY = 6;
    static final int COMBAT_TRAP_MEMORY_TTL = 80;
    // ------------------------------------------------------------------
    // Value-based trap scoring
    // ------------------------------------------------------------------
    static final int RAT_TRAP_COST = 20; // updated game version uses 30 (not 20)
    static final double TRAP_VALUE_MIN_SCORE = 2.5; // minimum net-value score to place a trap
    static final int TRAP_MOVE_THEN_TRAP_MAX_ENEMY_MOVES = 4; // only do move-then-trap when enemies are 3-4 moves away
    static final int TRAP_CHEESE_RESTICENCE_RAW = 18; // if carrying >= this much raw cheese, be more conservative away from mines
    static final int TRAP_RETREAT_HP = 35; // after trapping, retreat when below this HP or outnumbered
    static final int TRAP_DENY_HP = 30; // if below this and likely dying, value cheese-denial
    static final int TRAP_DENY_MIN_ENEMIES = 2;
    static final int TRAP_EXPECT_MAX_MOVES = 3; // enemies within this many moves contribute to expected trigger/damage
    static final double TRAP_KILL_PROB_FACTOR = 0.85; // scales kill probability when hp <= 50
    static final double TRAP_ENEMY_CHEESE_SWING_FACTOR = 0.55; // fraction of enemy carried cheese to count as swing value
    static final double TRAP_MULTI_ENEMY_BONUS = 1.5; // bonus for likely multi-hit triggers
    static final double TRAP_CHEESE_DENY_FACTOR = 0.55; // how much we value denying our carried cheese when likely dying
    static final double TRAP_NEAR_MINE_BONUS = 1.75; // objective bonus for trapping near mines
    static final double TRAP_COST_WEIGHT = 1.0;

    static final int CAT_TURNING_NUM_ROUNDS = 8;
    static final int TIME_TO_IGNORE_CATS = 50;
    static final int CAT_TRAP_STALE_NUM_ROUNDS = 100;
    static final int NUM_ROUNDS_UNTIL_CAT_CONSIDERED_DEAD = 100;

    // Balanced cat-chasing parameters
    static final int CAT_CHASE_RAW_CHEESE_MAX = 30; // do not chase if carrying >= this raw cheese
    static final int CAT_CHASE_MAX_MOVES = 10; // avoid long diversions
    static final int CAT_CHASE_MAX_MOVES_LATE = 6; // after cutoff, only chase if very nearby
    static final int CAT_CHASE_MAX_MOVES_WHILE_MINING = 4;
    static final int CAT_CHASE_ROUND_CUTOFF = 900; // after this, cat chasing de-prioritized
    static final int CAT_CHASE_FRACTION_MASK = 3; // 0 disables throttling; 3 => ~1/4 chase

        static final double MAX_CHEESE_FOR_ATTACK_MULTIPLIER = 0.05;
}