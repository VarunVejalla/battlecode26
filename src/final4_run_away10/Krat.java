package final4_run_away10;

import battlecode.common.*;

public class Krat extends Robot{
    final static MapLocation[] relativeBuildLocs = {
            new MapLocation(-3, 0),
            new MapLocation(3, 0),
            new MapLocation(0, -3),
            new MapLocation(0, 3),
            new MapLocation(-2, -2),
            new MapLocation(-2, -1),
            new MapLocation(-2, 0),
            new MapLocation(-2, 1),
            new MapLocation(-2, 2),
            new MapLocation(-1, 2),
            new MapLocation(0, 2),
            new MapLocation(1, 2),
            new MapLocation(2, 2),
            new MapLocation(2, 1),
            new MapLocation(2, 0),
            new MapLocation(2, -1),
            new MapLocation(2, -2),
            new MapLocation(1, -2),
            new MapLocation(0, -2),
            new MapLocation(-1, -2)
    };

    int prevHealth = 500;
    int kratIndex = -1;
    int[] aliveIndices = new int[Constants.MAX_POSSIBLE_KRATS];
    int[] kratIndicatorRepetitions = new int[Constants.MAX_POSSIBLE_KRATS];
    int prevRoundSectorInfoTab = -1;

    int[] bratIds;
    int[] bratCheeseCounts;

    // --- income tracking ---
    int lastGlobalCheese = 2500;
    double incomeEwma = 0.0;
    int lowIncomeStreak = 0;

    
    MapLocation mySpawn;
    boolean wroteEnemyKratFromSymmetry = false;
    boolean updatedCheeseMinesWithSymmetry = false;

    IntLinkedList bratsWaitingForAssignment;
    int cheeseMineAssignmentIterator = 0;

    MapLocation closestCheeseMine = null;

    KratNavigation kratNav;

    // Ring tiles at Chebyshev distance 2 from center (5x5 minus 3x3). Valid for place/remove dirt.
    // Keep as raw offsets to avoid allocations.
    static final int[] RING_DX = {-2,-1, 0, 1, 2, -2,-1, 0, 1, 2, -2,-2,-2, 2, 2, 2};
    static final int[] RING_DY = { 2, 2, 2, 2, 2, -2,-2,-2,-2,-2, -1, 0, 1,-1, 0, 1};

    // --- lightweight threat memory to avoid oscillating into recently-seen danger ---
    public MapLocation lastCatLoc = null;
    public int lastCatRound = -999999;
    public MapLocation lastEnemyLoc = null;
    public int lastEnemyRound = -999999;

    // --- coarse sector danger (from ally squeaks) for "safe mine" selection ---
    public int numSectorsX;
    public int[] sectorDanger;        // coarse danger score (cat/enemy)
    public int[] sectorDangerRound;   // last updated round for decay
    public int[] catTraffic;
    public int[] catTrafficRound;

    // Tuning knobs (bytecode-cheap)
    public static final int THREAT_MEMORY_ROUNDS = 25;
    public static final int CAT_UNSAFE_RADIUS_SQ = 64;   // 8 tiles
    public static final int ENEMY_UNSAFE_RADIUS_SQ = 49; // 7 tiles
    public static final int CAT_DANGER_RADIUS_SQ = 49;   // place dirt / kite when within 7 tiles

    public Krat(RobotController rc) throws GameActionException{
        super(rc);
        kratNav = new KratNavigation(rc, this);
        // sector grid params for coarse danger map
        numSectorsX = (mapWidth + Constants.SECTOR_WIDTH - 1) / Constants.SECTOR_WIDTH;
        int numSectorsY = (mapHeight + Constants.SECTOR_HEIGHT - 1) / Constants.SECTOR_HEIGHT;
        int nS = numSectorsX * numSectorsY;
        sectorDanger = new int[nS];
        sectorDangerRound = new int[nS];
        for (int i = 0; i < nS; i++) sectorDangerRound[i] = -999999;
        catTraffic = new int[nS];
        catTrafficRound = new int[nS];
        for (int i = 0; i < nS; i++) catTrafficRound[i] = -999999;

        for (int i = 0; i < Constants.MAX_POSSIBLE_KRATS; i++) {
            if (sharedComms.getAllyKratLoc(i) == null) {
                sharedComms.writeAllyKratLoc(new AllyKratInfo(this.myLoc, 1), i);
                sharedComms.commitWrite();
                kratIndex = i;
                break;
            }
        }
        if(kratIndex == -1){
            // System.out.println("No available krat index!");
            // Util.addToIndicatorString("NAKI");
            // // rc.resign(); // should never happen
        }
        this.mySpawn = rc.getLocation(); 
        bratsWaitingForAssignment = new IntLinkedList();
    }

