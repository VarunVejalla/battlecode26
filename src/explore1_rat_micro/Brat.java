package explore1_rat_micro;

import battlecode.common.*;

enum Mode {
    EXPLORING,
    MINING,
    ATTACKING_CAT,
    ATTACKING_RAT,
    DEPOSITING,
    RETURNING_WITH_INFO,
    RUN_AWAY_FROM_CAT,
    WAITING_FOR_ASSIGNMENT
}

enum Carrying {
    NONE,
    FRIENDLY, // if we ever decide to pick up our own rats lol
    ENEMY
}

enum LocationType {
    EXPLORE,
    CHEESE_MINE,
    FRIENDLY_KRAT
}

public class Brat extends Robot {

    // MapLocation[] targetLocations;

    MapLocation targetLocation;
    LocationType targetLocationType;
    Mode mode;
    int lastRequestSentRound;

    MapLocation[] targetLocations = new MapLocation[10];
    LocationType[] targetLocTypes = new LocationType[10];

    int targetPointer = 0;

    MapLocation targetCheeseMine = null;
    MapLocation closestCheese;

    Carrying ratnapCarrying = Carrying.NONE;
    int ratnapStart; // the round that you picked up the currently ratnapped rat
    int last_seen_cat; // the number of rounds it has been since the last cat has been seen (default: -1)
    MapLocation last_seen_cat_Location;
    int prevHealth = -1;
// evasion state when hit by an unseen baby rat
    int evadeTicks = 0;    
    int evadeScanStep = 0;              // how many steps left in the evade routine
    boolean evadeClockwise = true;      // pick a direction so we don't jitter

    boolean friendlyKratNearby;
    boolean enemyKratNearby;

    int[] ignoringCheeseMines; // round that we decided to ignore that cheese mine on
    ArrayList newSectorInfos;

    RobotInfo[] nearbyRobots;
    RobotInfo[] nearbyFriendlies = new RobotInfo[23]; // 22 is maximum number of sensed infos
    RobotInfo[] nearbyEnemies = new RobotInfo[23];
    RobotInfo[] nearbyCats = new RobotInfo[23];

    int friendlies, enemies, cats;

    MapLocation bestCheese;

    // 550 bytecode.
    public Brat(RobotController rc) throws GameActionException {
        super(rc);
        // mode = Mode.EXPLORING;
        mode = Mode.WAITING_FOR_ASSIGNMENT;
        ignoringCheeseMines = new int[numSectors]; // 500 bytecode.
        newSectorInfos = new ArrayList(10); // 50 bytecode.
        lastRequestSentRound = rc.getRoundNum();
    }

    // if it has been 10 rounds since you have last seen a cat, 
    public void run_away_from_cat() throws GameActionException{   
        Util.addToIndicatorString("hi my boi chicken");     
        // TODO: should this block be here?
        if(last_seen_cat_Location == null){
            mode = Mode.EXPLORING;
        }   
        else if(last_seen_cat <= Constants.TIME_RUNNING_AWAY_FROM_CATS && last_seen_cat >= 0){ 
            // move away in opposite direction of the cat 
            // System.out.println(last_seen_cat_Location);
            this.nav.moveAwayFrom(last_seen_cat_Location);
            last_seen_cat += 1;
        }
        else if(last_seen_cat > Constants.TIME_RUNNING_AWAY_FROM_CATS){
            last_seen_cat = -1;
            mode = Mode.EXPLORING;
        }
    }

    /** Conservative: treat "facing us" as cat's facing dir within +-45 (or +-90 if you want). */
    private boolean catFacingUs(RobotInfo cat) {
        Direction catDir = cat.getDirection();   // if your API name differs, adjust here
        if (catDir == null || catDir == Direction.CENTER) return true; // be safe
        Direction toMe = cat.getLocation().directionTo(myLoc);

        // +-45 degrees (cone-ish). If you want even safer, include rotateLeft().rotateLeft() too.
        return catDir == toMe
            || catDir == toMe.rotateLeft()
            || catDir == toMe.rotateRight()
            || catDir == toMe.rotateLeft().rotateLeft()
            || catDir == toMe.rotateRight().rotateRight();
    }

    /** The tile exactly 1 step behind the cat (opposite of cat's facing). */
    private MapLocation oneBehindCat(RobotInfo cat) {
        Direction catDir = cat.getDirection();
        if (catDir == null || catDir == Direction.CENTER) return null;
        return cat.getLocation().add(catDir.opposite());
    }

    /** True if standing here is "probably safe" relative to facing (very conservative). */
    private boolean safeToShadow(RobotInfo cat) {
        // If cat is facing us, don't shadow.
        if (catFacingUs(cat)) return false;

        // Avoid being directly in front of cat
        Direction catDir = cat.getDirection();
        if (catDir == null || catDir == Direction.CENTER) return false;
        MapLocation front = cat.getLocation().add(catDir);
        if (myLoc.equals(front)) return false;

        return true;
    }

