package merged_cat_balance_byte;

import battlecode.common.*;

enum Mode {
    EXPLORING,
    MINING,
    ATTACKING_CAT,
    ATTACKING_RAT,
    DEPOSITING,
    RETURNING_WITH_INFO,
    RUN_AWAY_FROM_CAT,
    WAITING_FOR_ASSIGNMENT,
    CHASING_CAT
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
    int explorationStartRound = -1;

    MapLocation targetLocation;
    LocationType targetLocationType;
    Mode mode;
    int lastRequestSentRound;

    MapLocation[] targetLocations = new MapLocation[10];
    LocationType[] targetLocTypes = new LocationType[10];

    int targetPointer = 0;

    MapLocation targetCheeseMine = null;
    MapLocation closestCheese;
    
    boolean friendlyKratNearby;
    boolean enemyKratNearby;

    int[] ignoringCheeseMines; // round that we decided to ignore that cheese mine on
    KeyInfoHandler keyInfoHandler;

    RobotInfo[] nearbyRobots;
    RobotInfo[] nearbyFriendlies = new RobotInfo[23]; // 22 is maximum number of sensed infos
    RobotInfo[] nearbyEnemies = new RobotInfo[23];
    RobotInfo[] nearbyCats = new RobotInfo[23];

    int friendlies, enemies, cats;

    MapLocation bestCheese;

    int[] lastRoundDirectionSeen = new int[9];

    MapLocation[] catTrapsSeen = new MapLocation[10];
    int[] catTrapsPlacedRound = new int[10];
    int lastUpdatedCatTrapIdx = 0;

    // --- Exploration / patrol planner state (local, bytecode-light) ---
    // Commitment prevents thrash; adjustment cooldown prevents repeated re-targeting
    // on the same visible-friendly conflict.
    int exploreCommitUntilRound = 0;

    // Simple mine-patrol detour support.
    boolean detouringToMine = false;
    int detourMineSector = -1;
    MapLocation resumeExploreTarget = null;