    // Can unroll if needed.
    private MapLocation boxedIn() throws GameActionException {
        MapLocation base = rc.getLocation();
        MapLocation[] places = new MapLocation[16];
        MapLocation toDig = null;
        int closestToCenter = Integer.MAX_VALUE;
        MapLocation centerLoc = new MapLocation(mapWidth / 2, mapHeight / 2);
        places[0]  = new MapLocation(base.x - 2, base.y + 2);
        places[1]  = new MapLocation(base.x - 1, base.y + 2);
        places[2]  = new MapLocation(base.x + 0, base.y + 2);
        places[3]  = new MapLocation(base.x + 1, base.y + 2);
        places[4]  = new MapLocation(base.x + 2, base.y + 2);
        places[5]  = new MapLocation(base.x - 2, base.y - 2);
        places[6]  = new MapLocation(base.x - 1, base.y - 2);
        places[7]  = new MapLocation(base.x + 0, base.y - 2);
        places[8]  = new MapLocation(base.x + 1, base.y - 2);
        places[9]  = new MapLocation(base.x + 2, base.y - 2);
        places[10] = new MapLocation(base.x - 2, base.y - 1);
        places[11] = new MapLocation(base.x - 2, base.y + 0);
        places[12] = new MapLocation(base.x - 2, base.y + 1);
        places[13] = new MapLocation(base.x + 2, base.y - 1);
        places[14] = new MapLocation(base.x + 2, base.y + 0);
        places[15] = new MapLocation(base.x + 2, base.y + 1);
        for (int i = 0; i < 16; i++) {
            if (!rc.onTheMap(places[i])) continue;
            MapInfo mi = rc.senseMapInfo(places[i]);
            if(mi.isDirt() && places[i].distanceSquaredTo(centerLoc) < closestToCenter){ 
                toDig = places[i];
                closestToCenter = places[i].distanceSquaredTo(centerLoc);
                continue;
            }
            if(mi.isPassable() && rc.senseRobotAtLocation(places[i]) == null) return null;
        }
        return toDig;
    }


    private void updateIncomeModel() throws GameActionException {
        int g = rc.getGlobalCheese();
        if (lastGlobalCheese == -1) {
            lastGlobalCheese = g;
            incomeEwma = 0.0;
            lowIncomeStreak = 0;
            return;
        }

        int delta = g - lastGlobalCheese;
        lastGlobalCheese = g;

        int income = Math.max(0, delta);

        incomeEwma = Constants.EWMA_ALPHA * income + (1.0 - Constants.EWMA_ALPHA) * incomeEwma;

        int ratCost = rc.getCurrentRatCost();
        double lowThreshold = Math.max(1.0, ratCost * Constants.LOW_INCOME_FRACTION);

        if (incomeEwma < lowThreshold) lowIncomeStreak++;
        else lowIncomeStreak = 0;
    }

    private boolean shouldSpawnOneRat() throws GameActionException {
        int g = rc.getGlobalCheese();
        int ratCost = rc.getCurrentRatCost();

        int required = (Constants.RESERVE_RATS + 1) * ratCost;
        if (g < required) return false;

        boolean bootstrap = (rc.getRoundNum() > Constants.EARLY_ROUNDS) && (g >= Constants.EARLY_BANK_THRESHOLD);
        if (bootstrap && ratCost <= 50) return true;

        if (ratCost <= 30) return true;

        double lowThreshold = Math.max(1.0, ratCost * Constants.LOW_INCOME_FRACTION);
        boolean incomeHealthy = lowIncomeStreak < Constants.LOW_STREAK_LIMIT && incomeEwma >= lowThreshold;
        return incomeHealthy;
    }
    
