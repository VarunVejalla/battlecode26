package cat_avoidance_micro7;

import java.util.Map;

import battlecode.common.*;

public class Brat extends Robot {

    class BratCheeseMineStatus {
        int sectorId;
        int roundNum;
        boolean safe;

        public BratCheeseMineStatus(int sectorId, int roundNum, boolean safe) {
            this.sectorId = sectorId;
            this.roundNum = roundNum;
            this.safe = safe;
        }
    }

    int explorationStartRound = -1;

    MapLocation targetLocation;
    LocationType targetLocationType;
    Mode mode;
    int lastRequestSentRound;

    int targetPointer = 0;

    MapLocation targetReturnLoc = null;
    MapLocation targetExplorationLoc = null;
    MapLocation targetCheeseMine = null;
    MapLocation targetBuildLocation = null;
    MapLocation closestCheese;

    BratCheeseMineStatus lastMineInfo = null;

    LocationType[] targetLocTypes = new LocationType[10];

    int[] ignoringCheeseMines; // round that we decided to ignore that cheese mine on
    KeyInfoHandler keyInfoHandler;

    MapLocation bestCheese;

    int[] lastRoundDirectionSeen = new int[9];

    // Simple mine-patrol detour support.
    boolean detouringToMine = false;
    int detourMineSector = -1;
    MapLocation resumeExploreTarget = null;

    static final int LOCAL_MINE_CACHE = 8;
    int[] localMineSectors = new int[LOCAL_MINE_CACHE];
    int[] localMineLastCheckedRound = new int[LOCAL_MINE_CACHE];
    CombatController combat;
    CombatSqueaking combatSqueaking;
    CatManager catLogic;

    // 750 bytecode.
    public Brat(RobotController rc) throws GameActionException {
        super(rc);
        // mode = Mode.EXPLORING;
        mode = Mode.WAITING_FOR_ASSIGNMENT;
        ignoringCheeseMines = new int[numSectors]; // 500 bytecode.
        keyInfoHandler = new KeyInfoHandler(this);
        lastRequestSentRound = rc.getRoundNum();
        this.combat = new CombatController(this);
        this.catLogic = new CatManager(this);
        this.combatSqueaking = new CombatSqueaking(this);
        // Init local mine check cache.
        for (int i = 0; i < LOCAL_MINE_CACHE; i++) {
            localMineSectors[i] = -1;
            localMineLastCheckedRound[i] = -9999;
        }
        BratVisionManager.brat = this;
        BratVisionManager.rc = rc;
    }

    // TODO: Use up cheese if about to die. If attacking king, use up all of local cheese based on how many rounds we expect to survive.
    // Returns true if attacking a rat king.

    // For baby rats: treat "can sense me" as being inside their forward 90° cone (dir, left, right).

