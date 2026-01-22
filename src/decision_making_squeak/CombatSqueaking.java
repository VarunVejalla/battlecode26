package decision_making_squeak;

import battlecode.common.*;

/**
 * CombatSqueaking:
 * - When in local contact (we see enemies), broadcast CONTACT with:
 *   enemyPolar (dir+dist), enemyCount, needHelp (0..7).
 * - When we hear CONTACT and we are eligible to assist, we may move 1 step toward the
 *   approximated fight location and squeak an ACK toward it.
 * - Track ACKs heard while in local contact so front line can decide hold vs fall back.
 *
 * Important constraints:
 * - Assist radius is very small (melee adjacency game).
 * - DEPOSITING and RETURNING_WITH_INFO must not be pulled into assists.
 */
public class CombatSqueaking {

    private final Brat brat;
    private final RobotController rc;
    private final CombatController combat;

    // ---------------- Tunables (make these small for melee usefulness) ----------------
    static final int RESP_MAX_DIST_MOVES = 4;     // hard cap to respond (very local)
    static final int RESP_EMERGENCY_MAX_MOVES = 6; // only if need==7
    static final int RESP_DIST_W = 10;            // distance penalty weight
    static final int RESP_NEED_W = 12;            // need weight (still cannot overcome big distance)
    static final int RESP_ENEMYCOUNT_W = 3;       // modest weight for enemy count

    // Do not assist if local need is low (prevents 2v1 from dragging a crowd).
    static final int MIN_NEED_TO_ASSIST = 4;      // only assist if broadcaster is losing-ish

    // How long we treat a heard CONTACT as "fresh" (0/1 turns). No TTL scheme; just prevents jitter mid-round.
    static final int CONTACT_FRESH_ROUNDS = 1;

    // ---------------- Local state updated each tick ----------------
    private boolean localContact = false;
    private MapLocation localEnemyCom = null;

    private int acksHeardThisTick = 0;

    // Best candidate contact to assist (chosen by score each tick)
    private MapLocation bestAssistTarget = null;
    private int bestAssistScore = Integer.MIN_VALUE;
    private int bestAssistNeed = 0;
    private int bestAssistRound = -9999;

    public CombatSqueaking(Brat brat, CombatController combat) {
        this.brat = brat;
        this.rc = brat.rc;
        this.combat = combat;
    }

    // ---------------------------------------------------------------------
    // Public accessors used by CombatController
    // ---------------------------------------------------------------------

    public boolean hasLocalContact() {
        return localContact;
    }

    public MapLocation getLocalEnemyCom() {
        return localEnemyCom;
    }

    public int getTotalAcksHeard() {
        return acksHeardThisTick;
    }

    /**
     * Returns chosen assist target (approx enemy location) or null if none.
     * This is recomputed each tick; if squeaks stop, this becomes null naturally.
     */
    public MapLocation chooseAssistTarget() {
        final int now = rc.getRoundNum();
        if (bestAssistTarget == null) return null;
        if (now - bestAssistRound > CONTACT_FRESH_ROUNDS) return null;
        return bestAssistTarget;
    }

    /**
     * Send ACK “toward” the assist target (encoded as polar from our current position).
     * This lets front line count how much help is coming.
     */
    public void sendAckToward(MapLocation target) throws GameActionException {
        if (target == null) return;

        Direction d = brat.myLoc.directionTo(target);
        int dir3 = brat.squeakingComms.dirTo3(d);
        if (dir3 < 0) return;

        int moves = Util.minMovesToReach(brat.myLoc, target);
        int eta = brat.squeakingComms.etaBucketFromMoves(moves);

        brat.squeakingComms.sendCombatAck(dir3, eta);
    }


    // ---------------------------------------------------------------------
    // Tick: called once per round from CombatController.attackLogic()
    // ---------------------------------------------------------------------

    public void tick() throws GameActionException {
        final int now = rc.getRoundNum();

        // Reset per-tick derived state
        localContact = (brat.enemies > 0);
        localEnemyCom = localContact ? computeEnemyComVisible() : null;

        acksHeardThisTick = 0;
        bestAssistTarget = null;
        bestAssistScore = Integer.MIN_VALUE;
        bestAssistNeed = 0;
        bestAssistRound = -9999;

        // 1) If we are in local contact, broadcast CONTACT
        if (localContact) {
            broadcastLocalContact();
        }

        // 2) Process incoming squeaks for assist selection and ACK counting
        Message[] incoming = rc.readSqueaks(-1);
        for (Message msg : incoming) {
            int raw = msg.getBytes();
            if (!brat.squeakingComms.verifyMessage(raw)) continue;

            int payload = brat.squeakingComms.removeSqueakCode(raw);
            int type = brat.squeakingComms.getSqueakType(payload);

            if (type == SqueakingComms.COMBAT_ACK_MESSAGE_TYPE) {
                // Only matters when we are locally in contact (front line).
                if (localContact) {
                    acksHeardThisTick += 1;
                }
                continue;
            }

            if (type == SqueakingComms.COMBAT_CONTACT_MESSAGE_TYPE) {
                int[] c = brat.squeakingComms.processCombatContact(payload);
                if (c == null || c.length < 3) continue;

                int enemyPolar = c[0];
                int enemyCount = c[1];
                int need = c[2];

                considerAssistCandidate(enemyPolar, enemyCount, need, now);
            }
        }
    }

