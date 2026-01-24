package dirt_trapping_squeak_gpt14;

import battlecode.common.*;

/**
 * Local, conservative combat coordination via squeaks.
 *
 * Two message types:
 *  - CONTACT: frontline reports "enemies here" with a coarse needHelp score.
 *  - ACK: responder reports "I am coming" with ETA + own HP bucket.
 *
 * Design constraints:
 *  - Short-range only (caps detours).
 *  - Never overrides DEPOSITING / RETURNING_WITH_INFO.
 *  - Bytecode-light: single squeak-read pass per turn; no global state machines.
 */
public class CombatSqueaking {
    private final RobotController rc;
    private final Brat brat;

    private final int allyCode;
    private final int enemyCode;

    // Frontline view (last-round).
    private int recentAckCount = 0;
    private int recentAckHpSumBuckets = 0;

    // Constant local support view from PINGs (last-round).

    // Cache needHelp per round to avoid repeated expensive computations.
    private int cachedNeed = -1;
    private int cachedNeedRound = -1;

    private int recentPingSupportCount = 0;
    private int recentPingHpSumBuckets = 0;

    // Focus-fire hint derived from nearby allied CONTACT (last-round).
    // If non-negative, allies reported a specific enemy hash to focus.
    private int recentFocusHash = -1;
    private MapLocation recentFocusAnchor = null;

    // Extra CONTACT metadata for "turn toward unseen adjacent enemy" behavior.
    private int recentFocusEnemyDirCode = 0;       // 0..7, from anchor to enemy
    private int recentFocusEnemyDistBucket = 3;
    private int recentFocusEnemyCarryingCheese = 0;

    // Responder state.
    private MapLocation assistTarget = null;
    private int assistUntilRound = -1;

    public CombatSqueaking(Brat brat) {
        this.brat = brat;
        this.rc = brat.rc;
        this.allyCode = (rc.getTeam() == Team.A) ? Constants.A_CODE : Constants.B_CODE;
        this.enemyCode = (rc.getTeam() == Team.A) ? Constants.B_CODE : Constants.A_CODE;
    }