    public void updateLocalMap(MapInfo[] nearLocInfos, boolean scanForSymmetry) throws GameActionException {
        bestCheese = null;
        int bestCheeseHeuristic = 0;
        MapInfo mi;
        LocalMapInfo symMapInfo;
        MapLocation mapLoc;
        int mapLocIdx;
        int feature;
        int symFeature;
        boolean is_new_info;
        combat.traps.numScannedRatTraps = 0;
        int index;
        for (int i = 0; i < nearLocInfos.length; i++) {
            mi = nearLocInfos[i];
            mapLoc = mi.getMapLocation();
            mapLocIdx = MapManager.getMapLocationAsInt(mapLoc);
            LocalMapInfo localMapInfo = localMapInfos.getLocalMapInfo(mapLocIdx);

            is_new_info = false;
            if(localMapInfo == null) {
                is_new_info = true;
                localMapInfos.setLocalMapInfo(mapLocIdx, mi, Util.mapInfo2int(mi), 0);
                localMapInfo = localMapInfos.getLocalMapInfo(mapLocIdx);
            } else if(localMapInfo.symInfo == -1) {
                is_new_info = true;
                localMapInfo.symInfo = Util.mapInfo2int(mi);
            }

            localMapInfo.mapInfo = mi;
            feature = localMapInfo.symInfo;

            if(mi.getTrap() == TrapType.CAT_TRAP) {
                if(localMapInfo.catTrapPlacedRound == -1) {
                    localMapInfo.catTrapPlacedRound = rc.getRoundNum();
                }
            } else {
                localMapInfo.catTrapPlacedRound = -1;
            }

            if(mi.getTrap() == TrapType.RAT_TRAP) {
                combat.traps.scannedRatTraps[combat.traps.numScannedRatTraps++] = mapLoc;
            }

            if(is_new_info && scanForSymmetry) {
                if(possibleSymmetries[0] != null) {
                    index = mapLocIdx - 2 * mapLoc.x + mapWidth - 1;
                    symMapInfo = localMapInfos.getLocalMapInfo(index);
                    if(symMapInfo != null) {
                        symFeature = symMapInfo.symInfo;
                        if (symFeature != -1 && feature != symFeature) {
                            possibleSymmetries[0] = null;
                            keyInfoHandler.addNewInvalidSymmetryInfo(0);
                            adjustKratTarget();
                            mode = Mode.RETURNING;
                        }
                    }
                }
                if(possibleSymmetries[1] != null) {
                    index = mapArea - mapLocIdx + 2*mapLoc.x - mapWidth;
                    symMapInfo = localMapInfos.getLocalMapInfo(index);
                    if(symMapInfo != null) {
                        symFeature = symMapInfo.symInfo;
                        if (symFeature != -1 && feature != symFeature) {
                            possibleSymmetries[1] = null;
                            keyInfoHandler.addNewInvalidSymmetryInfo(1);
                            adjustKratTarget();
                            mode = Mode.RETURNING;
                        }
                    }
                }
                if(possibleSymmetries[2] != null) {
                    index = mapArea - mapLocIdx - 1;
                    symMapInfo = localMapInfos.getLocalMapInfo(index);
                    if(symMapInfo != null) {
                        symFeature = symMapInfo.symInfo;
                        if (symFeature != -1 && feature != symFeature) {
                            possibleSymmetries[2] = null;
                            keyInfoHandler.addNewInvalidSymmetryInfo(2);
                            adjustKratTarget();
                            mode = Mode.RETURNING;
                        }
                    }
                }
            }

            if(is_new_info && mi.hasCheeseMine()){
                int sectorId = MapManager.getSectorIdFromLocation(mapLoc);
                if(MapManager.sectorIsMarkedUnexplored(sectorId)) {
                    keyInfoHandler.addNewCheeseMine(sectorId);
                    int sectorLocIdx = MapManager.getSectorCellIndexFromLocation(mapLoc);
                    MapManager.markSectorCheeseMine(sectorId, sectorLocIdx);
                    if(mode != Mode.BUILDING) {
                        adjustKratTarget();
                        mode = Mode.RETURNING;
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
            int minMoves =  Util.minMovesToReach(myLoc, mapLoc);
            int cheeseHeuristic = (minMoves == 0) ? 100000 : mi.getCheeseAmount() / minMoves;
            if (cheeseHeuristic > bestCheeseHeuristic || (cheeseHeuristic == bestCheeseHeuristic)) {
                bestCheese = mapLoc;
                bestCheeseHeuristic = cheeseHeuristic;
            }
        }

        combat.traps.scannedRatTraps[combat.traps.numScannedRatTraps] = null;
    }

    public void runWaitingForAssignmentLogic() {
        Message[] incomingSqueaks = rc.readSqueaks(-1);
        for (Message msg : incomingSqueaks) {
            int message = msg.getBytes();
            switch(squeakingComms.getSqueakType(message)) {
                case SqueakingComms.ASSIGNMENT_RESPONSE_MESSAGE_TYPE:
                    int[] response = squeakingComms.processAssignmentResponse(message);
                    if(response != null) {
                        BratAssignmentType assignmentType = BratAssignmentType.fromCode(response[0]);
                        int sectorId = response[1];
                        switch (assignmentType) {
                            case MINER:
                                Util.addToIndicatorString("ASSIGNED TO MINE SECTOR " + sectorId);
                                mode = Mode.MINING;
                                targetLocation = MapManager.getSectorCenter(sectorId);
                                targetCheeseMine = targetLocation;
                                break;
                            case EXPLORER:
                                Util.addToIndicatorString("ASSIGNED TO EXPLORE");
                                mode = Mode.EXPLORING;
                                targetLocation = null;
                                break;
                            case BUILDER:
                                Util.addToIndicatorString("ASSIGNED TO BUILD");
                                mode = Mode.BUILDING;
                                targetBuildLocation = MapManager.getSectorCenter(sectorId);
                                targetLocation = null;
                                break;
                        }
                    }
                    break;
            }
        }
    }

    public boolean yieldMineToNearbyKrat(MapLocation mineLoc) throws GameActionException {
        if (mineLoc == null) return false;
        // Only yield if we are on/near the mine center (so we are plausibly blocking king positioning).
        if (myLoc.distanceSquaredTo(mineLoc) > 8) return false;

        MapLocation kratLoc = Util.findNearestKrat(mineLoc);
        if (kratLoc == null) return false;
        // If the king is near the mine, treat it as a takeover attempt.
        if (kratLoc.distanceSquaredTo(mineLoc) > 8) return false;

        // Deposit if possible
        if (rc.getRawCheese() > 0 && rc.canTransferCheese(kratLoc, rc.getRawCheese())) {
            rc.transferCheese(kratLoc, rc.getRawCheese());
        }

        if (!rc.isMovementReady()) return true;

        // Step away from the mine (and king) to clear space.
        Direction away = mineLoc.directionTo(myLoc);
        if (away == Direction.CENTER) away = kratLoc.directionTo(myLoc);

        // Try away, then small rotations.
        Direction d = away;
        for (int k = 0; k < 4; k++) {
            if (d != Direction.CENTER && rc.canMove(d)) {
                rc.move(d);
                return true;
            }
            d = (k % 2 == 0) ? d.rotateLeft() : d.rotateRight();
        }
        return true; // yielded (couldn't move, but stop spinning)
    }

    public boolean runBuildingLogic() throws GameActionException {
        // If you've reached the target build location, move around to make space for others.
        int sectorId = MapManager.getSectorIdFromLocation(targetBuildLocation);
        if(MapManager.sectorIsMarkedCheeseMine(sectorId)) {
            targetBuildLocation = MapManager.getSectorCheeseMineLoc(sectorId);
        }

        Util.addToIndicatorString("Target build loc: " + targetBuildLocation);

        // If there's already a krat there, abandon building.
        MapLocation kratLoc = Util.findNearestKrat(targetBuildLocation);
        if (kratLoc != null && kratLoc.distanceSquaredTo(targetBuildLocation) <= 8) {
            targetBuildLocation = null;
            mode = Mode.EXPLORING;
            return false;
        }

        if(myLoc.equals(targetBuildLocation)) {
            if(rc.canBecomeRatKing()) {
                Util.addToIndicatorString("BECOMING RAT KING AT " + myLoc);
                rc.becomeRatKing();
                return true;
            }
        }

        if (myLoc.distanceSquaredTo(targetBuildLocation) <= 2) {
            // Check if center is empty, if so go there.
            Direction dirToCenter = myLoc.directionTo(targetBuildLocation);
            if(dirToCenter != Direction.CENTER && rc.canMove(dirToCenter)) {
                Util.tryMove(dirToCenter);
            } else {
                // Pick a random adjacent location to go to.
                Direction[] options = new Direction[8];
                int numOptions = 0;
                for(Direction dir : Constants.directions) {
                    MapLocation newLoc = myLoc.add(dir);
                    if(newLoc.isAdjacentTo(targetBuildLocation) && rc.canMove(dir)) {
                        options[numOptions] = dir;
                        numOptions += 1;
                    }
                }

                if(numOptions > 0) {
                    int choice = rng.nextInt(numOptions);
                    Util.tryMove(options[choice]);
                }
            }
            if(myLoc.equals(targetBuildLocation) && rc.canBecomeRatKing()) {
                Util.addToIndicatorString("BECOMING RAT KING AT " + myLoc);
                rc.becomeRatKing();
                return true;
            }
            
            // Mine any dirt you see in the area.
            // If you didn't turn, turn.

            if(rc.canTurn()) {
                nav.runScanningLogic();
            }

            for(int dx = -1; dx <= 1; dx++) {
                for(int dy = -1; dy <= 1; dy++) {
                    MapLocation checkLoc = targetBuildLocation.translate(dx, dy);
                    if(rc.canRemoveDirt(checkLoc)) {
                        rc.removeDirt(checkLoc);
                    }
                }
            }

        } else {
            nav.goTo(targetBuildLocation, NavigationMode.BUGNAV);
        }

        return false;
    }

    public boolean withinTargetMineRange() {
        int mineSector = MapManager.getSectorIdFromLocation(targetCheeseMine);
        if(MapManager.sectorIsMarkedCheeseMine(mineSector)) {
            MapLocation mineLoc = MapManager.getSectorCheeseMineLoc(mineSector);
            return Util.minMovesToReach(myLoc, mineLoc) <= 5;
        }
        return false;
    }

    public boolean runMiningLogic() throws GameActionException {
        Util.addToIndicatorString("Target cheese mine: " + targetCheeseMine);
        // COMBAT-MINING SAFETY GUARD:
        // If enemies are nearby, do not run mining spin/scan logic that may turn our back.
        if (BratVisionManager.enemies > 0) {
            if (withinTargetMineRange()) {
                int targetMineSector = MapManager.getSectorIdFromLocation(targetCheeseMine);
                lastMineInfo = new BratCheeseMineStatus(targetMineSector, rc.getRoundNum(), false);
                System.out.println("Marking cheese mine as unsafe: " + targetMineSector + ", " + rc.getRoundNum());
            }
            return false;
        }

        // Yield the mine to a nearby Rat King (prevents body-blocking).
        if (targetCheeseMine != null && yieldMineToNearbyKrat(targetCheeseMine)) {
            Util.addToIndicatorString("Yielding");
            return false;
        }

        if (rc.getRawCheese() >= Constants.CHEESE_THRESHOLD_TO_DEPOSIT) {
            if (withinTargetMineRange()) {
                int targetMineSector = MapManager.getSectorIdFromLocation(targetCheeseMine);
                if(lastMineInfo == null || (lastMineInfo.sectorId == targetMineSector && lastMineInfo.safe)) {
                    System.out.println("Marking cheese mine as safe: " + targetMineSector + ", " + rc.getRoundNum());
                    lastMineInfo = new BratCheeseMineStatus(targetMineSector, rc.getRoundNum(), true);
                }
            }
            mode = Mode.RETURNING;
            adjustKratTarget();
        }
        else if (bestCheese != null) {
            Util.addToIndicatorString("Going to best cheese: " + bestCheese);
            nav.goTo(bestCheese, NavigationMode.BUGNAV);
        }
        else if(!shouldGoCheeseMine(MapManager.getSectorIdFromLocation(targetCheeseMine))) {
            MapLocation closestNewTarget = null;
            int closestNewTargetDist = Integer.MAX_VALUE;
            for(int i = 0; i < ignoringCheeseMines.length; i++) {
                if(MapManager.sectorIsMarkedCheeseMine(i) && shouldGoCheeseMine(i)) {
                    if(ignoringCheeseMines[i] < closestNewTargetDist) {
                        closestNewTargetDist = ignoringCheeseMines[i];
                        closestNewTarget = MapManager.getSectorCheeseMineLoc(i);
                    }
                }
            }
            if(closestNewTarget == null) {
                mode = Mode.EXPLORING;
                popLocation();
                return false;
            } else {
                targetCheeseMine = closestNewTarget;
                targetLocation = closestNewTarget;
            }
        }
        else {
            if (myLoc.equals(targetCheeseMine)) {
                // Check if i can become a rat king.
                MapLocation kratLoc = Util.findNearestKrat(targetCheeseMine);
                if (kratLoc != null && kratLoc.distanceSquaredTo(targetCheeseMine) > 8 & rc.canBecomeRatKing()) {
                    Util.addToIndicatorString("BECOMING RAT KING AT " + myLoc);
                    rc.becomeRatKing();
                    return true;
                }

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
        return false;
    }
    
    public void adjustKratTarget() throws GameActionException {
        if (targetLocationType == LocationType.FRIENDLY_KRAT) {
            targetLocation = Util.findNearestKrat(targetLocation);
        } else {
            pushLocation(Util.findNearestKrat(targetLocation), LocationType.FRIENDLY_KRAT);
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

    public void doneReturningWithInfo() {
        mode = Mode.EXPLORING;
        popLocation();
        if(targetLocationType == LocationType.CHEESE_MINE) {
            mode = Mode.MINING;
        }
        keyInfoHandler.closestToKratWhileReturning = Integer.MAX_VALUE;
    }

    public boolean checkIfMineIsBuildable(MapLocation mineLoc) {
        for(int x = mineLoc.x - 1; x <= mineLoc.x + 1; x++) {
            for(int y = mineLoc.y - 1; y <= mineLoc.y + 1; y++) {
                int checkLoc = MapManager.getMapLocationAsInt(new MapLocation(x, y));
                LocalMapInfo info = localMapInfos.getLocalMapInfo(checkLoc);
                if(info == null || info.mapInfo == null || info.mapInfo.isWall()) {
                    return false;
                }
            }
        }        
        return true;
    }
    
    public void runReturningLogic() throws GameActionException {
        tryDeposit();

        targetLocation = Util.findNearestKrat(targetLocation);
        if(rc.getRawCheese() == 0 && !keyInfoHandler.hasNewImportantInfo(targetLocation) && lastMineInfo != null) {
            Util.addToIndicatorString("NO NEW INFO " + targetLocation + ", " + targetLocationType + ", " + mode);
            doneReturningWithInfo();
            return;
        }

        Util.addToIndicatorString("RET TGT: " + targetLocation.toString());
        this.nav.goTo(targetLocation, NavigationMode.BUGNAV);
        if(rc.getLocation().distanceSquaredTo(targetLocation) <= GameConstants.SQUEAK_RADIUS_SQUARED){
            // Squeak last mine info first.
            if(lastMineInfo != null) {
                // Check if mine and surrounding area is buildable.
                MapLocation mineLoc = MapManager.getSectorCheeseMineLoc(lastMineInfo.sectorId);
                boolean buildable = checkIfMineIsBuildable(mineLoc);
                System.out.println("Squeaking mine status: " + lastMineInfo.sectorId + ", " + lastMineInfo.roundNum + ", " + lastMineInfo.safe + ", " + buildable);
                squeakingComms.sendMineStatus(lastMineInfo.sectorId, lastMineInfo.roundNum, lastMineInfo.safe, buildable);
                lastMineInfo = null;
            } else {
                keyInfoHandler.squeakNewInfoToKing();

                if(rc.getRawCheese() == 0 && !keyInfoHandler.hasNewImportantInfo(targetLocation)) {
                    doneReturningWithInfo();
                    return;
                }
            }
        }

        keyInfoHandler.closestToKratWhileReturning = Math.min(keyInfoHandler.closestToKratWhileReturning, Util.minMovesToReach(rc.getLocation(), targetLocation));
        keyInfoHandler.squeakLeastRecentlySqueakedInfo();
    }


    // ------------------------------------------------------------------
    // Krat build recruitment (shared contract + local KRAT_RALLY squeaks)
    // ------------------------------------------------------------------

    private int kratRecruitCooldownUntil = 0;

    private boolean eligibleToVolunteerForKrat() {
        if (rc.getRawCheese() > 12) return false;
        if (mode == Mode.BUILDING || mode == Mode.RETURNING || mode == Mode.RUN_AWAY_FROM_CAT || mode == Mode.CHASING_CAT) return false;
        if (BratVisionManager.enemies > 0 || BratVisionManager.cats > 0) return false;
        return true;
    }

    private void considerKratBuildRecruitment() throws GameActionException {
        int now = rc.getRoundNum();
        if (now < kratRecruitCooldownUntil) return;

        // 1) Emergency / global contract
        if (sharedComms.kratBuildContractActive(now)) {
            boolean emergency = sharedComms.kratBuildContractEmergency();
            if (emergency || eligibleToVolunteerForKrat()) {
                MapLocation tgt = sharedComms.kratBuildContractTargetLoc();
                if (tgt != null) {
                    mode = Mode.BUILDING;
                    targetBuildLocation = tgt;
                    // prevent flip-flopping every round
                    kratRecruitCooldownUntil = now + 12;
                    return;
                }
            }
        }

        // 2) Local KRAT_RALLY squeaks from last round (best-effort)
        if (!eligibleToVolunteerForKrat()) return;
        Message[] incoming = rc.readSqueaks(now - 1);
        int bestSector = -1;
        int bestUrgency = -1;
        for (int i = 0; i < incoming.length; i++) {
            int msg = incoming[i].getBytes();
            if (squeakingComms.getSqueakType(msg) != SqueakingComms.KRAT_RALLY_MESSAGE_TYPE) continue;
            int[] parsed = squeakingComms.processKratRally(msg);
            int sectorId = parsed[0];
            int urgency = parsed[1];
            if (!MapManager.sectorIsMarkedCheeseMine(sectorId)) continue;
            MapLocation mineLoc = MapManager.getSectorCheeseMineLoc(sectorId);
            if (mineLoc == null) continue;
            // soft separation: avoid rallying directly on top of another king
            MapLocation nearestKrat = Util.findNearestKrat(mineLoc);
            if (nearestKrat != null && nearestKrat.distanceSquaredTo(mineLoc) <= Constants.KRAT_BUILD_MIN_SEPARATION_DIST_SQ) continue;
            if (!checkIfMineIsBuildable(mineLoc)) continue;
            if (urgency > bestUrgency) {
                bestUrgency = urgency;
                bestSector = sectorId;
            }
        }
        if (bestSector >= 0) {
            MapLocation mineLoc = MapManager.getSectorCheeseMineLoc(bestSector);
            mode = Mode.BUILDING;
            // we don't need perfect centering; getting close is enough
            targetBuildLocation = mineLoc;
            kratRecruitCooldownUntil = now + 20;
        }
    }

    // Used by CombatSqueaking.sendBestEffort() to opportunistically broadcast a rally.
    public boolean shouldSendKratRally() throws GameActionException {
        if (squeakedThisTurn) return false;
        if (mode == Mode.BUILDING || mode == Mode.RETURNING || mode == Mode.RUN_AWAY_FROM_CAT || mode == Mode.CHASING_CAT) return false;
        if (BratVisionManager.enemies > 0 || BratVisionManager.cats > 0) return false;
        if (targetCheeseMine == null) return false;

        int sector = MapManager.getSectorIdFromLocation(targetCheeseMine);
        if (!MapManager.sectorIsMarkedCheeseMine(sector)) return false;
        MapLocation mineLoc = MapManager.getSectorCheeseMineLoc(sector);
        if (mineLoc == null) return false;

        // only rally when we're already basically there (local involvement)
        if (myLoc.distanceSquaredTo(mineLoc) > 8) return false;

        // if we already have a nearby king, don't stack
        MapLocation nearestKrat = Util.findNearestKrat(mineLoc);
        if (nearestKrat != null && nearestKrat.distanceSquaredTo(mineLoc) <= Constants.KRAT_BUILD_MIN_SEPARATION_DIST_SQ) return false;

        if (!checkIfMineIsBuildable(mineLoc)) return false;
        if (rc.getAllCheese() < 400) return false;
        if (rc.getRawCheese() > 18) return false;

        return true;
    }
    public void runExploringLogic() throws GameActionException {
        final int now = rc.getRoundNum();

        if (detouringToMine && detourMineSector >= 0) {
            MapLocation mineCenter = MapManager.getSectorCenter(detourMineSector);

            if (rc.canSenseLocation(mineCenter)) {
                noteLocalMineChecked(detourMineSector, now);

                RobotInfo centerRobot = rc.senseRobotAtLocation(mineCenter);
                boolean claimedByFriendly = (centerRobot != null && centerRobot.team == myTeam && centerRobot.getID() != rc.getID());

                if (claimedByFriendly || rc.getLocation().equals(mineCenter)) {
                    detouringToMine = false;
                    detourMineSector = -1;
                    targetLocation = resumeExploreTarget;
                    resumeExploreTarget = null;
                }
            }

            if (detouringToMine) {
                Util.addToIndicatorString("DETOURING TO MINE " + detourMineSector);
                targetLocation = mineCenter;
                this.nav.goTo(targetLocation, NavigationMode.BUGNAV);
                return;
            }
        }

        if (targetLocation == null || rc.getLocation().distanceSquaredTo(targetLocation) <= 5 || (rc.getRoundNum() >= explorationStartRound + Constants.NUM_ROUNDS_TO_GIVE_UP_EXPLORATION && explorationStartRound != -1)) {
            targetLocation = ExplorationManager.getBestTargetLocationToExplore();
            explorationStartRound = rc.getRoundNum();
        }

        if (!detouringToMine && now > roundSpawned && targetLocation != null) {
            if (targetLocation != null) {
                maybeStartMineDetour(targetLocation, now);
                if (detouringToMine) {
                    Util.addToIndicatorString("DETOURING TO MINE RETURN?");
                    return;
                }
            }
        }

        if(targetLocation == null) {
            targetLocation = ExplorationManager.getBestTargetLocationToExplore();
            explorationStartRound = rc.getRoundNum();
        }

        this.nav.goTo(targetLocation, NavigationMode.BUGNAV);

        Util.addToIndicatorString(targetLocation.toString());
        rc.setIndicatorLine(rc.getLocation(), targetLocation, 255, 0, 0);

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

    public void noteLocalMineChecked(int mineSector, int now) {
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
        int baseDist = Util.minMovesToReach(rc.getLocation(), exploreTarget);
        if (baseDist < Constants.FAR_TARGET_MIN_MOVES) return;

        int[] mineCandidates = sharedComms.readGuidanceMinePatrolSectors();
        if (mineCandidates == null || mineCandidates.length == 0) return;

        int bestMine = -1;
        int bestScore = -999999;

        for (int i = 0; i < mineCandidates.length; i++) {
            int mineSector = mineCandidates[i];
            if (mineSector < 0 || mineSector >= numSectors) continue;
            if (!MapManager.sectorIsMarkedCheeseMine(mineSector)) continue;

            MapLocation mineCenter = MapManager.getSectorCenter(mineSector);
            int dToMine = Util.minMovesToReach(rc.getLocation(), mineCenter);
            if (dToMine > Constants.MAX_MINE_MOVES) continue;

            int age = localMineAge(mineSector, now);
            if (age < Constants.MIN_MINE_AGE) continue;

            int mineToExplore = Util.minMovesToReach(mineCenter, exploreTarget);
            int detourExtra = dToMine + mineToExplore - baseDist;
            if (detourExtra > Constants.MAX_DETOUR_EXTRA) continue;

            if (rc.canSenseLocation(mineCenter)) {
                RobotInfo centerRobot = rc.senseRobotAtLocation(mineCenter);
                if (centerRobot != null && centerRobot.team == myTeam && centerRobot.getID() != rc.getID()) {
                    continue;
                }
            }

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
    
    public boolean shouldGoCheeseMineVisible(MapLocation cheesemine) throws GameActionException {
        int sectorId = MapManager.getSectorIdFromLocation(cheesemine);

        MapLocation kratLoc = Util.findNearestKrat(cheesemine);
        if (kratLoc != null && kratLoc.distanceSquaredTo(cheesemine) <= 8) {
            ignoringCheeseMines[sectorId] = rc.getRoundNum();
            return false;
        }

        RobotInfo centerRobot = rc.senseRobotAtLocation(cheesemine);
        if (centerRobot != null && centerRobot.team == myTeam && centerRobot.getID() != rc.getID()) {
            ignoringCheeseMines[sectorId] = rc.getRoundNum();
            return false;
        } else if (centerRobot != null && centerRobot.team == Team.NEUTRAL) { // cat!
            ignoringCheeseMines[sectorId] = rc.getRoundNum();
            return false;
        } else if (centerRobot != null && centerRobot.team == oppTeam) {
            ignoringCheeseMines[sectorId] = 0;
            int rawCheese = rc.getRawCheese();
            int support = (combatSqueaking != null) ? combatSqueaking.committedSupportCount() : 0;
            int localFriends = BratVisionManager.friendlies + 1;
            int localEnemies = BratVisionManager.enemies;
            if (rawCheese >= Constants.COMBAT_CHEESE_MED) return false;
            if (localFriends + support < Constants.COMBAT_MINE_CONTEST_MIN_SUPPORT + 1) return false;
            if (localEnemies - (localFriends + support) >= Constants.COMBAT_MINE_CONTEST_HARD_LOSE_GAP) return false;
            return true;
        }

        return shouldGoCheeseMine(sectorId);
    }
    
    public boolean shouldGoCheeseMine(int sectorId) throws GameActionException {
        if(ignoringCheeseMines[sectorId] == 0 || (rc.getRoundNum() - ignoringCheeseMines[sectorId] >= Constants.NUM_ROUNDS_TO_IGNORE_CHEESE_MINE)){
            MapLocation cheesemine = MapManager.getSectorCheeseMineLoc(sectorId);
            if(cheesemine == null) {
                cheesemine = MapManager.getSectorCenter(sectorId);
            }
            MapLocation kratLoc = Util.findNearestKrat(cheesemine);
            if (kratLoc != null && kratLoc.distanceSquaredTo(cheesemine) <= 8) {
                ignoringCheeseMines[sectorId] = rc.getRoundNum();
                return false;
            }

            return true;
        }
        return false;
    }
    
    public void pushLocation(MapLocation newTarget, LocationType type) {
        // this makes the current target be the top of the stack and makes the arguments the new target
        targetPointer = (targetPointer+1)%10;
        targetLocTypes[targetPointer] = targetLocationType;
        switch(type) {
            case EXPLORE:
                targetExplorationLoc = newTarget;
                break;
            case CHEESE_MINE:
                targetCheeseMine = newTarget;
                break;
            case FRIENDLY_KRAT:
                targetReturnLoc = newTarget;
                break;
        }
        targetLocation = newTarget;
        targetLocationType = type;
    }

    public void popLocation() {
        // this makes the new target be the top element of the stack
        if (targetLocTypes[targetPointer] == null) {
            targetLocationType = LocationType.EXPLORE;
        } else {
            targetLocationType = targetLocTypes[targetPointer];
        }
        if (targetPointer == 0) {
            targetPointer = 9;
        } else {
            targetPointer = targetPointer-1;
        }

        switch(targetLocationType) {
            case EXPLORE:
                targetLocation = targetExplorationLoc;
                break;
            case CHEESE_MINE:
                targetLocation = targetCheeseMine;
                break;
            case FRIENDLY_KRAT:
                targetLocation = targetReturnLoc;
                break;
        }
    }

    public void tryPickupAdjacentCheese() throws GameActionException {
        for(Direction dir : Util.adjacentVisibleDirections(rc.getDirection())) {
            MapLocation adjLoc = rc.getLocation().add(dir);
            if(rc.canPickUpCheese(adjLoc)) {
                rc.pickUpCheese(adjLoc);
            }
        }
        if(rc.canPickUpCheese(rc.getLocation())) {
            rc.pickUpCheese(rc.getLocation());
        }
    }
    
    /**
     * If a nearby krat reported a cat direction in the shared array, move to the cat-facing side of that krat.
     * This tends to pull baby rats away from the krat's escape lane and also puts them in position to bite/distract.
     * Returns true iff we issued a movement command.
     */
    private boolean maybeAssistNearestKratVsCat() throws GameActionException {
        int bestIdx = -1;
        MapLocation kratCenter = null;
        int bestD2 = Integer.MAX_VALUE;
        for(int i = 0; i < 5; i++) {
            AllyKratInfo kratInfo = sharedComms.getAllyKratLoc(i);
            if(kratInfo == null) continue;
            int d2 = myLoc.distanceSquaredTo(kratInfo.location);
            if (d2 < bestD2) {
                bestD2 = d2;
                bestIdx = kratInfo.kratIndex;
                kratCenter = kratInfo.location;
            }
        }

        // Only assist when we're actually near a krat (otherwise we'd waste turns across the map).
        if (bestIdx < 0 || kratCenter == null || bestD2 > 225) return false; // <= 15 tiles
        if (!sharedComms.catAlertValid(bestIdx)) return false;
        Direction catDir = sharedComms.readCatAlertDir(bestIdx);
        if (catDir == null || catDir == Direction.CENTER) return false;

        // Default intercept point: 2 steps from king center toward cat (outside king 3x3 footprint).
        MapLocation intercept = kratCenter.add(catDir).add(catDir);
        if (!rc.onTheMap(intercept)) return false;

        // If we can actually see a cat, try to "front-run" it: get in between, then kite away so it
        // stops hitting the king. (Cats are happy to lock onto squeaking brats.)
        RobotInfo closestCat = null;
        int catD2 = 999999;
        for (RobotInfo c : BratVisionManager.nearbyCats) {
            if (c == null) break;
            int d = myLoc.distanceSquaredTo(c.getLocation());
            if (d < catD2) { catD2 = d; closestCat = c; }
        }

        MapLocation target = intercept;

        if (closestCat != null) {
            MapLocation catLoc = closestCat.getLocation();
            int catToKing = catLoc.distanceSquaredTo(kratCenter);

            // If we're already basically between king and cat (or very close to intercept),
            // prefer to move further away from the king along the king->cat direction to drag the cat out.
            // This turns "attack from behind" into "screen + kite".
            boolean nearIntercept = myLoc.distanceSquaredTo(intercept) <= 2;
            boolean catThreateningKing = catToKing <= 25; // within 5 tiles of king
            // When the cat is close to the king, prefer a "body-block" intercept: stand on the line between
            // cat and king so the cat is more likely to collide with/step onto us (sacrificial) rather than
            // pouncing deeper near the king.
            if (catThreateningKing) {
                Direction catToKingDir = catLoc.directionTo(kratCenter);
                if (catToKingDir != null && catToKingDir != Direction.CENTER) {
                    MapLocation between = catLoc.add(catToKingDir); // adjacent to cat, toward king
                    // Ensure we don't step into the king's 3x3 footprint (within d^2<=2 of center).
                    if (rc.onTheMap(between) && between.distanceSquaredTo(kratCenter) > 2) {
                        target = between;
                    }
                }

                // If we are already near the intercept, kite AWAY from the king along the cat direction to drag it out.
                if (nearIntercept) {
                    MapLocation kite = myLoc.add(catDir);
                    if (rc.onTheMap(kite)) target = kite;
                }
            } else {
                // Not immediately threatening king: standard intercept.
                Direction catToKingDir = catLoc.directionTo(kratCenter);
                if (catToKingDir != null && catToKingDir != Direction.CENTER) {
                    MapLocation between = catLoc.add(catToKingDir);
                    if (rc.onTheMap(between)) target = between;
                }
            }
        }

        // If target isn't usable, bias to a side offset so we don't collide with the king.
        if (rc.canSenseLocation(target)) {
            MapInfo mi = rc.senseMapInfo(target);
            if (!mi.isPassable() || rc.senseRobotAtLocation(target) != null) {
                MapLocation left = target.add(catDir.rotateLeft());
                MapLocation right = target.add(catDir.rotateRight());
                if (rc.onTheMap(left)) target = left;
                else if (rc.onTheMap(right)) target = right;
            }
        }

        nav.goTo(target, NavigationMode.BUGNAV);
        return true;
    }
    public void run() throws GameActionException {
        super.run();
        if (rc.getRoundNum() > 1900 && rc.canBecomeRatKing()) {
            rc.becomeRatKing();
            return;
        }

        // Keep this line, makes it works for some reason WHAT THE HELL
        keyInfoHandler.checkForNewInfo();

        boolean weHaveNewImportantInfo = keyInfoHandler.hasNewImportantInfo(Util.findNearestKrat(null));
        if(mode == Mode.RETURNING && !weHaveNewImportantInfo && rc.getRawCheese() == 0) {
            doneReturningWithInfo();
        } else if((mode == Mode.EXPLORING || mode == Mode.MINING) && weHaveNewImportantInfo) {
            mode = Mode.RETURNING;
        }

        nav.defaultDisallowedDirections = new Direction[0];

        if(mode == Mode.WAITING_FOR_ASSIGNMENT) {
            runWaitingForAssignmentLogic();
        }
        
        combat.handleUnseenBabyRatDamage();

        tryPickupAdjacentCheese(); // 250 bytecode

        BratVisionManager.updateNearbyRobots(); // 200 bytecode

        MapInfo[] nearLocInfos = rc.senseNearbyMapInfos();

        // We don't scan for symmetry on the spawn round cuz its too much bytecode (w/ constructors and initializations and shit).
        boolean scanForSymmetry = rc.getRoundNum() > roundSpawned && confirmedSymmetry == null && mode != Mode.BUILDING;
        updateLocalMap(nearLocInfos, scanForSymmetry);

        combatSqueaking.onTurnUpdate();
        // Opportunistic krat recruitment (shared contract + local rally squeaks).
        if (mode != Mode.BUILDING) {
            considerKratBuildRecruitment();
        }


        boolean movedWhileAttacking = combat.attackLogic();
        // If we didn't move, attempt a throw plan if we're carrying
        if(!movedWhileAttacking) {
            movedWhileAttacking |= combat.throwing.tryThrowCarriedRat();
        }

        if(mode == Mode.WAITING_FOR_ASSIGNMENT) {
            targetLocation = Util.findNearestKrat(targetLocation);
            nav.goTo(targetLocation, NavigationMode.BUGNAV);
            if(rc.getRoundNum() - lastRequestSentRound > 5) {
                squeakingComms.sendAssignmentRequest();
                lastRequestSentRound = rc.getRoundNum();
            }
        }
        

        catLogic.updateModes();
        if (rc.getRawCheese() >= Constants.CHEESE_THRESHOLD_TO_DEPOSIT && mode != Mode.BUILDING) {
            if (mode == Mode.MINING && withinTargetMineRange()) {
                int targetMineSector = MapManager.getSectorIdFromLocation(targetCheeseMine);
                if(lastMineInfo == null || (lastMineInfo.sectorId == targetMineSector && lastMineInfo.safe)) {
                    System.out.println("Marking cheese mine as safe: " + targetMineSector + ", " + rc.getRoundNum());
                    lastMineInfo = new BratCheeseMineStatus(targetMineSector, rc.getRoundNum(), true);
                }
            }
            mode = Mode.RETURNING;
            adjustKratTarget();
        }

        Util.addToIndicatorString("Initial mode: " + mode.toString());

        if (movedWhileAttacking) return;

        if(!rc.isMovementReady()){
            return;
        }

        // Assist nearby krats against cats based on their shared-array cat alert.
        // This helps reduce baby-rat self-blocking by pulling brats to the cat-facing side.
        if ((mode == Mode.EXPLORING || mode == Mode.MINING) && rc.getRawCheese() == 0) {
            if (maybeAssistNearestKratVsCat()) {
                catLogic.pickUpStaleCatTrap();
                catLogic.placeCatTrap();
                combatSqueaking.sendBestEffort();
                return;
            }
        }
        if(mode == Mode.CHASING_CAT) {
            catLogic.chaseCat();
        }

        if(mode == Mode.RUN_AWAY_FROM_CAT){
            catLogic.runAwayFromCat();
        }

        if(mode == Mode.BUILDING) {
            // Became rat king, no need to do anything else in this method.
            if(runBuildingLogic()) {
                return;
            }
        }

        if (mode == Mode.MINING) {
            // Returns true if became rat king.
            if(runMiningLogic()) {
                return;
            }
        }
        if(mode == Mode.RETURNING) {
            runReturningLogic();
        } else {
            keyInfoHandler.closestToKratWhileReturning = Integer.MAX_VALUE;
        }
        if(mode == Mode.EXPLORING) {
            runExploringLogic();
        }

        Util.addToIndicatorString("Final mode: " + mode.toString());
    
        catLogic.pickUpStaleCatTrap();
        catLogic.placeCatTrap();

        // Ensure we squeak at least once per turn (combat STATUS/CONTACT) when no other squeak was sent.
        combatSqueaking.sendBestEffort();
        
    }

    
}