    private void tryPanic(){
        int num = sharedComms.numberKrats();
        int curHealth = rc.getHealth();
        int dhealth = prevHealth - curHealth;
        if(num == 1){
            if(sharedComms.panicked() == 0){
                if(curHealth <= 100){
                    sharedComms.panic();
                } else if(dhealth > 0){
                    int roundsToDeath = (curHealth + dhealth - 1) / (dhealth);
                    if(roundsToDeath < 10){
                        sharedComms.panic();
                    }
                }
            } else{
                if(dhealth > 0){
                    int roundsToDeath = (curHealth + dhealth - 1) / (dhealth);
                    if(curHealth > 100 && roundsToDeath >=10){
                        sharedComms.unpanic();
                    }
                } else{
                    if(curHealth > 100){
                        sharedComms.unpanic();
                    }
                }
            }
        } else{
            sharedComms.unpanic();
        }
        prevHealth = curHealth;
    }

    public void runtoward(Direction choice) throws GameActionException{ //wasteful in terms of bytecode
        if(rc.canMove(choice)){ //maybe if cat need bigger manuevers
            rc.move(choice);
            myLoc = rc.getLocation();
        } else if(rc.canMove(choice.rotateLeft())){
            rc.move(choice.rotateLeft());
            myLoc = rc.getLocation();
        } else if(rc.canMove(choice.rotateRight())){
            rc.move(choice.rotateRight());
            myLoc = rc.getLocation();
        }
    }

    // Macro logic telling rats what to do.
    // TODO: Tune this!! Sike delete this!

    public BratAssignmentType getBratModeToAssign(){
        int currentRatCost = rc.getCurrentRatCost();
        int numRatsLowerBound = (currentRatCost - GameConstants.BUILD_ROBOT_BASE_COST) * GameConstants.NUM_ROBOTS_FOR_COST_INCREASE / GameConstants.BUILD_ROBOT_COST_INCREASE;
        numRatsLowerBound = Math.max(numRatsLowerBound, 1);

        int numKnownCheeseMines = cheeseMineSectors.size();

        int numMiningRats, numExplorationRats;

        int minNumMiningRats = numKnownCheeseMines * 3;

        double mapUnexploredRatio = ((double)totalNumUnexplored / (double)numSectors);
        // double minerRatio = (double)numKnownCheeseMines / (double)totalNumUnexplored;
        double explorationRatio = mapUnexploredRatio;

        if(numRatsLowerBound <= minNumMiningRats){
            numMiningRats = numRatsLowerBound;
            numExplorationRats = 0;
        } 
        else if(numKnownCheeseMines == 0) {
            numMiningRats = 0;
            numExplorationRats = numRatsLowerBound;
        } 
        else {
            int leftoverRats = numRatsLowerBound - minNumMiningRats;
            numExplorationRats = (int)(leftoverRats * explorationRatio);
            numMiningRats = minNumMiningRats + (leftoverRats - numExplorationRats);
        }

        int rng = Robot.rng.nextInt(numRatsLowerBound);
        if(rng < numMiningRats){
            return BratAssignmentType.MINER;
        }

        return BratAssignmentType.EXPLORER;
    }

    public int getCheeseMineSectorToAssign() {
        int mineSector = cheeseMineSectors.pop_front();
        cheeseMineSectors.add(mineSector);
        return mineSector;
    }

    private void publishExplorationGuidance() {
        int epoch = rc.getRoundNum() & ((1 << SharedArrayComms.GUIDANCE_EPOCH_BITS) - 1);

        int[] minePatrols = new int[SharedArrayComms.GUIDANCE_NUM_MINE_PATROLS];
        for (int i = 0; i < minePatrols.length; i++) minePatrols[i] = -1;

        int kcm = cheeseMineSectors.size();
        for (int i = 0; i < minePatrols.length && i < kcm; i++) {
            int s = cheeseMineSectors.pop_front();
            minePatrols[i] = s;
            cheeseMineSectors.add(s);
        }

        sharedComms.writeGuidance(epoch, minePatrols);
    }

    public void tryPickupAdjacentCheese() throws GameActionException {
        for(Direction dir : Direction.values()) {
            MapLocation adjLoc = rc.getLocation().add(dir);
            if(rc.canPickUpCheese(adjLoc)) {
                rc.pickUpCheese(adjLoc);
            }
        }
    }

