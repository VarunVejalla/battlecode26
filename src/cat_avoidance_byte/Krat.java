package cat_avoidance_byte;

import battlecode.common.*;

public class Krat extends Robot{

    class CatInfo {
        public MapLocation location;
        public Direction direction;
        public int lastSeen;

        public CatInfo(MapLocation location, Direction direction, int lastSeen) {
            this.location = location;
            this.direction = direction;
            this.lastSeen = lastSeen;
        }
    }

    final MapLocation[] relativeBuildLocs = {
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

    static final int[] RING_DX = {-2,-2,-2,-2,-2,-1,0,1,2,2,2,2,2,1,0,-1};
    static final int[] RING_DY = {-2,-1,0,1,2,2,2,2,2,1,0,-1,-2,-2,-2,-2};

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
    MapLocation myCheeseLoc = null;
    boolean wroteEnemyKratFromSymmetry = false;
    boolean updatedCheeseMinesWithSymmetry = false;

    IntLinkedList bratsWaitingForAssignment;
    int cheeseMineAssignmentIterator = 0;

    MapLocation closestCheeseMine = null;

    KratNavigation kratNav;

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

    // Openness thresholds (ring passable count, max 16). Used to avoid cornering the 3x3 king.
    public static final int OPEN_FOR_DIRT = 10;
    public static final int CLOSED_FOR_SPAWN = 8;

    // // Openness thresholds (ring passable count, max 16). Used to avoid cornering the 3x3 king.
    // public static final int OPEN_FOR_DIRT = 10;
    // public static final int CLOSED_FOR_SPAWN = 8;
    CatInfo[] nearbyCats = new CatInfo[3];

    boolean[] ringOpen = new boolean[49];

    public Krat(RobotController rc) throws GameActionException {
        super(rc);
        this.mySpawn = rc.getLocation(); 
        kratNav = new KratNavigation(rc, this);
        bratsWaitingForAssignment = new IntLinkedList();
        KratBuilder.init(this);

        // If i spawned at a cheese mine, mark it.
        if(rc.senseMapInfo(rc.getLocation()).hasCheeseMine()) {
            myCheeseLoc = rc.getLocation();
        }

        numSectorsX = (mapWidth + Constants.SECTOR_WIDTH - 1) / Constants.SECTOR_WIDTH;
        int numSectorsY = (mapHeight + Constants.SECTOR_HEIGHT - 1) / Constants.SECTOR_HEIGHT;
        int nS = numSectorsX * numSectorsY;
        sectorDanger = new int[nS];
        sectorDangerRound = new int[nS];
        for (int i = 0; i < nS; i++) sectorDangerRound[i] = -999999;
        catTraffic = new int[nS];
        catTrafficRound = new int[nS];
        for (int i = 0; i < nS; i++) catTrafficRound[i] = -999999;
    }

    public int pickKratIndex() throws GameActionException {
        for (int i = 0; i < Constants.MAX_POSSIBLE_KRATS; i++) {
            if (!sharedComms.getAllyKratExists(i)) {
                System.out.println("Krat index " + i + " is available: " + sharedComms.readBits(sharedComms.getKratInfoOffset(true, i), SharedArrayComms.ALLY_KRAT_INFO_BITS));
                return i;
            }
        }
        return -1;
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
        int num = numRatKings;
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
    // TODO: Tune this!! Or maybe even delete this!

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

    // Don't assign cheese mine that a krat is already at!
    // TODO: Use string as hashset to bytecode optimize this.
    public int getCheeseMineSectorToAssign() throws GameActionException {
        for(int i = 0; i < cheeseMineSectors.size(); i++) {
            int mineSector = cheeseMineSectors.pop_front();
            cheeseMineSectors.add(mineSector);
            MapLocation mineLoc = MapManager.getSectorCheeseMineLoc(mineSector);
            MapLocation kratLoc = Util.findNearestKrat(mineLoc);
            if(mineLoc.distanceSquaredTo(kratLoc) > 8){
                return mineSector;
            }
        }
        return -1;
    }

    private void publishExplorationGuidance() {
        int[] minePatrols = new int[SharedArrayComms.GUIDANCE_NUM_MINE_PATROLS];
        for (int i = 0; i < minePatrols.length; i++) minePatrols[i] = -1;

        int kcm = cheeseMineSectors.size();
        for (int i = 0; i < minePatrols.length && i < kcm; i++) {
            int s = cheeseMineSectors.pop_front();
            minePatrols[i] = s;
            cheeseMineSectors.add(s);
        }

        sharedComms.writeGuidance(minePatrols);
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

        Util.logBytecode("Krat run start");
        Util.addToIndicatorString("KCM: " + cheeseMineSectors.size());
        tryPickupAdjacentCheese();

        Util.logBytecode("Tried pickup");

        if(kratIndex == -1) {
            kratIndex = pickKratIndex();
            System.out.println("Chosen krat index: " + kratIndex);
        }
        if(kratIndex == -1){
            System.out.println("No available krat index!");
            Util.addToIndicatorString("NAKI");
        }        

        Util.logBytecode("Picked index");

        MapLocation diggable = boxedIn();
        if(diggable != null && rc.canRemoveDirt(diggable)){
            rc.removeDirt(diggable); //should we keep track of mined dirt?
        }

        Util.logBytecode("Checked boxed");

        tryPanic();

        Util.logBytecode("Tried panic");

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
                case SqueakingComms.MINE_STATUS_MESSAGE_TYPE:
                    KratBuilder.processIncomingCheeseMineStatus(message);
                    break;
            }
        }

        Util.logBytecode("Read squeaks");

        sharedComms.writeSymmetryInfo(possibleSymmetries);

        Util.logBytecode("Updated symmetry");

        if(!updatedCheeseMinesWithSymmetry && confirmedSymmetry != null){
            int kcm = cheeseMineSectors.size();
            for(int i = 0; i < kcm; i++){
                int sectorId = cheeseMineSectors.pop_front();
                cheeseMineSectors.add(sectorId);
                MapLocation originalLoc = MapManager.getSectorCheeseMineLoc(sectorId);
                MapLocation symLoc = MapManager.applySymmetry(originalLoc, confirmedSymmetry);
                int symSectorId = MapManager.getSectorIdFromLocation(symLoc);
                int symSectorLocIdx = MapManager.getSectorCellIndexFromLocation(symLoc);
                if(MapManager.sectorIsMarkedUnexplored(symSectorId)) {
                    MapManager.markSectorCheeseMine(symSectorId, symSectorLocIdx);
                    cheeseMineSectors.add(symSectorId);
                }
            }
            updatedCheeseMinesWithSymmetry = true;
        }

         Util.logBytecode("Updated mines");

         if (!wroteEnemyKratFromSymmetry && confirmedSymmetry != null && roundSpawned == 1) {
            MapLocation enemyLoc = MapManager.applySymmetry(mySpawn, confirmedSymmetry);
            sharedComms.writeOppKratLoc(enemyLoc, 0);
            wroteEnemyKratFromSymmetry = true;
        }

        Util.logBytecode("Wrote enemy krat");

        int currentSectorTab = sharedComms.getSectorTab();
        if(prevRoundSectorInfoTab != -1 && currentSectorTab == prevRoundSectorInfoTab) {
            currentSectorTab = (currentSectorTab + 1) % sharedComms.numSectorTabs();
        }
        sharedComms.writeSectorTab(currentSectorTab);
        sharedComms.writeMySectorInfoTab(currentSectorTab);
        prevRoundSectorInfoTab = currentSectorTab;

        Util.logBytecode("Wrote sector info");

        // 800 bytecode?
        for(int i = 0; i < Constants.MAX_POSSIBLE_KRATS; i++) {
            if(i == kratIndex) continue; // skip self
            if(!sharedComms.getAllyKratExists(i)) {
                aliveIndices[i] = 0;
                kratIndicatorRepetitions[i] = 0;
                continue;
            }
            int aliveBit = sharedComms.getAllyKratAliveBit(i) ? 1 : 0;
            if(aliveBit == aliveIndices[i]) {
                kratIndicatorRepetitions[i] += 1;
            } else {
                kratIndicatorRepetitions[i] = 0;
                aliveIndices[i] = aliveBit;
            }
        }

        // If there's a krat that's been unresponsive for 5 rounds, mark it as dead.
        for(int i = 0; i < Constants.MAX_POSSIBLE_KRATS; i++) {
            if(kratIndicatorRepetitions[i] >= 5) {
                aliveIndices[i] = 0;
                kratIndicatorRepetitions[i] = 0;
                sharedComms.writeDeadAllyKrat(i);
                System.out.println("Marking krat at index " + i + " as dead due to unresponsiveness.");
            }
        }

        Util.logBytecode("Marked dead");

        publishExplorationGuidance();

        Util.logBytecode("Published guidance");

        if (kratIndex != -1) {
            aliveIndices[kratIndex] = 1 - aliveIndices[kratIndex]; // flip to indicate alive
            sharedComms.writeAllyKratLoc(new AllyKratInfo(this.myLoc, 1 - aliveIndices[kratIndex]), kratIndex);
        }
        sharedComms.commitWrite();

        Util.logBytecode("Committed write");

        updateIncomeModel();

        Util.logBytecode("Income model");

        boolean inDanger = false;
        inDanger |= runEscapeAndDefensiveSpawningLogic();

        Util.logBytecode("Run defensive logic");

        inDanger |= runAttackLogic();

        Util.logBytecode("Run attack logic");

        Util.addToIndicatorString("In danger: " + inDanger);

        if(!inDanger) {
            boolean buildingKrat = KratBuilder.tick();
            if(!buildingKrat) {
                runSpawningLogic();

                Util.logBytecode("Run spawning");

                runAssignmentLogic();

                Util.logBytecode("Run assignment");
            }
            runMiningLogic();

            Util.logBytecode("Run mining");
    
            runMovementLogic();

            Util.logBytecode("Run movement");
        }

        tryPickupAdjacentCheese();

        Util.logBytecode("Try pickup");

        printDebugInfo();

        Util.logBytecode("Printed debug");
    }

