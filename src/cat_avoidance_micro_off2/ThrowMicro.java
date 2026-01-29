package cat_avoidance_micro_off2;

import battlecode.common.*;

public class ThrowMicro {
    public final Brat brat;
    public final RobotController rc;
    public final CombatController combat;

    int throwScanStartRound = -1;
    int throwScanStep = 0;
    Direction plannedThrowDir = null;
    int ratnapStart = -1;

    public ThrowMicro(Brat brat, CombatController combat) {
        this.brat = brat;
        this.rc = brat.rc;
        this.combat = combat;
    }

    public boolean canDirectlyHitWithThrow(MapLocation from, Direction dir, MapLocation targetLoc)
        throws GameActionException {

        if (!(dir != null && dir != Direction.CENTER)) return false;

        // Step along the ray until we reach target; fail if blocked
        MapLocation cur = from.add(dir);

        while (!cur.equals(targetLoc)) {
            if (!rc.canSenseLocation(cur)) return false;

            MapInfo mi = rc.senseMapInfo(cur);

            // TODO: replace these with your engine’s actual blockers.
            // Keep it conservative if unsure.
            if (mi.isWall() || mi.isDirt()) {
                return false;
            }

            cur = cur.add(dir);
        }

        return true;
    }

    public boolean faceAndThrow(Direction desiredDir) throws GameActionException {
        Direction cur = rc.getDirection();
        if (cur != desiredDir) {
            if (!rc.isTurningReady()) return false;
            if (rc.canTurn(desiredDir)) rc.turn(desiredDir);
            else return false;
        }

        if (!rc.canThrowRat()) return false;
        rc.throwRat(); // throws along current facing
        return true;
    }

    

    public boolean tryThrowAtEnemyBabyRatWithOneStepReposition() throws GameActionException {
        // Need action to throw. Movement may also be needed if we do 1-step reposition.
        // Gather visible enemy BABY_RAT targets
        RobotInfo bestTarget = null;
        int bestScore = Integer.MAX_VALUE;

        for (RobotInfo e: BratVisionManager.nearbyEnemies) {
            if (e == null) break;
            if (e.getType() != UnitType.BABY_RAT) continue;

            // Must be in vision by construction; still okay.
            int score = brat.myLoc.distanceSquaredTo(e.getLocation());
            if (score < bestScore) {
                bestScore = score;
                bestTarget = e;
            }
        }

        if (bestTarget == null) return false;

        MapLocation targetLoc = bestTarget.getLocation();

        // 0-step attempt: can we throw right now and hit it?
        Direction dir0 = Util.dirToHit(brat.myLoc, targetLoc);
        if (dir0 != null && canDirectlyHitWithThrow(brat.myLoc, dir0, targetLoc)) {
            return faceAndThrow(dir0);
        }

        // 1-step attempt: can we move to ANY adjacent square then throw to hit?
        if (!rc.isMovementReady()) return false;

        Direction bestMove = null;
        Direction bestThrowDir = null;
        boolean bestNeedsTurn = true;


        // Pick a move+throw plan: prefer no-turn, otherwise keep last turn-needed fallback
        for (Direction moveDir : Direction.allDirections()) {
            if (moveDir == Direction.CENTER) continue;
            if (!rc.canMove(moveDir)) continue;

            MapLocation newLoc = brat.myLoc.add(moveDir);

            Direction throwDir = Util.dirToHit(newLoc, targetLoc);
            if (throwDir == null) continue;
            if (!canDirectlyHitWithThrow(newLoc, throwDir, targetLoc)) continue;

            boolean needsTurn = (throwDir != rc.getDirection());

            // remember this valid option
            bestMove = moveDir;
            bestThrowDir = throwDir;
            bestNeedsTurn = needsTurn;

            // prefer the no-turn option immediately
            if (!needsTurn) break;
        }

        if (bestMove == null) return false;
        // Execute move
        combat.moveAndNote(bestMove);
        brat.myLoc = rc.getLocation();

        // If we need to turn, do it now (only if allowed by your rules)
        if (bestNeedsTurn) {
            // If your turn requires movement readiness, this will now be false after moving.
            if (!rc.canTurn(bestThrowDir)) return false;
            rc.turn(bestThrowDir);
        }
        // If faceAndThrow internally turns, remove that behavior; at this point we're either already facing
        // or we've turned explicitly.
        return faceAndThrow(bestThrowDir);

    }

    public Direction choosePanicThrowDirOppositeKing() throws GameActionException {
        MapLocation king = Util.findNearestKrat(rc.getLocation()); // you already have this helper
        Direction away = king.directionTo(rc.getLocation());  // direction from king to me (i.e., away)
        if (away == null || away == Direction.CENTER) away = rc.getDirection();

        // Try directions closest to "away" first
        Direction[] prefs = Util.closeDirections(away); // assumes returns array like [away, slight left/right, ...]
        for (Direction d : prefs) {
            if (d == Direction.CENTER) continue;
            MapLocation first = rc.getLocation().add(d);
            if (rc.canSenseLocation(first) && isEmptyPassable(first)) return d;
        }

        // Fallback: any direction with valid first landing tile
        for (Direction d : Direction.allDirections()) {
            if (d == Direction.CENTER) continue;
            MapLocation first = rc.getLocation().add(d);
            if (rc.canSenseLocation(first) && isEmptyPassable(first)) return d;
        }
        return null;
    }