    /** Call this when cats>0. It will either run away or shadow+attack. */
    private boolean handleCatMicro() throws GameActionException {
        if (cats == 0) return false;

        // Pick nearest cat (simple + cheap)
        RobotInfo best = null;
        int bestD = Integer.MAX_VALUE;
        for (RobotInfo c : nearbyCats) {
            if (c == null) break;
            int d = myLoc.distanceSquaredTo(c.getLocation());
            if (d < bestD) {
                bestD = d;
                best = c;
            }
        }
        if (best == null) return false;

        // If cat is facing us (danger), switch to run-away behavior
        if (catFacingUs(best)) {
            mode = Mode.RUN_AWAY_FROM_CAT;
            last_seen_cat = 0;
            last_seen_cat_Location = best.getLocation();

            if (rc.isMovementReady()) {
                nav.moveAwayFrom(best.getLocation());
                return true;
            }
            return false;
        }

        // Cat facing away: shadow 1 tile behind it
        MapLocation behind = oneBehindCat(best);
        if (behind == null) {
            // if we can't reason about facing, be safe and run away
            if (rc.isMovementReady()) nav.moveAwayFrom(best.getLocation());
            return true;
        }

        // If we are already behind it, "camp" there (and attack if possible)
        if (myLoc.equals(behind)) {
            if (rc.isActionReady() && rc.canAttack(best.getLocation())) {
                rc.attack(best.getLocation());
                return true;
            }
            return false; // we used no actions, keep going if you want
        }

        // Try to move to behind tile (or as close as possible)
        if (rc.isMovementReady() && safeToShadow(best)) {
            // If it's directly movable, prefer that (cheap).
            Direction step = myLoc.directionTo(behind);
            if (rc.canMove(step)) {
                rc.move(step);
                return true;
            }
            // else use nav
            nav.goTo(behind, NavigationMode.BUGNAV);
            return true;
        }

        // If not safe to shadow or can't move, fall back to running away
        if (rc.isMovementReady()) {
            nav.moveAwayFrom(best.getLocation());
            return true;
        }
        return false;
    }



    // If queryLocation is a krat, returns it, otherwise finds nearest krat.
    public MapLocation findNearestKrat(MapLocation queryLocation) throws GameActionException {
        int minDist = 61;
        MapLocation bestLoc = null;
        for (int i = 0; i < Constants.MAX_POSSIBLE_KRATS; i++) {
            AllyKratInfo kratInfo = sharedComms.getAllyKratLoc(i);
            if (kratInfo == null) continue;
            if(kratInfo.location.equals(queryLocation)) return kratInfo.location;
            int dist = Util.minMovesToReach(rc.getLocation(), kratInfo.location);
            if (dist < minDist) {
                minDist = dist;
                bestLoc = kratInfo.location;
            }
        }
        if (bestLoc == null) rc.resign(); //shouldn't happen
        return bestLoc;
    }

    // Update this to only test new info.
    // Uses 3k bytecode on spawn round, ~1k bytecode on average.
    public void testSymmetries(MapInfo[] nearLocInfos, boolean[] newInfos) {
        // System.out.print("Bytecode before testing: " + Clock.getBytecodesLeft());
        int feature, symFeature;
        MapLocation loc, symLoc;
        SymmetryType sym;
        LocalMapInfo symMapInfo;
        for (int j = 0; j < nearLocInfos.length; j++) { //3*22*
            if (!newInfos[j]) continue;

            loc = nearLocInfos[j].getMapLocation();
            int mapIdx = Util.getMapLocationAsInt(loc);
            feature = localMapInfos[mapIdx].symInfo;

            for (int i = 0; i < possibleSymmetries.length; i++) {
                sym = possibleSymmetries[i];
                if (sym == null) continue;

                symLoc = Util.applySymmetry(loc, sym);
                symMapInfo = localMapInfos[Util.getMapLocationAsInt(symLoc)];
                if(symMapInfo == null) {
                    continue;
                }
                symFeature = symMapInfo.symInfo;

                if (symFeature != -1 && feature != symFeature) {
                    // System.out.println("GOT UPDATED SYMMETRY INFO: " + sym.toString() + " is invalid!");
                    possibleSymmetries[i] = null;
                    mode = Mode.RETURNING_WITH_INFO;
                    break;
                }
            }
        }
        // System.out.print("Bytecode after testing: " + Clock.getBytecodesLeft());
    }

    // TODO: Use up cheese if about to die. If attacking king, use up all of local cheese based on how many rounds we expect to survive.
    // Returns true if attacking a rat king.

    // Try to step away (back-strafe) from an adjacent enemy rat when we can't act.
// Returns true if we moved.
    private boolean strafeBackIfThreatAdjacent() throws GameActionException {
        if (!rc.isMovementReady()) return false;

        RobotInfo closest = null;
        int bestD = Integer.MAX_VALUE;

        // Only care about enemy BABY_RAT adjacent (distanceSquared <= 2 in BC grids)
        for (RobotInfo e : nearbyEnemies) {
            if (e == null) break;
            if (e.getType() != UnitType.BABY_RAT) continue;

            int d = myLoc.distanceSquaredTo(e.getLocation());
            if (d <= 2 && d < bestD) {
                bestD = d;
                closest = e;
            }
        }

        if (closest == null) return false;

        // "Opposite of enemy direction" (move away from enemy)
        Direction away = myLoc.directionTo(closest.getLocation()).opposite();

        // Try closest directions around "away" first (strafe-ish but still away)
        Direction[] opts = Util.closeDirections(away);
        for (Direction d : opts) {
            if (rc.canMove(d)) {
                rc.move(d);
                Util.addToIndicatorString("STRAFE_BACK");
                return true;
            }
        }

        // Fallback: any move that increases distance from the closest threat
        int cur = myLoc.distanceSquaredTo(closest.getLocation());
        Direction bestMove = null;
        int bestNew = cur;

        for (Direction d : Direction.allDirections()) {
            if (!rc.canMove(d)) continue;
            MapLocation n = myLoc.add(d);
            int nd = n.distanceSquaredTo(closest.getLocation());
            if (nd > bestNew) {
                bestNew = nd;
                bestMove = d;
            }
        }

        if (bestMove != null) {
            rc.move(bestMove);
            Util.addToIndicatorString("STRAFE_BACK_FALLBACK");
            return true;
        }

        return false;
    }

