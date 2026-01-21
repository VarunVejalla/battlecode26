package decision_making_dirt;

import battlecode.common.*;

/**
 * Combat squeaking (degree-1):
 *
 * Two squeak types:
 *  1) CONTACT: sent only by robots that themselves (this round) either
 *     - see at least one enemy, OR
 *     - heard at least one enemy squeak in the last round.
 *     Payload: enemyPolar (6), enemyCount (4), needHelp (3), reserved.
 *
 *  2) ACK: sent only by robots that are responding to a CONTACT they heard last round.
 *     Payload: headingPolar (6), reserved.
 *
 * Notes:
 *  - We do NOT forward CONTACT (degree-1 only).
 *  - We do NOT emit ACK unless we are actively responding.
 *  - Enemy squeaks: we ignore message bytes; we only use senderId + location metadata.
 *  - We only use "last round" for squeaks (as you specified); no cross-round dedup beyond that.
 *
 * This class does not change behavior. It only squeaks information that will be used later.
 *
 * Dependencies:
 *  - Brat.updateNearbyRobots() must have run before tick() so brat.enemies/nearbyEnemies are up-to-date.
 *  - SqueakingComms must support sendCombatContact(...) and sendCombatAck(...) and parsing helpers.
 */
public final class CombatSqueaking {

    // --- Tunables (cheap + safe defaults) ---
    public static final int RESPOND_RADIUS_SQ = 200; // within ~14 tiles, consider "responding"
    public static final int ACK_COMMIT_ROUNDS = 4;   // how long after hearing CONTACT we will keep ACKing
    public static final int ACK_MIN_COOLDOWN = 1;    // avoid double-send same round if tick() called twice

    // NeedHelp hysteresis: allow +1 increase per round, allow arbitrary decrease.
    public static final int NEEDHELP_MAX = 7;

    public final Brat brat;
    public final RobotController rc;
    public final SqueakingComms comms;

    // --- State derived from last-round CONTACTs we heard ---
    public boolean shouldRespond = false;
    public MapLocation respondEnemyCom = null; // inferred global from senderLoc + enemyPolar
    public int respondEnemyCount = 0;
    public int respondNeedHelp = 0;
    public int respondLastHeardRound = -99999;

    // Local needHelp state with hysteresis.
    public int lastNeedHelp = 0;
    public int lastNeedHelpRound = -99999;

    // Ack send cooldown
    public int lastAckSentRound = -99999;

    public CombatSqueaking(Brat brat) {
        this.brat = brat;
        this.rc = brat.rc;
        this.comms = brat.squeakingComms;
    }

    /**
     * Call once per turn.
     * Assumes Brat.updateNearbyRobots() already ran this turn.
     */
    public void tick() throws GameActionException {
        final int now = rc.getRoundNum();
        final MapLocation myLoc = rc.getLocation();

        // 1) Ingest squeaks from last round (degree-1 window)
        ingestLastRoundContacts(now, myLoc);

        // 2) Decide whether we have first-hand contact to report this round
        ContactObservation obs = buildFirstHandContactObservation(now, myLoc);

        if (obs != null) {
            // Update needHelp with hysteresis: +1 max increase per round; decrease freely
            int nh = clampNeedHelp(obs.needHelpRaw, now);
            // Send CONTACT
            comms.sendCombatContact(obs.enemyPolar, obs.enemyCount, nh);
        }

        // 3) Decide whether to send ACK (only if responding to contact)
        // Respond if we heard a CONTACT recently and it seems locally relevant.
        if (shouldSendAck(now, myLoc)) {
            int headingPolar = computeHeadingPolar(myLoc);
            // Avoid re-sending ACK in the same round if tick accidentally called twice.
            if (lastAckSentRound != now) {
                comms.sendCombatAck(headingPolar);
                lastAckSentRound = now;
            }
        }
    }

    // ---------------------------------------------------------------------
    // CONTACT ingestion (last round only)
    // ---------------------------------------------------------------------

