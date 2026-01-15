package commsbot;

import battlecode.common.*;

enum Mode {
    EXPLORING,
    MINING,
    ATTACKING_CAT,
    ATTACKING_RAT,
    DEPOSITING,
    RETURNING_WITH_INFO,
    RUN_AWAY_FROM_CAT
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

    // Local sector info
    int[] newSectorInfos;
    int newSectorStartIdx = 0;
    int newSectorEndIdx = 0;



    // MapLocation[] targetLocations;

    MapLocation targetLocation;
    LocationType targetLocationType;
    Mode mode;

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

    // int[][] ignoringCheeseMines; // round that we decided to ignore that cheese mine on
    int[] ignoringCheeseMines; // round that we decided to ignore that cheese mine on (indexed by sectorId)

    RobotInfo[] nearbyRobots;
    RobotInfo[] nearbyFriendlies; // 22 is maximum number of sensed infos
    RobotInfo[] nearbyEnemies;
    RobotInfo[] nearbyCats;

    int friendlies, enemies, cats;

    public Brat(RobotController rc) throws GameActionException {
        super(rc);
        Util.logBytecode("Start of brat init");
        mode = Mode.EXPLORING;
        mapInfos = new MapInfo[rc.getMapWidth()][rc.getMapHeight()];
        // ignoringCheeseMines = new int[rc.getMapWidth()][rc.getMapHeight()];
        ignoringCheeseMines = new int[numSectors];
        newSectorInfos = new int[numSectors];
        Util.logBytecode("End of brat init");
    }