    // ---------------------------------------------------------------------
    // Local contact broadcast
    // ---------------------------------------------------------------------

    private void broadcastLocalContact() throws GameActionException {
        MapLocation enemyCom = computeEnemyComVisible();
        if (enemyCom == null) return;

        int enemyCount = clamp0to15(brat.enemies);
        int need = combat.needHelp0to7(); // 0..7

        int polar = packPolar(brat.myLoc, enemyCom);
        brat.squeakingComms.sendCombatContact(polar, enemyCount, need);
    }

    private MapLocation computeEnemyComVisible() {
        int ex = 0, ey = 0, cnt = 0;
        for (int i = 0; i < brat.enemies; i++) {
            RobotInfo ri = brat.nearbyEnemies[i];
            if (ri == null) break;
            if (ri.getTeam() != brat.oppTeam) continue;
            // Include baby rats and king in centroid; centroid is just for direction.
            if (ri.getType() == UnitType.BABY_RAT || ri.getType() == UnitType.RAT_KING) {
                MapLocation l = ri.getLocation();
                ex += l.x;
                ey += l.y;
                cnt++;
            }
        }
        if (cnt == 0) return null;
        return new MapLocation(ex / cnt, ey / cnt);
    }

    // ---------------------------------------------------------------------
    // Assist candidate selection (very local; never while depositing)
    // ---------------------------------------------------------------------

    private void considerAssistCandidate(int enemyPolar, int enemyCount, int need, int now) throws GameActionException {
        // Never assist if we are depositing or returning with info.
        if (brat.mode == Mode.DEPOSITING || brat.mode == Mode.RETURNING_WITH_INFO) return;

        // If we already have local contact, do not “assist”; local micro will handle.
        if (localContact) return;

        // Require meaningful need so we don't drag the team into 2v1 pokes.
        if (need < MIN_NEED_TO_ASSIST) return;

        MapLocation approxEnemyLoc = unpackPolarToApproxLocation(brat.myLoc, enemyPolar);
        if (approxEnemyLoc == null) return;

        int distMoves = Util.minMovesToReach(brat.myLoc, approxEnemyLoc);

        // Hard distance caps: melee-only means far assists are not useful.
        if (distMoves > RESP_MAX_DIST_MOVES) {
            if (need < 7) return;
            if (distMoves > RESP_EMERGENCY_MAX_MOVES) return;
        }

        // Score contact: prefer high need, higher enemy count, and very close.
        // We use a linear distance penalty (moves) scaled by RESP_DIST_W.
        int score = 0;
        score += RESP_NEED_W * need;
        score += RESP_ENEMYCOUNT_W * clamp0to15(enemyCount);
        score -= RESP_DIST_W * distMoves;

        if (score > bestAssistScore) {
            bestAssistScore = score;
            bestAssistTarget = approxEnemyLoc;
            bestAssistNeed = need;
            bestAssistRound = now;
        }
    }

    // ---------------------------------------------------------------------
    // Polar packing/unpacking helpers (dir:3 bits, dist:3 bits)
    // Layout: polar = (dist3 << 3) | dir3
    // ---------------------------------------------------------------------

    private int packPolar(MapLocation from, MapLocation to) {
        Direction d = from.directionTo(to);
        int dir3 = dirTo3Bits(d);
        int distMoves = Util.minMovesToReach(from, to);
        int dist3 = clamp0to7(distMoves);
        return (dist3 << 3) | dir3;
    }

    private MapLocation unpackPolarToApproxLocation(MapLocation from, int polar) {
        int dir3 = polar & 7;
        int dist3 = (polar >> 3) & 7;

        Direction d = bits3ToDir(dir3);
        if (d == null || d == Direction.CENTER) return null;

        MapLocation cur = from;
        for (int i = 0; i < dist3; i++) {
            cur = cur.add(d);
            if (!rc.onTheMap(cur)) break;
        }
        return cur;
    }

    private int dirTo3Bits(Direction d) {
        if (d == null) return 0;
        switch (d) {
            case NORTH: return 0;
            case NORTHEAST: return 1;
            case EAST: return 2;
            case SOUTHEAST: return 3;
            case SOUTH: return 4;
            case SOUTHWEST: return 5;
            case WEST: return 6;
            case NORTHWEST: return 7;
            default: return 0; // CENTER -> NORTH
        }
    }

    private Direction bits3ToDir(int b) {
        switch (b & 7) {
            case 0: return Direction.NORTH;
            case 1: return Direction.NORTHEAST;
            case 2: return Direction.EAST;
            case 3: return Direction.SOUTHEAST;
            case 4: return Direction.SOUTH;
            case 5: return Direction.SOUTHWEST;
            case 6: return Direction.WEST;
            case 7: return Direction.NORTHWEST;
            default: return Direction.NORTH;
        }
    }

    private int clamp0to7(int x) {
        if (x < 0) return 0;
        if (x > 7) return 7;
        return x;
    }

    private int clamp0to15(int x) {
        if (x < 0) return 0;
        if (x > 15) return 15;
        return x;
    }
}