    public void ingestLastRoundContacts(int now, MapLocation myLoc) throws GameActionException {
        // We only consider squeaks from last round, as specified.
        Message[] msgs = rc.readSqueaks(now - 1);
        if (msgs == null || msgs.length == 0) {
            // expire quickly
            if (now - respondLastHeardRound > ACK_COMMIT_ROUNDS) {
                shouldRespond = false;
                respondEnemyCom = null;
            }
            return;
        }

        // Pick the "best" CONTACT we heard last round to respond to.
        // Priority: higher needHelp, then higher enemyCount, then closer inferred enemy COM.
        int bestNeed = -1;
        int bestCount = -1;
        int bestDist = Integer.MAX_VALUE;
        MapLocation bestCom = null;

        for (Message msg : msgs) {
            int raw = msg.getBytes();

            // Only trust verified friendly squeaks.
            if (!comms.verifyMessage(raw)) continue;

            int payload = comms.removeSqueakCode(raw);
            int type = comms.getSqueakType(payload);
            if (type != SqueakingComms.COMBAT_CONTACT_MESSAGE_TYPE) continue;

            // Parse fields
            int[] parsed = comms.processCombatContact(payload);
            // parsed = {enemyPolar, enemyCount, needHelp}
            int enemyPolar = parsed[0];
            int eCount = parsed[1];
            int need = parsed[2];

            // Reconstruct global enemy COM using metadata sender location
            MapLocation senderLoc = msg.getSource();
            if (senderLoc == null) continue;

            MapLocation enemyCom = decodePolar(senderLoc, enemyPolar);

            int d2 = myLoc.distanceSquaredTo(enemyCom);

            // Choose best by (need desc, count desc, distance asc)
            if (need > bestNeed ||
                (need == bestNeed && eCount > bestCount) ||
                (need == bestNeed && eCount == bestCount && d2 < bestDist)) {

                bestNeed = need;
                bestCount = eCount;
                bestDist = d2;
                bestCom = enemyCom;
            }
        }

        if (bestCom != null) {
            respondEnemyCom = bestCom;
            respondEnemyCount = bestCount;
            respondNeedHelp = bestNeed;
            respondLastHeardRound = now - 1;

            // We respond if the contact seems relevant: within some radius OR needHelp high.
            shouldRespond = (bestDist <= RESPOND_RADIUS_SQ) || (bestNeed >= 3);
        } else {
            if (now - respondLastHeardRound > ACK_COMMIT_ROUNDS) {
                shouldRespond = false;
                respondEnemyCom = null;
            }
        }
    }

    // ---------------------------------------------------------------------
    // First-hand contact observation (this round)
    // ---------------------------------------------------------------------

    public ContactObservation buildFirstHandContactObservation(int now, MapLocation myLoc) throws GameActionException {
        // Condition for CONTACT:
        //  - see at least one enemy, OR
        //  - heard at least one enemy squeak in last round.
        boolean seeEnemies = brat.enemies > 0;
        EnemySqueakInfo heard = readEnemySqueaksLastRound(now, myLoc);

        if (!seeEnemies && !heard.heardAny) return null;

        // Determine enemy COM and enemy count per your rules:
        // enemy IDs = {IDs of seen enemies} ∪ {IDs of enemy squeakers last round}
        //
        // We can count unique enemy squeaker IDs and unique seen enemy IDs, then union by ID.
        // This is small in practice; use linear scans (no hashing).
        int[] enemyIds = new int[32]; // conservative cap
        int enemyIdN = 0;

        int sumX = 0, sumY = 0, sumN = 0;

        // Seen enemies: use actual positions for COM
        if (seeEnemies) {
            for (int i = 0; i < brat.enemies; i++) {
                RobotInfo e = brat.nearbyEnemies[i];
                if (e == null) break;
                int id = e.getID();
                if (!containsId(enemyIds, enemyIdN, id)) {
                    enemyIds[enemyIdN++] = id;
                }
                MapLocation p = e.getLocation();
                sumX += p.x;
                sumY += p.y;
                sumN++;
            }
        }

        // Heard enemy squeaks: add IDs; use locations for COM too (best we can do)
        if (heard.heardAny) {
            for (int i = 0; i < heard.n; i++) {
                int id = heard.ids[i];
                if (!containsId(enemyIds, enemyIdN, id)) {
                    enemyIds[enemyIdN++] = id;
                }
                MapLocation p = heard.locs[i];
                if (p != null) {
                    sumX += p.x;
                    sumY += p.y;
                    sumN++;
                }
            }
        }

        int enemyCount = clamp15(enemyIdN);

        // If we have no positions (should not happen if heardAny with loc metadata), fallback to myLoc
        MapLocation enemyCom = (sumN > 0) ? new MapLocation(sumX / sumN, sumY / sumN) : myLoc;

        int enemyPolar = encodePolar(myLoc, enemyCom);

        // NeedHelp raw: placeholder heuristic (you will tune later).
        // Keep it deterministic and cheap; you can replace with a better function later.
        int needHelpRaw = computeNeedHelpRaw(enemyCount);

        ContactObservation obs = new ContactObservation();
        obs.enemyPolar = enemyPolar;
        obs.enemyCount = enemyCount;
        obs.needHelpRaw = needHelpRaw;
        return obs;
    }

    public int computeNeedHelpRaw(int enemyCount) {
        // Very simple baseline:
        //  - 0 if no enemies,
        //  - scales with enemy count, capped.
        // You will tune this later (e.g., include my health, friendly count, etc.).
        if (enemyCount <= 0) return 0;
        if (enemyCount >= 8) return 7;
        // map 1..7 -> 1..6 roughly
        return Math.min(7, 1 + (enemyCount >> 1));
    }

    public int clampNeedHelp(int raw, int now) {
        if (raw < 0) raw = 0;
        if (raw > NEEDHELP_MAX) raw = NEEDHELP_MAX;

        if (lastNeedHelpRound == now - 1) {
            // +1 max increase; decrease freely
            if (raw > lastNeedHelp + 1) raw = lastNeedHelp + 1;
        }
        lastNeedHelp = raw;
        lastNeedHelpRound = now;
        return raw;
    }