    /** Call once per turn after updateNearbyRobots(). */

public void onTurnUpdate() throws GameActionException {
    recentAckCount = 0;
    recentAckHpSumBuckets = 0;
    recentPingSupportCount = 0;
    recentPingHpSumBuckets = 0;
    recentFocusHash = -1;
    recentFocusAnchor = null;
    recentFocusEnemyDirCode = 0;
    recentFocusEnemyDistBucket = 3;

    MapLocation bestContactLoc = null;
    int bestContactScore = Integer.MIN_VALUE;
    int bestContactDist = Integer.MAX_VALUE;

    final int now = rc.getRoundNum();
    final boolean canRespond = canRespondToContacts();

    Message[] msgs = rc.readSqueaks(now - 1);
    for (Message m : msgs) {
        int raw = m.getBytes();

        // Ignore enemy squeaks for now (combat logic anchored on visible info).
        if ((raw & enemyCode) == enemyCode) continue;
        if ((raw & allyCode) != allyCode) continue;

        int msg = brat.squeakingComms.removeSqueakCode(raw);
        int type = brat.squeakingComms.getSqueakType(msg);

        if (type == SqueakingComms.COMBAT_ACK_MESSAGE_TYPE) {
            // ACK layout:
            // [type|moveDir(3)|eta(2)|hp(4)|cheese(2)|commit(1)|focus(3)|choke(2)|reserved(5)]
            int hpBucket = brat.squeakingComms.extractMessage(
                    msg,
                    SqueakingComms.MESSAGE_TYPE_NUM_BITS + 3 + 2,
                    4
            );
            recentAckCount++;
            recentAckHpSumBuckets += hpBucket;
            continue;
        }

        if (type == SqueakingComms.COMBAT_PING_MESSAGE_TYPE) {
            // PING layout: [type|hp(4)|cheese(2)|flags(2)]
            MapLocation senderLoc = m.getSource();
            if (senderLoc == null) continue;

            int dist = Util.minMovesToReach(brat.myLoc, senderLoc);
            if (dist > Constants.COMBAT_PING_SUPPORT_MAX_MOVES) continue;

            int hpBucket = brat.squeakingComms.extractMessage(
                    msg,
                    SqueakingComms.MESSAGE_TYPE_NUM_BITS,
                    4
            );
            recentPingSupportCount++;
            recentPingHpSumBuckets += hpBucket;
            continue;
        }

        if (type != SqueakingComms.COMBAT_CONTACT_MESSAGE_TYPE) continue;

        MapLocation senderLoc = m.getSource();
        if (senderLoc == null) continue;

        // CONTACT layout:
        // [type|focus(3)|dir(3)|distB(2)|need(3)|enemyCntB(2)|friendlyCntB(2)|mineState(2)
        //  |minerActive(1)|senderCheeseHigh(1)|cap(2)|focusEnemyCarrying(1)]
        final int base = SqueakingComms.MESSAGE_TYPE_NUM_BITS;

        int focusHash = brat.squeakingComms.extractMessage(msg, base, 3);
        int enemyDirCode = brat.squeakingComms.extractMessage(msg, base + 3, 3);
        int enemyDistB = brat.squeakingComms.extractMessage(msg, base + 3 + 3, 2);
        int need = brat.squeakingComms.extractMessage(msg, base + 3 + 3 + 2, 3);
        int enemyCntB = brat.squeakingComms.extractMessage(msg, base + 3 + 3 + 2 + 3, 2);
        int friendlyCntB = brat.squeakingComms.extractMessage(msg, base + 3 + 3 + 2 + 3 + 2, 2);
        int mineState = brat.squeakingComms.extractMessage(msg, base + 3 + 3 + 2 + 3 + 2 + 2, 2);
        int minerActive = brat.squeakingComms.extractMessage(msg, base + 3 + 3 + 2 + 3 + 2 + 2 + 2, 1);
        int senderCheeseHigh = brat.squeakingComms.extractMessage(msg, base + 3 + 3 + 2 + 3 + 2 + 2 + 2 + 1, 1);
        int responderCap = brat.squeakingComms.extractMessage(msg, base + 3 + 3 + 2 + 3 + 2 + 2 + 2 + 1 + 1, 2);
        int focusEnemyCarrying = brat.squeakingComms.extractMessage(msg, base + 3 + 3 + 2 + 3 + 2 + 2 + 2 + 1 + 1 + 2, 1);

        // Record a nearby focus hint even if we cannot respond (e.g., already engaged).
        if (recentFocusHash < 0) {
            recentFocusHash = focusHash;
            recentFocusAnchor = senderLoc;
            recentFocusEnemyDirCode = enemyDirCode;
            recentFocusEnemyDistBucket = enemyDistB;

            // These member vars must exist in the class:
            // recentMineState = mineState;
            // recentResponderCap = responderCap;
            recentFocusEnemyCarryingCheese = focusEnemyCarrying;
            // recentSenderCheeseHigh = senderCheeseHigh;
        }

        if (!canRespond) continue;
        if (brat.enemies > 0) continue; // do not respond while already engaged locally

        int dist = Util.minMovesToReach(brat.myLoc, senderLoc);
        if (dist > Constants.COMBAT_MAX_ASSIST_MOVES) continue;

        int minNeed = effectiveAssistNeedThreshold(mineState, focusEnemyCarrying);
        if (need < minNeed) continue;

        // Local geometry throttle: if we are jammed ourselves, extra responders are rarely useful.
        if (dist > 1 && need < Constants.COMBAT_RESPOND_URGENT_NEED) {
            int freeAdj = countFreeCardinalAdj();
            if (freeAdj <= 1 && mineState != 3) continue;
        }

        // Deterministic responder cap: each robot self-selects into one of 4 buckets.
        // Non-urgent assists respect cap. Urgent assists ignore cap.
        if (need < Constants.COMBAT_RESPOND_URGENT_NEED) {
            int cap = responderCap;

            // Bias higher-value collapses slightly.
            if (mineState == 3 && cap < 3) cap++;
            if (focusEnemyCarrying == 1 && cap < 3) cap++;

            if (cap == 0) continue;

            int ticket = (rc.getID()
                    ^ (senderLoc.x * 31 + senderLoc.y * 17)
                    ^ (focusHash * 13)
                    ^ now) & 3;
            if (ticket >= cap) continue;
        }

        // Additional thinning for moderate-distance, non-urgent assists.
        if (need < Constants.COMBAT_RESPOND_URGENT_NEED
                && dist >= Constants.COMBAT_RESPOND_THIN_MIN_MOVES) {
            int h = rc.getID() + senderLoc.x * 7 + senderLoc.y * 13;
            if ((h & Constants.COMBAT_RESPOND_THIN_MASK) != 0) continue;
        }

        int score = need * 8 - dist * 2;
        if (mineState == 3) score += 6;
        else if (mineState == 2) score += 3;
        if (focusEnemyCarrying == 1) score += 3;
        if (senderCheeseHigh == 1) score += 1;

        // Prefer higher score, then closer.
        if (score > bestContactScore || (score == bestContactScore && dist < bestContactDist)) {
            bestContactScore = score;
            bestContactDist = dist;
            bestContactLoc = senderLoc;
        }
    }

    // Update assist target TTL.
    if (bestContactLoc != null) {
        assistTarget = bestContactLoc;
        // assistMinNeed = bestContactNeed;
        assistUntilRound = now + Constants.COMBAT_ASSIST_TTL_ROUNDS;
    } else if (assistTarget != null && now > assistUntilRound) {
        assistTarget = null;
        assistUntilRound = -1;
        // assistMinNeed = 0;
    }

    // Best-effort send (at most one squeak per turn).
    if (shouldSendContact()) {
        sendContactBestEffort();
    } else if (shouldSendAck()) {
        sendAckBestEffort();
    } else if (shouldSendPing()) {
        sendPingBestEffort();
    }
}


