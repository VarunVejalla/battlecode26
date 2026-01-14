package test;

import javax.sound.sampled.Line;

import battlecode.common.*;

enum Mode {
    EXPLORING,
    MINING,
    ATTACKING_CAT,
    ATTACKING_RAT,
    DEPOSITING,
    RETURNING_WITH_INFO
}

enum Carrying {
    NONE,
    FRIENDLY, // if we ever decide to pick up our own rats lol
    ENEMY
}

class LowMemoryLinkedList {
    int[] data;
    int[] distsToNext;
    int head;
    int tail = -1;

    public LowMemoryLinkedList(int size) {
        data = new int[size];
        distsToNext = new int[size];
        head = -1;
        tail = -1;
    }

    public void add(int val) {
        if(head == -1) {
            head = 0;
            tail = 0;
            data[0] = val;
            distsToNext[0] = -1;
        } else {
            distsToNext[tail] = 1;
            tail += 1;
            data[tail] = val;
            distsToNext[tail] = -1;            
        }
    }

    public int[] get_next_n(int num, boolean[] is_invalid, boolean delete_returned){
        int[] ret = new int[num];
        if(head == -1){
            return ret;
        }
        int retidx = 0;
        int previdx = -1;
        int curridx = head;
        while(true){
            if(retidx >= num){
                break;
            }
            if(is_invalid[data[curridx]] || delete_returned) {
                if(!is_invalid[data[curridx]]){
                    ret[retidx] = data[curridx];
                    retidx++;
                }
                // skip
                data[curridx] = 0;
                if(curridx == head){
                    if(distsToNext[curridx] == -1){
                        head = -1;
                        tail = -1;
                        break;
                    }
                    head = curridx + distsToNext[curridx];
                } else {
                    if(distsToNext[curridx] == -1){
                        tail = previdx;
                        distsToNext[previdx] = -1;
                        break;
                    }
                    distsToNext[previdx] += distsToNext[curridx];
                }
                curridx += distsToNext[curridx];
                distsToNext[curridx] = 0;
                continue;
            }
            ret[retidx] = data[curridx];
            retidx++;
            if(head == -1 || distsToNext[curridx] == -1){
                break;
            }
            if(retidx >= num){
                break;
            }
            previdx = curridx;
            curridx += distsToNext[curridx];
        }

        for(int i = retidx; i < num; i++){
            ret[i] = -1;
        }

        return ret;
    }
}

public class Brat extends Robot {

    MapInfo[][] mapInfos;

    // Low memory linked list.
    // LowMemoryLinkedList newSectorInfos;
    int[] newSectorInfos;
    int newSectorStartIdx = 0;
    int newSectorEndIdx = 0;

    MapLocation targetLocation;
    int sectorToExplore = -1;
    Mode mode;

    MapLocation targetCheeseMine = null;
    MapLocation closestCheese;
    boolean newSymmetryInfo = false;

    Carrying ratnapCarrying = Carrying.NONE;
    int ratnapStart; // the round that you picked up the currently ratnapped rat