    public boolean attackLogic() throws GameActionException {
        
        // TODO: Run away (i.e. strafe backwards)?
        if(!rc.isActionReady()) {
            return strafeBackIfThreatAdjacent();
        }
        if (ratnapCarrying == Carrying.ENEMY && rc.canThrowRat()) {
            // if(ratnapCarrying == Carrying.ENEMY) {
                // if (rc.getRoundNum() - ratnapStart == 9) {
                    rc.throwRat();
                //     ratnapCarrying = Carrying.NONE;
                // }
                // TODO: have more advanced logic for if we're near a wall and want to chuck it at the wall
                // or even if we want to build a wall
            // }
        }

        

        // MapLocation bestBratToPickUp = null;
        MapLocation bestBratToAttack = null;
        int bestBratHealth = Integer.MAX_VALUE;
        int worstBratHealth = 0;
        MapLocation bestBratToRatnap = null;

        int enemyX = 0;
        int enemyY = 0;

        for(RobotInfo info : nearbyEnemies) {
            if (info == null) {
                break;
            } else {
                enemyX += info.getLocation().x;
                enemyY += info.getLocation().y;
                if(info.getType() == UnitType.RAT_KING){
                    Util.addToIndicatorString("Attack Mode: " + info.getLocation());
                    Util.tryMove(rc.getLocation().directionTo(info.getLocation()));
                    MapLocation attackLoc = rc.getLocation().add(rc.getLocation().directionTo(info.getLocation()));
                    if(rc.canAttack(attackLoc)){
                        rc.attack(attackLoc);
                    }
                    return true;

                } else if(info.getType() == UnitType.BABY_RAT){
                    if(info.getHealth() < bestBratHealth && Util.minMovesToReach(rc.getLocation(), info.getLocation()) <= 2){
                        bestBratHealth = info.getHealth();
                        bestBratToAttack = info.getLocation();
                    }
                    if(info.getHealth() > worstBratHealth && rc.getLocation().distanceSquaredTo(info.getLocation()) <= 2) {
                        worstBratHealth = info.getHealth();
                        bestBratToRatnap = info.getLocation();
                    }
                }
            }
        }


        myLoc = rc.getLocation();

        if (bestBratToRatnap != null) {
            if (rc.canCarryRat(bestBratToRatnap)) {
                rc.carryRat(bestBratToRatnap);
                if (rc.canThrowRat()) {
                    rc.throwRat();
                } else {
                    ratnapCarrying = Carrying.ENEMY;
                    ratnapStart = rc.getRoundNum();
                }
                
            }
        }

        if (enemies > 0 && rc.isActionReady() && trappingAllowedForAttacking()) {
            enemyX /= enemies;
            enemyY /= enemies;
            Direction[] trapBuilding = Util.closeDirections(myLoc.directionTo(new MapLocation(enemyX, enemyY)));
            MapLocation trapLoc;
            for (Direction dir : trapBuilding) {
                trapLoc = myLoc.add(dir);
                if (rc.canPlaceRatTrap(trapLoc)) {
                    rc.placeRatTrap(trapLoc);
                    break;
                }
            }
        }

        if(rc.isActionReady() && bestBratToAttack != null){
            Util.addToIndicatorString("Attack Mode: " + bestBratToAttack);
            if(rc.canAttack(bestBratToAttack)){
                rc.attack(bestBratToAttack);
                return false;
            } else {
                Util.tryMove(rc.getLocation().directionTo(bestBratToAttack));
                if(rc.canAttack(bestBratToAttack)){
                    rc.attack(bestBratToAttack);
                }
                return true;
            }
        }
        if (rc.isActionReady() && cats > 0) {
            // nearbyRobots = rc.senseNearbyRobots(rc.getType().getVisionRadiusSquared(), Team.NEUTRAL);
            MapLocation bestCatToAttack = null;
            int bestCatHealth = Integer.MAX_VALUE;
            for(RobotInfo info : nearbyCats) {
                if (info == null) {
                    break;
                } else if(info.getHealth() < bestCatHealth && rc.canAttack(bestCatToAttack)){
                    bestCatHealth = info.getHealth();
                    bestCatToAttack = info.getLocation();
                }
            }

            if(bestCatToAttack != null) {
                rc.attack(bestCatToAttack);
            }
        }
        

        return false;
    }

