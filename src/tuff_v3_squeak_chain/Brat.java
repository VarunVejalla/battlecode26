package tuff_v3_squeak_chain;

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

    int last_seen_cat; // the number of rounds it has been since the last cat has been seen (default: -1)
    MapLocation last_seen_cat_Location;
    
    boolean friendlyKratNearby;
    boolean enemyKratNearby;

    int[] ignoringCheeseMines; // round that we decided to ignore that cheese mine on
    InfoLinkedList newImportantInfo;
    int closestToKratWhileReturning = Integer.MAX_VALUE;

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
    // 550 bytecode.
    public Brat(RobotController rc) throws GameActionException {
        super(rc);
        // mode = Mode.EXPLORING;
        mode = Mode.WAITING_FOR_ASSIGNMENT;
        ignoringCheeseMines = new int[numSectors]; // 500 bytecode.
        newImportantInfo = new InfoLinkedList(); // 50 bytecode.
        lastRequestSentRound = rc.getRoundNum();
        this.combat = new CombatController(this);
        this.combatSqueaking = new CombatSqueaking(this);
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

    public boolean checkInfoGloballyUpdated(Info info) throws GameActionException {
        if(info.sectorId != -1 && sectorStatusesGloballyUpdated[info.sectorId]) {
            Util.addToIndicatorString("Sector info alr logged " + info.sectorId);
            return true;
        } else if(info.invalidSymmetryIdx != -1 && !sharedComms.getSymmetryPossible(info.invalidSymmetryIdx)) {
            Util.addToIndicatorString("Symmetry info alr logged " + info.invalidSymmetryIdx);
            return true;
        }
        return false;
    }

    public Info getNewImportantInfo(boolean delete, boolean includeIgnored) throws GameActionException {
        int size = newImportantInfo.size();
        for(int i = 0; i < size; i++) {
            Info info = newImportantInfo.peek();

            // Check if sector has already been globally updated.
            if(checkInfoGloballyUpdated(info)) {
                newImportantInfo.pop_front();
                continue;
            }

            // Check if sector should be skipped for now.
            if(!includeIgnored && rc.getRoundNum() <= info.roundsToIgnoreUntil) {
                Util.addToIndicatorString("Ignoring info " + info.sectorId + ", " + info.invalidSymmetryIdx + " until round " + info.roundsToIgnoreUntil);
                newImportantInfo.pop_front();
                newImportantInfo.add(info);
                continue;
            }

            if(delete) {
                Util.addToIndicatorString("Deleting info during return: " + info.sectorId + ", " + info.invalidSymmetryIdx + ", " + info.roundsToIgnoreUntil);
                newImportantInfo.pop_front();
            }

            return info;
        }
        return null;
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
                            newImportantInfo.add(Info.createInvalidSymmetryInfo(0));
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
                            newImportantInfo.add(Info.createInvalidSymmetryInfo(1));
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
                            newImportantInfo.add(Info.createInvalidSymmetryInfo(2));
                            adjustKratTarget();
                            mode = Mode.RETURNING_WITH_INFO;
                        }
                    }
                }
            }

            if(is_new_info && Util.sectorIsMarkedUnexplored(sectorId)) {
                if(mi.hasCheeseMine()) {
                    newImportantInfo.add(Info.createSectorIdInfo(sectorId));
                    int sectorLocIdx = Util.getSectorCellIndexFromLocation(mapLoc);
                    Util.markSectorCheeseMine(sectorId, sectorLocIdx);
                    Util.addToIndicatorString("Found new cheesemine: " + sectorId + ", " + sectorLocIdx);
                    adjustKratTarget();
                    mode = Mode.RETURNING_WITH_INFO;
                }
            }

            // also want to adjust cheese mine if we already see enough friendlies there
            if (mi.hasCheeseMine() && shouldGoCheeseMineVisible(mapLoc)) { //targetCheeseMine == null && 
                Util.addToIndicatorString("GOING CM AT " + mapLoc);
                targetCheeseMine = mapLoc;
                if (mode == Mode.EXPLORING) {
                    mode = Mode.MINING;
                    pushLocation(targetCheeseMine, LocationType.CHEESE_MINE);
                }
            } else if(mi.hasCheeseMine()) {
                Util.addToIndicatorString("IGNORING CM " + mapLoc);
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

    public Info getCurrentCorrespondingInfo(Info messageInfo) {
        int infoSize = newImportantInfo.size();
        for(int i = 0; i < infoSize; i++) {
            Info info = newImportantInfo.pop_front();
            newImportantInfo.add(info);
            if(messageInfo.sectorId != -1 && info.sectorId == messageInfo.sectorId) {
                return info;
            } else if(messageInfo.invalidSymmetryIdx != -1 && info.invalidSymmetryIdx == messageInfo.invalidSymmetryIdx) {
                return info;
            }
        }
        return null;
    }

    public void checkForNewInfo() {
        Message[] incomingSqueaks = rc.readSqueaks(-1);
        for (Message msg : incomingSqueaks) {
            int message = msg.getBytes();
            if(!squeakingComms.verifyMessage(message)) {
                continue;
            }
            message = squeakingComms.removeSqueakCode(message);
            switch(squeakingComms.getSqueakType(message)) {
                case SqueakingComms.RETURNING_WITH_SYMMETRY_INFO_MESSAGE_TYPE:
                case SqueakingComms.RETURNING_WITH_CHEESE_MINE_INFO_MESSAGE_TYPE:
                    int minDistToKrat = squeakingComms.extractMessage(message, SqueakingComms.MESSAGE_TYPE_NUM_BITS + SqueakingComms.SECTOR_ID_NUM_BITS + SqueakingComms.SECTOR_LOC_IDX_NUM_BITS, SqueakingComms.RETURNING_WITH_INFO_CLOSEST_DIST_TO_KRAT_NUM_BITS);
                    Info messageInfo;
                    if(squeakingComms.getSqueakType(message) == SqueakingComms.RETURNING_WITH_SYMMETRY_INFO_MESSAGE_TYPE) {
                        int symmetryIdx = squeakingComms.extractMessage(message, SqueakingComms.MESSAGE_TYPE_NUM_BITS, 2);
                        possibleSymmetries[symmetryIdx] = null; // Mark symmetry as invalid immediately
                        messageInfo = Info.createInvalidSymmetryInfo(symmetryIdx);
                    } else {
                        int sectorId = squeakingComms.extractMessage(message, SqueakingComms.MESSAGE_TYPE_NUM_BITS, SqueakingComms.SECTOR_ID_NUM_BITS);
                        int locIdx = squeakingComms.extractMessage(message, SqueakingComms.MESSAGE_TYPE_NUM_BITS + SqueakingComms.SECTOR_ID_NUM_BITS, SqueakingComms.SECTOR_LOC_IDX_NUM_BITS);
                        messageInfo = Info.createSectorIdInfo(sectorId);
                        Util.markSectorCheeseMine(sectorId, locIdx);
                    }

                    // Yo we got some new info, add that shit.
                    Info currentCorrespondingInfo = getCurrentCorrespondingInfo(messageInfo);
                    if(currentCorrespondingInfo == null) {
                        // currentCorrespondingInfo = messageInfo;
                        // newImportantInfo.add(messageInfo);
                        continue;
                    }

                    // Other guy is closer, ignore this message for the next X number of rounds to avoid returning too often.
                    if(minDistToKrat < closestToKratWhileReturning) {
                        currentCorrespondingInfo.lastRoundSqueaked = rc.getRoundNum();
                        currentCorrespondingInfo.roundsToIgnoreUntil = rc.getRoundNum() + 100;
                        Util.addToIndicatorString("Ignoring " + currentCorrespondingInfo.sectorId + ", " + currentCorrespondingInfo.invalidSymmetryIdx + " until " + currentCorrespondingInfo.roundsToIgnoreUntil);
                    }
                    break;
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

    public void runDepositingLogic() throws GameActionException {
        adjustKratTarget();
        this.nav.goTo(targetLocation, NavigationMode.BUGNAV);
        if (rc.canTransferCheese(targetLocation, rc.getRawCheese())) {
            rc.transferCheese(targetLocation, rc.getRawCheese());

            Info newInfo = getNewImportantInfo(false, true);
            if(newInfo != null) {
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
    
    public void squeakLeastRecentlySqueakedInfo() throws GameActionException {
        Info leastRecentlySqueaked = null;
        int infoSize = newImportantInfo.size();
        for(int i = 0; i < infoSize; i++) {
            Info info = newImportantInfo.pop_front();
            if(checkInfoGloballyUpdated(info)) {
                continue;
            }
            newImportantInfo.add(info);
            if(rc.getRoundNum() >= info.roundsToIgnoreUntil && (leastRecentlySqueaked == null || info.lastRoundSqueaked < leastRecentlySqueaked.lastRoundSqueaked)) {
                leastRecentlySqueaked = info;
            }
        }

        if(leastRecentlySqueaked == null) {
            return;
        }

        if(leastRecentlySqueaked.invalidSymmetryIdx != -1) {
            squeakingComms.sendReturningWithSymmetryInfo(leastRecentlySqueaked.invalidSymmetryIdx, closestToKratWhileReturning);
        } else {
            int locIdx = Util.getSectorCheeseMineIdx(leastRecentlySqueaked.sectorId);
            squeakingComms.sendReturningWithCheeseMineInfo(leastRecentlySqueaked.sectorId, locIdx, closestToKratWhileReturning);
        }
        leastRecentlySqueaked.lastRoundSqueaked = rc.getRoundNum();
    }
    
    public void runReturningWithInfoLogic() throws GameActionException {
        // If returning with symmetry info but that info is already known, switch back to exploring
        boolean reachedKrat = rc.getLocation().distanceSquaredTo(findNearestKrat(targetLocation)) <= GameConstants.SQUEAK_RADIUS_SQUARED;
        Info newInfo = getNewImportantInfo(false, reachedKrat);
        if(newInfo == null) {
            mode = Mode.EXPLORING;
            popLocation();
            if(targetLocationType == LocationType.CHEESE_MINE) {
                mode = Mode.MINING;
            }
            Util.addToIndicatorString("NO NEW INFO " + targetLocation + ", " + targetLocationType + ", " + mode);
            closestToKratWhileReturning = Integer.MAX_VALUE;
            return;
        }

        targetLocation = findNearestKrat(targetLocation);
        Util.addToIndicatorString("RET TGT: " + targetLocation.toString());
        this.nav.goTo(targetLocation, NavigationMode.BUGNAV);
        if(rc.getLocation().distanceSquaredTo(targetLocation) <= GameConstants.SQUEAK_RADIUS_SQUARED){
            newInfo = getNewImportantInfo(true, true);
            if(newInfo.invalidSymmetryIdx != -1) {
                squeakingComms.sendSymmetryInfo(possibleSymmetries);
                Util.addToIndicatorString("Sent Sym Info, Tloc idx: " + targetPointer);
            } else {
                int locIdx = Util.getSectorCheeseMineIdx(newInfo.sectorId);
                squeakingComms.sendCheeseMineLoc(newInfo.sectorId, locIdx);
            }

            // Indicates that we're done sending symmetry info / sector info
            if(getNewImportantInfo(false, true) == null) {
                mode = Mode.EXPLORING;
                popLocation();
                if(targetLocationType == LocationType.CHEESE_MINE) {
                    mode = Mode.MINING;
                }
                closestToKratWhileReturning = Integer.MAX_VALUE;
                return;
            }
        } else {
            squeakLeastRecentlySqueakedInfo();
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
        Util.addToIndicatorString("A");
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

        Util.addToIndicatorString("B");
        // -----------------------------------------
        // 1) Decide whether to replan exploration target.
        // We keep targets for a while (commitment), but allow event-driven replans.
        // -----------------------------------------
        if (targetLocation == null || rc.getLocation().distanceSquaredTo(targetLocation) <= 5 || (rc.getRoundNum() >= explorationStartRound + Constants.NUM_ROUNDS_TO_GIVE_UP_EXPLORATION && explorationStartRound != -1)) {
            targetLocation = getBestTargetLocationToExplore();
            explorationStartRound = rc.getRoundNum();
        }

        Util.addToIndicatorString("C");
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

        Util.addToIndicatorString("D");
        // Normal target selection when not detouring.
        if(targetLocation == null) {
            targetLocation = getBestTargetLocationToExplore();
            explorationStartRound = rc.getRoundNum();
        }

        Util.addToIndicatorString("E");
        this.nav.goTo(targetLocation, NavigationMode.BUGNAV);
        Util.addToIndicatorString(targetLocation.toString());
        if(Constants.DEBUG_MODE) rc.setIndicatorLine(rc.getLocation(), targetLocation, 255, 0, 0);

        Util.addToIndicatorString("F");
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
        Util.addToIndicatorString("G");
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

        checkForNewInfo();
        if(mode == Mode.RETURNING_WITH_INFO) {
            if(getNewImportantInfo(false, false) == null) {
                mode = Mode.EXPLORING;
                popLocation();
                Util.addToIndicatorString("NO NEW INFO " + targetLocation + ", " + targetLocationType + ", " + mode);
                closestToKratWhileReturning = Integer.MAX_VALUE;
                return;
            }
        } else {

        }

        if(mode == Mode.WAITING_FOR_ASSIGNMENT) {
            runWaitingForAssignmentLogic();
        }
        
        combat.handleUnseenBabyRatDamage();

        tryPickupAdjacentCheese(); // 250 bytecode

        updateNearbyRobots(); // 200 bytecode

        combatSqueaking.onTurnUpdate();

        boolean movedWhileAttacking = combat.attackLogic();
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

        Util.addToIndicatorString("Final mode:"  + mode);
    
        // Ensure we squeak at least once per turn (combat STATUS/CONTACT) when no other squeak was sent.
        combatSqueaking.sendBestEffort();
}

    
}