    public void run() throws GameActionException {
        super.run();
        tryPickupAdjacentCheese();
        MapLocation diggable = boxedIn();
        if(diggable != null && rc.canRemoveDirt(diggable)){
            rc.removeDirt(diggable); //should we keep track of mined dirt?
        }


        tryPanic();

        Message[] incomingSqueaks = rc.readSqueaks(rc.getRoundNum() - 1);
        for (Message msg : incomingSqueaks) {
            int message = msg.getBytes();
            switch(squeakingComms.getSqueakType(message)) {
                case SqueakingComms.SYMMETRY_MESSAGE_TYPE:
                    squeakingComms.processSymmetryInfo(message);
                    break;
                case SqueakingComms.SECTOR_EXPLORATION_MESSAGE_TYPE:
                    squeakingComms.processExplorationInfo(message);
                    break;
                case SqueakingComms.ASSIGNMENT_REQUEST_MESSAGE_TYPE:
                    bratsWaitingForAssignment.add(msg.getSenderID());
                    break;
            }
        }
        sharedComms.writeSymmetryInfo(possibleSymmetries);

        if(!updatedCheeseMinesWithSymmetry && confirmedSymmetry != null){
            int kcm = cheeseMineSectors.size();
            for(int i = 0; i < kcm; i++){
                int sectorId = cheeseMineSectors.pop_front();
                cheeseMineSectors.add(sectorId);
                MapLocation originalLoc = MapManager.getSectorCheeseMineLoc(sectorId);
                MapLocation symLoc = SymmetryHandler.applySymmetry(originalLoc, confirmedSymmetry);
                int symSectorId = MapManager.getSectorIdFromLocation(symLoc);
                int symSectorLocIdx = MapManager.getSectorCellIndexFromLocation(symLoc);
                if(MapManager.sectorIsMarkedUnexplored(symSectorId)) {
                    MapManager.markSectorCheeseMine(symSectorId, symSectorLocIdx);
                    cheeseMineSectors.add(symSectorId);
                }
            }
            updatedCheeseMinesWithSymmetry = true;
        }

        if (!wroteEnemyKratFromSymmetry && confirmedSymmetry != null && roundSpawned == 1) {
            MapLocation enemyLoc = SymmetryHandler.applySymmetry(mySpawn, confirmedSymmetry);
            sharedComms.writeOppKratLoc(enemyLoc, 0);
            wroteEnemyKratFromSymmetry = true;
        }

        int currentSectorTab = sharedComms.getSectorTab();
        if(prevRoundSectorInfoTab != -1 && currentSectorTab == prevRoundSectorInfoTab) {
            currentSectorTab = (currentSectorTab + 1) % sharedComms.numSectorTabs();
        }
        sharedComms.writeSectorTab(currentSectorTab);
        sharedComms.writeMySectorInfoTab(currentSectorTab);
        prevRoundSectorInfoTab = currentSectorTab;

        for(int i = 0; i < Constants.MAX_POSSIBLE_KRATS; i++) {
            if(i == kratIndex) continue; // skip self
            AllyKratInfo kratInfo = sharedComms.getAllyKratLoc(i);
            if(kratInfo == null) {
                aliveIndices[i] = 0;
                continue;
            }
            if(kratInfo.aliveBit == aliveIndices[i]) {
                kratIndicatorRepetitions[i] += 1;
            } else {
                kratIndicatorRepetitions[i] = 0;
                aliveIndices[i] = kratInfo.aliveBit;
            }
        }

        // If there's a krat that's been unresponsive for 5 rounds, mark it as dead.
        for(int i = 0; i < Constants.MAX_POSSIBLE_KRATS; i++) {
            if(kratIndicatorRepetitions[i] >= 5) {
                aliveIndices[i] = 0;
                kratIndicatorRepetitions[i] = 0;
                sharedComms.writeDeadAllyKrat(i);
            }
        }


        publishExplorationGuidance();
        aliveIndices[kratIndex] = 1 - aliveIndices[kratIndex]; // flip to indicate alive
        sharedComms.writeAllyKratLoc(new AllyKratInfo(this.myLoc, 1 - aliveIndices[kratIndex]), kratIndex);
        sharedComms.commitWrite();

        updateIncomeModel();
        runEscapeAndDefensiveSpawningLogic();
        runAttackLogic();
        runMovementLogic();
        runSpawningLogic();
        runAssignmentLogic();
        if(Constants.DEBUG_MODE) {
            int kcm = cheeseMineSectors.size();
            String logString = "KCM: " + kcm;
            for(int i = 0; i < kcm; i++){
                int sectorId = cheeseMineSectors.pop_front();
                MapLocation cheeseMineLoc = MapManager.getSectorCheeseMineLoc(sectorId);
                logString += ", CMS: " + i + "->" + cheeseMineLoc;
                cheeseMineSectors.add(sectorId);
            }
        }
        //bytecode - 600 worst case
    }