    private boolean canSeeAnyEnemyBabyRatNow() throws GameActionException {
        RobotInfo[] rs = rc.senseNearbyRobots();
        for (RobotInfo r : rs) {
            if (r.getType() == UnitType.BABY_RAT && r.getTeam() != rc.getTeam()) {
                return true;
            }
        }
        return false;
    }

    private boolean doEvadeScanThenOrbit() throws GameActionException {
        // IMPORTANT: In many Battlecode engines, turning consumes movement readiness.
        // So we gate on rc.isMovementReady() for both turning/moving.
        if (!rc.isMovementReady()) return false;

        Direction cur = rc.getDirection();
        if (cur == null || cur == Direction.CENTER) cur = Direction.NORTH;

        
        Direction targetFacing;
        if (evadeClockwise) {
            if (evadeScanStep == 0) targetFacing = cur.rotateRight().rotateRight(); // +90
            else if (evadeScanStep == 1) targetFacing = cur.opposite();             // 180
            else targetFacing = cur.rotateLeft().rotateLeft();                      // -90
        } else {
            if (evadeScanStep == 0) targetFacing = cur.rotateLeft().rotateLeft();   // -90
            else if (evadeScanStep == 1) targetFacing = cur.opposite();             // 180
            else targetFacing = cur.rotateRight().rotateRight();                    // +90
        }

        // Prefer turning first to reveal the adjacent attacker in your 90° cone
        // If your API has rc.canTurn(dir), use it. If not, just call rc.turn(dir).
        if(rc.canTurn(targetFacing)){
            rc.turn(targetFacing);
            evadeScanStep = (evadeScanStep + 1) % 3;
        } 
        // After turning, if we now see the enemy baby rat, don’t move — let attackLogic handle next.
        if (canSeeAnyEnemyBabyRatNow()) return true;

        // If still unseen, break adjacency + orbit:
        // sidestep relative to facing (tight circle)
        Direction side = evadeClockwise ? targetFacing.rotateRight() : targetFacing.rotateLeft();
        if (rc.canMove(side)) {
            rc.move(side);
            return true;
        }

        // fallback: back or any legal move
        Direction back = targetFacing.opposite();
        if (rc.canMove(back)) {
            rc.move(back);
            return true;
        }

        for (Direction d : Direction.allDirections()) {
            if (rc.canMove(d)) {
                rc.move(d);
                return true;
            }
        }

        return true; // we at least turned
    }

    public boolean handleUnseenBabyRatDamage() throws GameActionException {
        int curHealth = rc.getHealth();

        if (prevHealth == -1) {
            prevHealth = curHealth;
            return false;
        }

        int dmg = prevHealth - curHealth;
        prevHealth = curHealth;

        if (evadeTicks > 0) {
            if (canSeeAnyEnemyBabyRatNow()) {
                evadeTicks = 0;   
                evadeScanStep = 0;
                return false;
            }
            boolean acted = doEvadeScanThenOrbit();
            evadeTicks--;
            return acted; 
        }

        if (dmg <= 0) return false;

        if (dmg >= 50) {
            mode = Mode.RUN_AWAY_FROM_CAT;
            last_seen_cat = 0;
            return false;
        }

        if (!canSeeAnyEnemyBabyRatNow()) {
            evadeTicks = 3; // 3 turns of scan/orbit usually enough
            evadeScanStep = 0;
            evadeClockwise = (((rc.getRoundNum() ^ rc.getID()) & 1) == 0);

            boolean acted = doEvadeScanThenOrbit();
            evadeTicks--;
            return acted;
        }

        return false;
    }

    public int getNewSectorInfo(boolean delete) {
        int sectorId;
        while(!newSectorInfos.isEmpty()) {
            sectorId = newSectorInfos.peek();
            if(!Util.sectorIsMarkedUnexploredGlobally(sectorId)) {
                newSectorInfos.pop();
            } else {
                if(delete) {
                    newSectorInfos.pop();
                    // Not technically needed but added for peace of mind.
                    if(Util.sectorIsMarkedExplored(sectorId)) {
                        Util.markSectorExploredGlobally(sectorId);
                    } else {
                        Util.markSectorCheeseMineGlobally(sectorId);
                    }
                }
                return sectorId;
            }
        }
        return -1;
    }

