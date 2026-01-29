package cat_avoidance_micro7;

import battlecode.common.*;

/**
 * Combat-only squeaking module.
 * Sends exactly one combat-related squeak per turn when no other squeak was sent.
 *
 * Two message types:
 *  - CONTACT: when enemies are seen, includes focus/need/mine context.
 *  - STATUS: otherwise, includes hp/cheese/commit/facing/move-intent and a tiny local enemy bucket.
 *
 * Reads last-round ally squeaks to estimate nearby committed support and provide local focus hints.
 */
public class CombatSqueaking {
    private final Brat brat;
    private final RobotController rc;

    // --- Parsed last-round local info (for this robot to use in micro) ---
    int recentCommittedCount = 0;
    int recentCommittedHpSumBuckets = 0;

    int recentFocusHash = -1;             // 0..7
    MapLocation recentFocusAnchor = null; // sender location
    int recentFocusEnemyDirCode = 0;      // 0..7
    int recentFocusEnemyDistBucket = 3;   // 0..3
    int recentFocusNeed = 0;
    int recentMineState = 0;              // 0 none, 1 ours, 2 contested, 3 enemy

    // internal: best contact seen last round (for optional assist drift)
    MapLocation bestContactLoc = null;
    int bestContactNeed = 0;
    int bestContactMineState = 0;

    // track move intent for STATUS (set by combat when it actually moves)
    Direction lastMoveDir = Direction.CENTER;

    public CombatSqueaking(Brat brat) {
        this.brat = brat;
        this.rc = brat.rc;
    }

    public void noteMoved(Direction d) {
        if (d != null) lastMoveDir = d;
    }