    // if it has been 10 rounds since you have last seen a cat, 
    public void run_away_from_cat() throws GameActionException{   
        Util.addToIndicatorString("hi my boi chicken");     
        if(last_seen_cat <= Constants.TIME_RUNNING_AWAY_FROM_CATS && last_seen_cat >= 0){ 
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
        if (bestLoc == null) Util.logError("No krats alive??"); //shouldn't happen
        return bestLoc;
    }

    // Update this to only test new info.
    // Uses 3k bytecode on spawn round, ~1k bytecode on average.
    public void testSymmetries(MapInfo[] nearLocInfos, boolean[] newInfos) {
        // System.out.print("Bytecode before testing: " + Clock.getBytecodesLeft());
        MapInfo mapInfo, symMapInfo;
        int feature, symFeature;
        MapLocation loc, symLoc;

        for (int j = 0; j < nearLocInfos.length; j++) { //3*22*
            if (!newInfos[j]) continue;
            mapInfo = nearLocInfos[j];
            feature = Util.mapInfo2int(mapInfo);
            loc = mapInfo.getMapLocation();

            for (int i = 0; i < possibleSymmetries.length; i++) {
                SymmetryType sym = possibleSymmetries[i];
                if (sym == null) continue;

                symLoc = Util.applySymmetry(loc, sym);
                symMapInfo = mapInfos[symLoc.x][symLoc.y];
                if (symMapInfo == null) continue;
                symFeature = Util.mapInfo2int(symMapInfo);

                if (feature != symFeature) {
                    System.out.println("GOT UPDATED SYMMETRY INFO: " + sym.toString() + " is invalid!");
                    possibleSymmetries[i] = null;
                    mode = Mode.RETURNING_WITH_INFO;
                    Util.addToIndicatorString("Switching mode to " + mode.toString());
                    break;
                }
            }
        }


        // for (int i = 0; i < possibleSymmetries.length; i++) {
        //     SymmetryType sym = possibleSymmetries[i];
        //     if (sym == null) continue;

        //     for (int j = 0; j < nearLocInfos.length; j++) { //3*22*
        //         if (!newInfos[j]) continue;
        //         mapInfo = nearLocInfos[j];
        //         feature = Util.mapInfo2int(mapInfo);
        //         loc = mapInfo.getMapLocation();
        //         symLoc = Util.applySymmetry(loc, sym);
        //         symMapInfo = mapInfos[symLoc.x][symLoc.y];
        //         if (symMapInfo == null) continue;
        //         symFeature = Util.mapInfo2int(symMapInfo);

        //         if (feature != symFeature) {
        //             System.out.println("GOT UPDATED SYMMETRY INFO: " + sym.toString() + " is invalid!");
        //             possibleSymmetries[i] = null;
        //             mode = Mode.RETURNING_WITH_INFO;
        //             Util.addToIndicatorString("Switching mode to " + mode.toString());
        //             break;
        //         }
        //     }
        // }
        // System.out.print("Bytecode after testing: " + Clock.getBytecodesLeft());
    }

    public boolean friendlyAtLocation(MapLocation loc) {
        if(rc.getLocation().equals(loc)) {
            return true;
        }
        for(RobotInfo info : nearbyFriendlies) {
            if(info.getLocation().equals(loc)) {
                return true;
            }
        }
        return false;
    }

    // TODO: Use up cheese if about to die. If attacking king, use up all of local cheese based on how many rounds we expect to survive.
    // Returns true if attacking a rat king.
    public boolean attackLogic() throws GameActionException {
        
        // TODO: Run away (i.e. strafe backwards)?
        if(!rc.isActionReady()) {
            return false;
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
        for(RobotInfo info : nearbyEnemies) {
            if(info.getType() == UnitType.RAT_KING){
                Util.addToIndicatorString("Attack Mode: " + info.getLocation());
                Util.tryMove(rc.getLocation().directionTo(info.getLocation()));
                MapLocation attackLoc = rc.getLocation().add(rc.getLocation().directionTo(info.getLocation()));
                if(rc.canAttack(attackLoc)){
                    rc.attack(attackLoc);
                }
                return true;

            } else if(info.getType() == UnitType.BABY_RAT){
                // This rat is currently picked up by a friendly rat, so ignore it.
                // TODO: Uncomment this!
                // if(friendlyAtLocation(info.getLocation()) && info.getCarryingRobot() == null){
                //     continue;
                // }
                if(info.getHealth() < bestBratHealth && Util.minMovesToReach(rc.getLocation(), info.getLocation()) <= 2){
                    Util.addToIndicatorString("Considering attack: " + info.getLocation() + "," + info.getTeam());
                    bestBratHealth = info.getHealth();
                    bestBratToAttack = info.getLocation();
                    rc.senseRobotAtLocation(info.getLocation());
                }
                if(info.getHealth() > worstBratHealth && rc.getLocation().distanceSquaredTo(info.getLocation()) <= 2) {
                    worstBratHealth = info.getHealth();
                    bestBratToRatnap = info.getLocation();
                }
            }
        }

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

        if(bestBratToAttack != null){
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

    public boolean weHaveNewSymmetryInfo() throws GameActionException {
        return ((possibleSymmetries[0] == null) && sharedComms.getSymmetryPossible(0)) || 
                ((possibleSymmetries[1] == null) && sharedComms.getSymmetryPossible(1)) || 
                ((possibleSymmetries[2] == null) && sharedComms.getSymmetryPossible(2));
    }

    public int getNewSectorInfo(boolean delete) {
        int sectorId;
        for(int i = newSectorStartIdx; i < newSectorEndIdx; i++) {
            // Check if sector is still not globally updated.
            sectorId = newSectorInfos[i];
            if(Util.sectorIsMarkedUnexploredGlobally(sectorId)) {
                newSectorStartIdx++;
            } else {
                if(delete) {
                    newSectorStartIdx++;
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
        Util.logBytecode("Beginning of brat run");
        handleUnseenBabyRatDamage();
        tryPickupAdjacentCheese();
        updateNearbyRobots();

        boolean movedWhileAttacking = attackLogic();
        if(movedWhileAttacking){
            return;
        }

        Util.logBytecode("after attack logic");

        Util.addToIndicatorString("targetLoc: " + targetLocation);
        MapInfo[] nearLocInfos = rc.senseNearbyMapInfos();
        boolean[] newInfos = new boolean[nearLocInfos.length];
        MapLocation bestCheese = null;
        int bestCheeseHeuristic = 0; // Cheese heuristic is cheese amount / moves to reach

        for (int i = 0; i < nearLocInfos.length; i++) {
            MapInfo mi = nearLocInfos[i];
            MapLocation mapLoc = mi.getMapLocation();
            int sectorId = Util.getSectorIdFromLocation(mapLoc);
            
            if(mi.hasCheeseMine() && Util.sectorIsMarkedUnexplored(sectorId)) {
                newSectorInfos[newSectorEndIdx] = sectorId;
                newSectorEndIdx++;
                Util.markSectorCheeseMine(sectorId);
            }

            // also want to adjust cheese mine if we already see enough friendlies there
            // if (mi.hasCheeseMine() && (ignoringCheeseMines[mapLoc.x][mapLoc.y] == 0 || rc.getRoundNum() - ignoringCheeseMines[mapLoc.x][mapLoc.y] > 50) && shouldGoCheeseMine(mapLoc)) { //targetCheeseMine == null && 
            // if (mi.hasCheeseMine() && (ignoringCheeseMines[sectorId] == 0 || rc.getRoundNum() - ignoringCheeseMines[sectorId] > 50) && shouldGoCheeseMine(mapLoc)) { //targetCheeseMine == null && 
            if (mi.hasCheeseMine() && (ignoringCheeseMines[sectorId] == 0 || rc.getRoundNum() - ignoringCheeseMines[sectorId] > 50)) { //targetCheeseMine == null && 
                Util.addToIndicatorString("THINKING ABT IT");
                if(shouldGoCheeseMine(mapLoc)){
                    Util.addToIndicatorString("SHOULD GO");
                    targetCheeseMine = mapLoc;
                    if (mode == Mode.EXPLORING) {
                        mode = Mode.MINING;
                        pushLocation(targetCheeseMine, LocationType.CHEESE_MINE);
                    }
                }
            }

            if(mi.getCheeseAmount() != 0){
                int cheeseHeuristic = mi.getCheeseAmount() / Util.minMovesToReach(myLoc, mapLoc); // Cheese heuristic is cheese amount / moves to reach
                if (cheeseHeuristic > bestCheeseHeuristic || (cheeseHeuristic == bestCheeseHeuristic)) {
                    bestCheese = mapLoc;
                    bestCheeseHeuristic = cheeseHeuristic;
                }
            }

            if(mapInfos[mapLoc.x][mapLoc.y] == null) {
                newInfos[i] = true;
                int locIdx = Util.getSectorCellIndexFromLocation(mapLoc);
                seenStatuses[sectorId] |= (1 << locIdx);
                if(seenStatuses[sectorId] == Constants.SECTOR_FULLY_EXPLORED && Util.sectorIsMarkedUnexplored(sectorId)) {
                    newSectorInfos[newSectorEndIdx] = sectorId;
                    newSectorEndIdx++;
                    Util.markSectorExplored(sectorId);
                }
            }
            mapInfos[mapLoc.x][mapLoc.y] = mi;

        }
        RobotInfo[] sensed_robots = rc.senseNearbyRobots();
        for(RobotInfo currRobot: sensed_robots){
            if(currRobot.getType() == UnitType.CAT){
                mode = Mode.RUN_AWAY_FROM_CAT;
                last_seen_cat_Location = currRobot.getLocation();
                last_seen_cat = 0;
            }
        }
        Util.addToIndicatorString(mode.toString());

        Util.logBytecode("after sensing logic");

        if(!symmetryDetermined) {
            testSymmetries(nearLocInfos, newInfos);
        }

        Util.logBytecode("after symmetry logic");

        if(!rc.isMovementReady()){
            return;
        }

        if (mode == Mode.MINING) {
            // If you can pick up any cheese, do so.
            if (rc.getRawCheese() > 50) {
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

        if (mode == Mode.DEPOSITING) {
            pushLocation(findNearestKrat(targetLocation), LocationType.FRIENDLY_KRAT);
            this.nav.goTo(targetLocation, NavigationMode.BUGNAV);
            if (rc.canTransferCheese(targetLocation, rc.getRawCheese())) {
                rc.transferCheese(targetLocation, rc.getRawCheese());
                mode = Mode.EXPLORING;
                popLocation();
                // targetLocation = null; // should we set it back to the old cheese mine location?
            }
        }

        Util.logBytecode("after some logic");

        // if(mode == Mode.RETURNING_WITH_INFO) {
        //     boolean hasNewSymmetryInfo = weHaveNewSymmetryInfo();
        //     boolean hasNewSectorInfo = getNewSectorInfo(false) != -1;
        //     // If returning with symmetry / sector info but that info is already known, switch back to exploring
        //     if(!hasNewSymmetryInfo && !hasNewSectorInfo){
        //         mode = Mode.EXPLORING;
        //         popLocation();
        //         Util.addToIndicatorString("NO NEW INFO");
        //     } else {
        //         targetLocation = findNearestKrat(targetLocation);
        //         Util.addToIndicatorString("RET TGT: " + targetLocation.toString());
        //         this.nav.goTo(targetLocation, NavigationMode.BUGNAV);
        //         if(rc.getLocation().distanceSquaredTo(targetLocation) <= GameConstants.SQUEAK_RADIUS_SQUARED){

        //             // Send new info once we're within the squeak radius.
        //             if(hasNewSymmetryInfo) {
        //                 squeakingComms.sendSymmetryInfo(possibleSymmetries);
        //             }
        //             else if(hasNewSectorInfo) {
        //                 int newSectorInfoIdx1 = getNewSectorInfo(true);
        //                 int newSectorInfoIdx2 = getNewSectorInfo(true);
        //                 squeakingComms.sendSectorExplorationInfo(newSectorInfoIdx1, newSectorInfoIdx2);
        //             }

        //             // Check if we're done sending info.

        //             hasNewSymmetryInfo = weHaveNewSymmetryInfo();
        //             hasNewSectorInfo = getNewSectorInfo(false) != -1;

        //             if(!hasNewSymmetryInfo && !hasNewSectorInfo){
        //                 Util.addToIndicatorString("FINISHED SENDING INFO");
        //                 mode = Mode.EXPLORING;
        //                 popLocation();
        //                 return;
        //             }
        //         }
        //     }
        // }

        if(mode == Mode.RETURNING_WITH_INFO) {
            boolean hasNewSymmetryInfo = weHaveNewSymmetryInfo();
            // If returning with symmetry / sector info but that info is already known, switch back to exploring
            if(!hasNewSymmetryInfo) {
                mode = Mode.EXPLORING;
                popLocation();
                Util.addToIndicatorString("NO NEW INFO");
            } else {
                targetLocation = findNearestKrat(targetLocation);
                Util.addToIndicatorString("RET TGT: " + targetLocation.toString());
                this.nav.goTo(targetLocation, NavigationMode.BUGNAV);
                if(rc.getLocation().distanceSquaredTo(targetLocation) <= GameConstants.SQUEAK_RADIUS_SQUARED){

                    // Send new info once we're within the squeak radius.
                    if(hasNewSymmetryInfo) {
                        squeakingComms.sendSymmetryInfo(possibleSymmetries);
                    }

                    // Check if we're done sending info.
                    hasNewSymmetryInfo = weHaveNewSymmetryInfo();

                    if(!hasNewSymmetryInfo){
                        Util.addToIndicatorString("FINISHED SENDING INFO");
                        mode = Mode.EXPLORING;
                        popLocation();
                        return;
                    }
                }
            }
        }

        Util.logBytecode("after some more logic");

        if(mode == Mode.RUN_AWAY_FROM_CAT){
            Util.addToIndicatorString(mode.toString());

            run_away_from_cat();
            // how to debug give me an example
            Util.addToIndicatorString("wow i can addd using this nice function srikar made");
        }

        // If we are exploring and either have no target or have reached our target, pick a new random target
        if (targetLocation == null || mode == Mode.EXPLORING && rc.canSenseLocation(targetLocation)) {
            targetLocation = getRandomLocation();
        }

        this.nav.goTo(targetLocation, NavigationMode.BUGNAV);
        Util.addToIndicatorString(targetLocation.toString());
    }

    public void updateNearbyRobots() throws GameActionException {
        nearbyRobots = rc.senseNearbyRobots();
        nearbyCats = rc.senseNearbyRobots(rc.getType().getVisionRadiusSquared(), Team.NEUTRAL);
        nearbyFriendlies = rc.senseNearbyRobots(rc.getType().getVisionRadiusSquared(), rc.getTeam());
        nearbyEnemies = rc.senseNearbyRobots(rc.getType().getVisionRadiusSquared(), rc.getTeam().opponent());

        cats = nearbyCats.length;
        friendlies = nearbyFriendlies.length;
        enemies = nearbyEnemies.length;

        // friendlies = 0;
        // enemies = 0;
        // cats = 0;
        // for (RobotInfo ri : nearbyRobots) {
        //     if (ri.getTeam() == Team.NEUTRAL) {
        //         nearbyCats[cats] = ri;
        //         cats += 1;
        //     } else if (ri.getTeam() == myTeam) {
        //         nearbyFriendlies[friendlies] = ri;
        //         friendlies += 1;
        //     } else {
        //         nearbyEnemies[enemies] = ri;
        //         enemies += 1;
        //     }
        // }
        // nearbyCats[cats] = null;
        // nearbyFriendlies[friendlies] = null;
        // nearbyEnemies[enemies] = null;
    }

    public boolean shouldGoCheeseMine(MapLocation cheesemine) throws GameActionException {
        if (myLoc.distanceSquaredTo(cheesemine) <= 6) {
            // ignoringCheeseMines[cheesemine.x][cheesemine.y] = 0;
            ignoringCheeseMines[Util.getSectorIdFromLocation(cheesemine)] = 0;
            return true;
        }
        if (friendlies > 2 && rc.senseNearbyRobots(cheesemine, 6, myTeam).length > 2) {
            // ignoringCheeseMines[cheesemine.x][cheesemine.y] = rc.getRoundNum();
            ignoringCheeseMines[Util.getSectorIdFromLocation(cheesemine)] = rc.getRoundNum();
            return false;
        }
        // ignoringCheeseMines[cheesemine.x][cheesemine.y] = 0;
        ignoringCheeseMines[Util.getSectorIdFromLocation(cheesemine)] = 0;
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
        return new MapLocation(rng.nextInt(mapWidth), rng.nextInt(mapHeight));
    }
}
