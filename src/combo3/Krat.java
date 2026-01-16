package combo3;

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

    public void run() throws GameActionException {
        super.run();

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

        RobotInfo[] nearbyCats = rc.senseNearbyRobots(GameConstants.RAT_KING_ATTACK_DISTANCE_SQUARED, Team.NEUTRAL);
        RobotInfo[] nearbyEnemyBabyRats = rc.senseNearbyRobots(GameConstants.RAT_KING_ATTACK_DISTANCE_SQUARED, rc.getTeam().opponent());
        //to do - add indicator string
        if(nearbyCats.length > 0){
            MapLocation currentLocation = rc.getLocation();
            int minDist = Integer.MAX_VALUE;
            for(RobotInfo cat : nearbyCats){
                int tempDist = currentLocation.distanceSquaredTo(cat.location);
                if(tempDist < minDist){
                    minDist = tempDist;
                }
            }
            int maxMinMoveDist = -1;
            Direction bestDirection = null;
            for(Direction d : Direction.values()){
                if(d == Direction.CENTER) continue;
                if(rc.canMove(d)){
                    int minTempDist = Integer.MAX_VALUE;
                    MapLocation candLocation = rc.adjacentLocation(d);
                    for(RobotInfo cat : nearbyCats){
                        int tempDist = candLocation.distanceSquaredTo(cat.location);
                        if(tempDist < minTempDist){
                            minTempDist = tempDist;
                        }
                    }
                    if(minTempDist > maxMinMoveDist){
                        maxMinMoveDist = minTempDist;
                        bestDirection = d;
                    }
                }
            }
            if(maxMinMoveDist > minDist){
                rc.move(bestDirection);
            }
        }
    }

}