    public void onTurnUpdate() throws GameActionException {
        // reset
        recentCommittedCount = 0;
        recentCommittedHpSumBuckets = 0;
        recentFocusHash = -1;
        recentFocusAnchor = null;
        recentFocusEnemyDirCode = 0;
        recentFocusEnemyDistBucket = 3;
        recentFocusNeed = 0;
        recentMineState = 0;
        bestContactLoc = null;
        bestContactNeed = 0;
        bestContactMineState = 0;

        int now = rc.getRoundNum();
        Message[] msgs = rc.readSqueaks(now - 1);
        if (msgs == null || msgs.length == 0) return;

        for (Message m : msgs) {
            int msg = m.getBytes();
            int type = brat.squeakingComms.getSqueakType(msg);
            MapLocation sender = m.getSource();
            if (sender == null) continue;

            // Only consider short-range coordination.
            int dist = Util.minMovesToReach(brat.myLoc, sender);
            if (dist > Constants.COMBAT_STATUS_SUPPORT_MAX_MOVES && type == SqueakingComms.COMBAT_STATUS_MESSAGE_TYPE) {
                continue;
            }

            if (type == SqueakingComms.COMBAT_STATUS_MESSAGE_TYPE) {
                // STATUS layout (LSB first):
                // [type(3) | hpB(4) | cheeseB(2) | role(2) | canCommit(1) | engaged(1) | faceDir(3) | moveDir(3) | enemyCntB(2) | catDir(3) | threatType(2)]
                int hpB = brat.squeakingComms.extractMessage(msg, SqueakingComms.MESSAGE_TYPE_NUM_BITS, 4);
                int canCommit = brat.squeakingComms.extractMessage(msg, SqueakingComms.MESSAGE_TYPE_NUM_BITS + 4 + 2 + 2, 1);
                if (canCommit == 1) {
                    recentCommittedCount++;
                    recentCommittedHpSumBuckets += hpB;
                }
                continue;
            }

            if (type != SqueakingComms.COMBAT_CONTACT_MESSAGE_TYPE) continue;
            // CONTACT layout:
            // [type(3) | focusHash(3) | dir(3) | distB(2) | need(3) | enemyCntB(2) | friendlyCntB(2) | mineState(2) | senderCheeseHigh(1) | responderCap(2) | focusEnemyCarry(1) | reserved(1)]
            int focusHash = brat.squeakingComms.extractMessage(msg, SqueakingComms.MESSAGE_TYPE_NUM_BITS, 3);
            int dirCode = brat.squeakingComms.extractMessage(msg, SqueakingComms.MESSAGE_TYPE_NUM_BITS + 3, 3);
            int distB = brat.squeakingComms.extractMessage(msg, SqueakingComms.MESSAGE_TYPE_NUM_BITS + 3 + 3, 2);
            int need = brat.squeakingComms.extractMessage(msg, SqueakingComms.MESSAGE_TYPE_NUM_BITS + 3 + 3 + 2, 3);
            int enemyCntB = brat.squeakingComms.extractMessage(msg, SqueakingComms.MESSAGE_TYPE_NUM_BITS + 3 + 3 + 2 + 3, 2);
            int friendlyCntB = brat.squeakingComms.extractMessage(msg, SqueakingComms.MESSAGE_TYPE_NUM_BITS + 3 + 3 + 2 + 3 + 2, 2);
            int mineState = brat.squeakingComms.extractMessage(msg, SqueakingComms.MESSAGE_TYPE_NUM_BITS + 3 + 3 + 2 + 3 + 2 + 2, 2);

            // Save best contact for optional use (closest/highest need).
            // Avoid encouraging long-range swarms: only keep near-ish contacts.
            if (dist <= Constants.COMBAT_STATUS_SUPPORT_MAX_MOVES + 1) {
                int score = need * 6 - dist * 2 + (mineState == 3 ? 4 : (mineState == 2 ? 2 : 0));
                if (bestContactLoc == null || score > (bestContactNeed * 6 - Util.minMovesToReach(brat.myLoc, bestContactLoc) * 2)) {
                    bestContactLoc = sender;
                    bestContactNeed = need;
                    bestContactMineState = mineState;
                }
            }

            // Local focus hint:
            // Only set if sender is truly near us OR indicates very-close danger.
            if (recentFocusHash < 0) {
                recentFocusHash = focusHash;
                recentFocusAnchor = sender;
                recentFocusEnemyDirCode = dirCode;
                recentFocusEnemyDistBucket = distB;
                recentFocusNeed = need;
                recentMineState = mineState;
            } else {
                // Prefer higher need, then closer anchor
                int curDist = recentFocusAnchor == null ? 99 : Util.minMovesToReach(brat.myLoc, recentFocusAnchor);
                if (need > recentFocusNeed || (need == recentFocusNeed && dist < curDist)) {
                    recentFocusHash = focusHash;
                    recentFocusAnchor = sender;
                    recentFocusEnemyDirCode = dirCode;
                    recentFocusEnemyDistBucket = distB;
                    recentFocusNeed = need;
                    recentMineState = mineState;
                }
            }
        }
    }

    private int hpBucket() {
        int hp = rc.getHealth();
        int b = (hp - 1) / 10; // 0..9
        if (b < 0) b = 0;
        if (b > 9) b = 9;
        return b;
    }

    private int cheeseBucket(int rawCheese) {
        if (rawCheese <= 0) return 0;
        if (rawCheese <= 5) return 1;
        if (rawCheese <= 12) return 2;
        return 3;
    }

    private int localEnemyBucket() {
        int e = BratVisionManager.enemies;
        if (e <= 0) return 0;
        if (e == 1) return 1;
        if (e == 2) return 2;
        return 3;
    }

    private int roleFlags() {
        // 0 normal, 1 mining, 2 depositing/returning, 3 exploring
        if (brat.mode == Mode.MINING) return 1;
        if (brat.mode == Mode.RETURNING) return 2;
        if (brat.mode == Mode.EXPLORING) return 3;
        return 0;
    }

    private boolean canCommit(int rawCheese) {
        if (brat.mode == Mode.RETURNING) return false;
        // Do not treat "MINING mode" as a blanket no-commit state.
        // Reticence should be driven primarily by economic risk (raw cheese).
        // Only the *active miner* (sitting on the mine center) should be reluctant
        // to leave/assist remote fights.
        if (isActiveMiner(rawCheese)) return false;
        if (rawCheese >= Constants.COMBAT_CHEESE_MED) return false;
        return true;
    }

