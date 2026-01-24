package dirt_trapping_squeak_gpt14;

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

    MapLocation targetLocation;
    LocationType targetLocationType;
    Mode mode;
    int lastRequestSentRound;

    MapLocation[] targetLocations = new MapLocation[10];
    LocationType[] targetLocTypes = new LocationType[10];

    int targetPointer = 0;

    MapLocation targetCheeseMine = null;
    MapLocation closestCheese;

    int last_seen_cat; // the number of rounds it has been since the last cat has been seen (default: -1)
    MapLocation last_seen_cat_Location;
    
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
    int[] localMineLastEnemySeenRound = new int[LOCAL_MINE_CACHE];
    int[] localMineLastEnemyDirCode = new int[LOCAL_MINE_CACHE]; // 0..7 direction from mine center to last seen enemy
    CombatController combat;
    CombatSqueaking combatSqueaking;
    // Cached nearest krat to avoid repeated shared-array scans in combat/econ micro.
    MapLocation cachedNearestKratLoc = null;
    int cachedNearestKratRound = -9999;
    // 550 bytecode.
    public Brat(RobotController rc) throws GameActionException {
        super(rc);
        // mode = Mode.EXPLORING;
        mode = Mode.WAITING_FOR_ASSIGNMENT;
        ignoringCheeseMines = new int[numSectors]; // 500 bytecode.
        newSectorInfos = new ArrayList(10); // 50 bytecode.
        lastRequestSentRound = rc.getRoundNum();
        this.combat = new CombatController(this);
        this.combatSqueaking = new CombatSqueaking(this);
        // Init local mine check cache.
        for (int i = 0; i < LOCAL_MINE_CACHE; i++) {
            localMineSectors[i] = -1;
            localMineLastCheckedRound[i] = -9999;
            localMineLastEnemySeenRound[i] = -9999;
            localMineLastEnemyDirCode[i] = 0;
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
        // if (bestLoc == null) rc.resign(); //shouldn't happen
        return bestLoc;
    }

    public MapLocation getCachedNearestKrat() throws GameActionException {
        int now = rc.getRoundNum();
        if (cachedNearestKratLoc == null || now - cachedNearestKratRound >= 10) {
            cachedNearestKratLoc = findNearestKrat(rc.getLocation());
            cachedNearestKratRound = now;
        }
        return cachedNearestKratLoc;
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

    // For baby rats: treat "can sense me" as being inside their forward 90° cone (dir, left, right).
    


    // TODO: Use up cheese if about to die. If attacking king, use up all of local cheese based on how many rounds we expect to survive.
    // Returns true if attacking a rat king.


    public boolean isEmptyPassable(MapLocation loc) throws GameActionException {
        if (!rc.canSenseLocation(loc)) return false;
        if (rc.senseRobotAtLocation(loc) != null) return false;
        MapInfo mi = rc.senseMapInfo(loc);
        return mi.isPassable();
    }


    

    

    public int getNewSectorInfo(boolean delete) {
        int sectorId;
        while(!newSectorInfos.isEmpty()) {
            sectorId = newSectorInfos.peek();
            if(sectorStatusesGloballyUpdated[sectorId]) {
                Util.addToIndicatorString("Pop1 " + sectorId + " " + sectorStatusesGloballyUpdated[sectorId]);
                newSectorInfos.pop();
            } else {
                if(delete) {
                    Util.addToIndicatorString("Pop2");
                    newSectorInfos.pop();
                }
                return sectorId;
            }
        }
        return -1;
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
                    // TODO: Is if statement still needed??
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
        if (rc.getRawCheese() >= Constants.CHEESE_THRESHOLD_TO_DEPOSIT) {
            mode = Mode.DEPOSITING;
            targetLocation = null;
        }

        if (enemies > 0) {
            boolean miningActive = (targetCheeseMine != null
                    && myLoc.distanceSquaredTo(targetCheeseMine) <= Constants.COMBAT_MINING_ACTIVE_RADIUS_SQ);
            if (!miningActive) {
                // CombatController already ran this turn; do not drift backward just because we're in MINING mode.
                return;
            }
            RobotInfo closestEnemy = null;
            int best = Integer.MAX_VALUE;
            for (int i = 0; i < enemies; i++) {
                RobotInfo e = nearbyEnemies[i];
                if (e == null) break;
                if (e.getType() != UnitType.BABY_RAT) continue;
                int d = myLoc.distanceSquaredTo(e.getLocation());
                if (d < best) { best = d; closestEnemy = e; }
            }
            if (closestEnemy != null && best <= Constants.COMBAT_ECON_THREAT_DIST_SQ) {
                if (combat.economyCautiousStep()) return;
                // If we cannot find a safe move, at least stop rotating and hold.
                return;
            }
        }

// If we have (locally) secured the mine and it was contested recently, place a single directional trap.
// This helps retain control when escorts rotate away or the miner leaves to deposit.
if (enemies == 0 && targetCheeseMine != null && myLoc.distanceSquaredTo(targetCheeseMine) <= Constants.COMBAT_MINING_ACTIVE_RADIUS_SQ) {
    int now = rc.getRoundNum();
    int mineSector = Util.getSectorIdFromLocation(targetCheeseMine);
    int contestedAge = localMineContestedAge(mineSector, now);
    if (contestedAge <= Constants.POST_MINE_TRAP_RECENT_WINDOW) {
        int dirCode = getLastEnemyDirCodeForMine(mineSector);
        combat.tryPlacePostMineTrap(targetCheeseMine, mineSector, dirCode);
    }
}

if (bestCheese != null) {
    nav.goTo(bestCheese, NavigationMode.BUGNAV);
    // squeakingComms.pickingUpCheese();
    return;
}
        if(!shouldGoCheeseMine(Util.getSectorIdFromLocation(targetCheeseMine))) {
            Util.addToIndicatorString("LEAVE CM"); // Someone else took it over!
            MapLocation closestNewTarget = null;
            int closestNewTargetDist = Integer.MAX_VALUE;
            for(int i = 0; i < ignoringCheeseMines.length; i++) {
                if(Util.sectorIsMarkedCheeseMine(i) && shouldGoCheeseMine(i)) {
                    if(ignoringCheeseMines[i] < closestNewTargetDist) {
                        closestNewTargetDist = ignoringCheeseMines[i];
                        closestNewTarget = Util.getSectorCheeseMineLoc(i);
                    }
                }
            }
            Util.addToIndicatorString("After: " + Clock.getBytecodesLeft());
            if(closestNewTarget == null) {
                mode = Mode.EXPLORING;
                popLocation();
                return;
            } else {
                targetCheeseMine = closestNewTarget;
                targetLocation = closestNewTarget;
            }
        }
        else {
            if (myLoc.equals(targetCheeseMine)) {
                if (enemies == 0 && rc.canTurn()) {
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
        // If enemies are nearby while depositing, be cautious but keep moving toward krat.
        if (enemies > 0) {
            RobotInfo closestEnemy = null;
            int best = Integer.MAX_VALUE;
            for (int i = 0; i < enemies; i++) {
                RobotInfo e = nearbyEnemies[i];
                if (e == null) break;
                if (e.getType() != UnitType.BABY_RAT) continue;
                int d = myLoc.distanceSquaredTo(e.getLocation());
                if (d < best) { best = d; closestEnemy = e; }
            }
            if (closestEnemy != null && best <= Constants.COMBAT_ECON_THREAT_DIST_SQ) {
                if (combat.economyCautiousStep()) return;
            }
        }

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
            Util.addToIndicatorString("NO NEW INFO " + targetLocation + ", " + targetLocationType + ", " + mode);
        } else {
            targetLocation = findNearestKrat(targetLocation);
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

    public MapLocation getBestTargetLocationToExplore() throws GameActionException {
        if(rc.getRoundNum() == roundSpawned) {
            MapLocation kratLoc = findNearestKrat(null);
            int dx = rc.getLocation().x - kratLoc.x;
            int dy = rc.getLocation().y - kratLoc.y;
            return Util.projectLocationToEdge(rc.getLocation(), dx, dy);
        }

        // TODO: Test out choosing random unexplored location?
        MapLocation randomLoc = Util.getRandomMapLocation();
        int dx = randomLoc.x - rc.getLocation().x;
        int dy = randomLoc.y - rc.getLocation().y;
        return Util.projectLocationToEdge(rc.getLocation(), dx, dy);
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

        // -----------------------------------------
        // 1) Decide whether to replan exploration target.
        // We keep targets for a while (commitment), but allow event-driven replans.
        // -----------------------------------------
        if (targetLocation == null || rc.getLocation().distanceSquaredTo(targetLocation) <= 5) {
            targetLocation = getBestTargetLocationToExplore();
        }

        // -----------------------------------------
        // 2) Before committing to a far exploration target, consider a mine patrol detour.
        // This is local: we only take detours that are cheap relative to current plan.
        // -----------------------------------------
        if (!detouringToMine && now > roundSpawned && targetLocation != null) {
            // If target is far, see if there is a stale mine nearby that is a cheap detour.
            if (targetLocation != null) {
                maybeStartMineDetour(targetLocation, now);
                if (detouringToMine) {
                    // Detour started; navigation handled next turn by detour block.
                    return;
                }
            }
        }

        // Normal target selection when not detouring.
        if(targetLocation == null) {
            targetLocation = getBestTargetLocationToExplore();
        }

        this.nav.goTo(targetLocation, NavigationMode.BUGNAV);
        Util.addToIndicatorString(targetLocation.toString());
        if(Constants.DEBUG_MODE) rc.setIndicatorLine(rc.getLocation(), targetLocation, 255, 0, 0);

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

    public void noteLocalMineChecked(int mineSector, int now) {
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

    public int localMineAge(int mineSector, int now) {
        for (int i = 0; i < LOCAL_MINE_CACHE; i++) {
            if (localMineSectors[i] == mineSector) {
                return now - localMineLastCheckedRound[i];
            }
        }
        // Unknown mines are treated as very stale.
        return 9999;
    }

public int localMineContestedAge(int mineSector, int now) {
    for (int i = 0; i < LOCAL_MINE_CACHE; i++) {
        if (localMineSectors[i] == mineSector) {
            return now - localMineLastEnemySeenRound[i];
        }
    }
    return 9999;
}

/** Record that we saw an enemy near this mine (for more frequent check-ins and trap placement). */
public void markMineEnemySeen(MapLocation mineCenter, MapLocation enemyLoc, int now) {
    int mineSector = Util.getSectorIdFromLocation(mineCenter);

    // Update existing entry if present.
    for (int i = 0; i < LOCAL_MINE_CACHE; i++) {
        if (localMineSectors[i] == mineSector) {
            localMineLastEnemySeenRound[i] = now;
            Direction d = mineCenter.directionTo(enemyLoc);
            localMineLastEnemyDirCode[i] = Util.directionToInt(d);
            return;
        }
    }

    // Otherwise, replace the oldest entry.
    int oldestIdx = 0;
    int oldestRound = localMineLastCheckedRound[0];
    for (int i = 0; i < LOCAL_MINE_CACHE; i++) {
        int r = localMineLastCheckedRound[i];
        if (r < oldestRound) { oldestRound = r; oldestIdx = i; }
    }
    localMineSectors[oldestIdx] = mineSector;
    localMineLastCheckedRound[oldestIdx] = now;
    localMineLastEnemySeenRound[oldestIdx] = now;
    localMineLastEnemyDirCode[oldestIdx] = Util.directionToInt(mineCenter.directionTo(enemyLoc));
}

public int getLastEnemyDirCodeForMine(int mineSector) {
    for (int i = 0; i < LOCAL_MINE_CACHE; i++) {
        if (localMineSectors[i] == mineSector) return localMineLastEnemyDirCode[i];
    }
    return 0;
}

    public void maybeStartMineDetour(MapLocation exploreTarget, int now) throws GameActionException {
        // Only consider detours when the exploration target is far enough to justify.
        
        
        int baseDist = Util.minMovesToReach(rc.getLocation(), exploreTarget);
        if (baseDist < Constants.FAR_TARGET_MIN_MOVES) return;

        int[] mineCandidates = sharedComms.readGuidanceMinePatrolSectors();
        if (mineCandidates == null || mineCandidates.length == 0) return;

        int bestMine = -1;
        int bestScore = -999999;

        for (int i = 0; i < mineCandidates.length; i++) {
            int mineSector = mineCandidates[i];
            // Guidance slots may be empty (-1) or contain stale/invalid values; ignore safely.
            if (mineSector < 0 || mineSector >= numSectors) continue;
            if (!Util.sectorIsMarkedCheeseMine(mineSector)) continue;

            MapLocation mineCenter = Util.getSectorCenter(mineSector);
            int dToMine = Util.minMovesToReach(rc.getLocation(), mineCenter);
            if (dToMine > Constants.MAX_MINE_MOVES) continue;

            int age = localMineAge(mineSector, now);
            int cAge = localMineContestedAge(mineSector, now);
            int minAge = (cAge <= Constants.MINE_CONTESTED_RECENT_WINDOW) ? Constants.MIN_MINE_AGE_CONTESTED : Constants.MIN_MINE_AGE;
            if (age < minAge) continue;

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

// Track contest around our current target mine for more frequent check-ins / traps.
if (targetCheeseMine != null && enemies > 0) {
    int now = rc.getRoundNum();
    for (int i = 0; i < enemies; i++) {
        RobotInfo e = nearbyEnemies[i];
        if (e == null) break;
        if (e.getType() != UnitType.BABY_RAT) continue;
        MapLocation el = e.getLocation();
        if (el.distanceSquaredTo(targetCheeseMine) <= Constants.MINE_CONTROL_RADIUS_SQ) {
            markMineEnemySeen(targetCheeseMine, el, now);
            break; // one is enough; we only need "recently contested" + a direction hint
        }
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

    public void run() throws GameActionException {
        super.run();

        // Refresh cached nearest krat periodically for combat/economy heuristics.
        if (rc.getRoundNum() - cachedNearestKratRound >= 10) {
            cachedNearestKratLoc = findNearestKrat(rc.getLocation());
            cachedNearestKratRound = rc.getRoundNum();
        }

        if(mode == Mode.WAITING_FOR_ASSIGNMENT) {
            runWaitingForAssignmentLogic();
        }
        
        combat.handleUnseenBabyRatDamage();

        tryPickupAdjacentCheese(); // 250 bytecode

        updateNearbyRobots(); // 200 bytecode

        combatSqueaking.onTurnUpdate();

        // Responder movement: if we are not currently engaged, and we have a nearby
        // assist target, drift toward it (short-range only).
        MapLocation assistTarget = combatSqueaking.getAssistTarget();
        if (assistTarget != null && enemies == 0
                && mode != Mode.DEPOSITING && mode != Mode.RETURNING_WITH_INFO
                && !(mode == Mode.MINING && combatSqueaking.isMiningActiveNow())
                && rc.isMovementReady()) {
            nav.goTo(assistTarget, NavigationMode.BUGNAV);
        }

        boolean movedWhileAttacking = combat.attackLogic();
        if (movedWhileAttacking) return;
        // If we didn't move, attempt a throw plan if we're carrying
        if (combat.tryThrowCarriedRat()) return;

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

        if (movedWhileAttacking) return;

        if(!rc.isMovementReady()){
            return;
        }

        if (rc.getRawCheese() >= Constants.CHEESE_THRESHOLD_TO_DEPOSIT) {
            mode = Mode.DEPOSITING;
            targetLocation = null;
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

    
}
