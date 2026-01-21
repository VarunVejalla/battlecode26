package decision_making_dirt;

import battlecode.common.*;

public class CombatSqueaking {

    public static final int MAX_DEGREE = 3;

    public static final int FRIEND_REPORT_TTL = 6;     // how long friendly-reported fights are considered active
    public static final int ENEMY_SQUEAK_TTL  = 4;     // how long enemy squeak-only signal is considered active

    public static final int ENEMY_CLUSTER_R2 = 25;     // radius 5

    public final Brat brat;
    public final RobotController rc;

    public boolean fightActive = false;
    public MapLocation enemyCom = null;
    public MapLocation friendlyCom = null;
    public int enemyCount = 0;
    public int friendlyCount = 0;
    public int degree = 4;
    public int lastUpdateRound = -99999;

    public int minReceivedDegreeThisRound = 99;
    public boolean sawOrHeardEnemyThisRound = false;

    public CombatSqueaking(Brat brat) {
        this.brat = brat;
        this.rc = brat.rc;
    }

    /** Call once per turn, early in Brat.run(). Emits squeaks when appropriate. */
    public void tick() throws GameActionException {
        int now = rc.getRoundNum();
        MapLocation myLoc = rc.getLocation();

        minReceivedDegreeThisRound = 99;
        sawOrHeardEnemyThisRound = false;

        ingestSqueaks(rc.readSqueaks(now - 1), now, myLoc);

        Observation visObs = buildVisionObservation(now);
        Observation bestObs = null;

        if (visObs != null && visObs.enemyCount > 0) {
            bestObs = visObs;
            sawOrHeardEnemyThisRound = true;
        }

        if (fightActive && (now - lastUpdateRound) <= FRIEND_REPORT_TTL) {
            Observation memObs = new Observation();
            memObs.enemyCom = enemyCom;
            memObs.friendlyCom = friendlyCom;
            memObs.enemyCount = enemyCount;
            memObs.friendlyCount = friendlyCount;
            memObs.degree = degree;
            memObs.round = lastUpdateRound;
            memObs.sourceKind = Observation.SRC_MEMORY;
            bestObs = pickBetter(bestObs, memObs, myLoc);
        }

        if (bestObs == null || bestObs.enemyCount <= 0 || bestObs.enemyCom == null) {
            if (!(fightActive && (now - lastUpdateRound) <= ENEMY_SQUEAK_TTL && enemyCount > 0 && enemyCom != null)) {
                fightActive = false;
                degree = 4;
                return;
            }
        } else {
            enemyCom = bestObs.enemyCom;
            friendlyCom = bestObs.friendlyCom;
            enemyCount = clamp15(bestObs.enemyCount);
            friendlyCount = clamp15(bestObs.friendlyCount);
            fightActive = true;
            lastUpdateRound = now;
        }

        if (sawOrHeardEnemyThisRound) {
            degree = 0;
        } else if (minReceivedDegreeThisRound != 99) {
            int d = minReceivedDegreeThisRound + 1;
            degree = (d <= MAX_DEGREE) ? d : 4;
        } else {
            if ((now - lastUpdateRound) > FRIEND_REPORT_TTL) {
                degree = 4;
            }
        }

        if (!fightActive || degree > MAX_DEGREE) return;

        int enemyPolar = encodePolar(myLoc, enemyCom);
        int friendlyPolar = (friendlyCom != null) ? encodePolar(myLoc, friendlyCom) : 0;

        brat.squeakingComms.sendCombatInfo(
            enemyPolar,
            friendlyPolar,
            enemyCount,
            friendlyCount,
            degree
        );
    }