    public MapLocation getAssistTarget() {
        if (assistTarget == null) return null;
        if (rc.getRoundNum() > assistUntilRound) return null;
        return assistTarget;
    }

    public int getRecentAckCount() { return recentAckCount; }
    public int getRecentAckHpSumBuckets() { return recentAckHpSumBuckets; }
    public int getRecentPingSupportCount() { return recentPingSupportCount; }
    public int getRecentPingHpSumBuckets() { return recentPingHpSumBuckets; }

    public int getRecentFocusHash() { return recentFocusHash; }
    public MapLocation getRecentFocusAnchor() { return recentFocusAnchor; }

    public int getRecentFocusEnemyDirCode() { return recentFocusEnemyDirCode; }
    public int getRecentFocusEnemyDistBucket() { return recentFocusEnemyDistBucket; }

    /**
     * Best-effort prediction of a focus enemy location based on the most recent CONTACT.
     * This is intentionally coarse and only used for "turn to see/attack an unseen adjacent threat".
     */
    public MapLocation getPredictedFocusEnemyLocation() {
        if (recentFocusHash < 0 || recentFocusAnchor == null) return null;
        Direction d = Util.intToDirection(recentFocusEnemyDirCode);
        if (d == null || d == Direction.CENTER) return null;
        // CONTACT dist bucket is from sender; only trust "adjacent" bucket for location prediction.
        if (recentFocusEnemyDistBucket != 0) return null;
        return recentFocusAnchor.add(d);
    }

    public boolean isMiningActiveNow() {
        return isMiningActive();
    }

    /** Hold when we are losing but we have at least one ACK. */
    public boolean shouldHoldLine() {
        if (brat.enemies <= 0) return false;
        int need = computeNeedHelp();
        // Holding is expensive in an adjacent-only combat model: if we hold too much,
        // enemies accumulate and we give up space (often around mines/chokes).
        // Only hold in genuinely dangerous melee situations where we are losing,
        // but have support present so a full retreat is unnecessary.
        if (!brat.combat.isMeleeDangerSoon()) return false;
        return (need >= Constants.COMBAT_STRAFE_MIN_NEED)
                && (recentAckCount > 0 || recentPingSupportCount >= Constants.COMBAT_HOLD_MIN_PING_SUPPORT);
    }

