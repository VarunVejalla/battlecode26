package basebot2;

import battlecode.common.*;

enum Mode {
    EXPLORING,
    MINING,
    ATTACKING_CAT,
    ATTACKING_RAT,
    DEPOSITING,
    RETURNING_WITH_SYMMETRY_INFO
}

public class Brat extends Robot {

    MapInfo[][] mapInfos;

    MapLocation targetLocation;
    Mode mode;

    MapLocation targetCheeseMine = null;
    MapLocation closestCheese;
    boolean newSymmetryInfo = false;

    public Brat(RobotController rc) throws GameActionException {
        super(rc);
        mode = Mode.EXPLORING;
        mapInfos = new MapInfo[rc.getMapWidth()][rc.getMapHeight()];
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
    public boolean attackLogic() throws GameActionException {
        RobotInfo[] nearbyRobots = rc.senseNearbyRobots(rc.getType().getVisionRadiusSquared(), rc.getTeam().opponent());
        // MapLocation bestBratToPickUp = null;
        MapLocation bestBratToAttack = null;
        int bestBratHealth = Integer.MAX_VALUE;
        for(RobotInfo info : nearbyRobots) {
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
            }
        }

        // TODO: Run away (i.e. strafe backwards)?
        if(!rc.isActionReady()) {
            return false;
        }

        if(bestBratToAttack != null){
            Util.addToIndicatorString("Attack Mode: " + bestBratToAttack);
            if(rc.canAttack(bestBratToAttack)){
                rc.attack(bestBratToAttack);
            } else {
                Util.tryMove(rc.getLocation().directionTo(bestBratToAttack));
                rc.attack(bestBratToAttack);
            }
            return false;
        }

        nearbyRobots = rc.senseNearbyRobots(rc.getType().getVisionRadiusSquared(), Team.NEUTRAL);
        MapLocation bestCatToAttack = null;
        int bestCatHealth = Integer.MAX_VALUE;
        for(RobotInfo info : nearbyRobots) {
            if(info.getHealth() < bestCatHealth && rc.canAttack(bestCatToAttack)){
                bestCatHealth = info.getHealth();
                bestCatToAttack = info.getLocation();
            }
        }

        if(bestCatToAttack != null) {
            rc.attack(bestCatToAttack);
        }

        return false;
    }