    public void run() throws GameActionException {
        super.run();

        // if (rc.getRoundNum() > 100) {
        //     rc.resign();
        // }

        // Util.addToIndicatorString("targetLoc: " + targetLocation);
        if(mode == Mode.WAITING_FOR_ASSIGNMENT) {
            runWaitingForAssignmentLogic();
        }
        // Util.addToIndicatorString("targetLoc: " + targetLocation);
        
        handleUnseenBabyRatDamage();

        tryPickupAdjacentCheese(); // 250 bytecode

        updateNearbyRobots(); // 200 bytecode

        boolean movedWhileAttacking = attackLogic();
        if(movedWhileAttacking){
            return;
        }

        // If still waiting for assignment, and its been 5 rounds since last request sent.
        if(mode == Mode.WAITING_FOR_ASSIGNMENT) {
            targetLocation = findNearestKrat(targetLocation);
            nav.goTo(targetLocation, NavigationMode.BUGNAV);
            if(rc.getRoundNum() - lastRequestSentRound > 5) {
                Util.addToIndicatorString("Sending assignment request, prev sent on round " + lastRequestSentRound);
                squeakingComms.sendAssignmentRequest();
                lastRequestSentRound = rc.getRoundNum();
            }
        }
        
        // Util.addToIndicatorString("targetLoc: " + targetLocation);
        MapInfo[] nearLocInfos = rc.senseNearbyMapInfos();

        // We don't scan for symmetry on the spawn round cuz its too much bytecode (w/ constructors and initializations and shit).
        boolean scanForSymmetry = rc.getRoundNum() > roundSpawned && !symmetryDetermined;
        updateLocalMap(nearLocInfos, scanForSymmetry);

        RobotInfo nearestCat = null;
        int bestD = Integer.MAX_VALUE;
        boolean anyCatFacingUs = false;

        for (RobotInfo cat : nearbyCats) {
            if (cat == null) break;

            int d = myLoc.distanceSquaredTo(cat.getLocation());
            if (d < bestD) {
                bestD = d;
                nearestCat = cat;
            }

            // if you have catFacingUs(cat) helper:
            if (catFacingUs(cat)) {
                anyCatFacingUs = true;
            }
        }

        if (nearestCat != null) {
            if (anyCatFacingUs) {
                mode = Mode.RUN_AWAY_FROM_CAT;
                last_seen_cat_Location = nearestCat.getLocation();
                last_seen_cat = 0;
                Util.addToIndicatorString("CAT->RUN");
            } else {
                // do NOT force run away; allow your shadow/attack logic to run
                Util.addToIndicatorString("CAT->SHADOW");
                // optionally store nearestCat somewhere if you want
            }
        }

        if (nearestCat != null && !anyCatFacingUs) {
            if (handleCatMicro()) return;   // shadows behind / attacks if safe
        }
        if (mode == Mode.RUN_AWAY_FROM_CAT) {
            run_away_from_cat();
            // optionally return if you moved already
        }

        // Util.addToIndicatorString("targetLoc: " + targetLocation);


        if(!rc.isMovementReady()){
            return;
        }

        if (mode == Mode.MINING) {
            runMiningLogic();
        }

        if (mode == Mode.DEPOSITING) {
            runDepositingLogic();
        }

        if(mode == Mode.RETURNING_WITH_INFO) {
            runReturningWithInfoLogic();

        }
        if(mode == Mode.RUN_AWAY_FROM_CAT){
            Util.addToIndicatorString(mode.toString());
            run_away_from_cat();
        }
        // Util.addToIndicatorString("targetLoc: " + targetLocation);    

        if(mode == Mode.EXPLORING) {
            runExploringLogic();
        }
        // Util.addToIndicatorString("targetLoc: " + targetLocation);
    }

