package basebot2;

import java.lang.reflect.AccessFlag.Location;

import battlecode.common.*;

enum Mode {
    EXPLORING,
    MINING,
    ATTACKING_CAT,
    ATTACKING_RAT,
    CHASING_RAT,
    DEPOSITING,
    RETURNING_WITH_SYMMETRY_INFO,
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

    // MapLocation[] targetLocations;
    MapLocation[] targetLocations = new MapLocation[10];
    LocationType[] targetLocTypes = new LocationType[10];
    int targetPointer = 0;


    MapLocation targetLocation;
    LocationType targetLocationType;
    Mode mode;

    MapLocation targetCheeseMine = null;
    MapLocation closestCheese;
    boolean newSymmetryInfo = false;

    Carrying ratnapCarrying = Carrying.NONE;
    int ratnapStart; // the round that you picked up the currently ratnapped rat
    int last_seen_cat; // the number of rounds it has been since the last cat has been seen (default: -1)
    MapLocation chasing_rat_location;
    MapLocation last_seen_cat_Location;
    
    int[][] ignoringCheeseMines; // round that we decided to ignore that cheese mine on

    RobotInfo[] nearbyRobots;
    RobotInfo[] nearbyFriendlies = new RobotInfo[23]; // 22 is maximum number of sensed infos
    RobotInfo[] nearbyEnemies = new RobotInfo[23];
    RobotInfo[] nearbyCats = new RobotInfo[23];

    int friendlies, enemies, cats;
    Mode prevNonCombatMode = Mode.EXPLORING;

    boolean inCombatMode() {
        return mode == Mode.ATTACKING_RAT || mode == Mode.ATTACKING_CAT;
    }

    static class AttackResult {
        boolean sawTarget;   // any rat/cat/king worth fighting
        boolean moved;       // we moved during attack handling
        AttackResult(boolean sawTarget, boolean moved) {
            this.sawTarget = sawTarget;
            this.moved = moved;
        }   
    }

    public Brat(RobotController rc) throws GameActionException {
        super(rc);
        mode = Mode.EXPLORING;
        mapInfos = new MapInfo[rc.getMapWidth()][rc.getMapHeight()];
        ignoringCheeseMines = new int[rc.getMapWidth()][rc.getMapHeight()];
    }

    // if it has been 10 rounds since you have last seen a cat, 
    public void run_away_from_cat() throws GameActionException{   
        Util.addToIndicatorString("hi my boi chicken");     
        if(last_seen_cat <= Constants.TIME_RUNNING_AWAY_FROM_CATS && last_seen_cat >= 0){ 
            // move away in opposite direction of the cat 
            System.out.println(last_seen_cat_Location);
            this.nav.moveAwayFrom(last_seen_cat_Location);
            rc.squeak(10); // attempting to draw away cat?
            last_seen_cat += 1;
        }
        else if(last_seen_cat > Constants.TIME_RUNNING_AWAY_FROM_CATS){
            last_seen_cat = -1;
            mode = Mode.EXPLORING;
        }
    }

    public void chasing_rat(MapLocation enemy_rat_Location) throws GameActionException{
        this.nav.goTo(enemy_rat_Location, NavigationMode.BUGNAV);
    }