    /**
     * When we have enough local backup, we should take space rather than holding.
     * This is the complement to shouldHoldLine/shouldStrafeBack and is used to
     * encourage forward pressure in local fights.
     */
    /**
 * Push forward to take space (and create adjacency) when the fight context supports it.
 * This should be local and objective-aware: enemy-held mines are worth contesting.
 */
public boolean shouldPushForward() {
    if (brat.enemies <= 0) return false;

    // If we are in hard strafe mode, do not push.
    if (shouldStrafeBack()) return false;

    int myCheese = brat.rc.getRawCheese();
    boolean depositing = (brat.mode == Mode.DEPOSITING) || (myCheese >= Constants.CHEESE_THRESHOLD_TO_DEPOSIT);
    boolean panicCheese = myCheese >= Constants.COMBAT_ECON_PANIC_CHEESE;
    boolean reticentCheese = myCheese >= Constants.COMBAT_ECON_RETICENT_CHEESE;

    int need = computeNeedHelp(); // cached per round
    boolean meleeDanger = brat.combat.isMeleeDangerSoon();

    int supportUnits = recentAckCount + recentPingSupportCount;
    int supportHp = recentAckHpSumBuckets + recentPingHpSumBuckets;

    boolean hasSupport = (supportUnits >= Constants.COMBAT_PUSH_MIN_PING_SUPPORT)
            || (supportHp >= Constants.COMBAT_PUSH_MIN_SUPPORT_HP_BUCKETS);

    boolean strongSupport = (supportUnits >= Constants.COMBAT_PUSH_STRONG_SUPPORT_UNITS)
            || (supportHp >= Constants.COMBAT_PUSH_STRONG_SUPPORT_HP_BUCKETS);

    int mineState = computeMineState();

    // Cheese discipline: do not have depositors / panic carriers lead pushes.
    if (panicCheese || depositing) return false;

    // Reticent carriers only push for high-value objectives with meaningful backing.
    if (reticentCheese && mineState != 3 && !strongSupport) return false;

    // Local parity heuristic: in adjacent-only fights, taking 2v2 parity is often correct,
    // especially at enemy-held mines (even if we haven't heard support pings yet).
    boolean parityLocal = (1 + brat.friendlies) >= brat.enemies;


// If we are explicitly targeting a cheese mine, we must not stutter-step in simple parity fights.
// When only one enemy is in sight (common "lone miner/defender"), commit to create adjacency.
boolean objectiveMinePush = (brat.targetLocationType == LocationType.CHEESE_MINE)
        && (brat.enemies <= 1)
        && parityLocal
        && !depositing
        && !panicCheese;

if (objectiveMinePush && !meleeDanger) {
    // Require that the enemy is not far; ignore long-range noise.
    int bestDist = 999;
    for (int i = 0; i < brat.enemies; i++) {
        RobotInfo e = brat.nearbyEnemies[i];
        if (e == null) break;
        if (e.getType() != UnitType.BABY_RAT) continue;
        int d = Util.minMovesToReach(brat.myLoc, e.getLocation());
        if (d < bestDist) bestDist = d;
    }
    if (bestDist <= 2) {
        return need <= Constants.COMBAT_PUSH_MAX_NEED_NONMELEE + 1;
    }
}

    int maxNeed = meleeDanger ? Constants.COMBAT_PUSH_MAX_NEED_MELEE : Constants.COMBAT_PUSH_MAX_NEED_NONMELEE;

    // Objective / bounty bonuses.
    if (mineState == 3) maxNeed += 1;     // enemy-controlled mine -> slightly more willing to commit
    if (recentFocusEnemyCarryingCheese == 1) maxNeed += 1; // collapse on cheese carrier

    if (strongSupport) maxNeed += 1;

    if (hasSupport) {
        return need <= maxNeed;
    }

    // No explicit support heard: still allow controlled commitment at enemy mines when parityLocal.
    if (mineState == 3 && parityLocal && !meleeDanger) {
        return need <= Constants.COMBAT_PUSH_MAX_NEED_NONMELEE;
    }

    return false;
}