    public void updateLocalMap(MapInfo[] nearLocInfos, boolean scanForSymmetry) throws GameActionException {
        bestCheese = null;
        int bestCheeseHeuristic = 0;
        MapInfo mi;
        LocalMapInfo symMapInfo;
        MapLocation mapLoc;
        MapLocation symLoc;
        int sectorId;
        int mapLocIdx;
        int feature;
        int symFeature;
        boolean is_new_info;
        for (int i = 0; i < nearLocInfos.length; i++) {
            mi = nearLocInfos[i];
            mapLoc = mi.getMapLocation();
            mapLocIdx = Util.getMapLocationAsInt(mapLoc);
            sectorId = Util.getSectorIdFromLocation(mapLoc);
            feature = Util.mapInfo2int(mi);

            if(localMapInfos[mapLocIdx] == null) {
                is_new_info = true;
                localMapInfos[mapLocIdx] = new LocalMapInfo(mi, feature, 0);
            } else if(localMapInfos[mapLocIdx].mapInfo == null) {
                localMapInfos[mapLocIdx].mapInfo = mi;
                localMapInfos[mapLocIdx].symInfo = feature;
                is_new_info = true;
            } else {
                localMapInfos[mapLocIdx].mapInfo = mi;
                is_new_info = false;
            }

            // Check for any new symmetry info.
            if(is_new_info && scanForSymmetry) {
                // symLoc = Util.applySymmetry(mapLoc, sym);
                // symFeature = Util.mapInfo2int(mapInfos[symLoc.x][symLoc.y]);
                if(possibleSymmetries[0] != null) {
                    symLoc = Util.applySymmetry(mapLoc, possibleSymmetries[0]);
                    symMapInfo = localMapInfos[Util.getMapLocationAsInt(symLoc)];
                    if(symMapInfo != null) {
                        symFeature = symMapInfo.symInfo;
                        if (symFeature != -1 && feature != symFeature) {
                            // System.out.println("GOT UPDATED SYMMETRY INFO: " + sym.toString() + " is invalid!");
                            possibleSymmetries[0] = null;
                            if(targetLocationType != LocationType.FRIENDLY_KRAT) {
                                pushLocation(findNearestKrat(targetLocation), LocationType.FRIENDLY_KRAT);
                            }
                            mode = Mode.RETURNING_WITH_INFO;
                        }
                    }
                }
                if(possibleSymmetries[1] != null) {
                    symLoc = Util.applySymmetry(mapLoc, possibleSymmetries[1]);
                    symMapInfo = localMapInfos[Util.getMapLocationAsInt(symLoc)];
                    if(symMapInfo != null) {
                        symFeature = symMapInfo.symInfo;
                        if (symFeature != -1 && feature != symFeature) {
                            // System.out.println("GOT UPDATED SYMMETRY INFO: " + sym.toString() + " is invalid!");
                            possibleSymmetries[1] = null;
                            if(targetLocationType != LocationType.FRIENDLY_KRAT) {
                                pushLocation(findNearestKrat(targetLocation), LocationType.FRIENDLY_KRAT);
                            }
                            mode = Mode.RETURNING_WITH_INFO;
                        }
                    }
                }
                if(possibleSymmetries[2] != null) {
                    symLoc = Util.applySymmetry(mapLoc, possibleSymmetries[2]);
                    symMapInfo = localMapInfos[Util.getMapLocationAsInt(symLoc)];
                    if(symMapInfo != null) {
                        symFeature = symMapInfo.symInfo;
                        if (symFeature != -1 && feature != symFeature) {
                            // System.out.println("GOT UPDATED SYMMETRY INFO: " + sym.toString() + " is invalid!");
                            possibleSymmetries[2] = null;
                            if(targetLocationType != LocationType.FRIENDLY_KRAT) {
                                pushLocation(findNearestKrat(targetLocation), LocationType.FRIENDLY_KRAT);
                            }
                            mode = Mode.RETURNING_WITH_INFO;
                        }
                    }
                }
            }

            if(is_new_info && Util.sectorIsMarkedUnexplored(sectorId)) {
                if(mi.hasCheeseMine()) {
                    newSectorInfos.push(sectorId);
                    Util.markSectorCheeseMine(sectorId);
                } else {
                    // TODO: temporary fix. want this to be 
                    if (sectorId < seenStatuses.length) {
                        int locIdx = Util.getSectorCellIndexFromLocation(mapLoc);
                        seenStatuses[sectorId] |= (1 << locIdx);
                        if(seenStatuses[sectorId] == Constants.SECTOR_FULLY_EXPLORED) {
                            newSectorInfos.push(sectorId);
                            Util.markSectorExplored(sectorId);
                        }
                    }
                }
            }

            // also want to adjust cheese mine if we already see enough friendlies there
            if (mi.hasCheeseMine() && (ignoringCheeseMines[sectorId] == 0 || rc.getRoundNum() - ignoringCheeseMines[sectorId] > 50) && shouldGoCheeseMine(mapLoc, sectorId)) { //targetCheeseMine == null && 
                targetCheeseMine = mapLoc;
                if (mode == Mode.EXPLORING) {
                    mode = Mode.MINING;
                    pushLocation(targetCheeseMine, LocationType.CHEESE_MINE);
                }
            }
            if(mi.getCheeseAmount() == 0){
                continue;
            }
            int cheeseHeuristic = mi.getCheeseAmount() / Util.minMovesToReach(myLoc, mapLoc); // Cheese heuristic is cheese amount / moves to reach
            if (cheeseHeuristic > bestCheeseHeuristic || (cheeseHeuristic == bestCheeseHeuristic)) {
                bestCheese = mapLoc;
                bestCheeseHeuristic = cheeseHeuristic;
            }

        }
    }

    public void runWaitingForAssignmentLogic() {
        Message[] incomingSqueaks = rc.readSqueaks(-1);
        for (Message msg : incomingSqueaks) {
            SqueakProcessReturn processReturn = squeakingComms.processSqueak(msg.getBytes());
            if(processReturn == null) continue;
            if(processReturn.returnType == SqueakProcessReturnType.ASSIGNMENT_RESPONSE){
                mode = (processReturn.assignmentResponseType == BratAssignmentType.MINER) ? Mode.MINING : Mode.EXPLORING;
                if(processReturn.assignmentResponseType == BratAssignmentType.MINER) {
                    targetLocation = Util.getSectorCenter(processReturn.assignmentResponseSectorId);
                    targetCheeseMine = targetLocation;
                } else {
                    targetLocation = null;
                }
            }
        }
    }

    public void runMiningLogic() throws GameActionException {
        // If you can pick up any cheese, do so.
        if (rc.getRawCheese() >= Constants.CHEESE_THRESHOLD_TO_DEPOSIT) {
            mode = Mode.DEPOSITING;
            targetLocation = null;
        }
        else if (bestCheese != null) {
            nav.goTo(bestCheese, NavigationMode.BUGNAV);
        }
        else {
            this.nav.circle(targetCheeseMine, 1,2);
        }
    }
    
    public void runDepositingLogic() throws GameActionException {
        Util.addToIndicatorString("tl0: " + targetLocation);
        if (targetLocationType != LocationType.FRIENDLY_KRAT) {
            pushLocation(findNearestKrat(targetLocation), LocationType.FRIENDLY_KRAT);
        } else {
            targetLocation = findNearestKrat(targetLocation);
        }
        
        
        this.nav.goTo(targetLocation, NavigationMode.BUGNAV);
        if (rc.canTransferCheese(targetLocation, rc.getRawCheese())) {
            rc.transferCheese(targetLocation, rc.getRawCheese());
            mode = Mode.EXPLORING;
            Util.addToIndicatorString("tl1: " + targetLocation);
            popLocation();
            Util.addToIndicatorString("tl2: " + targetLocation);

            // TODO: should this be here?
            if(targetLocationType == LocationType.CHEESE_MINE) {
                mode = Mode.MINING;
            }
            // targetLocation = null; // should we set it back to the old cheese mine location?
        }
        
    }
    