    // If queryLocation is a krat, returns it, otherwise finds nearest krat.
    public MapLocation findNearestKrat(MapLocation queryLocation) throws GameActionException {
        int minDist = 61;
        MapLocation bestLoc = null;
        for (int i = 0; i < Constants.MAX_POSSIBLE_KRATS; i++) {
            AllyKratInfo kratInfo = comms.getAllyKratLoc(i);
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
        for (int i = 0; i < possibleSymmetries.length; i++) {
            SymmetryType sym = possibleSymmetries[i];
            if (sym == null) continue;

            for (int j = 0; j < nearLocInfos.length; j++) { //3*22*
                if (!newInfos[j]) continue;
                MapInfo mapInfo = nearLocInfos[j];
                int feature = Util.mapInfo2int(mapInfo);
                MapLocation loc = mapInfo.getMapLocation();
                MapLocation symLoc = Util.applySymmetry(loc, sym);
                MapInfo symMapInfo = mapInfos[symLoc.x][symLoc.y];
                if (symMapInfo == null) continue;
                int symFeature = Util.mapInfo2int(symMapInfo);

                if (feature != symFeature) {
                    System.out.println("GOT UPDATED SYMMETRY INFO: " + sym.toString() + " is invalid!");
                    possibleSymmetries[i] = null;
                    newSymmetryInfo = true;
                    mode = Mode.RETURNING_WITH_SYMMETRY_INFO;
                    break;
                }
            }
        }
        // System.out.print("Bytecode after testing: " + Clock.getBytecodesLeft());
    }

    // TODO: Use up cheese if about to die. If attacking king, use up all of local cheese based on how many rounds we expect to survive.
    // Returns true if attacking a rat king.
    public AttackResult attackLogic() throws GameActionException {
        boolean sawTarget = false;
        boolean moved = false;

        // If not action ready, we still might want to ratnap/throw? (you currently return early)
        // Keeping YOUR behavior: no attack logic if not action ready.
        if (!rc.isActionReady()) {
            return new AttackResult(false, false);
        }

        // Throw after 9 rounds of carrying
        if (ratnapCarrying == Carrying.ENEMY && rc.canThrowRat()) {
            if (rc.getRoundNum() - ratnapStart == 9) {
                rc.throwRat();
                ratnapCarrying = Carrying.NONE;
            }
        }

        // --- Find enemy rat targets ---
        // MapLocation bestBratToPickUp = null;
        MapLocation bestBratToAttack = null;
        int bestBratHealth = Integer.MAX_VALUE;
        int worstBratHealth = 0;
        MapLocation bestBratToRatnap = null;

        for (RobotInfo info : nearbyEnemies) {
            if (info == null) break;

            if (info.getType() == UnitType.RAT_KING) {
                sawTarget = true;

                Util.addToIndicatorString("Attack Mode: " + info.getLocation());

                // Move toward king (uses move) -> sets moved=true if movement happened
                boolean didMove = Util.tryMove(rc.getLocation().directionTo(info.getLocation()));
                moved |= didMove;

                MapLocation attackLoc = rc.getLocation().add(rc.getLocation().directionTo(info.getLocation()));
                if (rc.canAttack(attackLoc)) {
                    rc.attack(attackLoc);
                }

                return new AttackResult(true, moved);
            }

            if (info.getType() == UnitType.BABY_RAT) {
                sawTarget = true;

                if (info.getHealth() < bestBratHealth && Util.minMovesToReach(rc.getLocation(), info.getLocation()) <= 2) {
                    bestBratHealth = info.getHealth();
                    bestBratToAttack = info.getLocation();
                }

                if (info.getHealth() > worstBratHealth && rc.getLocation().distanceSquaredTo(info.getLocation()) <= 2) {
                    worstBratHealth = info.getHealth();
                    bestBratToRatnap = info.getLocation();
                }
            }
        }

        // Attack best brat
        if (bestBratToAttack != null) {
            Util.addToIndicatorString("Attack Mode: " + bestBratToAttack);

            if (rc.canAttack(bestBratToAttack)) {
                rc.attack(bestBratToAttack);
                return new AttackResult(true, false);
            } else {
                boolean didMove = Util.tryMove(rc.getLocation().directionTo(bestBratToAttack));
                moved |= didMove;

                if (rc.canAttack(bestBratToAttack)) {
                    rc.attack(bestBratToAttack);
                }
                return new AttackResult(true, moved);
            }
        }

        // Ratnap worst brat if possible
        if (bestBratToRatnap != null && rc.canCarryRat(bestBratToRatnap)) {
            rc.carryRat(bestBratToRatnap);
            ratnapCarrying = Carrying.ENEMY;
            ratnapStart = rc.getRoundNum();
            sawTarget = true;
        }

        // --- Cat targeting (keep it, but fix null bug) ---
        MapLocation bestCatToAttack = null;
        int bestCatHealth = Integer.MAX_VALUE;

        for (RobotInfo info : nearbyCats) {
            if (info == null) break;

            // Pick lowest health cat (or whatever you want)
            if (info.getHealth() < bestCatHealth) {
                bestCatHealth = info.getHealth();
                bestCatToAttack = info.getLocation();
            }
        }

        if (bestCatToAttack != null) {
            sawTarget = true;
            if (rc.canAttack(bestCatToAttack)) {
                rc.attack(bestCatToAttack);
            }
        }

        return new AttackResult(sawTarget, moved);
    }



    public void run() throws GameActionException {
        super.run();

        tryPickupAdjacentCheese();

        updateNearbyRobots();


        AttackResult ar = attackLogic();

        // Enter/exit combat mode based on whether there were targets
        if (ar.sawTarget) {
            if (!inCombatMode()) prevNonCombatMode = mode;

            // simple rule: if any enemies exist -> attacking rat, else attacking cat
            if (enemies > 0) mode = Mode.ATTACKING_RAT;
            else mode = Mode.ATTACKING_CAT;
        } else {
            if (inCombatMode()) mode = prevNonCombatMode;
        }

        if (ar.moved) return;



        Util.addToIndicatorString("targetLoc: " + targetLocation);
        MapInfo[] nearLocInfos = rc.senseNearbyMapInfos();
        boolean[] newInfos = new boolean[nearLocInfos.length];
        MapLocation bestCheese = null;
        int bestCheeseHeuristic = 0; // Cheese heuristic is cheese amount / moves to reach

        for (int i = 0; i < nearLocInfos.length; i++) {
            MapInfo mi = nearLocInfos[i];
            MapLocation mapLoc = mi.getMapLocation();
            if( mapInfos[mapLoc.x][mapLoc.y] == null) {
                newInfos[i] = true;
            }
            mapInfos[mapLoc.x][mapLoc.y] = mi;
            
            // also want to adjust cheese mine if we already see enough friendlies there
            if (mi.hasCheeseMine() && (ignoringCheeseMines[mapLoc.x][mapLoc.y] == 0 || rc.getRoundNum() - ignoringCheeseMines[mapLoc.x][mapLoc.y] > 50) && shouldGoCheeseMine(mapLoc)) { //targetCheeseMine == null && 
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

        RobotInfo[] sensed_robots = rc.senseNearbyRobots();
        for(RobotInfo currRobot: sensed_robots){
            if(currRobot.getType() == UnitType.CAT){
                mode = Mode.RUN_AWAY_FROM_CAT;
                last_seen_cat_Location = currRobot.getLocation();
                last_seen_cat = 0;
            }
            else if(currRobot.getType() == UnitType.BABY_RAT){
                if(currRobot.getTeam() != rc.getTeam()){
                    boolean check1 = Util.enemyFacingAway(rc.getLocation(), currRobot.getLocation(), currRobot.getDirection());
                    boolean check2 = currRobot.getHealth() <= rc.getHealth();
                    if(check1 || check2){
                        mode = Mode.CHASING_RAT;
                        chasing_rat_location = currRobot.getLocation();
                    }
                }   
            }
        }
        Util.addToIndicatorString(mode.toString());

        if(!symmetryDetermined) {
            testSymmetries(nearLocInfos, newInfos);
        }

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
                popLocation();
                mode = Mode.EXPLORING;
                // targetLocation = null; // should we set it back to the old cheese mine location?
            }
        }

        if(mode == Mode.RETURNING_WITH_SYMMETRY_INFO) {
            // If returning with symmetry info but that info is already known, switch back to exploring
            if(((possibleSymmetries[0] != null) == comms.getSymmetryPossible(0)) && 
               ((possibleSymmetries[1] != null) == comms.getSymmetryPossible(1)) && 
               ((possibleSymmetries[2] != null) == comms.getSymmetryPossible(2))) {
                mode = Mode.EXPLORING;
                popLocation();
                Util.addToIndicatorString("NO NEW SYM INFO");
            } else {
                targetLocation = findNearestKrat(targetLocation);
                Util.addToIndicatorString("RET TGT: " + targetLocation.toString());
                this.nav.goTo(targetLocation, NavigationMode.BUGNAV);
                if(rc.getLocation().distanceSquaredTo(targetLocation) <= GameConstants.SQUEAK_RADIUS_SQUARED){
                    comms.sendSymmetryInfo(possibleSymmetries);
                    mode = Mode.EXPLORING;
                    // targetLocation = null; // should we set it back to the old cheese mine location?
                    popLocation();
                }
            }
        }

        if(mode == Mode.CHASING_RAT){
            chasing_rat(chasing_rat_location);
        }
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

    public void updateNearbyRobots() {
        nearbyRobots = rc.senseNearbyRobots();
        friendlies = 0;
        enemies = 0;
        cats = 0;
        for (RobotInfo ri : nearbyRobots) {
            if (ri.getTeam() == Team.NEUTRAL) {
                nearbyCats[cats] = ri;
                cats += 1;
            } else if (ri.getTeam() == myTeam) {
                nearbyFriendlies[friendlies] = ri;
                friendlies += 1;
            } else {
                nearbyEnemies[enemies] = ri;
                enemies += 1;
            }
        }
        nearbyCats[cats] = null;
        nearbyFriendlies[friendlies] = null;
        nearbyEnemies[enemies] = null;
    }

    public boolean shouldGoCheeseMine(MapLocation cheesemine) throws GameActionException {
        if (myLoc.distanceSquaredTo(cheesemine) <= 6) {
            ignoringCheeseMines[cheesemine.x][cheesemine.y] = 0;
            return true;
        }
        if (friendlies > 2 && rc.senseNearbyRobots(cheesemine, 6, myTeam).length > 2) {
            ignoringCheeseMines[cheesemine.x][cheesemine.y] = rc.getRoundNum();
            return false;
        }
        ignoringCheeseMines[cheesemine.x][cheesemine.y] = 0;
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