    /** Strafe back when we are losing and meaningful support is not coming. */
        public int getNeedHelp() { return computeNeedHelp(); }

public boolean shouldStrafeBack() {
        if (brat.enemies <= 0) return false;
        int need = computeNeedHelp();
        if (need < Constants.COMBAT_STRAFE_MIN_NEED) return false;
        // Do not do hard retreats without melee danger; use it only when we could get hit soon.
        if (!brat.combat.isMeleeDangerSoon()) return false;

        // Support is considered "coming" if we have ACKs or enough nearby PING support.
        if (recentAckCount == 0 && recentPingSupportCount < Constants.COMBAT_STRAFE_MIN_PING_SUPPORT) return true;

        int supportHp = recentAckHpSumBuckets + recentPingHpSumBuckets;
        return supportHp < Constants.COMBAT_STRAFE_MIN_SUPPORT_HP_BUCKETS;
    }

    // ------------------------------------------------------------
    // Send logic
    // ------------------------------------------------------------

    private boolean shouldSendContact() {
        if (brat.squeakedThisTurn) return false;
        // Combat squeaks must yield to higher-priority assignment/info comms.
        // Otherwise constant squeaking can starve the "go to krat / assignment" pipeline and cause clustering.
        if (brat.mode == Mode.WAITING_FOR_ASSIGNMENT) return false;
        if (brat.mode == Mode.RETURNING_WITH_INFO) return false;
// Depositing units still need to call for help if threatened; however they should not spam
// low-importance combat pings that starve comms.
if (brat.mode == Mode.DEPOSITING && brat.enemies <= 0) return false;
        if (brat.enemies <= 0) return false;

        int need = computeNeedHelp();

        // When mining/depositing at an mineState, still call for help with a lower threshold.
        if ((brat.mode == Mode.MINING || brat.mode == Mode.DEPOSITING) && isAtValuableObjective()) {
            return true;// always call for help when enemies present at an mineState while mining/depositing
        }
        return need >= Constants.COMBAT_CONTACT_MIN_NEED_TO_SEND;
    }

    private boolean shouldSendAck() {
        if (brat.squeakedThisTurn) return false;
        // Yield to assignment/info comms.
        if (brat.mode == Mode.WAITING_FOR_ASSIGNMENT) return false;
        if (brat.mode == Mode.RETURNING_WITH_INFO) return false;
// Depositing units still need to call for help if threatened; however they should not spam
// low-importance combat pings that starve comms.
if (brat.mode == Mode.DEPOSITING && brat.enemies <= 0) return false;
        if (!canRespondToContacts()) return false;
        return getAssistTarget() != null;
    }

    private void sendContactBestEffort() throws GameActionException {
        int need = computeNeedHelp();
        // Buckets for local context (small vision -> must be coarse).
        int enemyCntB = bucketCount(brat.enemies);
        int friendlyCntB = bucketCount(brat.friendlies);
        int mineState = computeMineState();
        int minerActive = isMiningActive() ? 1 : 0;
        int senderCheeseHigh = computeSenderCheeseHigh();

        // Focus enemy: pick an actionable enemy for focus-fire.
        RobotInfo focus = chooseFocusEnemy();
        int focusHash = (focus == null) ? 0 : (focus.getID() & 7);
        Direction dir = (focus == null) ? computeEnemyCentroidDir() : brat.myLoc.directionTo(focus.getLocation());
        int dirCode = Util.directionToInt(dir);
        int distB = (focus == null) ? 3 : bucketDistToSender(brat.myLoc.distanceSquaredTo(focus.getLocation()));

        int focusEnemyCarrying = (focus != null && focus.cheeseAmount > 0) ? 1 : 0;

        int responderCap = computeResponderCap(need, enemyCntB, friendlyCntB, mineState, minerActive, focusEnemyCarrying);

        brat.squeakingComms.sendCombatContact(
                focusHash,
                dirCode,
                distB,
                need,
                enemyCntB,
                friendlyCntB,
                mineState,
                minerActive,
                senderCheeseHigh,
                responderCap,
                focusEnemyCarrying
        );
    }

    private void sendAckBestEffort() throws GameActionException {
        MapLocation tgt = getAssistTarget();
        if (tgt == null) return;
        int dist = Util.minMovesToReach(brat.myLoc, tgt);
        int etaBucket = bucketEta(dist);
        int hpBucket = bucketHp(rc.getHealth());
        int cheeseB = bucketCheese(rc.getRawCheese());

        int senderCheeseHigh = computeSenderCheeseHigh();
        int commit = 1;
        int focus = (recentFocusHash < 0) ? 0 : (recentFocusHash & 7);
        int chokeB = bucketChoke();

        Direction moveDir = brat.myLoc.directionTo(tgt);
        int moveDirCode = Util.directionToInt(moveDir);
        brat.squeakingComms.sendCombatAck(moveDirCode, etaBucket, hpBucket, cheeseB, commit, focus, chokeB);
    }