    public void runReturningWithInfoLogic() throws GameActionException {
        // If returning with symmetry info but that info is already known, switch back to exploring
        boolean newSymmetryInfo = Util.weHaveNewSymmetryInfo();
        int newSectorInfoIdx = getNewSectorInfo(false);
        if(!newSymmetryInfo && newSectorInfoIdx == -1) {
            mode = Mode.EXPLORING;
            popLocation();
            if(targetLocationType == LocationType.CHEESE_MINE) {
                mode = Mode.MINING;
            }
            Util.addToIndicatorString("NO NEW SYM INFO " + targetLocation + ", " + targetLocationType + ", " + mode);
        } else {
            targetLocation = findNearestKrat(targetLocation);
            Util.addToIndicatorString("RET TGT: " + targetLocation.toString());
            this.nav.goTo(targetLocation, NavigationMode.BUGNAV);
            if(rc.getLocation().distanceSquaredTo(targetLocation) <= GameConstants.SQUEAK_RADIUS_SQUARED){
                if(newSymmetryInfo) {
                    squeakingComms.sendSymmetryInfo(possibleSymmetries);
                    Util.addToIndicatorString("Sent Sym Info, Tloc idx: " + targetPointer);
                } else {
                    int newSectorInfoIdx1 = getNewSectorInfo(true);
                    int newSectorInfoIdx2 = getNewSectorInfo(true);
                    squeakingComms.sendSectorExplorationInfo(newSectorInfoIdx1, newSectorInfoIdx2);                        
                }

                // Indicates that we're done sending symmetry info / sector info
                if(getNewSectorInfo(false) == -1) {
                    mode = Mode.EXPLORING;
                    popLocation();
                    if(targetLocationType == LocationType.CHEESE_MINE) {
                        mode = Mode.MINING;
                    }
                }

            }
        }
    }
    
    public void runExploringLogic() throws GameActionException {
        // TODO: should all of this be commented in?
        // Check if we're done exploring whatever we were exploring.
        // TODO: Give up on sector exploration after some number of rounds (sector might be unreachable).
        int sectorToExplore = (targetLocation == null) ? -1 : Util.getSectorIdFromLocation(targetLocation);
        Util.addToIndicatorString("Sector at beginning: " + sectorToExplore);
        if(sectorToExplore != -1 && !Util.sectorIsMarkedUnexplored(sectorToExplore)){
            Util.addToIndicatorString("iif");
            if(Util.sectorIsMarkedUnexploredGlobally(sectorToExplore)) { // Need to return new info to krat.
                Util.addToIndicatorString("Returning with new sector info");
                sectorToExplore = -1;
                mode = Mode.RETURNING_WITH_INFO;
                pushLocation(findNearestKrat(targetLocation), LocationType.FRIENDLY_KRAT);
                return;
            }
            sectorToExplore = -1;
        }
        Util.addToIndicatorString("trf");

        // If we are exploring and either have no target or have reached our target, pick a new random target

        if (sectorToExplore == -1){
            if(rc.getRoundNum() == roundSpawned) {
                Util.addToIndicatorString("Getting new sector to explore dummy version cuz just spawned in");
                sectorToExplore = rng.nextInt(numSectors);
                Util.addToIndicatorString("Random sector 1: " + sectorToExplore);
            } else {
                Util.addToIndicatorString("Getting new sector to explore");
                // TODO: Get instructions from nearby krat on which sector to explore.

                sectorToExplore = Util.getRandomUnexploredSector();
                Util.addToIndicatorString("Random sector 2: " + sectorToExplore);

                if(sectorToExplore == -1){
                    Util.addToIndicatorString("ALL SECTORS EXPLORED");
                    return;
                }
            }
        }

        Util.addToIndicatorString("trf2");
        if(rc.getRoundNum() == roundSpawned) {
            targetLocation = Util.getSectorCenter(sectorToExplore);
        } else {
            targetLocation = Util.getUnexploredCellInSector(sectorToExplore, targetLocation);
        }
        Util.addToIndicatorString("trf3");

        // Setup scan
        if(targetLocation == null) {
            Util.logError("HOW IS IT STILL NULL?? " + sectorToExplore);
        }

    // if (targetLocation == null || mode == Mode.EXPLORING && rc.canSenseLocation(targetLocation)) {
    //     targetLocation = getRandomLocation();
    // }

        this.nav.goTo(targetLocation, NavigationMode.BUGNAV);
        Util.addToIndicatorString(targetLocation.toString());
        
        Util.logBytecode("Done");
    }
    