    public void runMiningLogic() throws GameActionException {
        MapLocation centerLoc = myCheeseLoc != null ? myCheeseLoc : mySpawn;
        // Move around to mine nearby cheese (if safe)! Don't stray too far away from myCheeseLoc.
        MapInfo[] nearbyMapInfos = rc.senseNearbyMapInfos();
        MapLocation bestCheeseToMine = null;
        int closestCheeseDist = Integer.MAX_VALUE;

        for (MapInfo mi : nearbyMapInfos) {
            MapLocation mil = mi.getMapLocation();
            int dist = myLoc.distanceSquaredTo(mil);
            if (mi.getCheeseAmount() > 0 && Util.minMovesToReach(centerLoc, mil) <= 4 && dist < closestCheeseDist) {
                closestCheeseDist = dist;
                bestCheeseToMine = mil;
            }
        }

        if(bestCheeseToMine != null) {
            Util.addToIndicatorString("Mining: " + bestCheeseToMine + ", " + rc.getLocation().distanceSquaredTo(bestCheeseToMine));
            runtoward(myLoc.directionTo(bestCheeseToMine));
        } else if(!myLoc.equals(centerLoc) && myCheeseLoc != null) {
            // Otherwise just go back to the center of the mine.
            runtoward(myLoc.directionTo(centerLoc));
        }
    }

