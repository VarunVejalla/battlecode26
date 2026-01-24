package dirt_trapping_squeak_gpt14;

import battlecode.common.Direction;

public class Constants {
    final static int INF = 1000000000;

    final static int DEBUG_BUGPATH = 0;
    static final boolean DEBUG_MODE = true;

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
    static final int BITE_RADIUS_SQUARED = 2;
    static final int TIME_RUNNING_AWAY_FROM_CATS = 5;

    static final int CODE_BITS = 7;
    static final int A_CODE = 9;
    static final int B_CODE = 107;
    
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

    static final int CHEESE_THRESHOLD_TO_DEPOSIT = 40;
    static final int NUM_ROUNDS_TO_IGNORE_CHEESE_MINE = 50;
    
    static final int FAR_TARGET_MIN_MOVES = 10;
    static final int MAX_DETOUR_EXTRA = 6;
    static final int MAX_MINE_MOVES = 12;
    static final int MIN_MINE_AGE = 35;

// Mine re-check policy: revisit recently contested mines more often.
static final int MIN_MINE_AGE_CONTESTED = 12;          // rounds between check-ins for recently contested mines
static final int MINE_CONTESTED_RECENT_WINDOW = 40;    // if enemy seen near mine within this window, treat as contested
static final int MINE_CONTROL_RADIUS_SQ = 20;          // local control estimate radius around mine center (vision-sized)

// Post-control trap policy near mines (low frequency, cheap, objective-aware).
static final int POST_MINE_TRAP_RECENT_WINDOW = 25;    // only place if mine was contested recently
static final int POST_MINE_TRAP_COOLDOWN = 35;         // per-brat cooldown
static final int POST_MINE_TRAP_MIN_ALL_CHEESE = 120;  // don't spend small banks on traps

    static final int MINE_AGE_MULTIPLIER = 2;
    static final int DETOUR_MULTIPLIER = 10;
    static final int MINE_DISTANCE_MULTIPLIER = 1;

    static final double EWMA_ALPHA = 0.25;
    static final int LOW_STREAK_LIMIT = 6;

    // Reserve policy: only spawn if you can still afford 7 rats after the spawn
    static final int RESERVE_RATS = 5;

    // Bootstrap: ignore income gating early when you start with 2500
    static final int EARLY_ROUNDS = 20;
    static final int EARLY_BANK_THRESHOLD = 1900;

    // Define “low income”
    static final double LOW_INCOME_FRACTION = 0.15; // 15% of rat cost per round
    

    // ------------------------------------------------------------
    // Combat squeaking hyperparameters (tune aggressively)
    // ------------------------------------------------------------
    // When frontline sends CONTACT.
    static final int COMBAT_CONTACT_MIN_NEED_TO_SEND = 3; // 0..7
    // When responders consider assisting.
    static final int COMBAT_MIN_NEED_TO_ASSIST = 3; // 0..7
    static final int COMBAT_MAX_ASSIST_MOVES = 5; // cap detours to avoid chain-pushing
    static final int COMBAT_ASSIST_TTL_ROUNDS = 6; // how long a contact stays actionable

    // Strafe / hold thresholds.
    static final int COMBAT_STRAFE_MIN_NEED = 5; // if >= and no support, give ground
    static final int COMBAT_STRAFE_MIN_ACK_HP_BUCKETS = 3; // legacy; still counted inside COMBAT_STRAFE_MIN_SUPPORT_HP_BUCKETS
    // PING/ACK support integration.
    static final int COMBAT_PING_SUPPORT_MAX_MOVES = 6; // count PINGs within this many moves
    static final int COMBAT_HOLD_MIN_PING_SUPPORT = 2; // if at least this many nearby pings, holding is allowed
    static final int COMBAT_STRAFE_MIN_PING_SUPPORT = 1; // if at least this many nearby pings, do not strafe by default
    static final int COMBAT_STRAFE_MIN_SUPPORT_HP_BUCKETS = 6; // combined (ACK hp + PING hp) threshold

    // When we have meaningful local backup (via ACK/PING), we should be willing to
    // *advance* rather than hold. This addresses the common failure mode where
    // bots "hold" while enemies build up at chokepoints.
    static final int COMBAT_PUSH_MIN_PING_SUPPORT = 2;
    static final int COMBAT_PUSH_MIN_SUPPORT_HP_BUCKETS = 7;

    // Micro is extremely local (adjacent attacks). We should not over-prioritize
    // targets that are 2+ moves away; instead, we want to take space when backed up.
    static final int COMBAT_MAX_TARGET_MOVES_TO_CHASE = 1;
    static final double COMBAT_PING_SUPPORT_UNIT_WEIGHT = 0.6; // extra friendlyPower per ping
    static final double COMBAT_PING_SUPPORT_HP_WEIGHT = 0.3;   // extra friendlyPower per 10 hp-buckets sum

