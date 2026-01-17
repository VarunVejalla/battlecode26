package combo5;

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

    boolean didInitRound2 = false;

    // ---- cheese-mine sector tracking ----
    boolean[] knownCheeseMineSector; // size = numSectors
    int cheeseMineCount = 0;
    long cheeseMineSumX = 0;
    long cheeseMineSumY = 0;
    MapLocation cheeseMineCOM = null;
    MapLocation closestCheeseMine;

    // --- income tracking ---
    int lastGlobalCheese = 2500;
    double incomeEwma = 0.0;
    int lowIncomeStreak = 0;

    static final double EWMA_ALPHA = 0.25;
    static final int LOW_STREAK_LIMIT = 6;

    // Reserve policy: only spawn if you can still afford 7 rats after the spawn
    static final int RESERVE_RATS = 5;

    // Bootstrap: ignore income gating early when you start with 2500
    static final int EARLY_ROUNDS = 25;
    static final int EARLY_BANK_THRESHOLD = 1000;

    // Define “low income”
    static final double LOW_INCOME_FRACTION = 0.15; // 15% of rat cost per round
    MapLocation mySpawn;
    boolean wroteEnemyKratFromSymmetry = false;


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
        

        if (rc.getRoundNum() == 1) {
            MapInfo[] nearLocInfos = rc.senseNearbyMapInfos();
            updateLocalMap(nearLocInfos);
            testSymmetries(nearLocInfos);
        }

    }

    private void initRound2() throws GameActionException {
        if (didInitRound2) return;
        if (rc.getRoundNum() < 2) return;

        // whatever else you init here...
        knownCheeseMineSector = new boolean[numSectors];

        didInitRound2 = true;
    }



    public void onCheeseMineSectorDiscovered(int sectorId) throws GameActionException {
        if (sectorId < 0 || sectorId >= numSectors) return;
        if (knownCheeseMineSector[sectorId]) return; // already counted

        knownCheeseMineSector[sectorId] = true;

        // Get a representative location for that sector (center is best)
        MapLocation c = Util.getSectorCenter(sectorId);
        if (c == null) return;

        cheeseMineCount++;
        cheeseMineSumX += c.x;
        cheeseMineSumY += c.y;

        cheeseMineCOM = new MapLocation(
            (int)Math.round((double)cheeseMineSumX / cheeseMineCount),
            (int)Math.round((double)cheeseMineSumY / cheeseMineCount)
        );

        if (closestCheeseMine == null ||
            rc.getLocation().distanceSquaredTo(c) < rc.getLocation().distanceSquaredTo(closestCheeseMine)) {
            closestCheeseMine = c;
        }

        Util.addToIndicatorString("CHEESE_CLOSEST=" + closestCheeseMine);
        Util.addToIndicatorString("CHEESE_COM=" + cheeseMineCOM);
    }


    public void updateLocalMap(MapInfo[] nearLocInfos) {
        for (MapInfo mi : nearLocInfos) {
            // TODO: idk what the last arg should be
            localMapInfos[Util.getMapLocationAsInt(mi.getMapLocation())] = new LocalMapInfo(mi,Util.mapInfo2detailedInt(mi),0); 
        }
        
    }

    // only runs in the very first round
    public void testSymmetries(MapInfo[] nearLocInfos) {
        // // System.out.print("Bytecode before testing: " + Clock.getBytecodesLeft());
        // for each pair of symmetric locations that are both within vision radius, check whether they make sense together. there couldn't be any dirt change before us
        // if the map info type is not the same, invalid symmetry
        MapLocation loc,symLoc;
        SymmetryType sym;
        LocalMapInfo symMapInfo;
        
        int feature,symFeature;
        for (MapInfo mi : nearLocInfos) {
            loc = mi.getMapLocation();
            int mapIdx = Util.getMapLocationAsInt(loc);
            feature = localMapInfos[mapIdx].symInfo;

            for(int i = 0; i < possibleSymmetries.length; i++) {
                sym = possibleSymmetries[i];
                if (sym == null) continue;

                symLoc = Util.applySymmetry(loc, sym);
                symMapInfo = localMapInfos[Util.getMapLocationAsInt(symLoc)];
                if(symMapInfo == null) {
                    continue;
                }
                symFeature = symMapInfo.symInfo;

                if (feature != symFeature) {
                    // System.out.println("GOT UPDATED SYMMETRY INFO: " + sym.toString() + " is invalid!");
                    possibleSymmetries[i] = null;
                }
            }
        }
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
    
    // private getClosestCheeseMine(){

    // }

    // private moveTowardsCheeseMine(){

    // }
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
        } else if(rc.canMove(choice.rotateRight().rotateRight())){
            rc.move(choice.rotateRight().rotateRight());
        } else if(rc.canMove(choice.rotateLeft().rotateLeft())){
            rc.move(choice.rotateLeft().rotateLeft());
        } else if(rc.canMove(choice.rotateRight().rotateRight().rotateRight())){
            rc.move(choice.rotateRight().rotateRight().rotateRight());
        } else if(rc.canMove(choice.rotateLeft().rotateLeft().rotateLeft())){
            rc.move(choice.rotateLeft().rotateLeft().rotateLeft());
        } else if(rc.canMove(choice.opposite())){
            rc.move(choice.opposite());
        }
    }
    
    public void run() throws GameActionException {
        super.run();
        if (rc.getRoundNum() == 2) {
            initRound2();
        }

        sharedComms.updateBuffer();      // pull shared array into buffer
        sharedComms.updateSymmetryInfo(); // optional, but keeps possibleSymmetries consistent with buffer

        tryPanic();

        ///// COMMS FUNCTIONS /////
         
        // Update symmetry info.
        // TODO: Filter out squeaks from opposing team.
        Message[] incomingSqueaks = rc.readSqueaks(rc.getRoundNum() - 1);
        for (Message msg : incomingSqueaks) {
            squeakingComms.processSqueak(msg.getBytes());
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

        // Update self info.
        aliveIndices[kratIndex] = 1 - aliveIndices[kratIndex]; // flip to indicate alive
        sharedComms.writeAllyKratLoc(new AllyKratInfo(this.myLoc, 1 - aliveIndices[kratIndex]), kratIndex);
        sharedComms.commitWrite();

        updateIncomeModel();

        if (shouldSpawnOneRat()) {
            for (MapLocation relLoc : relativeBuildLocs) {
                MapLocation buildLoc = myLoc.translate(relLoc.x, relLoc.y);
                if (rc.canBuildRat(buildLoc)) {
                    rc.buildRat(buildLoc); // ONLY ONE per turn
                    Util.addToIndicatorString("SPAWN1 @" + buildLoc);
                    break;
                }
            }
        } else {
            Util.addToIndicatorString("NO-SPAWN");
        }


        // Krat attack logic.
        RobotInfo[] nearbyEnemies = rc.senseNearbyRobots(GameConstants.RAT_KING_ATTACK_DISTANCE_SQUARED, rc.getTeam().opponent());
        Util.addToIndicatorString("NE: " + nearbyEnemies.length);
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

        
        //Krat escape logic.
        nearbyEnemies = rc.senseNearbyRobots(-1, rc.getTeam().opponent());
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
            Direction choice = rc.getLocation().directionTo(new MapLocation(agg_x, agg_y)).opposite();
            runtoward(choice);
            //RobotInfo[] nearbyFriendlies = rc.senseNearbyRobots(GameConstants.RAT_KING_ATTACK_DISTANCE_SQUARED, rc.getTeam().opponent());
            Util.log("I want to spawn!");
            Direction chosen_opposite = rc.getLocation().directionTo(oldLocation);
            MapLocation chosen_spawn = oldLocation.add(chosen_opposite);
            if(rc.canBuildRat(chosen_spawn)){
                rc.buildRat(chosen_spawn);
            }
        } else{
            if (didInitRound2 && rc.isMovementReady()) {

                // Optional: refresh closest mine sometimes (or every turn if you want)

                if (closestCheeseMine != null) {
                    int d = rc.getLocation().distanceSquaredTo(closestCheeseMine);

                    // If far, path to it
                    if (d > 2) {
                        nav.goTo(closestCheeseMine, NavigationMode.BUGNAV);
                        Util.addToIndicatorString("GO_CHEESE_CLOSEST");
                    } else {
                        // If you're basically there, "stay there" (camp)
                        // Option A: do nothing (true camping)
                        Util.addToIndicatorString("CAMP_CHEESE");

                        // Option B: small circle to dodge/unstick while staying near
                        // nav.circle(closestCheeseMine, 0, 1);
                    }
                }
            }

        }
    }

}
