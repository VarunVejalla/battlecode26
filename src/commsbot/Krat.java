package commsbot;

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

    int kratIndex = -1;
    int[] aliveIndices = new int[Constants.MAX_POSSIBLE_KRATS];
    int[] kratIndicatorRepetitions = new int[Constants.MAX_POSSIBLE_KRATS];
    int prevRoundSectorInfoTab = -1;

    public Krat(RobotController rc) throws GameActionException{
        super(rc);
        for (int i = 0; i < Constants.MAX_POSSIBLE_KRATS; i++) {
            if (sharedComms.getAllyKratLoc(i) == null) {
                sharedComms.writeAllyKratLoc(new AllyKratInfo(this.myLoc, 1), i);
                kratIndex = i;
                break;
            }
        }
        if(kratIndex == -1){
            Util.logError("No available krat index!");
        }
    }

    public void run() throws GameActionException {
        super.run();

        /////////////////////////////
        ////// COMMS FUNCTIONS //////
        /////////////////////////////
         
        // Process any incoming squeaks.
        // TODO: Filter out squeaks from opposing team.
        // TODO: All brats should also run this code to update their internal infos.
        Message[] incomingSqueaks = rc.readSqueaks(rc.getRoundNum() - 1);
        for (Message msg : incomingSqueaks) {
            squeakingComms.processSqueak(msg.getBytes(), msg.getSenderID());
        }

        // Update sector and symmetry info to shared array.
        sharedComms.writeSymmetryInfo(possibleSymmetries);

        int currentSectorTab = sharedComms.getSectorTab();
        if(prevRoundSectorInfoTab != -1 && currentSectorTab == prevRoundSectorInfoTab) {
            currentSectorTab = (currentSectorTab + 1) % sharedComms.numSectorTabs();
        }
        sharedComms.writeSectorTab(currentSectorTab);
        sharedComms.writeMySectorInfoTab(currentSectorTab);
        prevRoundSectorInfoTab = currentSectorTab;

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
                System.out.println("Krat " + i + " is dead.");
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

        // Tally up number of unexplored sectors.

        int numUnexplored = 0;
        for(int i = 0; i < sectorStatusesBuffer.length; i++) {
            numUnexplored += Unrolled.getNumUnexplored(sectorStatusesBuffer[i]);
        }
        Util.addToIndicatorString("Num unexplored sectors: " + numUnexplored);

        //////////////////////////////
        ///// BUILDING FUNCTIONS /////
        //////////////////////////////

        Util.addToIndicatorString("GCC: " + rc.getGlobalCheese());
        MapLocation buildLoc;

        if(rc.getCurrentRatCost() * 3 < rc.getGlobalCheese()){
            for(MapLocation relLoc : relativeBuildLocs){
                buildLoc = myLoc.translate(relLoc.x, relLoc.y);
                if(rc.canBuildRat(buildLoc)){ // cheese economy is scarce
                    rc.buildRat(buildLoc);
                }
            }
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