    private boolean shouldSendPing() {
        if (brat.squeakedThisTurn) return false;
        // Do not starve assignment / info squeaks.
        if (brat.mode == Mode.WAITING_FOR_ASSIGNMENT) return false;
        if (brat.mode == Mode.RETURNING_WITH_INFO) return false;
// Depositing units still need to call for help if threatened; however they should not spam
// low-importance combat pings that starve comms.
if (brat.mode == Mode.DEPOSITING && brat.enemies <= 0) return false;
        // User is fine with constant squeaking; keep it cheap.
        return true;
    }

    private void sendPingBestEffort() throws GameActionException {
        int hpBucket = bucketHp(rc.getHealth());
        int cheeseBucket = bucketCheese(rc.getRawCheese());
        int flags = 0;
        if (brat.enemies > 0) flags |= 1;
        if (isMiningActive()) flags |= 2;
        brat.squeakingComms.sendCombatPing(hpBucket, cheeseBucket, flags);
    }

    // ------------------------------------------------------------
    // Bucketing helpers for message payload
    // ------------------------------------------------------------

    private int bucketCount(int n) {
        if (n <= 1) return 0;
        if (n == 2) return 1;
        if (n <= 4) return 2;
        return 3;
    }

    private int bucketCheese(int rawCheese) {
        if (rawCheese <= 0) return 0;
        if (rawCheese <= 5) return 1;
        if (rawCheese <= 12) return 2;
        return 3;
    }

    private int bucketDistToSender(int distSq) {
        if (distSq <= 2) return 0;
        if (distSq <= 10) return 1;
        if (distSq <= 25) return 2;
        return 3;
    }

    private int computeResponderCap(int need, int enemyCntB, int friendlyCntB, int mineState, int minerActive, int focusEnemyCarrying) {
        // Very conservative: cap 0 when winning; increase with need.
        int cap;
        if (need <= 1) cap = 0;
        else if (need <= 3) cap = 1;
        else if (need <= 5) cap = 2;
        else cap = 3;

        // At mineStates (especially while minerActive), allow a bit more help.
        if (mineState != 0 && minerActive == 1 && cap < 3) cap++;

        // Enemy-controlled mines are high value: allow more responders.
        if (mineState == 3 && cap < 3) cap++;

        // If the focus enemy is carrying cheese, a fast collapse is often worth it.
        if (focusEnemyCarrying == 1 && cap < 3) cap++;



        // If we already have more friendlies than enemies (bucketed), reduce cap.
        if (friendlyCntB > enemyCntB && cap > 0) cap--;
        if (cap < 0) cap = 0;
        if (cap > 3) cap = 3;
        return cap;
    }

    /**
 * Coarse mine control state around our current target cheese mine.
 * 0: none/unknown (not near a mine)
 * 1: ours
 * 2: contested
 * 3: enemy controls
 *
 * This is intentionally local and cheap; it is used to bias commitment
 * and to make allies more willing to contest enemy-held mines.
 */
private int computeMineState() {
    MapLocation mine = brat.targetCheeseMine;
    if (mine == null) return 0;
    if (brat.myLoc.distanceSquaredTo(mine) > Constants.COMBAT_OBJECTIVE_RADIUS_SQ) return 0;

    int f = 0, e = 0;

    for (int i = 0; ; i++) {
        RobotInfo ri = brat.nearbyFriendlies[i];
        if (ri == null) break;
        if (ri.getLocation().distanceSquaredTo(mine) <= Constants.COMBAT_OBJECTIVE_RADIUS_SQ) f++;
    }
    for (int i = 0; ; i++) {
        RobotInfo ri = brat.nearbyEnemies[i];
        if (ri == null) break;
        if (ri.getLocation().distanceSquaredTo(mine) <= Constants.COMBAT_OBJECTIVE_RADIUS_SQ) e++;
    }

    // Treat self as a friendly "present" near the mine.
    if (brat.myLoc.distanceSquaredTo(mine) <= Constants.COMBAT_OBJECTIVE_RADIUS_SQ) f++;

    if (f >= e + 1) return 1; // ours
    if (e >= f + 1) return 3; // enemy controls
    return 2; // contested / parity
}

private int computeSenderCheeseHigh() throws GameActionException {
    return (brat.rc.getRawCheese() >= Constants.COMBAT_ECON_RETICENT_CHEESE) ? 1 : 0;
}