    // Small local cache: last time *this* Brat had a mine center in vision.
    // (We do not attempt a global per-mine timestamp table to stay bytecode-cheap.)
    static final int LOCAL_MINE_CACHE = 8;
    int[] localMineSectors = new int[LOCAL_MINE_CACHE];
    int[] localMineLastCheckedRound = new int[LOCAL_MINE_CACHE];
    CombatController combat;
    CombatSqueaking combatSqueaking;
    CatLogic catLogic;
    // 550 bytecode.
    public Brat(RobotController rc) throws GameActionException {
        super(rc);
        // mode = Mode.EXPLORING;
        mode = Mode.WAITING_FOR_ASSIGNMENT;
        ignoringCheeseMines = new int[numSectors]; // 500 bytecode.
        keyInfoHandler = new KeyInfoHandler(this);
        lastRequestSentRound = rc.getRoundNum();
        this.combat = new CombatController(this);
        this.catLogic = new CatLogic(this);
        this.combatSqueaking = new CombatSqueaking(this);
        // Init local mine check cache.
        for (int i = 0; i < LOCAL_MINE_CACHE; i++) {
            localMineSectors[i] = -1;
            localMineLastCheckedRound[i] = -9999;
        }
        passable = new Passable();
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

    // TODO: Use up cheese if about to die. If attacking king, use up all of local cheese based on how many rounds we expect to survive.
    // Returns true if attacking a rat king.

    // For baby rats: treat "can sense me" as being inside their forward 90° cone (dir, left, right).

    public boolean isEmptyPassable(MapLocation loc) throws GameActionException {
        if (!rc.canSenseLocation(loc)) return false;
        if (rc.senseRobotAtLocation(loc) != null) return false;
        MapInfo mi = rc.senseMapInfo(loc);
        return mi.isPassable();
    }

    public void updateLocalMap(MapInfo[] nearLocInfos, boolean scanForSymmetry) throws GameActionException {
        bestCheese = null;
        int bestCheeseHeuristic = 0;
        MapInfo mi;
        LocalMapInfo symMapInfo;
        MapLocation mapLoc;
        MapLocation symLoc;
        int mapLocIdx;
        int feature;
        int symFeature;
        boolean is_new_info;
        combat.numScannedRatTraps = 0;
        int xmod60;

        Util.log("Updating local map with " + nearLocInfos.length + " loc infos, scanForSymmetry=" + scanForSymmetry);

        for (int i = 0; i < nearLocInfos.length; i++) {
            // Util.log("Beginning loop: " + Clock.getBytecodesLeft());

            mi = nearLocInfos[i];
            mapLoc = mi.getMapLocation();
            xmod60 = mapLoc.x % 60;

            // mapLocIdx = Util.getMapLocationAsInt(mapLoc);
            // LocalMapInfo localMapInfo = localMapInfos.getLocalMapInfo(mapLocIdx);

            // is_new_info = false;
            // if(localMapInfo == null) {
            //     is_new_info = true;
            //     localMapInfos.setLocalMapInfo(mapLocIdx, mi, Util.mapInfo2int(mi), 0);
            //     localMapInfo = localMapInfos.getLocalMapInfo(mapLocIdx);
            // } else if(localMapInfo.symInfo == -1) {
            //     is_new_info = true;
            //     localMapInfo.symInfo = Util.mapInfo2int(mi);
            // }

            // localMapInfo.mapInfo = mi;
            // feature = localMapInfo.symInfo;

            is_new_info = ((passable.seenCache[xmod60] & Unrolled.idxMask[mapLoc.y]) == 0);
            passable.seenCache[xmod60] |= Unrolled.idxMask[mapLoc.y];

            // Util.logBytecode("BRO WHAT");

            if(mi.hasCheeseMine()) {
                passable.mineCache[xmod60] |= Unrolled.idxMask[mapLoc.y];
            } else {
                passable.mineCache[xmod60] &= Unrolled.idxMaskInv[mapLoc.y];
            }

            // Util.logBytecode("HMM??");

            if(mi.isWall()) {
                passable.passableCache[xmod60] &= Unrolled.idxMaskInv[mapLoc.y];
                passable.dirtCache[xmod60] &= Unrolled.idxMaskInv[mapLoc.y];
                passable.impassableCache[xmod60] |= Unrolled.idxMask[mapLoc.y];
                passable.wallCache[xmod60] |= Unrolled.idxMask[mapLoc.y];
                // Util.log("Marking map loc as wall: " + mapLoc + ", " + ((passable.passableCache[xmod60] & Unrolled.idxMask[mapLoc.y]) != 0));
            } else if(mi.isDirt()) {
                passable.passableCache[xmod60] &= Unrolled.idxMaskInv[mapLoc.y];
                passable.dirtCache[xmod60] |= Unrolled.idxMask[mapLoc.y];
                passable.impassableCache[xmod60] |= Unrolled.idxMask[mapLoc.y];
                passable.wallCache[xmod60] &= Unrolled.idxMaskInv[mapLoc.y];
                // Util.log("Marking map loc as dirt: " + mapLoc + ", " + ((passable.passableCache[xmod60] & Unrolled.idxMask[mapLoc.y]) != 0));
            } else {
                passable.passableCache[xmod60] |= Unrolled.idxMask[mapLoc.y];
                passable.dirtCache[xmod60] &= Unrolled.idxMaskInv[mapLoc.y];
                passable.impassableCache[xmod60] &= Unrolled.idxMaskInv[mapLoc.y];
                passable.wallCache[xmod60] &= Unrolled.idxMaskInv[mapLoc.y];
                // Util.log("Marking map loc as passable: " + mapLoc + ", " + ((passable.passableCache[xmod60] & Unrolled.idxMask[mapLoc.y]) != 0));
            }


            // Mark cat trap as there.
            if(mi.getTrap() == TrapType.CAT_TRAP) {
                // Babe wake up new cat trap dropped
                if(((passable.catCache[xmod60] & Unrolled.idxMask[mapLoc.y]) == 0)) {
                    MapLocation prevLoc = catTrapsSeen[lastUpdatedCatTrapIdx];
                    if(prevLoc != null) {
                        passable.catCache[prevLoc.x % 60] &= Unrolled.idxMaskInv[prevLoc.y];                        
                    }

                    passable.catCache[xmod60] |= Unrolled.idxMask[mapLoc.y];                        
                    catTrapsSeen[lastUpdatedCatTrapIdx] = mapLoc;
                    catTrapsPlacedRound[lastUpdatedCatTrapIdx] = rc.getRoundNum();
                    lastUpdatedCatTrapIdx = (lastUpdatedCatTrapIdx % catTrapsSeen.length);
                }
                // Cat trap disappeared!
            } else if(((passable.catCache[xmod60] & Unrolled.idxMask[mapLoc.y]) != 0)) {
                // Check if any existing cat traps are visible and clear them if there's no longer a cat trap there.
                for(int j = 0; j < catTrapsSeen.length; j++) {
                    if(mapLoc.equals(catTrapsSeen[j])) {
                        passable.catCache[xmod60] &= Unrolled.idxMaskInv[mapLoc.y];
                        catTrapsSeen[j] = null;
                        break;
                    }
                }
            }

            // Util.log("A loop: " + Clock.getBytecodesLeft());

            // Util.addToIndicatorString("Test");

            // if(mi.getTrap() == TrapType.CAT_TRAP) {
            //     if(localMapInfo.catTrapPlacedRound == -1) {
            //         localMapInfo.catTrapPlacedRound = rc.getRoundNum();
            //     }
            // } else {
            //     localMapInfo.catTrapPlacedRound = -1;
            // }

            if(mi.getTrap() == TrapType.RAT_TRAP) {
                combat.scannedRatTraps[combat.numScannedRatTraps++] = mapLoc;
            }
            
            // Util.log("B2 loop: " + Clock.getBytecodesLeft());

            // Check for any new symmetry info.
            if(is_new_info && scanForSymmetry) {
                // symLoc = Util.applySymmetry(mapLoc, sym);
                // symFeature = Util.mapInfo2int(mapInfos[symLoc.x][symLoc.y]);
                if(possibleSymmetries[0] != null) {
                    symLoc = Util.applySymmetry(mapLoc, possibleSymmetries[0]);
                    // symMapInfo = localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(symLoc));
                    // if(symMapInfo != null) {
                    //     symFeature = symMapInfo.symInfo;
                    //     if (symFeature != -1 && feature != symFeature) {
                    if(((passable.seenCache[symLoc.x % 60] & Unrolled.idxMask[symLoc.y]) != 0)) {
                        if (mi.isWall() != ((passable.seenCache[symLoc.x % 60] & Unrolled.idxMask[symLoc.y]) != 0) || mi.hasCheeseMine() != ((passable.mineCache[symLoc.x % 60] & Unrolled.idxMask[symLoc.y]) != 0)) {
                            possibleSymmetries[0] = null;
                            keyInfoHandler.addNewInvalidSymmetryInfo(0);
                            adjustKratTarget();
                            mode = Mode.RETURNING_WITH_INFO;
                        }
                    }
                }
                if(possibleSymmetries[1] != null) {
                    symLoc = Util.applySymmetry(mapLoc, possibleSymmetries[1]);
                    // symMapInfo = localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(symLoc));
                    // if(symMapInfo != null) {
                    //     symFeature = symMapInfo.symInfo;
                    //     if (symFeature != -1 && feature != symFeature) {
                    if(((passable.seenCache[symLoc.x % 60] & Unrolled.idxMask[symLoc.y]) != 0)) {
                        if (mi.isWall() != ((passable.seenCache[symLoc.x % 60] & Unrolled.idxMask[symLoc.y]) != 0) || mi.hasCheeseMine() != ((passable.mineCache[symLoc.x % 60] & Unrolled.idxMask[symLoc.y]) != 0)) {
                            possibleSymmetries[1] = null;
                            keyInfoHandler.addNewInvalidSymmetryInfo(1);
                            adjustKratTarget();
                            mode = Mode.RETURNING_WITH_INFO;
                        }
                    }
                }
                if(possibleSymmetries[2] != null) {
                    symLoc = Util.applySymmetry(mapLoc, possibleSymmetries[2]);
                    // symMapInfo = localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(symLoc));
                    // if(symMapInfo != null) {
                    //     symFeature = symMapInfo.symInfo;
                    //     if (symFeature != -1 && feature != symFeature) {
                    if(((passable.seenCache[symLoc.x % 60] & Unrolled.idxMask[symLoc.y]) != 0)) {
                        if (mi.isWall() != ((passable.seenCache[symLoc.x % 60] & Unrolled.idxMask[symLoc.y]) != 0) || mi.hasCheeseMine() != ((passable.mineCache[symLoc.x % 60] & Unrolled.idxMask[symLoc.y]) != 0)) {
                            possibleSymmetries[2] = null;
                            keyInfoHandler.addNewInvalidSymmetryInfo(2);
                            adjustKratTarget();
                            mode = Mode.RETURNING_WITH_INFO;
                        }
                    }
                }
            }

            // Util.log("C loop: " + Clock.getBytecodesLeft());

            if(is_new_info && mi.hasCheeseMine()){
                int sectorId = Util.getSectorIdFromLocation(mapLoc);
                if(Util.sectorIsMarkedUnexplored(sectorId)) {
                    keyInfoHandler.addNewCheeseMine(sectorId);
                    int sectorLocIdx = Util.getSectorCellIndexFromLocation(mapLoc);
                    Util.markSectorCheeseMine(sectorId, sectorLocIdx);
                    Util.addToIndicatorString("Found new cheesemine: " + sectorId + ", " + sectorLocIdx);
                    adjustKratTarget();
                    mode = Mode.RETURNING_WITH_INFO;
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

        combat.scannedRatTraps[combat.numScannedRatTraps] = null;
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

        // COMBAT-MINING SAFETY GUARD:
        // If enemies are nearby, do not run mining spin/scan logic that may turn our back.
        if (enemies > 0) {
            return;
        }

        if (rc.getRawCheese() >= Constants.CHEESE_THRESHOLD_TO_DEPOSIT) {
            mode = Mode.DEPOSITING;
            targetLocation = null;
        }
        else if (bestCheese != null) {
            nav.goTo(bestCheese, NavigationMode.BUGNAV);
            // squeakingComms.pickingUpCheese();
        }
        else if(!shouldGoCheeseMine(Util.getSectorIdFromLocation(targetCheeseMine))) {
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

    public void tryDeposit() throws GameActionException {
        for(int i = 0; i < 5; i++) {
            AllyKratInfo kratInfo = sharedComms.getAllyKratLoc(i);
            if(kratInfo == null) continue;

            if(rc.canTransferCheese(kratInfo.location, rc.getRawCheese())) {
                rc.transferCheese(kratInfo.location, rc.getRawCheese());
                Util.addToIndicatorString("DEPOSITED TO KRAT " + i);
                return;
            }
        }
    }

    public void runDepositingLogic() throws GameActionException {
        adjustKratTarget();
        this.nav.goTo(targetLocation, NavigationMode.BUGNAV);
        tryDeposit();
        if(rc.getRawCheese() == 0) {
            if(keyInfoHandler.hasNewImportantInfo(targetLocation)) {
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

    public void doneReturningWithInfo() {
        mode = Mode.EXPLORING;
        popLocation();
        if(targetLocationType == LocationType.CHEESE_MINE) {
            mode = Mode.MINING;
        }
        keyInfoHandler.closestToKratWhileReturning = Integer.MAX_VALUE;
    }
    
    public void runReturningWithInfoLogic() throws GameActionException {
        // If returning with symmetry info but that info is already known, switch back to exploring
        targetLocation = findNearestKrat(targetLocation);
        if(!keyInfoHandler.hasNewImportantInfo(targetLocation)) {
            Util.addToIndicatorString("NO NEW INFO " + targetLocation + ", " + targetLocationType + ", " + mode);
            doneReturningWithInfo();
            return;
        }

        Util.addToIndicatorString("RET TGT: " + targetLocation.toString());
        this.nav.goTo(targetLocation, NavigationMode.BUGNAV);
        if(rc.getLocation().distanceSquaredTo(targetLocation) <= GameConstants.SQUEAK_RADIUS_SQUARED){
            keyInfoHandler.squeakNewInfoToKing();

            // Indicates that we're done sending symmetry info / sector info
            if(!keyInfoHandler.hasNewImportantInfo(targetLocation)) {
                doneReturningWithInfo();
                return;
            }
        }

        keyInfoHandler.closestToKratWhileReturning = Math.min(keyInfoHandler.closestToKratWhileReturning, Util.minMovesToReach(rc.getLocation(), targetLocation));
        keyInfoHandler.squeakLeastRecentlySqueakedInfo();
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
        if (targetLocation == null || rc.getLocation().distanceSquaredTo(targetLocation) <= 5 || (rc.getRoundNum() >= explorationStartRound + Constants.NUM_ROUNDS_TO_GIVE_UP_EXPLORATION && explorationStartRound != -1)) {
            targetLocation = getBestTargetLocationToExplore();
            explorationStartRound = rc.getRoundNum();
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
            explorationStartRound = rc.getRoundNum();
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
                int catMapIdx = Util.getMapLocationAsInt(ri.getLocation());
                LocalMapInfo catLocalMapInfo = localMapInfos.getLocalMapInfo(catMapIdx);
                if(catLocalMapInfo == null)
                    localMapInfos.setLocalMapInfo(catMapIdx, 0);
                localMapInfos.getLocalMapInfo(catMapIdx).catLoc = ri.getID();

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
    // Enemy-controlled mine: do not solo-charge without credible nearby support.
    // Still keep it as "not ignored" so we may re-check soon.
    ignoringCheeseMines[sectorId] = 0;
    int rawCheese = rc.getRawCheese();
    int support = (combatSqueaking != null) ? combatSqueaking.committedSupportCount() : 0;
    // Quick local friendly estimate (visible), plus committed squeak support.
    int localFriends = friendlies + 1;
    int localEnemies = enemies;
    // If we don't currently see the enemies, don't assume we can take it.
    // Require either a visible buddy or committed support, and avoid doing this with cheese.
    if (rawCheese >= Constants.COMBAT_CHEESE_MED) return false;
    if (localFriends + support < Constants.COMBAT_MINE_CONTEST_MIN_SUPPORT + 1) return false;
    // If heavily losing locally, avoid charging even if mine is important.
    if (localEnemies - (localFriends + support) >= Constants.COMBAT_MINE_CONTEST_HARD_LOSE_GAP) return false;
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

        // Keep this line, makes it works for some reason WHAT THE HELL

        Util.logBytecode("Before check");
        keyInfoHandler.checkForNewInfo();
        Util.logBytecode("After check");
        boolean weHaveNewImportantInfo = keyInfoHandler.hasNewImportantInfo(findNearestKrat(null));
        if(mode == Mode.RETURNING_WITH_INFO && !weHaveNewImportantInfo) {
            doneReturningWithInfo();
        } else if((mode == Mode.EXPLORING || mode == Mode.MINING) && weHaveNewImportantInfo) {
            mode = Mode.RETURNING_WITH_INFO;
        }
        Util.logBytecode("After a bit");

        nav.defaultDisallowedDirections = new Direction[0];

        if(mode == Mode.WAITING_FOR_ASSIGNMENT) {
            runWaitingForAssignmentLogic();
        }
        
        combat.handleUnseenBabyRatDamage();

        tryPickupAdjacentCheese(); // 250 bytecode

        updateNearbyRobots(); // 200 bytecode

        Util.logBytecode("Before sensing");
        MapInfo[] nearLocInfos = rc.senseNearbyMapInfos();
        Util.logBytecode("After sensing");

        // We don't scan for symmetry on the spawn round cuz its too much bytecode (w/ constructors and initializations and shit).
        boolean scanForSymmetry = rc.getRoundNum() > roundSpawned && confirmedSymmetry == null;
        updateLocalMap(nearLocInfos, scanForSymmetry);
        Util.logBytecode("After updating local map");

        combatSqueaking.onTurnUpdate();

        Util.logBytecode("Before attack logic");
        boolean movedWhileAttacking = combat.attackLogic();
        Util.logBytecode("After attack logic");
        // If we didn't move, attempt a throw plan if we're carrying
        if(!movedWhileAttacking) {
            movedWhileAttacking |= combat.tryThrowCarriedRat();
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
        
        Util.addToIndicatorString("targetLoc: " + targetLocation);

        catLogic.updateModes(nearbyCats);
        Util.logBytecode("After updating modes");
        Util.addToIndicatorString(mode.toString());

        if (movedWhileAttacking) return;

        // boolean inFight = false;
        // for(RobotInfo enemy : nearbyEnemies) {
        //     if(enemy == null) {
        //         break;
        //     }
        //     if(rc.getLocation().distanceSquaredTo(last_seen_cat_Location))
        // }
        // if (inFight) return;

        if(!rc.isMovementReady()){
            return;
        }

        if (rc.getRawCheese() >= Constants.CHEESE_THRESHOLD_TO_DEPOSIT) {
            mode = Mode.DEPOSITING;
            targetLocation = null;
        }
        if(mode == Mode.CHASING_CAT) {
            catLogic.chaseCat();
            Util.logBytecode("After chasing cat");
        }
        if (mode == Mode.MINING) {
            runMiningLogic();
            Util.logBytecode("After mining logic");
        }

        if (mode == Mode.DEPOSITING) {
            runDepositingLogic();
            Util.logBytecode("After depositing logic");
        }

        if(mode == Mode.RETURNING_WITH_INFO) {
            runReturningWithInfoLogic();
            Util.logBytecode("After returning from info");
        } else {
            keyInfoHandler.closestToKratWhileReturning = Integer.MAX_VALUE;
        }

        if(mode == Mode.RUN_AWAY_FROM_CAT){
            Util.addToIndicatorString(mode.toString());
            catLogic.runAwayFromCat();
            Util.logBytecode("After running from cat");
        }

        if(mode == Mode.EXPLORING) {
            runExploringLogic();
            Util.logBytecode("After exploring from cat");
        }
    
        catLogic.pickUpStaleCatTrap();
        catLogic.placeCatTrap();

        Util.logBytecode("Done");

        // Ensure we squeak at least once per turn (combat STATUS/CONTACT) when no other squeak was sent.
        combatSqueaking.sendBestEffort();
}

    
}