    public void runSpawningLogic() throws GameActionException {
        if(!shouldSpawnOneRat()) {
            return;
        }

        MapLocation[] spawnLoc = new MapLocation[relativeBuildLocs.length];
        int[] heuristics = new int[relativeBuildLocs.length];
        int totalHeuristic = 0;
        int numPossibleSpawnLocs = 0;
        MapLocation ratBuiltLocation = null;

        int[] stepsToXEdge = {
            myLoc.x / 2, // -2
            myLoc.x, // -1
            Integer.MAX_VALUE, // 0
            (mapWidth - 1 - myLoc.x), // 1
            (mapWidth - 1 - myLoc.x) / 2, // 2
        };

        int[] stepsToYEdge = {
            myLoc.y / 2, // -2
            myLoc.y, // -1
            Integer.MAX_VALUE, // 0
            (mapHeight - 1 - myLoc.y), // 1
            (mapHeight - 1 - myLoc.y) / 2, // 2
        };

        for (MapLocation relLoc : relativeBuildLocs) {
            MapLocation buildLoc = myLoc.translate(relLoc.x, relLoc.y);
            if(rc.canBuildRat(buildLoc)) {
                spawnLoc[numPossibleSpawnLocs] = buildLoc;
                heuristics[numPossibleSpawnLocs] = (int)Math.ceil(Math.sqrt(myLoc.distanceSquaredTo(ExplorationManager.projectLocationToEdge(myLoc, relLoc.x, relLoc.y, Math.min(stepsToXEdge[relLoc.x + 2], stepsToYEdge[relLoc.y + 2])))));
                totalHeuristic += heuristics[numPossibleSpawnLocs];
                numPossibleSpawnLocs += 1;
            }
        }

        if(numPossibleSpawnLocs == 0) {
            return;
        }

        int randval = rng.nextInt(totalHeuristic);
        for(int i = 0; i < numPossibleSpawnLocs; i++) {
            randval -= heuristics[i];
            if(randval < 0) {
                ratBuiltLocation = spawnLoc[i];
                rc.buildRat(ratBuiltLocation); // ONLY ONE per turn
                bratsWaitingForAssignment.add(rc.senseRobotAtLocation(ratBuiltLocation).getID());
                break;
            }
        }
    }

    public void runAssignmentLogic() throws GameActionException {
        if(bratsWaitingForAssignment.size() > 0){
            int bratToAssignId = bratsWaitingForAssignment.pop_front();
            BratAssignmentType modeToAssign = getBratModeToAssign();
            int sectorToAssign = (modeToAssign == BratAssignmentType.MINER) ? getCheeseMineSectorToAssign() : 0;
            squeakingComms.sendAssignmentResponse(modeToAssign, sectorToAssign, bratToAssignId);
        }
    }

    public void runAttackLogic() throws GameActionException {
        RobotInfo[] nearbyEnemies = rc.senseNearbyRobots(GameConstants.RAT_KING_ATTACK_DISTANCE_SQUARED, rc.getTeam().opponent());
        int lowestHealthEnemy = Integer.MAX_VALUE;
        MapLocation bestTarget = null;
        for(RobotInfo enemy : nearbyEnemies){
            if(enemy.getHealth() < lowestHealthEnemy && rc.canAttack(enemy.getLocation())){
                lowestHealthEnemy = enemy.getHealth();
                bestTarget = enemy.getLocation();
            }
        }
        if(bestTarget != null){
            int extraCheeseToKill = (lowestHealthEnemy - GameConstants.RAT_BITE_DAMAGE) * (lowestHealthEnemy - GameConstants.RAT_BITE_DAMAGE);
            if(extraCheeseToKill <= 25 && extraCheeseToKill >= rc.getAllCheese()) {
                rc.attack(bestTarget, extraCheeseToKill);
            } else {
                rc.attack(bestTarget);
            }
        }
    }