    private int bucketChoke() throws GameActionException {
        // Local geometry hint based on passable adjacent tiles.
        int pass = 0;
        for (Direction d : Direction.allDirections()) {
            if (d == Direction.CENTER) continue;
            MapLocation n = brat.myLoc.add(d);
            if (!rc.onTheMap(n)) continue;
            // Very cheap; isEmptyPassable already encodes occupancy/walls.
            if (brat.isEmptyPassable(n)) pass++;
        }
        if (pass >= 6) return 0;
        if (pass >= 4) return 1;
        if (pass >= 2) return 2;
        return 3;
    }

    private boolean canRespondToContacts() {
        // Do not disrupt economy / info running.
        if (brat.mode == Mode.DEPOSITING || brat.mode == Mode.RETURNING_WITH_INFO) return false;
        // Only block the *active* miner from chasing; mine-adjacent support units may assist.
        if (brat.mode == Mode.MINING && isMiningActive()) return false;
        // Carrying lots of cheese => slow; do not respond.
        if (rc.getRawCheese() >= Constants.COMBAT_MAX_CHEESE_TO_RESPOND) return false;
        return true;
    }

    private boolean isMiningActive() {
        // Heuristic: in MINING mode and standing at (or adjacent to) the mine center.
        if (brat.mode != Mode.MINING) return false;
        if (brat.targetCheeseMine == null) return false;
        return brat.myLoc.distanceSquaredTo(brat.targetCheeseMine) <= Constants.COMBAT_MINING_ACTIVE_RADIUS_SQ;
    }

    private int effectiveAssistNeedThreshold(int mineState, int focusEnemyCarrying) {
    int minNeed = Constants.COMBAT_MIN_NEED_TO_ASSIST;

    // Economy discipline: carrying cheese makes us more reticent to join fights.
    int cheese = rc.getRawCheese();
    if (cheese > 0) {
        minNeed += (cheese / Constants.COMBAT_CHEESE_NEED_PENALTY_PER_X);
    }
    if (brat.mode == Mode.DEPOSITING || cheese >= Constants.CHEESE_THRESHOLD_TO_DEPOSIT) {
        minNeed += 2;
    }
    if (cheese >= Constants.COMBAT_ECON_PANIC_CHEESE) {
        minNeed += 2;
    }

    // High-value objectives reduce the bar for responding (especially for non-carriers).
    if (mineState == 3 && cheese <= Constants.COMBAT_MAX_CHEESE_TO_RESPOND) {
        minNeed -= 1;
    }
    if (focusEnemyCarrying == 1 && cheese <= Constants.COMBAT_MAX_CHEESE_TO_RESPOND) {
        minNeed -= 1;
    }

    if (minNeed < 0) minNeed = 0;
    if (minNeed > 7) minNeed = 7;
    return minNeed;
}



    // ------------------------------------------------------------
    // Need / mineState heuristics
    // ------------------------------------------------------------

