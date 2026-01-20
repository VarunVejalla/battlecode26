package macro;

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

    int[] lastRoundDirectionSeen = new int[9];

    // --- Exploration / patrol planner state (local, bytecode-light) ---
    // Commitment prevents thrash; adjustment cooldown prevents repeated re-targeting
    // on the same visible-friendly conflict.
    int exploreCommitUntilRound = 0;
    int lastExploreAdjustRound = -9999;

    // Simple mine-patrol detour support.
    boolean detouringToMine = false;
    int detourMineSector = -1;
    MapLocation resumeExploreTarget = null;

    // Small local cache: last time *this* Brat had a mine center in vision.
    // (We do not attempt a global per-mine timestamp table to stay bytecode-cheap.)
    static final int LOCAL_MINE_CACHE = 8;
    int[] localMineSectors = new int[LOCAL_MINE_CACHE];
    int[] localMineLastCheckedRound = new int[LOCAL_MINE_CACHE];

    // 550 bytecode.
    public Brat(RobotController rc) throws GameActionException {
        super(rc);
        mode = Mode.EXPLORING;
        // mode = Mode.WAITING_FOR_ASSIGNMENT;
        ignoringCheeseMines = new int[numSectors]; // 500 bytecode.
        newSectorInfos = new ArrayList(10); // 50 bytecode.
        lastRequestSentRound = rc.getRoundNum();

        // Init local mine check cache.
        for (int i = 0; i < LOCAL_MINE_CACHE; i++) {
            localMineSectors[i] = -1;
            localMineLastCheckedRound[i] = -9999;
        }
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
    // TODO: Use up cheese if about to die. If attacking king, use up all of local cheese based on how many rounds we expect to survive.
    // Returns true if attacking a rat king.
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
                }
                return sectorId;
            }
        }
        return -1;
    }

    public void run() throws GameActionException {
        super.run();

        if(mode == Mode.WAITING_FOR_ASSIGNMENT) {
            runWaitingForAssignmentLogic();
        }
        
        handleUnseenBabyRatDamage();

        tryPickupAdjacentCheese(); // 250 bytecode

        updateNearbyRobots(); // 200 bytecode

        boolean movedWhileAttacking = attackLogic();
        if(movedWhileAttacking){
            return;
        }

        // If still waiting for assignment, and its been 5 rounds since last request sent.
        if(mode == Mode.WAITING_FOR_ASSIGNMENT) {
            adjustKratTarget();
            nav.goTo(targetLocation, NavigationMode.BUGNAV);
            if(rc.getRoundNum() - lastRequestSentRound > 5) {
                Util.addToIndicatorString("Sending assignment request, prev sent on round " + lastRequestSentRound);
                squeakingComms.sendAssignmentRequest();
                lastRequestSentRound = rc.getRoundNum();
            }
        }
        
        Util.addToIndicatorString("targetLoc: " + targetLocation);
        MapInfo[] nearLocInfos = rc.senseNearbyMapInfos();

        // We don't scan for symmetry on the spawn round cuz its too much bytecode (w/ constructors and initializations and shit).
        boolean scanForSymmetry = rc.getRoundNum() > roundSpawned && confirmedSymmetry == null;
        updateLocalMap(nearLocInfos, scanForSymmetry);

        for(RobotInfo cat: nearbyCats){
            if(cat == null) {
                break;
            }
            mode = Mode.RUN_AWAY_FROM_CAT;
            last_seen_cat_Location = cat.getLocation();
            last_seen_cat = 0;
        }
        Util.addToIndicatorString(mode.toString());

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

        if(mode == Mode.EXPLORING) {
            runExploringLogic();
        }
    }

    public MapLocation getNewExplorationTarget() {
        // TODO: Change this to pick a random location instead of a random unexplored location.
        MapLocation randomLoc = new MapLocation(rng.nextInt(mapWidth), rng.nextInt(mapHeight));
        // int randomSector = Util.getRandomUnexploredSector();
        // if(randomSector == -1) {
        //     Util.logError("Done exploring but still in exploring mode!");
        //     return null;
        // }
        // MapLocation randomLoc = Util.getRandomUnexploredCellInSector(randomSector);
        // if(randomLoc == null) {
        //     Util.logError("Sector marked unexplored but no unexplored loc found in sector " + randomSector);
        // }

        int dx = randomLoc.x - rc.getLocation().x;
        int dy = randomLoc.y - rc.getLocation().y;
        MapLocation prevLoc = randomLoc;
        while(rc.onTheMap(randomLoc)) {
            prevLoc = randomLoc;
            randomLoc = new MapLocation(randomLoc.x + dx, randomLoc.y + dy);
        }
        if(randomLoc.x < 0) {
            double percent = (double)prevLoc.x / (double)dx;
            randomLoc = new MapLocation(0, (int)(prevLoc.y + percent * dy));
        } else if(randomLoc.x >= mapWidth) {
            double percent = (double)(mapWidth - 1 - prevLoc.x) / (double)dx;
            randomLoc = new MapLocation(mapWidth - 1, (int)(prevLoc.y + percent * dy));
        }
        
        if(randomLoc.y < 0) {
            double percent = (double)prevLoc.y / (double)dy;
            randomLoc = new MapLocation((int)(prevLoc.x + percent * dx), 0);
        } else if(randomLoc.y >= mapHeight) {
            double percent = (double)(mapHeight - 1 - prevLoc.y) / (double)dy;
            randomLoc = new MapLocation((int)(prevLoc.x + percent * dx), mapHeight - 1);
        }

        return randomLoc;
    }

    // public void runExploringLogic() throws GameActionException {
    //     if (rc.getRawCheese() >= Constants.CHEESE_THRESHOLD_TO_DEPOSIT) {
    //         mode = Mode.DEPOSITING;
    //         targetLocation = null;
    //     }

    //     if(targetLocation == null || rc.getLocation().distanceSquaredTo(targetLocation) <= 5) {
    //         targetLocation = getNewExplorationTarget();
    //     }

    //     nav.goTo(targetLocation, NavigationMode.BUGNAV);
    //     Util.addToIndicatorString("TGT: " + targetLocation.toString());
    //     if(Constants.DEBUG_MODE) rc.setIndicatorLine(rc.getLocation(), targetLocation, 255, 0, 0);

    //     if(rc.canTurn()) {
    //         // Look around while moving.
    //         Direction leftDir = rc.getDirection().rotateLeft().rotateLeft();
    //         Direction rightDir = rc.getDirection().rotateRight().rotateRight();
    //         if(lastRoundDirectionSeen[leftDir.ordinal()] < lastRoundDirectionSeen[rightDir.ordinal()]) {
    //             rc.turn(leftDir);
    //         } else {
    //             rc.turn(rightDir);
    //         }
    //     }
    //     lastRoundDirectionSeen[rc.getDirection().ordinal()] = rc.getRoundNum();
    // }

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
                            adjustKratTarget();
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
                            adjustKratTarget();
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
                            adjustKratTarget();
                            mode = Mode.RETURNING_WITH_INFO;
                        }
                    }
                }
            }

            if(is_new_info && Util.sectorIsMarkedUnexplored(sectorId)) {
                if(mi.hasCheeseMine()) {
                    newSectorInfos.push(sectorId);
                    int sectorLocIdx = Util.getSectorCellIndexFromLocation(mapLoc);
                    Util.markSectorCheeseMine(sectorId, sectorLocIdx);
                    Util.addToIndicatorString("Found new cheesemine: " + sectorId + ", " + sectorLocIdx);
                    adjustKratTarget();
                    mode = Mode.RETURNING_WITH_INFO;
                } else {
                    // TODO: temporary fix. want this to be 
                    if (sectorId < seenStatuses.length) {
                        int locIdx = Util.getSectorCellIndexFromLocation(mapLoc);
                        seenStatuses[sectorId] |= (1 << locIdx);
                        if(seenStatuses[sectorId] == Constants.SECTOR_FULLY_EXPLORED) {
                            newSectorInfos.push(sectorId);
                            Util.markSectorExplored(sectorId);
                        }
                    } else {
                        Util.logError("Weird?? " + sectorId + " >= " + seenStatuses.length);
                    }
                }
            }

            // also want to adjust cheese mine if we already see enough friendlies there
            if (mi.hasCheeseMine() && shouldGoCheeseMineVisible(mapLoc)) { //targetCheeseMine == null && 
                Util.addToIndicatorString("FOUND CHEESE MINE AT " + mapLoc);
                targetCheeseMine = mapLoc;
                if (mode == Mode.EXPLORING) {
                    mode = Mode.MINING;
                    pushLocation(targetCheeseMine, LocationType.CHEESE_MINE);
                }
            } else if(mi.hasCheeseMine()) {
                Util.addToIndicatorString("IGNORING CHEESE MINE " + mapLoc);
            }
            
            if(mi.getCheeseAmount() == 0){
                continue;
            }
            int cheeseHeuristic = myLoc.equals(mapLoc) ? Integer.MAX_VALUE : mi.getCheeseAmount() / Util.minMovesToReach(myLoc, mapLoc); // Cheese heuristic is cheese amount / moves to reach
            if (cheeseHeuristic > bestCheeseHeuristic || (cheeseHeuristic == bestCheeseHeuristic)) {
                bestCheese = mapLoc;
                bestCheeseHeuristic = cheeseHeuristic;
            }

        }
    }

    public void runWaitingForAssignmentLogic() {
        Message[] incomingSqueaks = rc.readSqueaks(-1);
        for (Message msg : incomingSqueaks) {
            int message = msg.getBytes();
            if(!squeakingComms.verifyMessage(message)) {
                continue;
            }
            message = squeakingComms.removeSqueakCode(message);
            switch(squeakingComms.getSqueakType(message)) {
                case SqueakingComms.ASSIGNMENT_RESPONSE_MESSAGE_TYPE:
                    int[] response = squeakingComms.processAssignmentResponse(message);
                    if(response != null) {
                        BratAssignmentType assignmentType = BratAssignmentType.fromCode(response[0]);
                        int sectorId = response[1];
                        mode = (assignmentType == BratAssignmentType.MINER) ? Mode.MINING : Mode.EXPLORING;
                        if(assignmentType == BratAssignmentType.MINER) {
                            targetLocation = Util.getSectorCenter(sectorId);
                            Util.addToIndicatorString("Got assigned miner " + sectorId + ", " + targetLocation);
                            targetCheeseMine = targetLocation;
                        } else {
                            targetLocation = null;
                        }
                    }
                    break;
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
            // squeakingComms.pickingUpCheese();
        }
        else if(!shouldGoCheeseMine(Util.getSectorIdFromLocation(targetCheeseMine))) {
            Util.addToIndicatorString("SHOULD LEAVE CHEESE MINE, SOMEONE ELSE TOOK OVER");
            MapLocation closestNewTarget = null;
            int closestNewTargetDist = Integer.MAX_VALUE;
            for(int i = 0; i < ignoringCheeseMines.length; i++) {
                if(Util.sectorIsMarkedCheeseMine(i) && shouldGoCheeseMine(i)) {
                    if(ignoringCheeseMines[i] < closestNewTargetDist) {
                        closestNewTargetDist = ignoringCheeseMines[i];
                        closestNewTarget = Util.getSectorCenter(i);
                    }
                }
            }
            if(closestNewTarget == null) {
                mode = Mode.EXPLORING;
                popLocation();
                return;
            } else {
                targetCheeseMine = closestNewTarget;
            }
        }
        else {
            myLoc = rc.getLocation();
            if (myLoc.equals(targetCheeseMine)) {
                if (rc.canTurn()) {
                    if(Util.isCardinalDirection(rc.getDirection())) {
                        rc.turn(rc.getDirection().rotateRight());
                    } else {
                        rc.turn(rc.getDirection().rotateRight().rotateRight());
                    }
                }
            } else {
                nav.goTo(targetCheeseMine, NavigationMode.BUGNAV);
            }
        }
    }

    public void adjustKratTarget() throws GameActionException {
        if (targetLocationType == LocationType.FRIENDLY_KRAT) {
            targetLocation = findNearestKrat(targetLocation);
        } else {
            pushLocation(findNearestKrat(targetLocation), LocationType.FRIENDLY_KRAT);
            targetLocationType = LocationType.FRIENDLY_KRAT;
        }
    }
    
    public void runDepositingLogic() throws GameActionException {
        adjustKratTarget();
        this.nav.goTo(targetLocation, NavigationMode.BUGNAV);
        if (rc.canTransferCheese(targetLocation, rc.getRawCheese())) {
            rc.transferCheese(targetLocation, rc.getRawCheese());

            boolean newSymmetryInfo = Util.weHaveNewSymmetryInfo();
            int newSectorInfoIdx = getNewSectorInfo(false);
            if(newSymmetryInfo || newSectorInfoIdx != -1) {
                mode = Mode.RETURNING_WITH_INFO;
                Util.addToIndicatorString("DEPOSITED, RET WITH INFO");
            } else {
                mode = Mode.EXPLORING;
                popLocation();

                // TODO: should this be here?
                if(targetLocationType == LocationType.CHEESE_MINE) {
                    mode = Mode.MINING;
                }
            }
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
            adjustKratTarget();
            Util.addToIndicatorString("RET TGT: " + targetLocation.toString());
            this.nav.goTo(targetLocation, NavigationMode.BUGNAV);
            if(rc.getLocation().distanceSquaredTo(targetLocation) <= GameConstants.SQUEAK_RADIUS_SQUARED){
                if(newSymmetryInfo) {
                    squeakingComms.sendSymmetryInfo(possibleSymmetries);
                    Util.addToIndicatorString("Sent Sym Info, Tloc idx: " + targetPointer);
                } else {
                    newSectorInfoIdx = getNewSectorInfo(true);
                    if(newSectorInfoIdx != -1) {
                        if(Util.sectorIsMarkedCheeseMine(newSectorInfoIdx)) {
                            int locIdx = Util.getSectorCheeseMineIdx(newSectorInfoIdx);
                            squeakingComms.sendCheeseMineLoc(newSectorInfoIdx, locIdx);
                        } else {
                            squeakingComms.sendSectorExplored(newSectorInfoIdx);
                        }
                    }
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
        final int now = rc.getRoundNum();

        // -----------------------------------------
        // 0) If we are detouring to patrol a mine, finish that first.
        // -----------------------------------------
        if (detouringToMine && detourMineSector >= 0) {
            MapLocation mineCenter = Util.getSectorCenter(detourMineSector);

            // If we can see the center, we consider the mine "checked".
            if (rc.canSenseLocation(mineCenter)) {
                noteLocalMineChecked(detourMineSector, now);

                RobotInfo centerRobot = rc.senseRobotAtLocation(mineCenter);
                boolean claimedByFriendly = (centerRobot != null && centerRobot.team == myTeam && centerRobot.getID() != rc.getID());

                // We only need to "check"; if someone else is there, or we've arrived/seen it,
                // resume exploration.
                if (claimedByFriendly || rc.getLocation().equals(mineCenter)) {
                    detouringToMine = false;
                    detourMineSector = -1;
                    // Resume previous exploration target if still relevant.
                    targetLocation = resumeExploreTarget;
                    resumeExploreTarget = null;
                    // Small commitment so we don't immediately thrash.
                    exploreCommitUntilRound = now + 20;
                }
            }

            if (detouringToMine) {
                targetLocation = mineCenter;
                this.nav.goTo(targetLocation, NavigationMode.BUGNAV);
                return;
            }
        }


        if (rc.getRawCheese() >= Constants.CHEESE_THRESHOLD_TO_DEPOSIT) {
            mode = Mode.DEPOSITING;
            targetLocation = null;
        }

        if(targetLocation != null && rc.getLocation().distanceSquaredTo(targetLocation) <= 5) {
            targetLocation = null;
        }

        // -----------------------------------------
        // 2) Before committing to a far exploration target, consider a mine patrol detour.
        // This is local: we only take detours that are cheap relative to current plan.
        // -----------------------------------------
        if (!detouringToMine && now > roundSpawned && targetLocation == null) {
            targetLocation = getNewExplorationTarget();
            // If target is far, see if there is a stale mine nearby that is a cheap detour.
            if (targetLocation != null) {
                maybeStartMineDetour(targetLocation, now);
                if (detouringToMine) {
                    // Detour started; navigation handled next turn by detour block.
                    return;
                }
            }
        }

        if(targetLocation == null) {
            targetLocation = getNewExplorationTarget();
        }


        this.nav.goTo(targetLocation, NavigationMode.BUGNAV);
        Util.addToIndicatorString(targetLocation.toString());

        if(rc.canTurn()) {
            // Look around while moving.
            Direction leftDir = rc.getDirection().rotateLeft().rotateLeft();
            Direction rightDir = rc.getDirection().rotateRight().rotateRight();
            if(lastRoundDirectionSeen[leftDir.ordinal()] < lastRoundDirectionSeen[rightDir.ordinal()]) {
                rc.turn(leftDir);
            } else {
                rc.turn(rightDir);
            }
        }
        lastRoundDirectionSeen[rc.getDirection().ordinal()] = rc.getRoundNum();
    }



    // -----------------------------------------
    // Local planner helpers (bytecode-light)
    // -----------------------------------------

    private void noteLocalMineChecked(int mineSector, int now) {
        // Update an 8-entry linear cache; overwrite oldest.
        int oldestIdx = 0;
        int oldestRound = localMineLastCheckedRound[0];
        for (int i = 0; i < LOCAL_MINE_CACHE; i++) {
            if (localMineSectors[i] == mineSector) {
                localMineLastCheckedRound[i] = now;
                return;
            }
            int r = localMineLastCheckedRound[i];
            if (r < oldestRound) {
                oldestRound = r;
                oldestIdx = i;
            }
        }
        localMineSectors[oldestIdx] = mineSector;
        localMineLastCheckedRound[oldestIdx] = now;
    }

    private int localMineAge(int mineSector, int now) {
        for (int i = 0; i < LOCAL_MINE_CACHE; i++) {
            if (localMineSectors[i] == mineSector) {
                return now - localMineLastCheckedRound[i];
            }
        }
        // Unknown mines are treated as very stale.
        return 9999;
    }

    private void maybeStartMineDetour(MapLocation exploreTarget, int now) throws GameActionException {
        // Only consider detours when the exploration target is far enough to justify.
        int baseDist = Util.minMovesToReach(rc.getLocation(), exploreTarget);
        if (baseDist < Constants.FAR_TARGET_MIN_MOVES) return;

        int numCheeseMines = 0;
        int[] mineCandidates = new int[numSectors];
        for(int i = 0; i < numSectors; i++) {
            if(Util.sectorIsMarkedCheeseMine(i)) {
                mineCandidates[numCheeseMines] = i;
                numCheeseMines += 1;
            }
        }

        int bestMine = -1;
        int bestScore = -999999;

        for (int i = 0; i < numCheeseMines; i++) {
            int mineSector = mineCandidates[i];
            // Guidance slots may be empty (-1) or contain stale/invalid values; ignore safely.
            if (mineSector < 0 || mineSector >= numSectors) continue;
            if (!Util.sectorIsMarkedCheeseMine(mineSector)) continue;

            MapLocation mineCenter = Util.getSectorCenter(mineSector);
            int dToMine = Util.minMovesToReach(rc.getLocation(), mineCenter);
            if (dToMine > Constants.MAX_MINE_MOVES) continue;

            int age = localMineAge(mineSector, now);
            if (age < Constants.MIN_MINE_AGE) continue;

            // Detour cost approximation.
            int mineToExplore = Util.minMovesToReach(mineCenter, exploreTarget);
            int detourExtra = dToMine + mineToExplore - baseDist;
            if (detourExtra > Constants.MAX_DETOUR_EXTRA) continue;

            // If we can sense center and it is already claimed by a friendly, skip.
            if (rc.canSenseLocation(mineCenter)) {
                RobotInfo centerRobot = rc.senseRobotAtLocation(mineCenter);
                if (centerRobot != null && centerRobot.team == myTeam && centerRobot.getID() != rc.getID()) {
                    continue;
                }
            }

            // Score: prefer older mines and cheaper detours.
            int score = age * Constants.MINE_AGE_MULTIPLIER - detourExtra * Constants.DETOUR_MULTIPLIER - dToMine * Constants.MINE_DISTANCE_MULTIPLIER;
            if (score > bestScore) {
                bestScore = score;
                bestMine = mineSector;
            }
        }

        if (bestMine != -1) {
            detouringToMine = true;
            detourMineSector = bestMine;
            resumeExploreTarget = exploreTarget;
        }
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

    public boolean shouldGoCheeseMineVisible(MapLocation cheesemine) throws GameActionException {
        RobotInfo centerRobot = rc.senseRobotAtLocation(cheesemine);
        int sectorId = Util.getSectorIdFromLocation(cheesemine);
        if (centerRobot != null && centerRobot.team == myTeam && centerRobot.getID() != rc.getID()) {
            ignoringCheeseMines[sectorId] = rc.getRoundNum();
            return false;
        } else if (centerRobot != null && centerRobot.team == Team.NEUTRAL) { // cat!
            ignoringCheeseMines[sectorId] = rc.getRoundNum();
            return false;
        } else if (centerRobot != null && centerRobot.team == oppTeam) {
            ignoringCheeseMines[sectorId] = 0;
            return true;
        }

        return shouldGoCheeseMine(sectorId);
    }
    
    public boolean shouldGoCheeseMine(int sectorId) throws GameActionException {
        if(ignoringCheeseMines[sectorId] == 0 || (rc.getRoundNum() - ignoringCheeseMines[sectorId] >= Constants.NUM_ROUNDS_TO_IGNORE_CHEESE_MINE)){
            return true;
        }
        return false;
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

    // TODO: fill out these functions
    // public void pickTargetLocation() {
    //     targetLocation = random()
    //     draw line from us to target, extend that line to the edge of the map, and set that interesection to be the target
    // }
    // public void adjustTargetLoc() {
    //     // TODO: copy code from last year for this
    // }

    // public MapLocation chooseCheeseMine() {
    //     relevant cheese mines = four or so closest cheese mines that we have not visited in a while

    //     minVal, argMin = min(a * recency + b * detour factor to cheese mine + c * number of nearby friendlies with low cheese + some randomization);
    //     if minVal < some threshold {
    //         return argMin
    //     }
    //     return null;
    // }

    // public void runExploringLogic() {
    //     if near non-cheesemine target destination {
    //         pickTargetLocation()
    //     }
    //     if near cheesemine target location {
    //         pickTargetLocation()
    //     }
    //     MapLocation cheesemine = chooseCheeseMine();
    //     if cheesemine isnt null {
    //         targetLocation = cheesemine;
    //     } else {
    //         targetLocation = adjustTargetLoc()
    //     }

    //     navigate towards target
    // }
}