    // ---------------------------------------------------------------------
    // Enemy squeaks (unverified; last round only)
    // ---------------------------------------------------------------------

    public static final class EnemySqueakInfo {
        boolean heardAny = false;
        int n = 0;
        int[] ids = new int[24];
        MapLocation[] locs = new MapLocation[24];
    }

    public EnemySqueakInfo readEnemySqueaksLastRound(int now, MapLocation myLoc) throws GameActionException {
        EnemySqueakInfo out = new EnemySqueakInfo();

        Message[] msgs = rc.readSqueaks(now - 1);
        if (msgs == null || msgs.length == 0) return out;

        for (Message msg : msgs) {
            int raw = msg.getBytes();
            // Enemy squeak if verification fails (per your rules)
            if (comms.verifyMessage(raw)) continue;

            MapLocation loc = msg.getSource();
            int id = msg.getSenderID();

            // dedup by ID within last-round window
            if (containsId(out.ids, out.n, id)) continue;

            out.ids[out.n] = id;
            out.locs[out.n] = loc;
            out.n++;
            out.heardAny = true;

            if (out.n >= out.ids.length) break;
        }
        return out;
    }

    // ---------------------------------------------------------------------
    // ACK policy + heading encoding
    // ---------------------------------------------------------------------

    public boolean shouldSendAck(int now, MapLocation myLoc) {
        if (!shouldRespond) return false;
        if (respondEnemyCom == null) return false;

        // Only ack for a short window after hearing contact.
        if (now - respondLastHeardRound > ACK_COMMIT_ROUNDS) return false;

        // If we're already very close to the inferred enemy COM, acking is still fine.
        // If we're far and not "committed" by your future behavior logic, you might later disable ack here.
        return true;
    }

    /**
     * Compute a 6-bit polar "heading" for ACK.
     *
     * Since we are not changing behavior yet, we define heading as:
     *  - direction from me toward the inferred enemy COM we are responding to, dist=7 (max) to mean "in that direction".
     *
     * This is stable and consistent with your "they are coming to help me" inference.
     */
    public int computeHeadingPolar(MapLocation myLoc) {
        if (respondEnemyCom == null) return 0;

        int dx = respondEnemyCom.x - myLoc.x;
        int dy = respondEnemyCom.y - myLoc.y;

        if (dx == 0 && dy == 0) return 0;

        int dir = dirIndex(dx, dy);
        int dist = 7; // intent horizon
        return (dir & 7) | ((dist & 7) << 3);
    }

    // ---------------------------------------------------------------------
    // Small helpers: ID sets + polar encoding
    // ---------------------------------------------------------------------

    public static boolean containsId(int[] arr, int n, int id) {
        for (int i = 0; i < n; i++) {
            if (arr[i] == id) return true;
        }
        return false;
    }

    public static int clamp15(int v) {
        if (v < 0) return 0;
        return (v > 15) ? 15 : v;
    }

    // Polar encoding: packed (dir | dist<<3), dir/dist each 3 bits.
    public static final int[] DX = { 0, 1, 1, 1, 0,-1,-1,-1 };
    public static final int[] DY = { 1, 1, 0,-1,-1,-1, 0, 1 };

    /** Returns 6-bit polar packed as (dir | (dist<<3)). Dist is Chebyshev clamp 0..7. */
    public static int encodePolar(MapLocation origin, MapLocation target) {
        if (target == null) return 0;

        int dx = target.x - origin.x;
        int dy = target.y - origin.y;

        if (dx == 0 && dy == 0) return 0;

        int adx = dx >= 0 ? dx : -dx;
        int ady = dy >= 0 ? dy : -dy;
        int dist = adx > ady ? adx : ady; // Chebyshev
        if (dist > 7) dist = 7;

        int dir = dirIndex(dx, dy);
        return (dir & 7) | ((dist & 7) << 3);
    }

    public static MapLocation decodePolar(MapLocation origin, int polar) {
        int dir = polar & 7;
        int dist = (polar >>> 3) & 7;
        return origin.translate(DX[dir] * dist, DY[dir] * dist);
    }

    /** Map (dx,dy) to one of 8 directions by octant; cheap and stable. */
    public static int dirIndex(int dx, int dy) {
        int sx = (dx > 0) ? 1 : (dx < 0) ? -1 : 0;
        int sy = (dy > 0) ? 1 : (dy < 0) ? -1 : 0;

        int adx = dx >= 0 ? dx : -dx;
        int ady = dy >= 0 ? dy : -dy;

        // Strong dominance => cardinal
        if (adx >= 2 * ady) {
            return (sx >= 0) ? 2 : 6; // E or W
        }
        if (ady >= 2 * adx) {
            return (sy >= 0) ? 0 : 4; // N or S
        }

        // Diagonal
        if (sx >= 0 && sy >= 0) return 1; // NE
        if (sx >= 0 && sy < 0)  return 3; // SE
        if (sx < 0  && sy < 0)  return 5; // SW
        return 7; // NW
    }

    public static final class ContactObservation {
        int enemyPolar;   // 6 bits
        int enemyCount;   // 4 bits
        int needHelpRaw;  // 0..7
    }
}