    public Brat(RobotController rc) throws GameActionException {
        super(rc);
        mode = Mode.EXPLORING;
        mapInfos = new MapInfo[rc.getMapWidth()][rc.getMapHeight()];
        // newSectorInfos = new LowMemoryLinkedList((mapWidth / Constants.SECTOR_WIDTH) * (mapHeight / Constants.SECTOR_HEIGHT));
        newSectorInfos = new int[numSectors];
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
                    mode = Mode.RETURNING_WITH_INFO;
                    sectorToExplore = -1;
                    Util.addToIndicatorString("Switching mode to " + mode.toString());
                    break;
                }
            }
        }
        // System.out.print("Bytecode after testing: " + Clock.getBytecodesLeft());
    }

    // TODO: Use up cheese if about to die. If attacking king, use up all of local cheese based on how many rounds we expect to survive.
    // Returns true if attacking a rat king.
    public boolean attackLogic() throws GameActionException {
        
        // TODO: Run away (i.e. strafe backwards)?
        if(!rc.isActionReady()) {
            return false;
        }
        if (ratnapCarrying == Carrying.ENEMY && rc.canThrowRat()) {
            if(ratnapCarrying == Carrying.ENEMY) {
                if (rc.getRoundNum() - ratnapStart == 9) {
                    rc.throwRat();
                    ratnapCarrying = Carrying.NONE;
                }
                // TODO: have more advanced logic for if we're near a wall and want to chuck it at the wall
                // or even if we want to build a wall
            }
        }


        RobotInfo[] nearbyRobots = rc.senseNearbyRobots(rc.getType().getVisionRadiusSquared(), rc.getTeam().opponent());
        // MapLocation bestBratToPickUp = null;
        MapLocation bestBratToAttack = null;
        int bestBratHealth = Integer.MAX_VALUE;
        int worstBratHealth = 0;
        MapLocation bestBratToRatnap = null;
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
                if(info.getHealth() > worstBratHealth && rc.getLocation().distanceSquaredTo(info.getLocation()) <= 2) {
                    worstBratHealth = info.getHealth();
                    bestBratToRatnap = info.getLocation();
                }
            }
        }

        if (bestBratToRatnap != null) {
            if (rc.canCarryRat(bestBratToRatnap)) {
                rc.carryRat(bestBratToRatnap);
                ratnapCarrying = Carrying.ENEMY;
                ratnapStart = rc.getRoundNum();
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

        tryPickupAdjacentCheese();
        boolean movedWhileAttacking = attackLogic();
        if(movedWhileAttacking){
            return;
        }

        Util.addToIndicatorString("targetLoc: " + targetLocation);
        MapInfo[] nearLocInfos = rc.senseNearbyMapInfos();
        boolean[] newInfos = new boolean[nearLocInfos.length];
        MapLocation bestCheese = null;
        int bestCheeseHeuristic = 0; // Cheese heuristic is cheese amount / moves to reach
        int feature, symFeature;
        MapLocation symLoc;
        SymmetryType sym;

        for (int i = 0; i < nearLocInfos.length; i++) {
            MapInfo mi = nearLocInfos[i];
            MapLocation mapLoc = mi.getMapLocation();
            int sectorId = Util.getSectorIdFromLocation(mapLoc);

            // also want to adjust cheese mine if we already see enough friendlies there
            if (mi.hasCheeseMine()) { //targetCheeseMine == null && 
                if(Util.sectorIsMarkedUnexplored(sectorId)) {
                    newSectorInfos[newSectorEndIdx] = sectorId;
                    newSectorEndIdx++;
                    Util.markSectorCheeseMine(sectorId);
                }
                targetCheeseMine = mapLoc;
                if (mode == Mode.EXPLORING) {
                    mode = Mode.MINING;
                    targetLocation = targetCheeseMine;
                    sectorToExplore = -1;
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

            if(mapInfos[mapLoc.x][mapLoc.y] == null) {
                newInfos[i] = true;
                int locIdx = Util.getSectorCellIndexFromLocation(mapLoc);
                seenStatuses[sectorId] |= (1 << locIdx);
                if(seenStatuses[sectorId] == Constants.SECTOR_FULLY_EXPLORED && Util.sectorIsMarkedUnexplored(sectorId)) {
                    newSectorInfos[newSectorEndIdx] = sectorId;
                    newSectorEndIdx++;
                    Util.markSectorExplored(sectorId);
                }

                if(!symmetryDetermined) {
                    feature = Util.mapInfo2int(mi);

                    for (int j = 0; j < possibleSymmetries.length; j++) {
                        sym = possibleSymmetries[j];
                        if (sym == null) continue;

                        symLoc = Util.applySymmetry(mapLoc, sym);
                        symFeature = Util.mapInfo2int(mapInfos[symLoc.x][symLoc.y]);

                        if (feature != symFeature) {
                            System.out.println("GOT UPDATED SYMMETRY INFO: " + sym.toString() + " is invalid!");
                            possibleSymmetries[j] = null;
                            newSymmetryInfo = true;
                            mode = Mode.RETURNING_WITH_INFO;
                            sectorToExplore = -1;
                            Util.addToIndicatorString("Switching mode to " + mode.toString());
                            break;
                        }
                    }
                }
            }
            mapInfos[mapLoc.x][mapLoc.y] = mi;
        }

        Util.addToIndicatorString(mode.toString());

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
                this.nav.goTo(bestCheese, NavigationMode.BUGNAV);
            }
            else {
                this.nav.circle(targetCheeseMine, 1,2);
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

        if(mode == Mode.RETURNING_WITH_INFO) {
            // If returning with symmetry / sector info but that info is already known, switch back to exploring.
            boolean hasNewSymmetryInfo = weHaveNewSymmetryInfo();
            int newSectorInfoIdx = getNewSectorInfo(false);
            if(!hasNewSymmetryInfo && newSectorInfoIdx == -1){
                mode = Mode.EXPLORING;
                targetLocation = null;
                Util.addToIndicatorString("NO NEW INFO");
                Util.log("No new info!");
            } else {
                targetLocation = findNearestKrat(targetLocation);
                Util.addToIndicatorString("RET TGT: " + targetLocation.toString());
                this.nav.goTo(targetLocation, NavigationMode.BUGNAV);
                if(rc.getLocation().distanceSquaredTo(targetLocation) <= GameConstants.SQUEAK_RADIUS_SQUARED){
                    if(hasNewSymmetryInfo) {
                        squeakingComms.sendSymmetryInfo(possibleSymmetries);
                    }
                    else if(newSectorInfoIdx != -1) {
                        int newSectorInfoIdx1 = getNewSectorInfo(true);
                        int newSectorInfoIdx2 = getNewSectorInfo(true);
                        squeakingComms.sendSectorExplorationInfo(newSectorInfoIdx1, newSectorInfoIdx2);
                    }
                }
            }
        }

        if(mode == Mode.EXPLORING){
            // Check if we're done exploring whatever we were exploring.
            // TODO: Give up on sector exploration after some number of rounds (sector might be unreachable).
            if(sectorToExplore != -1 && !Util.sectorIsMarkedUnexplored(sectorToExplore)){
                if(!sectorStatusesGloballyUpdated[sectorToExplore]) {
                    sectorToExplore = -1;
                    mode = Mode.RETURNING_WITH_INFO;
                    targetLocation = findNearestKrat(rc.getLocation());
                    return;
                }
                sectorToExplore = -1;
            }

            // If we are exploring and either have no target or have reached our target, pick a new random target
            if (sectorToExplore == -1){
                Util.addToIndicatorString("Setting sec here");
                // TODO: Get instructions from nearby krat on which sector to explore.
                sectorToExplore = Util.getRandomUnexploredSector();
                targetLocation = Util.getSectorCenter(sectorToExplore);
            }
            if(allSectorsExplored){
                Util.addToIndicatorString("ALL SECTORS EXPLORED");
                return;
            }

            // Setup scan
            if(targetLocation == null) {
                Util.addToIndicatorString("HOW IS IT STILL NULL?? " + sectorToExplore);
            }
            else if(Util.minMovesToReach(rc.getLocation(), targetLocation) == 2) {
                int dx = Math.abs(rc.getLocation().x - targetLocation.x);
                int dy = Math.abs(rc.getLocation().y - targetLocation.y);
                if(dx != 1 && dy != 1 && rc.canTurn()) {
                    rc.turn(rc.getLocation().directionTo(targetLocation));
                }
            } else {
                this.nav.circle(targetLocation, 2, 2);
                Util.addToIndicatorString("SEC: " + sectorToExplore + ", TG: " + targetLocation.toString());
            }
        }
    }
}