    public void runEscapeAndDefensiveSpawningLogic() throws GameActionException {
        updateSectorDangerFromSqueaks();

        RobotInfo[] nearbyEnemies = rc.senseNearbyRobots(-1, rc.getTeam().opponent());
        RobotInfo[] nearbyCats = rc.senseNearbyRobots(-1, Team.NEUTRAL);

        RobotInfo closestCat = null;
        int bestCatD2 = Integer.MAX_VALUE;
        for (RobotInfo cat : nearbyCats) {
            int d2 = myLoc.distanceSquaredTo(cat.getLocation());
            if (d2 < bestCatD2) {
                bestCatD2 = d2;
                closestCat = cat;
            }
        }

        RobotInfo closestEnemy = null;
        int bestEnemyD2 = Integer.MAX_VALUE;
        for (RobotInfo e : nearbyEnemies) {
            int d2 = myLoc.distanceSquaredTo(e.getLocation());
            if (d2 < bestEnemyD2) {
                bestEnemyD2 = d2;
                closestEnemy = e;
            }
        }

        MapLocation threatLoc = null;
        boolean threatIsCat = false;
        if (closestCat != null) {
            threatLoc = closestCat.getLocation();
            threatIsCat = true;
            lastCatLoc = threatLoc;
            lastCatRound = rc.getRoundNum();
        } else if (closestEnemy != null) {
            threatLoc = closestEnemy.getLocation();
            lastEnemyLoc = threatLoc;
            lastEnemyRound = rc.getRoundNum();
        }

        // Publish cat direction for brats to assist (best-effort). Clear when no cats.
        if (kratIndex >= 0) {
            if (closestCat != null) {
                sharedComms.writeCatAlert(kratIndex, myLoc.directionTo(closestCat.getLocation()), true);
            } else {
                sharedComms.writeCatAlert(kratIndex, Direction.NORTH, false);
            }
        }

        if (threatLoc == null) return;

        Util.log("there's a threat??" + threatLoc);

        Direction toThreat = myLoc.directionTo(threatLoc);
        Direction away = (toThreat == null ? null : toThreat.opposite());
        Direction moveDir = chooseEscapeDir(away, closestCat);

        if ((moveDir == null || !rc.canMove(moveDir)) && rc.isActionReady()) {
            MapLocation dig = pickDigTileForEscape(away);
            if (dig != null) {
                rc.removeDirt(dig);
            }
        }

        MapLocation oldLoc = myLoc;
        if (moveDir != null) {
            runtoward(moveDir);
        }

        if (threatIsCat && bestCatD2 <= CAT_DANGER_RADIUS_SQ) {
            tryPlaceCatBlockDirtAfterMove(closestCat, moveDir);
        }

        Direction spawnToward = (toThreat == null ? Direction.NORTH : toThreat);
        MapLocation spawnLoc = myLoc.add(spawnToward).add(spawnToward);
        if (rc.canBuildRat(spawnLoc)) {
            rc.buildRat(spawnLoc);
            RobotInfo r = rc.senseRobotAtLocation(spawnLoc);
            if (r != null) bratsWaitingForAssignment.add(r.getID());
        } else {
            MapLocation best = null;
            int bestDist = Integer.MAX_VALUE;
            for (MapLocation rel : relativeBuildLocs) {
                MapLocation loc = new MapLocation(myLoc.x + rel.x, myLoc.y + rel.y);
                if (!rc.onTheMap(loc) || !rc.canBuildRat(loc)) continue;
                int d2 = loc.distanceSquaredTo(threatLoc);
                if (d2 < bestDist) {
                    bestDist = d2;
                    best = loc;
                }
            }
            if (best != null) {
                rc.buildRat(best);
                RobotInfo r = rc.senseRobotAtLocation(best);
                if (r != null) bratsWaitingForAssignment.add(r.getID());
            }
        }
    }