    public void updateNearbyRobots() {
        nearbyRobots = rc.senseNearbyRobots();
        friendlies = 0;
        enemies = 0;
        cats = 0;
        friendlyKratNearby = false;
        enemyKratNearby = false;
        for (RobotInfo ri : nearbyRobots) {
            if (ri.getTeam() == Team.NEUTRAL) {
                nearbyCats[cats] = ri;
                cats += 1;
            } else if (ri.getTeam() == myTeam) {
                if (ri.type == UnitType.RAT_KING) {
                    friendlyKratNearby = true;
                }
                nearbyFriendlies[friendlies] = ri;
                friendlies += 1;
            } else {
                if (ri.type == UnitType.RAT_KING) {
                    enemyKratNearby = true;
                }
                nearbyEnemies[enemies] = ri;
                enemies += 1;
            }
        }
        nearbyCats[cats] = null;
        nearbyFriendlies[friendlies] = null;
        nearbyEnemies[enemies] = null;
    }

    public boolean shouldGoCheeseMine(MapLocation cheesemine, int sectorId) throws GameActionException {
        if (myLoc.distanceSquaredTo(cheesemine) <= 6) {
            ignoringCheeseMines[sectorId] = 0;
            return true;
        }
        if (friendlies > 2 && rc.senseNearbyRobots(cheesemine, 6, myTeam).length > 2) {
            ignoringCheeseMines[sectorId] = rc.getRoundNum();
            return false;
        }
        ignoringCheeseMines[sectorId] = 0;
        return true;
    }
    
    public void pushLocation(MapLocation newTarget, LocationType type) {
        // this makes the current target be the top of the stack and makes the arguments the new target
        targetPointer = (targetPointer+1)%10;
        targetLocations[targetPointer] = targetLocation;
        targetLocTypes[targetPointer] = targetLocationType;
        targetLocation = newTarget;
        targetLocationType = type;
    }

    public void popLocation() {
        // this makes the new target be the top element of the stack
        targetLocation = targetLocations[targetPointer];
        if (targetLocations[targetPointer] == null) {

            targetLocation = getRandomLocation();
            targetLocationType = LocationType.EXPLORE;
        } else {
            targetLocationType = targetLocTypes[targetPointer];
        }
        targetPointer = (targetPointer-1)%10;
    }

    public MapLocation getRandomLocation() {
        return new MapLocation(rng.nextInt((mapWidth/Constants.SECTOR_WIDTH) * Constants.SECTOR_WIDTH), rng.nextInt((mapHeight/Constants.SECTOR_HEIGHT) * Constants.SECTOR_HEIGHT));
    }

    public boolean kratNeedsCheese() {
        if (rc.getGlobalCheese() < 2*(2000-rc.getRoundNum())/4) {
            // can krat survive 1/4 of the remaining game as is
            return true;
        } else {
            return false;
        }
    }

    public int[] numHitsToDie(boolean isOurTeam) {
        // true if it's us
        RobotInfo[] visibleTeam;
        int[] hits = new int[10];
        if (isOurTeam) {
            hits[(rc.getHealth()-1)/10] += 1;
            visibleTeam = nearbyFriendlies;
        } else {
            visibleTeam = nearbyEnemies;
        }
        
        for (RobotInfo ri : visibleTeam) {
            if (ri == null) {
                break;
            }
            if (ri.type == UnitType.BABY_RAT) {
                hits[(ri.getHealth()-1)/10] += 1;
            }
        }
        return hits;
    }

    public boolean inLosingFight() {
        if (enemies <= 0) {
            return false;
        }
        
        int[] cF = numHitsToDie(true);
        int[] cE = numHitsToDie(false);
        int kF = 0;
        while (cF[kF] == 0) {
            kF += 1;
        }
        int kE = 0;
        while (cE[kE] == 0) {
            kE += 1;
        }
        int remHitsF = (kF+1) * cF[kF];
        int remHitsE = (kE+1) * cE[kE];

        int friens = friendlies;
        int ens = enemies;

        while(true) {
            if (friens <= 0) {
                return true;
            } else if (enemies <= 0) {
                return true;
            }
            int rateF = friens;
            int rateE = ens;

            if (remHitsE*rateE < remHitsF*rateF) {
                remHitsE = 0;
                remHitsF -= rateE*remHitsE/rateF;
            } else {
                remHitsE -= rateF*remHitsF/rateE;
                remHitsF = 0;
            }

            if (remHitsE == 0) {
                enemies -= cE[kE];
                if (enemies <= 0) {
                    return false;
                }
                kE += 1;
                while (kE < 10 && cE[kE] == 0) {
                   kE += 1;
                }
                if (kE == 10) {
                    return false;
                }
                remHitsE = (kE+1)*cE[kE];
            }
            if (remHitsF == 0) {
                friens -= cF[kF];
                if (friens <= 0) {
                    return true;
                }
                kF += 1;
                while (kF < 10 && cF[kF] == 0) {
                   kF += 1;
                }
                if (kF == 10) {
                    return true;
                }
                remHitsF = (kF+1)*cF[kF];

            }
        }
    }

    public boolean trappingAllowedForAttacking() throws GameActionException {
        if (rc.senseNearbyRobots(8,oppTeam).length == 0) {
            return false;
        }
        if (rc.getAllCheese() < 30) {
            return false;
        }
        if (friendlyKratNearby) {// || rc.getHealth() <= 10) {
            return true;
        } else if (enemyKratNearby) {
            if (rc.getRawCheese() >= 30 || !kratNeedsCheese()) {
                return true;
            }
        } else if ((rc.getRawCheese() >= 30 || !kratNeedsCheese()) && inLosingFight()) {
            return true;
        }

        return false;

    }
}