    private boolean isActiveMiner(int rawCheese) {
        if (brat.mode != Mode.MINING) return false;
        if (brat.targetCheeseMine == null) return false;
        // "Active miner" is the unit on the center tile executing the spin/scan/pickup loop.
        if (!brat.myLoc.equals(brat.targetCheeseMine)) return false;
        // If we're already at deposit threshold we will switch modes shortly; do not treat as miner.
        return rawCheese < Constants.CHEESE_THRESHOLD_TO_DEPOSIT;
    }

    private int computeMineStateLocal() {
        if (brat.targetCheeseMine == null) return 0;
        int d = Util.minMovesToReach(brat.myLoc, brat.targetCheeseMine);
        if (d > 3) return 0;
        int f = BratVisionManager.friendlies;
        int e = BratVisionManager.enemies;
        if (e == 0 && f > 0) return 1;
        if (e > 0 && f > 0) return 2;
        if (e > 0 && f == 0) return 3;
        return 0;
    }

    private int clampNeed(int x) {
        if (x < 0) return 0;
        if (x > 7) return 7;
        return x;
    }

    private int computeNeedScore(int mineState) {
        // Rough, bytecode-light need. Higher when outnumbered, low hp, or mine is important.
        int e = BratVisionManager.enemies;
        int f = BratVisionManager.friendlies + 1; // include self
        int hpB = hpBucket(); // 0..9
        int hpPenalty = (hpB <= 3 ? 2 : (hpB <= 5 ? 1 : 0));
        int diff = e - f;
        int mineBonus = (mineState == 3 ? 2 : (mineState == 2 ? 1 : 0));
        return clampNeed(3 + diff + mineBonus + hpPenalty);
    }

    public boolean shouldUseLocalFocusOverride() {
        if (recentFocusHash < 0 || recentFocusAnchor == null) return false;
        int anchorDist = Util.minMovesToReach(brat.myLoc, recentFocusAnchor);
        if (anchorDist > Constants.COMBAT_CONTACT_USE_MAX_ANCHOR_MOVES) return false;

        // Only override turning if ally likely needs help (or this is a mine fight).
        if (recentMineState >= 2) return true;
        return recentFocusNeed >= Constants.COMBAT_FOCUS_OVERRIDE_MIN_NEED;
    }

    public int focusHash() { return recentFocusHash; }
    public int focusDirCode() { return recentFocusEnemyDirCode; }
    public MapLocation focusAnchor() { return recentFocusAnchor; }
    public int focusDistBucket() { return recentFocusEnemyDistBucket; }
    public int mineStateHint() { return recentMineState; }
    public int committedSupportCount() { return recentCommittedCount; }

    public MapLocation bestContact() { return bestContactLoc; }
    public int bestContactNeed() { return bestContactNeed; }
    public int bestContactMineState() { return bestContactMineState; }

    public void sendBestEffort() throws GameActionException {
        // If some other module already squeaked, do not interfere.
        if (brat.squeakedThisTurn || brat.mode == Mode.RUN_AWAY_FROM_CAT || brat.mode == Mode.CHASING_CAT) return;
        for(int i = 0; i < 5; i++){
            if(rc.getRoundNum() - brat.catLogic.knownCatsLastRound[i] <= 4){
                return;
            }   
        }
        for(int i = 0; i < 5; i++){
            if(brat.catLogic.knownCats[i] != null && rc.getLocation().distanceSquaredTo(brat.catLogic.knownCats[i].getLocation()) <= 25){
                return;
            }   
        }

        int rawCheese = rc.getRawCheese();
        int mineState = computeMineStateLocal();
        // Opportunistic KRAT_RALLY: distinct squeak type so others do not confuse it with combat.
        if (brat.shouldSendKratRally()) {
            int sector = MapManager.getSectorIdFromLocation(brat.targetCheeseMine);
            brat.squeakingComms.sendKratRally(sector, 1);
            return;
        }


        if (BratVisionManager.enemies > 0) {
            sendContact(rawCheese, mineState);
        } else {
            sendStatus(rawCheese);
        }
    }