    private Direction chooseEscapeDir(Direction away, RobotInfo closestCat) throws GameActionException {
        if (away == null) return null;

        int bestScore = Integer.MIN_VALUE;
        Direction best = null;

        for (Direction d : Direction.values()) {
            if (d == null || d == Direction.CENTER) continue;
            if (!rc.canMove(d)) continue;

            MapLocation next = myLoc.add(d);

            int score = 0;

            if (closestCat != null) {
                int cur = myLoc.distanceSquaredTo(closestCat.getLocation());
                int nxt = next.distanceSquaredTo(closestCat.getLocation());
                score += (nxt - cur) * 20;
            }

            if (d == away) score += 40;
            else if (d == away.rotateLeft() || d == away.rotateRight()) score += 25;

            MapLocation ahead2 = next.add(d); // two steps from current center
            if (rc.onTheMap(ahead2) && rc.canSenseLocation(ahead2)) {
                MapInfo mi2 = rc.senseMapInfo(ahead2);
                if (mi2.isDirt()) score -= 80;
                else if (!mi2.isPassable()) score -= 120;
            }

            score -= Math.abs(next.x - mapWidth/2) + Math.abs(next.y - mapHeight/2);

            if (score > bestScore) {
                bestScore = score;
                best = d;
            }
        }
        return best;
    }

    private MapLocation pickDigTileForEscape(Direction away) throws GameActionException {
        if (away == null || away == Direction.CENTER) return null;
        int ax = away.dx;
        int ay = away.dy;
        MapLocation best = null;
        int bestScore = Integer.MIN_VALUE;
        for (int i = 0; i < 16; i++) {
            MapLocation loc = new MapLocation(myLoc.x + RING_DX[i], myLoc.y + RING_DY[i]);
            if (!rc.onTheMap(loc)) continue;
            if (!rc.canRemoveDirt(loc)) continue;
            MapInfo mi = rc.senseMapInfo(loc);
            if (!mi.isDirt()) continue;
            int dot = RING_DX[i] * ax + RING_DY[i] * ay;
            if (dot <= 0) continue;
            int score = (dot << 3) - myLoc.distanceSquaredTo(loc);
            if (score > bestScore) {
                bestScore = score;
                best = loc;
            }
        }
        return best;
    }

    private void tryPlaceCatBlockDirtAfterMove(RobotInfo cat, Direction escapeDir) throws GameActionException {
        if (cat == null) return;
        if (!rc.isActionReady()) return;
        MapLocation catLoc = cat.getLocation();
        Direction toCat = myLoc.directionTo(catLoc);
        if (toCat == null || toCat == Direction.CENTER) return;

        int tx = toCat.dx, ty = toCat.dy;
        int ex = 0, ey = 0;
        if (escapeDir != null && escapeDir != Direction.CENTER) {
            ex = escapeDir.dx;
            ey = escapeDir.dy;
        }

        MapLocation best = null;
        int bestScore = Integer.MIN_VALUE;
        for (int i = 0; i < 16; i++) {
            MapLocation loc = new MapLocation(myLoc.x + RING_DX[i], myLoc.y + RING_DY[i]);
            if (!rc.onTheMap(loc)) continue;
            if (!rc.canPlaceDirt(loc)) continue;
            int dotEscape = RING_DX[i] * ex + RING_DY[i] * ey;
            if (dotEscape >= 4) continue;
            int dotToward = RING_DX[i] * tx + RING_DY[i] * ty;
            if (dotToward <= 0) continue;
            int score = (dotToward << 4) - loc.distanceSquaredTo(catLoc);
            if (score > bestScore) {
                bestScore = score;
                best = loc;
            }
        }
        if (best != null) rc.placeDirt(best);
    }