    public void run() throws GameActionException {
        super.run();

        boolean attackingKing = attackLogic();
        if(attackingKing){
            return;
        }

        Util.addToIndicatorString("targetLoc: " + targetLocation);
        MapInfo[] nearLocInfos = rc.senseNearbyMapInfos();
        boolean[] newInfos = new boolean[nearLocInfos.length];
        MapLocation bestCheese = null;
        int bestCheeseAmount = 0;
        for (int i = 0; i < nearLocInfos.length; i++) {
            MapInfo mi = nearLocInfos[i];
            MapLocation mapLoc = mi.getMapLocation();
            if( mapInfos[mapLoc.x][mapLoc.y] == null) {
                newInfos[i] = true;
            }
            mapInfos[mapLoc.x][mapLoc.y] = mi;
            
            // also want to adjust cheese mine if we already see enough friendlies there
            if (mi.hasCheeseMine()) { //targetCheeseMine == null && 
                targetCheeseMine = mapLoc;
                if (mode == Mode.EXPLORING) {
                    mode = Mode.MINING;
                    targetLocation = targetCheeseMine;
                }
            }
            if ((mode == Mode.EXPLORING || mode == Mode.MINING) && myLoc.distanceSquaredTo(mapLoc) <= 2 && mi.getCheeseAmount() > bestCheeseAmount) {
                bestCheese = mapLoc;
                bestCheeseAmount = mi.getCheeseAmount();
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
            if (bestCheese != null && rc.canPickUpCheese(bestCheese)) {
                rc.pickUpCheese(bestCheese);
            }
            if (rc.getRawCheese() > 50) {
                mode = Mode.DEPOSITING;
                targetLocation = null;
            }
            else {
                this.nav.circle(targetCheeseMine, 2,4);
            }
        }

        if (mode == Mode.DEPOSITING) {
            targetLocation = findNearestKrat(targetLocation);
            this.nav.goTo(targetLocation, NavigationMode.BUGNAV);
            if (rc.canTransferCheese(targetLocation, rc.getRawCheese())) {
                rc.transferCheese(targetLocation, rc.getRawCheese());
                mode = Mode.EXPLORING;
                targetLocation = null; // should we set it back to the old cheese mine location?
            }
        }

        if(mode == Mode.RETURNING_WITH_SYMMETRY_INFO) {
            // If returning with symmetry info but that info is already known, switch back to exploring
            if(((possibleSymmetries[0] != null) == comms.getSymmetryPossible(0)) && 
               ((possibleSymmetries[1] != null) == comms.getSymmetryPossible(1)) && 
               ((possibleSymmetries[2] != null) == comms.getSymmetryPossible(2))) {
                mode = Mode.EXPLORING;
                targetLocation = null;
                Util.addToIndicatorString("NO NEW SYM INFO");
            } else {
                targetLocation = findNearestKrat(targetLocation);
                Util.addToIndicatorString("RET TGT: " + targetLocation.toString());
                this.nav.goTo(targetLocation, NavigationMode.BUGNAV);
                if(rc.getLocation().distanceSquaredTo(targetLocation) <= GameConstants.SQUEAK_RADIUS_SQUARED){
                    comms.sendSymmetryInfo(possibleSymmetries);
                    mode = Mode.EXPLORING;
                    targetLocation = null; // should we set it back to the old cheese mine location?
                }
            }
        }

        // If we are exploring and either have no target or have reached our target, pick a new random target
        if (targetLocation == null || mode == Mode.EXPLORING && rc.canSenseLocation(targetLocation)) {
            targetLocation = new MapLocation(rng.nextInt(mapWidth), rng.nextInt(mapHeight));

            // int numRats = 8;

            // int xLeftRange, xRightRange, yLeftRange, yRightRange;

            // // if you are close enough to the middle of the map you want to explore the full
            // // width of that dimension
            // if (Math.abs((double) rc.getLocation().x / rc.getMapWidth() - 0.5) < 0.2) {
            //     xLeftRange = 1;
            //     xRightRange = rc.getMapWidth();
            // } else {
            //     // Otherwise just explore the half you are in
            //     if (rc.getLocation().x < rc.getMapWidth() / 2) {
            //         xLeftRange = 1;
            //         xRightRange = rc.getMapWidth() / 2;
            //     } else {
            //         xLeftRange = rc.getMapWidth() / 2;
            //         xRightRange = rc.getMapWidth();
            //     }
            // }
            // if (Math.abs((double) rc.getLocation().y / rc.getMapHeight() - 0.5) < 0.2) {
            //     yLeftRange = 1;
            //     yRightRange = rc.getMapHeight();
            // } else {
            //     if (rc.getLocation().y < rc.getMapHeight() / 2) {
            //         yLeftRange = 1;
            //         yRightRange = rc.getMapHeight() / 2;
            //     } else {
            //         yLeftRange = rc.getMapHeight() / 2;
            //         yRightRange = rc.getMapHeight();
            //     }
            // }

            // int numHorizontalRats, numVerticalRats;

            // if (yRightRange - yLeftRange > xRightRange - xLeftRange) {
            //     numVerticalRats = 4;
            //     numHorizontalRats = 2;
            // } else {
            //     numHorizontalRats = 2;
            //     numVerticalRats = 4;
            // }

            // int id = roundSpawned % numRats;

            // targetLocation = new MapLocation(
            //         xLeftRange + ((id % numHorizontalRats) * (xRightRange - xLeftRange)) / numHorizontalRats,
            //         yLeftRange + ((id / numHorizontalRats) * (yRightRange - yLeftRange)) / numVerticalRats);
        }

        this.nav.goTo(targetLocation, NavigationMode.BUGNAV);
        Util.addToIndicatorString(targetLocation.toString());
    }
}