    public void ingestSqueaks(Message[] msgs, int now, MapLocation myLoc) {
        if (msgs == null || msgs.length == 0) return;

        MapLocation closestEnemySqueak = null;
        int closestD2 = 999999;

        MapLocation[] enemyLocs = new MapLocation[msgs.length];
        int enemyLocsN = 0;

        for (Message msg : msgs) {
            int raw = msg.getBytes();

            if (brat.squeakingComms.verifyMessage(raw)) {
                int payload = brat.squeakingComms.removeSqueakCode(raw);
                int type = brat.squeakingComms.getSqueakType(payload);
                if (type == SqueakingComms.COMBAT_INFO_MESSAGE_TYPE) {
                    int[] rep = brat.squeakingComms.processCombatInfo(payload);
                    int enemyPolar = rep[0];
                    int friendlyPolar = rep[1];
                    int eCount = rep[2];
                    int fCount = rep[3];
                    int repDegree = rep[4];

                    if (repDegree < minReceivedDegreeThisRound) minReceivedDegreeThisRound = repDegree;

                    MapLocation src = msg.getSource();
                    if (src == null) continue;

                    MapLocation repEnemyCom = decodePolar(src, enemyPolar);
                    MapLocation repFriendlyCom = decodePolar(src, friendlyPolar);

                    Observation o = new Observation();
                    o.enemyCom = repEnemyCom;
                    o.friendlyCom = repFriendlyCom;
                    o.enemyCount = eCount;
                    o.friendlyCount = fCount;
                    o.degree = repDegree;
                    o.round = now;
                    o.sourceKind = Observation.SRC_FRIEND_SQUEAK;

                    Observation current = new Observation();
                    current.enemyCom = enemyCom;
                    current.friendlyCom = friendlyCom;
                    current.enemyCount = enemyCount;
                    current.friendlyCount = friendlyCount;
                    current.degree = degree;
                    current.round = lastUpdateRound;
                    current.sourceKind = Observation.SRC_MEMORY;

                    Observation winner = pickBetter(current, o, myLoc);

                    enemyCom = winner.enemyCom;
                    friendlyCom = winner.friendlyCom;
                    enemyCount = clamp15(winner.enemyCount);
                    friendlyCount = clamp15(winner.friendlyCount);
                    degree = winner.degree;
                    fightActive = (enemyCom != null && enemyCount > 0);
                    lastUpdateRound = now;
                }
                continue;
            } else {
                MapLocation loc = msg.getSource();

                sawOrHeardEnemyThisRound = true;

                enemyLocs[enemyLocsN++] = loc;

                int d2 = myLoc.distanceSquaredTo(loc);
                if (d2 < closestD2) {
                    closestD2 = d2;
                    closestEnemySqueak = loc;
                }
            }

            
        }

        if (enemyLocsN == 0 || closestEnemySqueak == null) return;

        int sumX = 0, sumY = 0, cnt = 0;
        for (int i = 0; i < enemyLocsN; i++) {
            MapLocation p = enemyLocs[i];
            if (p == null) continue;
            if (p.distanceSquaredTo(closestEnemySqueak) <= ENEMY_CLUSTER_R2) {
                sumX += p.x;
                sumY += p.y;
                cnt++;
            }
        }

        if (cnt == 0) return;

        MapLocation clusterCom = new MapLocation(sumX / cnt, sumY / cnt);

        int eCount = clamp15(cnt);

        Observation o = new Observation();
        o.enemyCom = clusterCom;
        o.friendlyCom = friendlyCom;
        o.enemyCount = eCount;
        o.friendlyCount = friendlyCount;
        o.degree = 0;
        o.round = now;
        o.sourceKind = Observation.SRC_ENEMY_SQUEAK;

        Observation current = null;
        if (fightActive && enemyCom != null) {
            current = new Observation();
            current.enemyCom = enemyCom;
            current.friendlyCom = friendlyCom;
            current.enemyCount = enemyCount;
            current.friendlyCount = friendlyCount;
            current.degree = degree;
            current.round = lastUpdateRound;
            current.sourceKind = Observation.SRC_MEMORY;
        }

        Observation winner = pickBetter(current, o, myLoc);

        enemyCom = winner.enemyCom;
        friendlyCom = winner.friendlyCom;
        enemyCount = clamp15(winner.enemyCount);
        friendlyCount = clamp15(winner.friendlyCount);
        fightActive = (enemyCom != null && enemyCount > 0);
        lastUpdateRound = now;
    }

    public Observation buildVisionObservation(int now) {
        int e = brat.enemies;
        int f = brat.friendlies + 1;

        if (e <= 0) return null;

        MapLocation eCom = computeCOM(brat.nearbyEnemies, e);
        MapLocation fCom = computeCOM(brat.nearbyFriendlies, brat.friendlies);

        if (fCom == null) {
            fCom = rc.getLocation();
        } else {
            MapLocation me = rc.getLocation();
            fCom = new MapLocation((fCom.x * brat.friendlies + me.x) / f, (fCom.y * brat.friendlies + me.y) / f);
        }

        Observation o = new Observation();
        o.enemyCom = eCom;
        o.friendlyCom = fCom;
        o.enemyCount = clamp15(e);
        o.friendlyCount = clamp15(f);
        o.degree = 0;
        o.round = now;
        o.sourceKind = Observation.SRC_VISION;
        return o;
    }