    private int computeNeedHelp() {
        int round = rc.getRoundNum();
        if (cachedNeedRound == round && cachedNeed >= 0) return cachedNeed;

        double friendlyPower = 0.0;
        for (int i = 0; i < brat.friendlies; i++) {
            RobotInfo f = brat.nearbyFriendlies[i];
            if (f == null) break;
            if (f.getType() != UnitType.BABY_RAT) continue;
            friendlyPower += 1.0 + (f.getHealth() / 100.0) * Constants.COMBAT_HP_WEIGHT;
        }

        double enemyPower = 0.0;
        for (int i = 0; i < brat.enemies; i++) {
            RobotInfo e = brat.nearbyEnemies[i];
            if (e == null) break;
            if (e.getType() != UnitType.BABY_RAT) continue;
            enemyPower += 1.0 + (e.getHealth() / 100.0) * Constants.COMBAT_HP_WEIGHT;
        }

        // Self contribution.
        friendlyPower += (rc.getHealth() / 100.0) * Constants.COMBAT_SELF_HP_WEIGHT;

        // Add nearby-but-not-visible support from constant PINGs (last round).
        // This reduces the "frontline retreats for 1-2 rounds" problem due to limited vision.
        if (recentPingSupportCount > 0) {
            friendlyPower += Constants.COMBAT_PING_SUPPORT_UNIT_WEIGHT * recentPingSupportCount;
            friendlyPower += Constants.COMBAT_PING_SUPPORT_HP_WEIGHT * (recentPingHpSumBuckets / 10.0);
        }

        // Carrying cheese slows; be more conservative.
        if (rc.getRawCheese() > 0) {
            friendlyPower -= Constants.COMBAT_CHEESE_SLOW_PENALTY;
        }

        double delta = enemyPower - friendlyPower;
        int need = (int) Math.round(delta * Constants.COMBAT_NEED_SCALE + Constants.COMBAT_NEED_BIAS);

        if (isAtValuableObjective()) need += Constants.COMBAT_OBJECTIVE_BONUS_NEED;

        if (need < 0) need = 0;
        if (need > 7) need = 7;
        cachedNeed = need;
        cachedNeedRound = round;
        return need;
    }

    private boolean isAtValuableObjective() {
        // Near target mine.
        if (brat.targetCheeseMine != null
                && brat.myLoc.distanceSquaredTo(brat.targetCheeseMine) <= Constants.COMBAT_OBJECTIVE_RADIUS_SQ) {
            return true;
        }
        // Near nearest friendly krat.
        MapLocation k;
        try {
            k = brat.getCachedNearestKrat();
        } catch (GameActionException e) {
            return false;
        }
        return k != null && brat.myLoc.distanceSquaredTo(k) <= Constants.COMBAT_OBJECTIVE_RADIUS_SQ;
    }

    private Direction computeEnemyCentroidDir() {
        int sx = 0, sy = 0, c = 0;
        for (int i = 0; i < brat.enemies; i++) {
            RobotInfo e = brat.nearbyEnemies[i];
            if (e == null) break;
            if (e.getType() != UnitType.BABY_RAT) continue;
            MapLocation l = e.getLocation();
            sx += l.x;
            sy += l.y;
            c++;
        }
        if (c == 0) return Direction.CENTER;
        MapLocation centroid = new MapLocation(sx / c, sy / c);
        return brat.myLoc.directionTo(centroid);
    }

    // ------------------------------------------------------------
    // Small encoding helpers
    // ------------------------------------------------------------

    private int countFreeCardinalAdj() {
    int c = 0;
    // Only cardinal moves matter most for congestion; also cheaper than 8-way.
    if (rc.canMove(Direction.NORTH)) c++;
    if (rc.canMove(Direction.SOUTH)) c++;
    if (rc.canMove(Direction.EAST)) c++;
    if (rc.canMove(Direction.WEST)) c++;
    return c;
}

    private RobotInfo chooseFocusEnemy() {
        RobotInfo best = null;
        int bestScore = Integer.MAX_VALUE;
        for (int i = 0; i < brat.enemies; i++) {
            RobotInfo e = brat.nearbyEnemies[i];
            if (e == null) break;
            if (e.getType() != UnitType.BABY_RAT) continue;
            // Focus heuristic: prefer adjacent / lowest HP / closest.
            int dist = brat.myLoc.distanceSquaredTo(e.getLocation());
            int score = dist * 10 + e.getHealth();
            if (score < bestScore) {
                bestScore = score;
                best = e;
            }
        }
        return best;
    }

    private int bucketEta(int dist) {
        if (dist <= 1) return 0;
        if (dist <= 3) return 1;
        if (dist <= 5) return 2;
        return 3;
    }

    private int bucketHp(int hp) {
        int b = (hp + 9) / 10; // 1..10
        if (b < 1) b = 1;
        if (b > 10) b = 10;
        return b;
    }
}