    // Mining state split (coarse): "active miner" is the one on/near the mine center.
    static final int COMBAT_MINING_ACTIVE_RADIUS_SQ = 1;

    // Melee danger proxy: if any enemy can plausibly become adjacent soon.
    static final int COMBAT_MELEE_DANGER_DIST_SQ = 5;

    // Focus-fire tuning (CONTACT provides enemyId & 7).
    static final int COMBAT_FOCUS_MATCH_BONUS = 30; // subtract from score when ID hash matches
    static final int COMBAT_FOCUS_NONMATCH_PENALTY = 10; // add when it doesn't

    // CONTACT focus-anchor behavior: if an ally CONTACT indicates an immediate melee threat nearby,
    // we will preferentially re-orient toward the anchor instead of chasing farther distractions.
    static final int COMBAT_FOCUS_ANCHOR_MAX_MOVES = 2;
    static final int COMBAT_FOCUS_DISENGAGE_MIN_TARGET_MOVES = 2;

    // Responder gating.
    static final int COMBAT_MAX_CHEESE_TO_RESPOND = 10; // do not respond if carrying lots of cheese

    // Prevent dogpiling: only respond to CONTACT if local support is insufficient.
    static final int COMBAT_RESPOND_URGENT_NEED = 6;
    static final int COMBAT_RESPOND_THIN_MIN_MOVES = 3;
    static final int COMBAT_RESPOND_THIN_MASK = 3; // (x & 3)==0 => ~1/4 responders at moderate distance

    // Trap usage when being pushed.
    static final int TRAP_RETREAT_MIN_ALL_CHEESE = 20;

    // Need scoring.
    static final double COMBAT_HP_WEIGHT = 0.75;       // contribution of other units' HP
    static final double COMBAT_SELF_HP_WEIGHT = 1.25;  // contribution of our own HP
    static final double COMBAT_NEED_SCALE = 2.0;       // maps power gap -> need bucket
    static final double COMBAT_NEED_BIAS = 2.0;        // baseline offset
    static final double COMBAT_CHEESE_SLOW_PENALTY = 0.5;
    static final int COMBAT_OBJECTIVE_BONUS_NEED = 1;
    static final int COMBAT_OBJECTIVE_RADIUS_SQ = 10;

    // Economy-aware CONTACT (miners/depositors): still call for help at objectives.
    static final int COMBAT_CONTACT_MIN_NEED_ECON = 1; // 0..7, used when mining/depositing near objective

    // Cheese reticence: require higher need to respond when carrying cheese.
    // Effective min-need = COMBAT_MIN_NEED_TO_ASSIST + (rawCheese / COMBAT_CHEESE_NEED_PENALTY_PER_X)
    static final int COMBAT_CHEESE_NEED_PENALTY_PER_X = 10;

    // When in MINING/DEPOSITING and enemies are nearby, take a cautious step (avoid spinning).
    static final int COMBAT_ECON_THREAT_DIST_SQ = 25; // engage caution if enemy within this range

    // Strafing preference weighting toward friendly/krat anchor.
    static final int COMBAT_STRAFE_ANCHOR_WEIGHT = 3;

    // Contextual push gating: even with support, do not charge when heavily losing.
    static final int COMBAT_PUSH_MAX_NEED_NONMELEE = 4; // allow gentle pressure if not in melee danger
    static final int COMBAT_PUSH_MAX_NEED_MELEE = 2;    // require strong advantage to step into adjacency risk
    static final int COMBAT_PUSH_STRONG_SUPPORT_UNITS = 3; // if >=, allow slightly higher need
    static final int COMBAT_PUSH_STRONG_SUPPORT_HP_BUCKETS = 12;

    // Facing lock to avoid ratnap: if a dangerous enemy is adjacent, do not turn away.
    static final int COMBAT_FACE_LOCK_DIST_SQ = 2; // adjacency-ish (includes diagonals)

// ------------------------------------------------------------
// Economy-combat interaction (cheese discipline)
// ------------------------------------------------------------
// If carrying at least this much cheese, avoid committing to fights unless it's immediate self-defense
// or a high-value objective defense. This helps maintain deposit throughput.
static final int COMBAT_ECON_RETICENT_CHEESE = 12;
// If carrying this much cheese, do not advance into non-adjacent fights under any circumstances.
static final int COMBAT_ECON_PANIC_CHEESE = 25;
// When reticent, only advance if the target is within this many moves (adjacent-only combat => usually 1).
static final int COMBAT_ECON_MAX_ADVANCE_MOVES = 1;
// If we successfully attack while reticent and adjacent threats remain, prefer a kite step.
static final boolean COMBAT_ECON_KITE_AFTER_ATTACK = true;
}