    public void printDebugInfo() {
        int kcm = cheeseMineSectors.size();
        String logString = "Known cheese mines: " + kcm;
        for(int i = 0; i < kcm; i++){
            int sectorId = cheeseMineSectors.pop_front();
            MapLocation cheeseMineLoc = MapManager.getSectorCheeseMineLoc(sectorId);
            logString += ", CMS: " + i + "->" + cheeseMineLoc;
            cheeseMineSectors.add(sectorId);
        }
        System.out.println(logString);

        // Check if we have already hit the krat limit.
        logString = "Krats: ";
        for(int i = 0; i < Constants.MAX_POSSIBLE_KRATS; i++) {
            MapLocation kratLoc = sharedComms.getOppKratLoc(i);
            if(kratLoc != null) {
                logString += i + " -> " + kratLoc + "; ";
            }
        }
        System.out.println(logString);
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

            // No cheese mines to assign, just make them an explorer lol.
            if(sectorToAssign == -1) {
                modeToAssign = BratAssignmentType.EXPLORER;
                sectorToAssign = 0;
            }
            squeakingComms.sendAssignmentResponse(modeToAssign, sectorToAssign, bratToAssignId);
        }
    }

    public boolean runAttackLogic() throws GameActionException {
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
            return true;
        }
        return false;
    }

    public void updateRing() throws GameActionException {
        MapLocation myLoc = rc.getLocation();
        ringOpen[0] = rc.canSenseLocation(myLoc.translate(-3, -3)) && rc.senseMapInfo(myLoc.translate(-3, -3)).isPassable();
        ringOpen[1] = rc.canSenseLocation(myLoc.translate(-3, -2)) && rc.senseMapInfo(myLoc.translate(-3, -2)).isPassable();
        ringOpen[2] = rc.canSenseLocation(myLoc.translate(-3, -1)) && rc.senseMapInfo(myLoc.translate(-3, -1)).isPassable();
        ringOpen[3] = rc.canSenseLocation(myLoc.translate(-3, 0)) && rc.senseMapInfo(myLoc.translate(-3, 0)).isPassable();
        ringOpen[4] = rc.canSenseLocation(myLoc.translate(-3, 1)) && rc.senseMapInfo(myLoc.translate(-3, 1)).isPassable();
        ringOpen[5] = rc.canSenseLocation(myLoc.translate(-3, 2)) && rc.senseMapInfo(myLoc.translate(-3, 2)).isPassable();
        ringOpen[6] = rc.canSenseLocation(myLoc.translate(-3, 3)) && rc.senseMapInfo(myLoc.translate(-3, 3)).isPassable();
        ringOpen[7] = rc.canSenseLocation(myLoc.translate(-2, -3)) && rc.senseMapInfo(myLoc.translate(-2, -3)).isPassable();
        ringOpen[8] = rc.canSenseLocation(myLoc.translate(-2, -2)) && rc.senseMapInfo(myLoc.translate(-2, -2)).isPassable();
        ringOpen[9] = rc.canSenseLocation(myLoc.translate(-2, -1)) && rc.senseMapInfo(myLoc.translate(-2, -1)).isPassable();
        ringOpen[10] = rc.canSenseLocation(myLoc.translate(-2, 0)) && rc.senseMapInfo(myLoc.translate(-2, 0)).isPassable();
        ringOpen[11] = rc.canSenseLocation(myLoc.translate(-2, 1)) && rc.senseMapInfo(myLoc.translate(-2, 1)).isPassable();
        ringOpen[12] = rc.canSenseLocation(myLoc.translate(-2, 2)) && rc.senseMapInfo(myLoc.translate(-2, 2)).isPassable();
        ringOpen[13] = rc.canSenseLocation(myLoc.translate(-2, 3)) && rc.senseMapInfo(myLoc.translate(-2, 3)).isPassable();
        ringOpen[14] = rc.canSenseLocation(myLoc.translate(-1, -3)) && rc.senseMapInfo(myLoc.translate(-1, -3)).isPassable();
        ringOpen[15] = rc.canSenseLocation(myLoc.translate(-1, -2)) && rc.senseMapInfo(myLoc.translate(-1, -2)).isPassable();
        ringOpen[16] = rc.canSenseLocation(myLoc.translate(-1, -1)) && rc.senseMapInfo(myLoc.translate(-1, -1)).isPassable();
        ringOpen[17] = rc.canSenseLocation(myLoc.translate(-1, 0)) && rc.senseMapInfo(myLoc.translate(-1, 0)).isPassable();
        ringOpen[18] = rc.canSenseLocation(myLoc.translate(-1, 1)) && rc.senseMapInfo(myLoc.translate(-1, 1)).isPassable();
        ringOpen[19] = rc.canSenseLocation(myLoc.translate(-1, 2)) && rc.senseMapInfo(myLoc.translate(-1, 2)).isPassable();
        ringOpen[20] = rc.canSenseLocation(myLoc.translate(-1, 3)) && rc.senseMapInfo(myLoc.translate(-1, 3)).isPassable();
        ringOpen[21] = rc.canSenseLocation(myLoc.translate(0, -3)) && rc.senseMapInfo(myLoc.translate(0, -3)).isPassable();
        ringOpen[22] = rc.canSenseLocation(myLoc.translate(0, -2)) && rc.senseMapInfo(myLoc.translate(0, -2)).isPassable();
        ringOpen[23] = rc.canSenseLocation(myLoc.translate(0, -1)) && rc.senseMapInfo(myLoc.translate(0, -1)).isPassable();
        ringOpen[24] = rc.canSenseLocation(myLoc.translate(0, 0)) && rc.senseMapInfo(myLoc.translate(0, 0)).isPassable();
        ringOpen[25] = rc.canSenseLocation(myLoc.translate(0, 1)) && rc.senseMapInfo(myLoc.translate(0, 1)).isPassable();
        ringOpen[26] = rc.canSenseLocation(myLoc.translate(0, 2)) && rc.senseMapInfo(myLoc.translate(0, 2)).isPassable();
        ringOpen[27] = rc.canSenseLocation(myLoc.translate(0, 3)) && rc.senseMapInfo(myLoc.translate(0, 3)).isPassable();
        ringOpen[28] = rc.canSenseLocation(myLoc.translate(1, -3)) && rc.senseMapInfo(myLoc.translate(1, -3)).isPassable();
        ringOpen[29] = rc.canSenseLocation(myLoc.translate(1, -2)) && rc.senseMapInfo(myLoc.translate(1, -2)).isPassable();
        ringOpen[30] = rc.canSenseLocation(myLoc.translate(1, -1)) && rc.senseMapInfo(myLoc.translate(1, -1)).isPassable();
        ringOpen[31] = rc.canSenseLocation(myLoc.translate(1, 0)) && rc.senseMapInfo(myLoc.translate(1, 0)).isPassable();
        ringOpen[32] = rc.canSenseLocation(myLoc.translate(1, 1)) && rc.senseMapInfo(myLoc.translate(1, 1)).isPassable();
        ringOpen[33] = rc.canSenseLocation(myLoc.translate(1, 2)) && rc.senseMapInfo(myLoc.translate(1, 2)).isPassable();
        ringOpen[34] = rc.canSenseLocation(myLoc.translate(1, 3)) && rc.senseMapInfo(myLoc.translate(1, 3)).isPassable();
        ringOpen[35] = rc.canSenseLocation(myLoc.translate(2, -3)) && rc.senseMapInfo(myLoc.translate(2, -3)).isPassable();
        ringOpen[36] = rc.canSenseLocation(myLoc.translate(2, -2)) && rc.senseMapInfo(myLoc.translate(2, -2)).isPassable();
        ringOpen[37] = rc.canSenseLocation(myLoc.translate(2, -1)) && rc.senseMapInfo(myLoc.translate(2, -1)).isPassable();
        ringOpen[38] = rc.canSenseLocation(myLoc.translate(2, 0)) && rc.senseMapInfo(myLoc.translate(2, 0)).isPassable();
        ringOpen[39] = rc.canSenseLocation(myLoc.translate(2, 1)) && rc.senseMapInfo(myLoc.translate(2, 1)).isPassable();
        ringOpen[40] = rc.canSenseLocation(myLoc.translate(2, 2)) && rc.senseMapInfo(myLoc.translate(2, 2)).isPassable();
        ringOpen[41] = rc.canSenseLocation(myLoc.translate(2, 3)) && rc.senseMapInfo(myLoc.translate(2, 3)).isPassable();
        ringOpen[42] = rc.canSenseLocation(myLoc.translate(3, -3)) && rc.senseMapInfo(myLoc.translate(3, -3)).isPassable();
        ringOpen[43] = rc.canSenseLocation(myLoc.translate(3, -2)) && rc.senseMapInfo(myLoc.translate(3, -2)).isPassable();
        ringOpen[44] = rc.canSenseLocation(myLoc.translate(3, -1)) && rc.senseMapInfo(myLoc.translate(3, -1)).isPassable();
        ringOpen[45] = rc.canSenseLocation(myLoc.translate(3, 0)) && rc.senseMapInfo(myLoc.translate(3, 0)).isPassable();
        ringOpen[46] = rc.canSenseLocation(myLoc.translate(3, 1)) && rc.senseMapInfo(myLoc.translate(3, 1)).isPassable();
        ringOpen[47] = rc.canSenseLocation(myLoc.translate(3, 2)) && rc.senseMapInfo(myLoc.translate(3, 2)).isPassable();
        ringOpen[48] = rc.canSenseLocation(myLoc.translate(3, 3)) && rc.senseMapInfo(myLoc.translate(3, 3)).isPassable();
    }

    public boolean runEscapeAndDefensiveSpawningLogic() throws GameActionException {
        updateSectorDangerFromSqueaks();

        Util.logBytecode("Before updating ring");

        updateRing();

        Util.logBytecode("After updating ring");

        RobotInfo[] nearbyEnemies = rc.senseNearbyRobots(-1, rc.getTeam().opponent());
        RobotInfo[] nearbyCats = rc.senseNearbyRobots(-1, Team.NEUTRAL);
        if (nearbyEnemies.length == 0 && nearbyCats.length == 0) return false;

        // Primary threat = closest cat if any, else closest enemy baby rat.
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

        if (threatLoc == null) return false;

        Util.log("there's a threat??" + threatLoc);

        // Openness around current footprint. Lower => more corner/cramped.
        int openHere = ringPassableCount(Direction.CENTER);

        Direction toThreat = myLoc.directionTo(threatLoc);
        Direction away = (toThreat == null ? null : toThreat.opposite());
        Util.logBytecode("Before choosing escape dir");
        Direction moveDir = chooseEscapeDir(away, closestCat, threatIsCat, openHere);
        Util.logBytecode("After choosing escape dir");
        Util.addToIndicatorString("Move dir: " + moveDir);

        // If we can't move, consider digging a single ring tile in our escape corridor.
        if ((moveDir == null || !rc.canMove(moveDir)) && rc.isActionReady()) {
            MapLocation dig = pickDigTileForEscape(away);
            if (dig != null) {
                rc.removeDirt(dig);
            }
        }

        // Move first for extra separation.
        MapLocation oldLoc = myLoc;
        if (moveDir != null) {
            runtoward(moveDir);
        }

        // When NOT safe (esp. cats close), place dirt to impede approach (after moving).
        if (threatIsCat && bestCatD2 <= CAT_DANGER_RADIUS_SQ && openHere >= OPEN_FOR_DIRT) {
            tryPlaceCatBlockDirtAfterMove(closestCat, moveDir);
        }

        // In cramped geometry, defensive spawning is usually better than dirt (dirt tends to self-trap).
        // We keep this lightweight: only bias spawn when closed OR cat is close.
        boolean shouldSpawn = (openHere <= CLOSED_FOR_SPAWN) || (threatIsCat && bestCatD2 <= CAT_DANGER_RADIUS_SQ) || shouldSpawnOneRat(); // If we were gonna spawn anyways, do that!
        Util.addToIndicatorString("Should spawn: " + shouldSpawn);

        // Defensive spawn: spawn TOWARD the threat, then we move AWAY.
        // (If threatened by cat, we still prefer to spawn on that side to distract.)
        if (shouldSpawn) {
            Direction spawnToward = (toThreat == null ? Direction.NORTH : toThreat);
            MapLocation spawnLoc = myLoc.add(spawnToward).add(spawnToward);
            if (rc.canBuildRat(spawnLoc)) {
                rc.buildRat(spawnLoc);
                RobotInfo r = rc.senseRobotAtLocation(spawnLoc);
                if (r != null) bratsWaitingForAssignment.add(r.getID());
            } else {
                // Fallback: try any build loc that is closer to the threat than our center.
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
        return true;
    }

    public MapLocation getPredictedCatLocation(RobotInfo catInfo, int lastSeen) {
        Direction catDir = catInfo.getDirection();
        MapLocation catPredLocation = catInfo.getLocation();
        int numSteps = (rc.getRoundNum() - lastSeen) / 2;
        catPredLocation = catPredLocation.translate(numSteps * catDir.dx, numSteps * catDir.dy);
        return catPredLocation;
    }

    public MapLocation[] getPredictedCatLocations(RobotInfo catInfo) {
        Direction catDir = catInfo.getDirection();
        MapLocation catPredLocation = catInfo.getLocation();
        MapLocation[] predLocs = new MapLocation[4];
        predLocs[0] = catPredLocation; // current location
        predLocs[1] = catPredLocation.translate(catDir.dx, catDir.dy); // 1 step
        predLocs[2] = catPredLocation.translate(2 * catDir.dx, 2 * catDir.dy); // 2 steps
        predLocs[3] = catPredLocation.translate(3 * catDir.dx, 3 * catDir.dy); // 3 steps
        return predLocs;
    }

    public Direction getBestOneStepDirection(RobotInfo closestCat) {
        MapLocation[] catPredLocs = getPredictedCatLocations(closestCat);
        // Choose the direction that's farthest away from the predicted locations.
        Direction bestDir = null;
        int bestDist = Integer.MIN_VALUE;
        int bestTiebreakerVal = 0; // Prefer hitting cat later than earlier.
        for(Direction dir : Constants.directions) {
            if(!rc.canMove(dir) && dir != Direction.CENTER) continue;
            MapLocation newLoc = myLoc.add(dir);
            int minDist = Integer.MAX_VALUE;
            int tiebreakerVal = 0;
            for(int i = 0; i < catPredLocs.length; i++) {
                int dist = newLoc.distanceSquaredTo(catPredLocs[i]);
                if(dist < minDist) {
                    minDist = dist;
                    tiebreakerVal = i;
                }
            }

            if(minDist > bestDist || (minDist == bestDist && tiebreakerVal > bestTiebreakerVal)) {
                bestDist = minDist;
                bestDir = dir;
                bestTiebreakerVal = tiebreakerVal;
            }
        }

        return bestDir;
    }

    public MapLocation[] getCatSquarePrediction(RobotInfo catInfo, int numStepsToMove) {
        Direction catDir = catInfo.getDirection();
        MapLocation catPredLocation = catInfo.getLocation().translate(catDir.dx * numStepsToMove, catDir.dy * numStepsToMove);
        MapLocation[] predLocs = new MapLocation[4];

        // Cat prediction location!
        predLocs[0] = catPredLocation;
        predLocs[1] = catPredLocation.add(Direction.NORTH);
        predLocs[2] = catPredLocation.add(Direction.EAST);
        predLocs[3] = catPredLocation.add(Direction.NORTHEAST);
        return predLocs;
    }

    public Direction getBestNStepDirection(RobotInfo closestCat) {
        int dx = Math.min(Math.abs(myLoc.x - closestCat.getLocation().x), Math.abs(myLoc.x - (closestCat.getLocation().x + 1)));
        int dy = Math.min(Math.abs(myLoc.y - closestCat.getLocation().y), Math.abs(myLoc.y - (closestCat.getLocation().y + 1)));
        int distToMe = Math.max(dx, dy);

        int movesToGetAway = (distToMe + 1) / 2;
        MapLocation[] catPredLocs = getCatSquarePrediction(closestCat, movesToGetAway);

        // Choose the direction that's farthest away from the predicted locations.
        Direction bestDir = null;
        int bestDist = Integer.MIN_VALUE;
        int bestTiebreakerVal = 0; // Prefer hitting cat later than earlier.
        for(Direction dir : Constants.directions) {
            if(!rc.canMove(dir) && dir != Direction.CENTER) continue;
            MapLocation newLoc = myLoc.add(dir);
            int minDist = Integer.MAX_VALUE;
            int tiebreakerVal = 0;
            for(int i = 0; i < catPredLocs.length; i++) {
                int dist = newLoc.distanceSquaredTo(catPredLocs[i]);
                if(dist < minDist) {
                    minDist = dist;
                    tiebreakerVal = i;
                }
            }

            if(minDist > bestDist || (minDist == bestDist && tiebreakerVal > bestTiebreakerVal)) {
                bestDist = minDist;
                bestDir = dir;
                bestTiebreakerVal = tiebreakerVal;
            }
        }

        return bestDir;
    }

    /**
     * Pick a movement direction that generally goes away from threats.
     * For cats, prefer the direction that increases distance to the closest cat.
     */
    private Direction chooseEscapeDir(Direction away, RobotInfo closestCat, boolean threatIsCat, int openHere) throws GameActionException {
        if (away == null) return null;

        if(threatIsCat) {
            return getBestOneStepDirection(closestCat);
            // return getBestNStepDirection(closestCat);
        }

        int bestScore = Integer.MIN_VALUE;
        Direction best = null;

        // Evaluate all 8 directions (CENTER excluded). Prefer open geometry and avoid known cat corridors.
        for (Direction d : Direction.values()) {
            if (d == null || d == Direction.CENTER) continue;
            if (!rc.canMove(d)) continue;

            MapLocation next = myLoc.add(d);

            int score = 0;

            // Primary objective: increase distance to the closest cat.
            if (closestCat != null) {
                int cur = myLoc.distanceSquaredTo(closestCat.getLocation());
                int nxt = next.distanceSquaredTo(closestCat.getLocation());
                score += (nxt - cur) * 20;
            }

            // Secondary: prefer roughly "away" but allow perpendicular if it avoids walls.
            if (d == away) score += 40;
            else if (d == away.rotateLeft() || d == away.rotateRight()) score += 25;

            // Prefer moving toward more open positions when threatened (prevents corner deaths).
            int openNext = ringPassableCount(d);
            score += (openNext - openHere) * 30;
            if (openNext <= 5) score -= 400; // very cramped

            // Avoid cat corridors when threatened by cats; still mildly helpful vs rats.
            int sid = sectorIdFromLoc(next);
            int traffic = getDecayedCatTraffic(sid, rc.getRoundNum());
            score -= traffic * (threatIsCat ? 260 : 120);

            // Avoid known enemy-danger sectors a bit (don't flee into worse enemy zones).
            int enemyDanger = getDecayedSectorDanger(sid, rc.getRoundNum());
            score -= enemyDanger * 320;

            // Cheap 1-step lookahead: penalize corridors that immediately funnel into dirt on the ring.
            MapLocation ahead2 = next.add(d); // two steps from current center
            if (rc.onTheMap(ahead2) && rc.canSenseLocation(ahead2)) {
                MapInfo mi2 = rc.senseMapInfo(ahead2);
                if (mi2.isDirt()) score -= 80;
                else if (!mi2.isPassable()) score -= 120;
            }

            // Mild edge-avoidance (keeps king from cornering itself).
            score -= Math.abs(next.x - mapWidth/2) + Math.abs(next.y - mapHeight/2);

            if (score > bestScore) {
                bestScore = score;
                best = d;
            }
        }
        return best;
    }

    /**
     * Count passable ring tiles around a hypothetical king center (Chebyshev distance 2).
     * Used as a lightweight "openness" proxy to avoid corner/cramped retreats.
     */
    private int ringPassableCount(Direction movementDir) throws GameActionException {
        // int cnt = 0;
        // for (int i = 0; i < 16; i++) {
        //     MapLocation loc = new MapLocation(center.x + RING_DX[i], center.y + RING_DY[i]);
        //     if (!rc.canSenseLocation(loc)) continue;
        //     MapInfo mi = rc.senseMapInfo(loc);
        //     // Treat dirt/walls as closed. Ignore robots for openness (they move).
        //     if (mi.isPassable()) cnt++;
        // }
        // return cnt;
        switch(movementDir) {
            case NORTH: return (ringOpen[10] ? 1 : 0) + (ringOpen[11] ? 1 : 0) + (ringOpen[12] ? 1 : 0) + (ringOpen[13] ? 1 : 0) + (ringOpen[16] ? 1 : 0) + (ringOpen[20] ? 1 : 0) + (ringOpen[23] ? 1 : 0) + (ringOpen[27] ? 1 : 0) + (ringOpen[30] ? 1 : 0) + (ringOpen[34] ? 1 : 0) + (ringOpen[37] ? 1 : 0) + (ringOpen[38] ? 1 : 0) + (ringOpen[39] ? 1 : 0) + (ringOpen[40] ? 1 : 0) + (ringOpen[41] ? 1 : 0) + (ringOpen[9] ? 1 : 0);
            case SOUTH: return (ringOpen[10] ? 1 : 0) + (ringOpen[11] ? 1 : 0) + (ringOpen[14] ? 1 : 0) + (ringOpen[18] ? 1 : 0) + (ringOpen[21] ? 1 : 0) + (ringOpen[25] ? 1 : 0) + (ringOpen[28] ? 1 : 0) + (ringOpen[32] ? 1 : 0) + (ringOpen[35] ? 1 : 0) + (ringOpen[36] ? 1 : 0) + (ringOpen[37] ? 1 : 0) + (ringOpen[38] ? 1 : 0) + (ringOpen[39] ? 1 : 0) + (ringOpen[7] ? 1 : 0) + (ringOpen[8] ? 1 : 0) + (ringOpen[9] ? 1 : 0);
            case EAST: return (ringOpen[15] ? 1 : 0) + (ringOpen[16] ? 1 : 0) + (ringOpen[17] ? 1 : 0) + (ringOpen[18] ? 1 : 0) + (ringOpen[19] ? 1 : 0) + (ringOpen[22] ? 1 : 0) + (ringOpen[26] ? 1 : 0) + (ringOpen[29] ? 1 : 0) + (ringOpen[33] ? 1 : 0) + (ringOpen[36] ? 1 : 0) + (ringOpen[40] ? 1 : 0) + (ringOpen[43] ? 1 : 0) + (ringOpen[44] ? 1 : 0) + (ringOpen[45] ? 1 : 0) + (ringOpen[46] ? 1 : 0) + (ringOpen[47] ? 1 : 0);
            case WEST: return (ringOpen[12] ? 1 : 0) + (ringOpen[15] ? 1 : 0) + (ringOpen[19] ? 1 : 0) + (ringOpen[1] ? 1 : 0) + (ringOpen[22] ? 1 : 0) + (ringOpen[26] ? 1 : 0) + (ringOpen[29] ? 1 : 0) + (ringOpen[2] ? 1 : 0) + (ringOpen[30] ? 1 : 0) + (ringOpen[31] ? 1 : 0) + (ringOpen[32] ? 1 : 0) + (ringOpen[33] ? 1 : 0) + (ringOpen[3] ? 1 : 0) + (ringOpen[4] ? 1 : 0) + (ringOpen[5] ? 1 : 0) + (ringOpen[8] ? 1 : 0);
            case NORTHEAST: return (ringOpen[16] ? 1 : 0) + (ringOpen[17] ? 1 : 0) + (ringOpen[18] ? 1 : 0) + (ringOpen[19] ? 1 : 0) + (ringOpen[20] ? 1 : 0) + (ringOpen[23] ? 1 : 0) + (ringOpen[27] ? 1 : 0) + (ringOpen[30] ? 1 : 0) + (ringOpen[34] ? 1 : 0) + (ringOpen[37] ? 1 : 0) + (ringOpen[41] ? 1 : 0) + (ringOpen[44] ? 1 : 0) + (ringOpen[45] ? 1 : 0) + (ringOpen[46] ? 1 : 0) + (ringOpen[47] ? 1 : 0) + (ringOpen[48] ? 1 : 0);
            case NORTHWEST: return (ringOpen[13] ? 1 : 0) + (ringOpen[16] ? 1 : 0) + (ringOpen[20] ? 1 : 0) + (ringOpen[23] ? 1 : 0) + (ringOpen[27] ? 1 : 0) + (ringOpen[2] ? 1 : 0) + (ringOpen[30] ? 1 : 0) + (ringOpen[31] ? 1 : 0) + (ringOpen[32] ? 1 : 0) + (ringOpen[33] ? 1 : 0) + (ringOpen[34] ? 1 : 0) + (ringOpen[3] ? 1 : 0) + (ringOpen[4] ? 1 : 0) + (ringOpen[5] ? 1 : 0) + (ringOpen[6] ? 1 : 0) + (ringOpen[9] ? 1 : 0);
            case SOUTHEAST: return (ringOpen[14] ? 1 : 0) + (ringOpen[15] ? 1 : 0) + (ringOpen[16] ? 1 : 0) + (ringOpen[17] ? 1 : 0) + (ringOpen[18] ? 1 : 0) + (ringOpen[21] ? 1 : 0) + (ringOpen[25] ? 1 : 0) + (ringOpen[28] ? 1 : 0) + (ringOpen[32] ? 1 : 0) + (ringOpen[35] ? 1 : 0) + (ringOpen[39] ? 1 : 0) + (ringOpen[42] ? 1 : 0) + (ringOpen[43] ? 1 : 0) + (ringOpen[44] ? 1 : 0) + (ringOpen[45] ? 1 : 0) + (ringOpen[46] ? 1 : 0);
            case SOUTHWEST: return (ringOpen[0] ? 1 : 0) + (ringOpen[11] ? 1 : 0) + (ringOpen[14] ? 1 : 0) + (ringOpen[18] ? 1 : 0) + (ringOpen[1] ? 1 : 0) + (ringOpen[21] ? 1 : 0) + (ringOpen[25] ? 1 : 0) + (ringOpen[28] ? 1 : 0) + (ringOpen[29] ? 1 : 0) + (ringOpen[2] ? 1 : 0) + (ringOpen[30] ? 1 : 0) + (ringOpen[31] ? 1 : 0) + (ringOpen[32] ? 1 : 0) + (ringOpen[3] ? 1 : 0) + (ringOpen[4] ? 1 : 0) + (ringOpen[7] ? 1 : 0);
            case CENTER: return (ringOpen[10] ? 1 : 0) + (ringOpen[11] ? 1 : 0) + (ringOpen[12] ? 1 : 0) + (ringOpen[15] ? 1 : 0) + (ringOpen[19] ? 1 : 0) + (ringOpen[22] ? 1 : 0) + (ringOpen[26] ? 1 : 0) + (ringOpen[29] ? 1 : 0) + (ringOpen[33] ? 1 : 0) + (ringOpen[36] ? 1 : 0) + (ringOpen[37] ? 1 : 0) + (ringOpen[38] ? 1 : 0) + (ringOpen[39] ? 1 : 0) + (ringOpen[40] ? 1 : 0) + (ringOpen[8] ? 1 : 0) + (ringOpen[9] ? 1 : 0);
        }
        return 0;
    }


    /**
     * Pick a dirt tile to dig in our escape corridor (5x5 ring) to reopen movement.
     * Called only when movement is blocked; keep bytecode low.
     */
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
            // Prefer tiles more aligned with escape direction; light tie-break toward closer.
            int score = (dot << 3) - myLoc.distanceSquaredTo(loc);
            if (score > bestScore) {
                bestScore = score;
                best = loc;
            }
        }
        return best;
    }

    /**
     * Place dirt after moving, on the 5x5 ring, to make it harder for the cat to approach.
     * We prefer ring tiles aligned toward the cat and avoid blocking our escape corridor.
     */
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
            // Don't place dirt directly in the escape direction "mouth" (highest alignment with escapeDir).
            int dotEscape = RING_DX[i] * ex + RING_DY[i] * ey;
            if (dotEscape >= 4) continue;
            int dotToward = RING_DX[i] * tx + RING_DY[i] * ty;
            if (dotToward <= 0) continue;
            // Score: aligned toward cat + close to cat.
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
        myCheeseLoc = closestCheeseMine;

        if (closestCheeseMine == null) {
            kratNav.goTo(new MapLocation(mapWidth / 2, mapHeight / 2));
        } else {
            kratNav.goTo(closestCheeseMine);
        }
    }

    
    // --- sector danger helpers (cheap) ---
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
        // slow decay: lose 1 every 3 rounds, clamp at 0
        int dec = dt / 3;
        int out = val - dec;
        return out > 0 ? out : 0;
    }

    void noteCatTraffic(MapLocation loc, int delta, int now) {
        if (loc == null) return;
        int sid = sectorIdFromLoc(loc);
        int last = catTrafficRound[sid];
        int val = catTraffic[sid];
        if (now - last > 50) val = 0; // hard reset if stale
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
        if (nv > 31) nv = 31; // clamp
        sectorDanger[sid] = nv;
        sectorDangerRound[sid] = round;
    }

    void updateSectorDangerFromSqueaks() throws GameActionException {
        // Read nearby ally squeaks and extract coarse CAT TRAFFIC + enemy danger.
        // Idea: cats are often safe to be near; what matters is where they travel.
        Message[] incoming = rc.readSqueaks(-1);
        int round = rc.getRoundNum();
        for (Message m : incoming) {
            int msg = m.getBytes();
            int type = squeakingComms.getSqueakType(msg);
            if (type != SqueakingComms.COMBAT_STATUS_MESSAGE_TYPE) continue;

            // STATUS layout: ... | enemyCntB(2) | catDir(3) | threatType(2)
            int catDirCode = squeakingComms.extractMessage(msg, 21, 3); // 0..7
            int threatType = squeakingComms.extractMessage(msg, 24, 2); // 0 none, 1 cat, 2 enemy, 3 both
            if (threatType == 0) continue;

            MapLocation src = m.getSource();
            if (src == null) continue;

            // Cats: update "traffic" on where cats are being observed (corridors), not a whole region avoidance.
            if ((threatType & 1) != 0) {
                // Add traffic to the observer sector, and a tiny nudge in the direction of the cat.
                noteCatTraffic(src, 6, round);
                if (catDirCode != 7) {
                    Direction d = Constants.directions[catDirCode];
                    MapLocation approxCat = src.add(d);
                    noteCatTraffic(approxCat, 10, round);
                }
            }

            // Enemies: still treated as danger (region avoidance is fine here).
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

            // Enemy avoidance: coarse sector danger works well.
            int enemyDanger = getDecayedSectorDanger(sid, round);
            score += enemyDanger * 500;

            // Cat avoidance: use *traffic* (corridor heat), not proximity.
            int traffic = getDecayedCatTraffic(sid, round);
            score += traffic * 220;

            // Immediate memory: if we personally saw a cat very recently, avoid the exact neighborhood.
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
