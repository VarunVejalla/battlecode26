package explore1_squeak_refactor;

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
    int totalNumUnexplored;

    int[] bratIds;
    int[] bratCheeseCounts;

    // --- income tracking ---
    int lastGlobalCheese = 2500;
    double incomeEwma = 0.0;
    int lowIncomeStreak = 0;

    static final double EWMA_ALPHA = 0.25;
    static final int LOW_STREAK_LIMIT = 6;

    // Reserve policy: only spawn if you can still afford 7 rats after the spawn
    static final int RESERVE_RATS = 5;

    // Bootstrap: ignore income gating early when you start with 2500
    static final int EARLY_ROUNDS = 20;
    static final int EARLY_BANK_THRESHOLD = 1900;

    // Define “low income”
    static final double LOW_INCOME_FRACTION = 0.15; // 15% of rat cost per round
    MapLocation mySpawn;
    boolean wroteEnemyKratFromSymmetry = false;

    IntLinkedList bratsWaitingForAssignment;
    int cheeseMineAssignmentIterator = 0;

    public Krat(RobotController rc) throws GameActionException{
        super(rc);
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
            Util.addToIndicatorString("NAKI");
            rc.resign(); // should never happen
        }
        this.mySpawn = rc.getLocation(); 
        totalNumUnexplored = numSectors;
        bratsWaitingForAssignment = new IntLinkedList();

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

        // treat only positive delta as "income"
        int income = Math.max(0, delta);

        incomeEwma = EWMA_ALPHA * income + (1.0 - EWMA_ALPHA) * incomeEwma;

        int ratCost = rc.getCurrentRatCost();
        double lowThreshold = Math.max(1.0, ratCost * LOW_INCOME_FRACTION);

        if (incomeEwma < lowThreshold) lowIncomeStreak++;
        else lowIncomeStreak = 0;
    }

    private boolean shouldSpawnOneRat() throws GameActionException {
        int g = rc.getGlobalCheese();
        int ratCost = rc.getCurrentRatCost();

        // must be able to pay 1 rat and still keep RESERVE_RATS rats worth afterwards
        int required = (RESERVE_RATS + 1) * ratCost;
        if (g < required) return false;

        boolean bootstrap = (rc.getRoundNum() <= EARLY_ROUNDS) || (g >= EARLY_BANK_THRESHOLD);
        if (bootstrap) return true;

        double lowThreshold = Math.max(1.0, ratCost * LOW_INCOME_FRACTION);
        boolean incomeHealthy = lowIncomeStreak < LOW_STREAK_LIMIT && incomeEwma >= lowThreshold;
        return incomeHealthy;
    }
    
    private void tryPanic(){
        int num = sharedComms.numberKrats();
        int curHealth = rc.getHealth();
        int dhealth = prevHealth - curHealth;
        Util.log("My health is " + Integer.toString(curHealth));
        Util.log("Number of krats is " + Integer.toString(num));
        Util.log("Dhealth is " + Integer.toString(dhealth));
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
        } else if(rc.canMove(choice.rotateLeft())){
            rc.move(choice.rotateLeft());
        } else if(rc.canMove(choice.rotateRight())){
            rc.move(choice.rotateRight());
        // } else if(rc.canMove(choice.rotateRight().rotateRight())){
        //     rc.move(choice.rotateRight().rotateRight());
        // } else if(rc.canMove(choice.rotateLeft().rotateLeft())){
        //     rc.move(choice.rotateLeft().rotateLeft());
        // } else if(rc.canMove(choice.rotateRight().rotateRight().rotateRight())){
        //     rc.move(choice.rotateRight().rotateRight().rotateRight());
        // } else if(rc.canMove(choice.rotateLeft().rotateLeft().rotateLeft())){
        //     rc.move(choice.rotateLeft().rotateLeft().rotateLeft());
        // } else if(rc.canMove(choice.opposite())){
        //     rc.move(choice.opposite());
        }
    }

    // Macro logic telling rats what to do.
    // TODO: Tune this!!

    public BratAssignmentType getBratModeToAssign(){
        int currentRatCost = rc.getCurrentRatCost();
        int numRatsLowerBound = (currentRatCost - GameConstants.BUILD_ROBOT_BASE_COST) * GameConstants.NUM_ROBOTS_FOR_COST_INCREASE / GameConstants.BUILD_ROBOT_COST_INCREASE;
        numRatsLowerBound = Math.max(numRatsLowerBound, 1);
        Util.addToIndicatorString("Num Rats: " + numRatsLowerBound);

        int numKnownCheeseMines = cheeseMineSectors.size();
        Util.addToIndicatorString("Known cheese mines: " + numKnownCheeseMines);

        int numMiningRats, numExplorationRats;

        int minNumMiningRats = numKnownCheeseMines * 3;

        double mapUnexploredRatio = ((double)totalNumUnexplored / (double)numSectors);
        // double minerRatio = (double)numKnownCheeseMines / (double)totalNumUnexplored;
        double explorationRatio = mapUnexploredRatio;

        if(numRatsLowerBound <= minNumMiningRats){
            numMiningRats = numRatsLowerBound;
            numExplorationRats = 0;
            Util.addToIndicatorString("ALL MINING");
        } 
        else if(numKnownCheeseMines == 0) {
            numMiningRats = 0;
            numExplorationRats = numRatsLowerBound;
            Util.addToIndicatorString("ALL EXPLORATION");
        } 
        else {
            int leftoverRats = numRatsLowerBound - minNumMiningRats;
            numExplorationRats = (int)(leftoverRats * explorationRatio);
            numMiningRats = minNumMiningRats + (leftoverRats - numExplorationRats);
            Util.addToIndicatorString("Exploration ratio: " + explorationRatio + ", mining rats: " + numMiningRats + ", exploration rats: " + numExplorationRats);
        }

        Util.addToIndicatorString("NRLB: " + numRatsLowerBound);
        int rng = Robot.rng.nextInt(numRatsLowerBound);
        if(rng < numMiningRats){
            Util.addToIndicatorString("SPAWN MINER");
            return BratAssignmentType.MINER;
        }

        Util.addToIndicatorString("SPAWN EXPLORER");
        return BratAssignmentType.EXPLORER;
    }

    public int getCheeseMineSectorToAssign() {
        int mineSector = cheeseMineSectors.pop_front();
        cheeseMineSectors.add(mineSector);
        return mineSector;
    }

    /**
     * Publish "soft" target hints into the shared array.
     *
     * Brats should treat these as suggestions only. This keeps the krat in a
     * guidance role (global coordination) without making it a strict mediator.
     */
    private void publishExplorationGuidance() {
        int epoch = rc.getRoundNum() & ((1 << SharedArrayComms.GUIDANCE_EPOCH_BITS) - 1);

        // Frontier: a handful of globally-unexplored sectors.
        int[] frontier = Util.sampleUnexploredSectors(SharedArrayComms.GUIDANCE_NUM_FRONTIER);

        // Mine patrols: a handful of known cheese-mine sectors (if any).
        int[] minePatrols = new int[SharedArrayComms.GUIDANCE_NUM_MINE_PATROLS];
        for (int i = 0; i < minePatrols.length; i++) minePatrols[i] = -1;

        int kcm = cheeseMineSectors.size();
        for (int i = 0; i < minePatrols.length && i < kcm; i++) {
            int s = cheeseMineSectors.pop_front();
            minePatrols[i] = s;
            cheeseMineSectors.add(s);
        }

        sharedComms.writeGuidance(epoch, frontier, minePatrols);
    }

    // TODO: Hmm make this better.
    // public int getExplorationSectorToAssign() {
        // int explorationSector = Util.getRandomUnexploredSector();
        // return explorationSector;
    // }

    public void run() throws GameActionException {
        super.run();

        tryPanic();

        ///// COMMS FUNCTIONS /////
         
        // Update symmetry info.
        Message[] incomingSqueaks = rc.readSqueaks(rc.getRoundNum() - 1);
        for (Message msg : incomingSqueaks) {
            int message = msg.getBytes();
            if(!squeakingComms.verifyMessage(message)) {
                continue;
            }
            message = squeakingComms.removeSqueakCode(message);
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

        // If symmetry is determined, write enemy king rat location once
        if (!wroteEnemyKratFromSymmetry) {
            // assumes enemy king is slot 0 (adjust if you want a different slot)
            boolean wrote = sharedComms.maybeWriteEnemyKratFromSymmetry(mySpawn, 0);
            if (wrote) {
                wroteEnemyKratFromSymmetry = true;
                Util.addToIndicatorString("WROTE ENEMY KRAT via SYM");
            }
        }

        // Write sector info
        int currentSectorTab = sharedComms.getSectorTab();
        if(prevRoundSectorInfoTab != -1 && currentSectorTab == prevRoundSectorInfoTab) {
            currentSectorTab = (currentSectorTab + 1) % sharedComms.numSectorTabs();
        }
        sharedComms.writeSectorTab(currentSectorTab);
        sharedComms.writeMySectorInfoTab(currentSectorTab);
        prevRoundSectorInfoTab = currentSectorTab;
        Util.addToIndicatorString("Wrote sector tab: " + currentSectorTab);

        // Check for dead krats.
        String otherKratLocations = "";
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
            otherKratLocations += "Krat " + i + ": " + kratInfo.location + " | ";
        }

        // If there's a krat that's been unresponsive for 5 rounds, mark it as dead.
        for(int i = 0; i < Constants.MAX_POSSIBLE_KRATS; i++) {
            if(kratIndicatorRepetitions[i] >= 5) {
                // System.out.println("Krat " + i + " is dead.");
                aliveIndices[i] = 0;
                kratIndicatorRepetitions[i] = 0;
                sharedComms.writeDeadAllyKrat(i);
                otherKratLocations += "Krat " + i + ": DEAD | ";
            }
        }

        Util.addToIndicatorString("AK: " + otherKratLocations);

        totalNumUnexplored = 0;
        int numBuffers = sectorStatusesBuffer.length;
        for(int i = 0; i < numBuffers - 1; i++) {
            totalNumUnexplored += Unrolled.getNumUnexplored(sectorStatusesBuffer[i]);
        }
        Util.addToIndicatorString("Unexplored tally: " + totalNumUnexplored);

        // Publish soft guidance to Brats (best-effort only).
        // This does NOT assign specific brats; it just advertises good targets.
        publishExplorationGuidance();

        // Update self info.
        aliveIndices[kratIndex] = 1 - aliveIndices[kratIndex]; // flip to indicate alive
        sharedComms.writeAllyKratLoc(new AllyKratInfo(this.myLoc, 1 - aliveIndices[kratIndex]), kratIndex);
        sharedComms.commitWrite();

        updateIncomeModel();

        MapLocation ratBuiltLocation = null;
        if (shouldSpawnOneRat()) {
            for (MapLocation relLoc : relativeBuildLocs) {
                MapLocation buildLoc = myLoc.translate(relLoc.x, relLoc.y);
                if (rc.canBuildRat(buildLoc)) {
                    ratBuiltLocation = buildLoc;
                    rc.buildRat(buildLoc); // ONLY ONE per turn
                    bratsWaitingForAssignment.add(rc.senseRobotAtLocation(ratBuiltLocation).getID());
                    break;
                }
            }
        }

        // Krat attack logic.
        runAttackLogic();

        
        //Krat escape logic.
        runEscapeAndDefensiveSpawningLogic();

        // Krat assignment logic.
        runAssignmentLogic();

    }

    public void runAssignmentLogic() throws GameActionException {
        Util.addToIndicatorString("BWFA Size: " + bratsWaitingForAssignment.size());
        int kcm = cheeseMineSectors.size();
        Util.addToIndicatorString("KCM: " + kcm);
        for(int i = 0; i < kcm; i++){
            int sectorId = cheeseMineSectors.pop_front();
            Util.addToIndicatorString("CMS " + i + ": " + Util.getSectorCenter(sectorId));
            cheeseMineSectors.add(sectorId);
        }
        if(bratsWaitingForAssignment.size() > 0){
            int bratToAssignId = bratsWaitingForAssignment.pop_front();
            BratAssignmentType modeToAssign = getBratModeToAssign();
            int sectorToAssign = (modeToAssign == BratAssignmentType.MINER) ? getCheeseMineSectorToAssign() : 0;
            Util.addToIndicatorString("Assigning mode " + modeToAssign + " to robot ID " + bratToAssignId + " with sector " + sectorToAssign);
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
                Util.addToIndicatorString("ATKC: " + bestTarget + ", C: " + extraCheeseToKill);
            } else {
                rc.attack(bestTarget);
                Util.addToIndicatorString("ATK: " + bestTarget);
            }
        }
    }

    public void runEscapeAndDefensiveSpawningLogic() throws GameActionException {
        RobotInfo[] nearbyEnemies = rc.senseNearbyRobots(-1, rc.getTeam().opponent());
        RobotInfo[] nearbyCats = rc.senseNearbyRobots(-1, Team.NEUTRAL);
        int danger_cat = 7, danger_rat = 1, num_threats = 0, agg_x = 0 , agg_y = 0;
        for(RobotInfo cat : nearbyCats){
            num_threats+=danger_cat;
            agg_x+=(cat.getLocation().x * danger_cat);
            agg_y+=(cat.getLocation().y * danger_cat);
        }
        for(RobotInfo enemy : nearbyEnemies){
            num_threats+=danger_rat;
            agg_x+=(enemy.getLocation().x * danger_rat);
            agg_y+=(enemy.getLocation().y * danger_rat);
        }
        Util.log("num threats is " + Integer.toString(num_threats));
        if(num_threats > 0){
            agg_x = (int) Math.round((double)(agg_x) / (double)num_threats); //fix rounding if it is an issue
            agg_y = (int) Math.round((double)(agg_y) / (double)num_threats); //fix rounding if it is an issue
            MapLocation oldLocation = rc.getLocation();
            MapLocation enemyCOM = new MapLocation(agg_x, agg_y);
            Direction choice = rc.getLocation().directionTo(enemyCOM).opposite();
            runtoward(choice);
            myLoc = rc.getLocation();
            //RobotInfo[] nearbyFriendlies = rc.senseNearbyRobots(GameConstants.RAT_KING_ATTACK_DISTANCE_SQUARED, rc.getTeam().opponent());
            Util.log("I want to spawn!");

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
            
        } else{
            //do other things
        }
    }

}