    public void runMovementLogic() throws GameActionException {
        myLoc = rc.getLocation();
        if (closestCheeseMine == null) closestCheeseMine = myLoc;
        closestCheeseMine = getClosestCheeseMine(closestCheeseMine);

        if (closestCheeseMine == null) {
            kratNav.goTo(new MapLocation(mapWidth / 2, mapHeight / 2));
        } else {
            kratNav.goTo(closestCheeseMine);
        }
    }

    
    int sectorIdFromLoc(MapLocation loc) {
        int sx = loc.x / Constants.SECTOR_WIDTH;
        int sy = loc.y / Constants.SECTOR_HEIGHT;
        int id = sy * numSectorsX + sx;
        if (id < 0) return 0;
        if (id >= sectorDanger.length) return sectorDanger.length - 1;
        return id;
    }

    int getDecayedSectorDanger(int sectorId, int round) {
        int v = sectorDanger[sectorId];
        int age = round - sectorDangerRound[sectorId];
        if (age <= 0) return v;
        v -= age; // linear decay
        return (v > 0) ? v : 0;
    }

    int getDecayedCatTraffic(int sectorId, int now) {
        int last = catTrafficRound[sectorId];
        int val = catTraffic[sectorId];
        if (val <= 0) return 0;
        int dt = now - last;
        if (dt <= 0) return val;
        int dec = dt / 3;
        int out = val - dec;
        return out > 0 ? out : 0;
    }

    void noteCatTraffic(MapLocation loc, int delta, int now) {
        if (loc == null) return;
        int sid = sectorIdFromLoc(loc);
        int last = catTrafficRound[sid];
        int val = catTraffic[sid];
        if (now - last > 50) val = 0;
        val += delta;
        if (val > 100) val = 100;
        catTraffic[sid] = val;
        catTrafficRound[sid] = now;
    }

    void noteSectorDanger(MapLocation loc, int delta, int round) {
        if (loc == null) return;
        int sid = sectorIdFromLoc(loc);
        int cur = getDecayedSectorDanger(sid, round);
        int nv = cur + delta;
        if (nv > 31) nv = 31;
        sectorDanger[sid] = nv;
        sectorDangerRound[sid] = round;
    }

    void updateSectorDangerFromSqueaks() throws GameActionException {
        Message[] incoming = rc.readSqueaks(-1);
        int round = rc.getRoundNum();
        for (Message m : incoming) {
            int msg = m.getBytes();
            int type = squeakingComms.getSqueakType(msg);
            if (type != SqueakingComms.COMBAT_STATUS_MESSAGE_TYPE) continue;

            int catDirCode = squeakingComms.extractMessage(msg, 21, 3); // 0..7
            int threatType = squeakingComms.extractMessage(msg, 24, 2); // 0 none, 1 cat, 2 enemy, 3 both
            if (threatType == 0) continue;

            MapLocation src = m.getSource();
            if (src == null) continue;

            if ((threatType & 1) != 0) {
                noteCatTraffic(src, 6, round);
                if (catDirCode != 7) {
                    Direction d = Constants.directions[catDirCode];
                    MapLocation approxCat = src.add(d);
                    noteCatTraffic(approxCat, 10, round);
                }
            }

            if ((threatType & 2) != 0) {
                noteSectorDanger(src, 8, round);
            }
        }
    }
    public MapLocation getClosestCheeseMine(MapLocation currCheeseMine) {
        int kcm = cheeseMineSectors.size();
        MapLocation bestMine = null;
        int bestScore = Integer.MAX_VALUE;
        int round = rc.getRoundNum();

        for (int i = 0; i < kcm; i++) {
            int sectorId = cheeseMineSectors.pop_front();
            MapLocation mineLoc = MapManager.getSectorCheeseMineLoc(sectorId);

            int score = myLoc.distanceSquaredTo(mineLoc);

            int sid = sectorIdFromLoc(mineLoc);

            int enemyDanger = getDecayedSectorDanger(sid, round);
            score += enemyDanger * 500;

            int traffic = getDecayedCatTraffic(sid, round);
            score += traffic * 220;

            if (lastCatLoc != null && (round - lastCatRound) <= THREAT_MEMORY_ROUNDS) {
                if (mineLoc.distanceSquaredTo(lastCatLoc) <= CAT_UNSAFE_RADIUS_SQ) score += 6000;
            }

            if (score < bestScore) {
                bestScore = score;
                bestMine = mineLoc;
            }
            cheeseMineSectors.add(sectorId);
        }
        return bestMine;
    }

}