    public static MapLocation computeCOM(RobotInfo[] arr, int n) {
        if (arr == null || n <= 0) return null;
        int sx = 0, sy = 0, cnt = 0;
        for (int i = 0; i < n; i++) {
            RobotInfo ri = arr[i];
            if (ri == null) continue;
            MapLocation p = ri.getLocation();
            sx += p.x;
            sy += p.y;
            cnt++;
        }
        if (cnt == 0) return null;
        return new MapLocation(sx / cnt, sy / cnt);
    }

    /**
     * Pick better observation between a and b.
     *
     * Lexicographic preference:
     *  1) lower degree
     *  2) newer round
     *  3) larger enemyCount
     *  4) closer enemyCOM to me
     *
     * If a is null, returns b. If b is null, returns a.
     */
    public static Observation pickBetter(Observation a, Observation b, MapLocation me) {
        if (a == null) return b;
        if (b == null) return a;

        if (a.degree != b.degree) return (a.degree < b.degree) ? a : b;
        if (a.round != b.round) return (a.round > b.round) ? a : b;
        if (a.enemyCount != b.enemyCount) return (a.enemyCount > b.enemyCount) ? a : b;

        if (a.enemyCom == null) return b;
        if (b.enemyCom == null) return a;

        int da = me.distanceSquaredTo(a.enemyCom);
        int db = me.distanceSquaredTo(b.enemyCom);
        return (da <= db) ? a : b;
    }

    public static int clamp15(int v) {
        if (v < 0) return 0;
        return (v > 15) ? 15 : v;
    }

    // ---------------------------------------------------------------------
    // Polar encoding helpers: 6-bit packed (dir 0..7 in low 3, dist 0..7 in high 3)
    // ---------------------------------------------------------------------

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
        int dist = adx > ady ? adx : ady; // Chebyshev distance
        if (dist > 7) dist = 7;

        int dir = dirIndex(dx, dy);
        return (dir & 7) | ((dist & 7) << 3);
    }

    /** Decode packed polar relative to origin into a global MapLocation. */
    public static MapLocation decodePolar(MapLocation origin, int polar) {
        int dir = polar & 7;
        int dist = (polar >>> 3) & 7;
        return origin.translate(DX[dir] * dist, DY[dir] * dist);
    }

    /** Map (dx,dy) to one of 8 directions by octant; cheap and stable. */
    public static int dirIndex(int dx, int dy) {
        // Use signs and dominance to choose among 8.
        int sx = (dx > 0) ? 1 : (dx < 0) ? -1 : 0;
        int sy = (dy > 0) ? 1 : (dy < 0) ? -1 : 0;

        int adx = dx >= 0 ? dx : -dx;
        int ady = dy >= 0 ? dy : -dy;

        // If one axis dominates strongly, choose cardinal direction.
        if (adx >= 2 * ady) {
            // east or west
            return (sx >= 0) ? 2 : 6; // E or W (using index mapping below)
        }
        if (ady >= 2 * adx) {
            // north or south
            return (sy >= 0) ? 0 : 4; // N or S
        }

        // Diagonal
        if (sx >= 0 && sy >= 0) return 1; // NE
        if (sx >= 0 && sy < 0)  return 3; // SE
        if (sx < 0  && sy < 0)  return 5; // SW
        return 7; // NW
    }

    // ---------------------------------------------------------------------
    // Internal observation struct (no allocations outside of local scope)
    // ---------------------------------------------------------------------

    public static final class Observation {
        static final int SRC_VISION = 0;
        static final int SRC_FRIEND_SQUEAK = 1;
        static final int SRC_ENEMY_SQUEAK = 2;
        static final int SRC_MEMORY = 3;

        MapLocation enemyCom;
        MapLocation friendlyCom;
        int enemyCount;
        int friendlyCount;
        int degree;
        int round;
        int sourceKind;
    }
}
