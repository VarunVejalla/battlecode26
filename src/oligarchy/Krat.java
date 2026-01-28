package oligarchy;

import battlecode.common.*;

public class Krat extends Robot{
    final MapLocation[] relativeBuildLocs = {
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

    public Krat(RobotController rc) throws GameActionException {
        super(rc);
        this.mySpawn = rc.getLocation(); 
        bratsWaitingForAssignment = new IntLinkedList();
        KratBuilder.init(this);

        // If i spawned at a cheese mine, mark it.
        if(rc.senseMapInfo(rc.getLocation()).hasCheeseMine()) {
            myCheeseLoc = rc.getLocation();
        }
    }

    public int pickKratIndex() throws GameActionException {
        for (int i = 0; i < Constants.MAX_POSSIBLE_KRATS; i++) {
            if (sharedComms.getAllyKratLoc(i) == null) {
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

        if(kratIndex == -1) {
            kratIndex = pickKratIndex();
            System.out.println("Chosen krat index: " + kratIndex);
        }
        if(kratIndex == -1){
            System.out.println("No available krat index!");
            Util.addToIndicatorString("NAKI");
        }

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
                case SqueakingComms.MINE_STATUS_MESSAGE_TYPE:
                    KratBuilder.processIncomingCheeseMineStatus(message);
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
                System.out.println("Marking krat at index " + i + " as dead due to unresponsiveness.");
            }
        }


        publishExplorationGuidance();

        if (kratIndex != -1) {
            aliveIndices[kratIndex] = 1 - aliveIndices[kratIndex]; // flip to indicate alive
            sharedComms.writeAllyKratLoc(new AllyKratInfo(this.myLoc, 1 - aliveIndices[kratIndex]), kratIndex);
        }
        sharedComms.commitWrite();

        updateIncomeModel();

        tryPickupAdjacentCheese();

        boolean inDanger = false;
        inDanger |= runEscapeAndDefensiveSpawningLogic();
        inDanger |= runAttackLogic();

        if(!inDanger) {
            boolean buildingKrat = KratBuilder.tick();
            if(!buildingKrat) {
                runSpawningLogic();
                runAssignmentLogic();
            }
            runMiningLogic();
        }

        tryPickupAdjacentCheese();
        printDebugInfo();

        //bytecode - 600 worst case
    }

    public void runMiningLogic() throws GameActionException {
        MapLocation centerLoc = myCheeseLoc != null ? myCheeseLoc : mySpawn;
        // Move around to mine nearby cheese (if safe)! Don't stray too far away from myCheeseLoc.
        MapInfo[] nearbyMapInfos = rc.senseNearbyMapInfos(centerLoc, 8);
        MapLocation bestCheeseToMine = null;
        int maxCheese = 0;
        for (MapInfo mi : nearbyMapInfos) {
            if (mi.getCheeseAmount() > maxCheese) {
                maxCheese = mi.getCheeseAmount();
                bestCheeseToMine = mi.getMapLocation();
            }
        }

        if(bestCheeseToMine != null) {
            Util.addToIndicatorString("Going to mine cheese at: " + bestCheeseToMine + ", " + rc.getLocation().distanceSquaredTo(bestCheeseToMine));
            runtoward(myLoc.directionTo(bestCheeseToMine));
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
            AllyKratInfo kratInfo = sharedComms.getAllyKratLoc(i);
            if(kratInfo != null) {
                logString += i + " -> " + kratInfo.location + "; ";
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

    public boolean runEscapeAndDefensiveSpawningLogic() throws GameActionException {
        RobotInfo[] nearbyEnemies = rc.senseNearbyRobots(-1, rc.getTeam().opponent());
        RobotInfo[] nearbyCats = rc.senseNearbyRobots(-1, Team.NEUTRAL);
        int danger_cat = 7, danger_rat = 1, num_threats = 0, agg_x = 0 , agg_y = 0;
        MapLocation enemyLoc;
        for(RobotInfo cat : nearbyCats){
            enemyLoc = cat.getLocation();
            num_threats+=danger_cat;
            agg_x+=(enemyLoc.x * danger_cat);
            agg_y+=(enemyLoc.y * danger_cat);

            Direction dir = myLoc.directionTo(enemyLoc);
            MapLocation dirtLoc;
            for (Direction near : Util.adjacentVisibleDirections(dir)) {
                dirtLoc = myLoc.add(near).add(near);
                if (rc.canPlaceDirt(dirtLoc)) {
                    rc.placeDirt(dirtLoc);
                    return true;
                }
            }
        }
        for(RobotInfo enemy : nearbyEnemies){
            num_threats+=danger_rat;
            agg_x+=(enemy.getLocation().x * danger_rat);
            agg_y+=(enemy.getLocation().y * danger_rat);
        }
        if(num_threats > 0){
            agg_x = (int) Math.round((double)(agg_x) / (double)num_threats); //fix rounding if it is an issue
            agg_y = (int) Math.round((double)(agg_y) / (double)num_threats); //fix rounding if it is an issue
            MapLocation oldLocation = rc.getLocation();
            MapLocation enemyCOM = new MapLocation(agg_x, agg_y);
            Direction choice = rc.getLocation().directionTo(enemyCOM).opposite();
            runtoward(choice);
            //RobotInfo[] nearbyFriendlies = rc.senseNearbyRobots(GameConstants.RAT_KING_ATTACK_DISTANCE_SQUARED, rc.getTeam().opponent());

            Direction chosen_opposite = myLoc.directionTo(enemyCOM);
            MapLocation chosen_spawn = myLoc.add(chosen_opposite).add(chosen_opposite);
            if(rc.canBuildRat(chosen_spawn)){
                rc.buildRat(chosen_spawn);
                bratsWaitingForAssignment.add(rc.senseRobotAtLocation(chosen_spawn).getID());
            } else {
                chosen_opposite = myLoc.directionTo(oldLocation);
                chosen_spawn = oldLocation.add(chosen_opposite);
                if(rc.canBuildRat(chosen_spawn)){
                    rc.buildRat(chosen_spawn);
                    bratsWaitingForAssignment.add(rc.senseRobotAtLocation(chosen_spawn).getID());
                }
            }
            return true;
        }

        return false;
    }

}