    public boolean tryThrowCarriedRat() throws GameActionException {
        // Only do anything if we are carrying a rat
        
        if (rc.getCarrying() == null) return false;
        
        // If we are NOT action ready, we can't throw anyway. But we *can* turn to line up future throw.
        // Your engine: turning is separate from throwing and consumes the turn's "movement readiness" usually.
        // We'll only turn if movementReady; throwing requires actionReady.
        boolean actionReady = rc.isActionReady();
        boolean moveReady = rc.isMovementReady();

        int heldRounds = (ratnapStart >= 0) ? (rc.getRoundNum() - ratnapStart) : 0;
        // Util.addToIndicatorString("throwing rat");
        if(actionReady){
            Direction[] candidates = Direction.values();
            for(Direction candDirection: candidates){

                if(rc.getDirection() == candDirection || rc.canTurn(candDirection)){
                    if(wouldThrowHitUseful(candDirection)){
                        if(rc.getDirection() != candDirection) rc.turn(candDirection);
                        rc.throwRat();
                        ratnapStart = -1;
                        return true;
                    }
                }
                // if(wouldThrowHitUseful(candDirection) && rc)
            }
        }
        
        // 3) Panic rule: if held > 7 rounds, throw "somewhere" away from our king rat.
        //    Prefer a direction that is as close as possible to opposite-from-king AND has a valid landing lane.
        if (heldRounds >= 9 && actionReady && rc.canThrowRat()) {
            Direction panicDir = choosePanicThrowDirOppositeKing();
            if (panicDir != null) {
                // If not facing, we cannot both turn+throw in same round (per your constraint).
                // So: if facing already, throw now. Else: turn now, plan to evaluate/throw next round.
                if (rc.getDirection() == panicDir) {
                    rc.throwRat();
                    ratnapStart = -1;
                    return true;
                } else if (moveReady && rc.canTurn(panicDir)) {
                    rc.turn(panicDir);
                    plannedThrowDir = panicDir; // next round, we’ll just throw (even if not “useful”)
                    // mark a special behavior: next round if plannedThrowDir came from panic, you might throw anyway.
                    // simplest: we’ll allow plannedThrowDir to throw if heldRounds still > 7 even if not useful.
                    return true;
                }
            }
        }

        return false;
    }

    public boolean isEmptyPassable(MapLocation loc) throws GameActionException {
        if (!rc.canSenseLocation(loc)) return false;
        if (rc.senseRobotAtLocation(loc) != null) return false;
        MapInfo mi = rc.senseMapInfo(loc);
        return mi.isPassable();
    }


    public boolean wouldThrowHitUseful(Direction dir) throws GameActionException {
        MapLocation start = rc.getLocation();
        MapLocation first = start.add(dir);

        // must have at least 1 empty passable non-occupied tile in front
        if (!isEmptyPassable(first)) return false;

        // simulate up to 8 tiles along the ray (2 tiles per turn * 4 turns)
        MapLocation cur = start;
        LocalMapInfo info;
        for (int step = 1; step <= 8; step++) {
            cur = cur.add(dir);

            // If out of sense range, we can't be sure; stop early (conservative).
            if (rc.canSenseLocation(cur)){
            // If there's a robot there, it's an obstacle => would hit.
                RobotInfo ri = rc.senseRobotAtLocation(cur);
                if (ri != null) {
                    // hitting a cat is great; hitting an enemy baby rat is good; hitting friendly is bad.
                    if (ri.getTeam() == Team.NEUTRAL && ri.getType() == UnitType.CAT) return true;
                    if (ri.getTeam() == brat.oppTeam && ri.getType() == UnitType.BABY_RAT) return true;
                    if (ri.getTeam() == brat.oppTeam && ri.getType() == UnitType.RAT_KING) return true; // if allowed/wanted
                    return false; // don't throw into friendlies/other junk
                }

                // If tile is impassable, that's a wall/obstacle => would hit.
                // If tile has dirt (impassable) and you want to clear it, that's useful.
                MapInfo mi = rc.senseMapInfo(cur);
                if (!mi.isPassable()) {
                    // useful if it is dirt or a wall (both stop travel). Adjust if you can distinguish.
                    // If you can distinguish dirt vs wall:
                    // if (mi.hasDirt()) return true;
                    return true;
                }
            }

            info = brat.localMapInfos.getLocalMapInfo(MapManager.getMapLocationAsInt(cur));
            if(rc.onTheMap(cur) && info != null && info.mapInfo != null && !info.mapInfo.isPassable()){
                return true;
            }
        }
        return false;
    }

    // ... paste helpers here (private methods)
}