    private void sendStatus(int rawCheese) throws GameActionException {
        int type = SqueakingComms.COMBAT_STATUS_MESSAGE_TYPE;
        int hpB = hpBucket();
        int cheeseB = cheeseBucket(rawCheese);
        int role = roleFlags();
        int commit = canCommit(rawCheese) ? 1 : 0;
        int engaged = (BratVisionManager.enemies > 0) ? 1 : 0;
        int faceDir = Util.directionToInt(rc.getDirection());
        int moveDir = Util.directionToInt(lastMoveDir);
        int enemyB = localEnemyBucket();
        int catDir = 7; // 0..7 (7 = none)
        int threatType = 0; // 0 none, 1 cat, 2 enemy, 3 both

        // Lightweight cat/enemy presence encoding for Krat "safe mine" logic.
        if (BratVisionManager.cats > 0) {
            RobotInfo closest = null;
            int best = 999999;
            for (RobotInfo c : BratVisionManager.nearbyCats) {
                if (c == null) break;
                int d = brat.myLoc.distanceSquaredTo(c.getLocation());
                if (d < best) { best = d; closest = c; }
            }
            if (closest != null) {
                catDir = Util.directionToInt(brat.myLoc.directionTo(closest.getLocation()));
                threatType |= 1;
            }
        }
        if (BratVisionManager.enemies > 0) threatType |= 2;

        int[] data = { type, hpB, cheeseB, role, commit, engaged, faceDir, moveDir, enemyB, catDir, threatType };
        int[] bits = { 3,    4,   2,      2,    1,      1,      3,      3,      2,    3,      2 };
        // int msg = brat.squeakingComms.constructMessage(data, bits);
        int msg = brat.squeakingComms.constructMessage(data, bits);
        brat.squeakingComms.squeakEncoded(msg);
    }

    private void sendContact(int rawCheese, int mineState) throws GameActionException {
        // Pick focus enemy: prefer adjacent, else nearest.
        RobotInfo focus = null;
        int bestDist = 999;
        for (RobotInfo r : BratVisionManager.nearbyEnemies) {
            if (r == null) break;
            int d = Util.minMovesToReach(brat.myLoc, r.getLocation());
            if (d < bestDist) { bestDist = d; focus = r; }
            if (d <= 1) break;
        }
        int focusHash = 0;
        Direction dir = rc.getDirection();
        int distB = 3;
        int focusCarry = 0;
        if (focus != null) {
            focusHash = focus.getID() & 7;
            dir = brat.myLoc.directionTo(focus.getLocation());
            if (bestDist <= 1) distB = 0;
            else if (bestDist <= 3) distB = 1;
            else if (bestDist <= 5) distB = 2;
            else distB = 3;
            focusCarry = (focus.cheeseAmount > 0) ? 1 : 0;
        }
        int dirCode = Util.directionToInt(dir);
        int need = computeNeedScore(mineState);
        int enemyCntB = BratVisionManager.enemies <= 0 ? 0 : (BratVisionManager.enemies == 1 ? 1 : (BratVisionManager.enemies == 2 ? 2 : 3));
        int friendlyCntB = BratVisionManager.friendlies <= 0 ? 0 : (BratVisionManager.friendlies == 1 ? 1 : (BratVisionManager.friendlies == 2 ? 2 : 3));
        int senderCheeseHigh = (rawCheese >= Constants.COMBAT_CHEESE_MED) ? 1 : 0;

        // responder cap: base on enemy bucket + mine importance, but never exceed 3.
        int cap = 1;
        if (mineState >= 2) cap++;
        if (enemyCntB >= 2) cap++;
        if (cap > 3) cap = 3;

        int reserved = 0;

        int[] data = { SqueakingComms.COMBAT_CONTACT_MESSAGE_TYPE, focusHash, dirCode, distB, need, enemyCntB, friendlyCntB, mineState, senderCheeseHigh, cap, focusCarry, reserved };
        int[] bits = { 3,                                   3,        3,      2,     3,    2,        2,          2,       1,              2,   1,         1 };
        int msg = brat.squeakingComms.constructMessage(data, bits);
        brat.squeakingComms.squeakEncoded(msg);
    }
}
