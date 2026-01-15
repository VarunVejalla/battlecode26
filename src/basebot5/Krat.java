package basebot5;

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

    boolean alive = true;
    int prevHealth = 500;
    int kratIndex = -1;
    int[] aliveIndices = new int[Constants.MAX_POSSIBLE_KRATS];
    int[] kratIndicatorRepetitions = new int[Constants.MAX_POSSIBLE_KRATS];

    public Krat(RobotController rc) throws GameActionException{
        super(rc);
        for (int i = 0; i < Constants.MAX_POSSIBLE_KRATS; i++) {
            if (comms.getAllyKratLoc(i) == null) {
                comms.writeAllyKratLoc(new AllyKratInfo(this.myLoc, 1), i);
                comms.commitWrite();
                kratIndex = i;
                break;
            }
        }
        if(kratIndex == -1){
            System.out.println("No available krat index!");
            Util.addToIndicatorString("NAKI");
            rc.resign(); // should never happen
        }
    }
    private void tryPanic(){
        int num = comms.numberKrats();
        int curHealth = rc.getHealth();
        int dhealth = prevHealth - curHealth;
        //Util.log("My health is " + Integer.toString(curHealth));
        //Util.log("Number of krats is " + Integer.toString(num));
        //Util.log("Dhealth is " + Integer.toString(dhealth));
        if(num == 1){
            if(comms.panicked() == 0){
                if(curHealth <= 100){
                    comms.panic();
                } else if(dhealth > 0){
                    int roundsToDeath = (curHealth + dhealth - 1) / (dhealth);
                    if(roundsToDeath < 10){
                        comms.panic();
                    }
                }
            } else{
                if(dhealth > 0){
                    int roundsToDeath = (curHealth + dhealth - 1) / (dhealth);
                    if(curHealth > 100 && roundsToDeath >=10){
                        comms.unpanic();
                    }
                } else{
                    if(curHealth > 100){
                        comms.unpanic();
                    }
                }
            }
        } else{
            comms.unpanic();
        }
        prevHealth = curHealth;
    }

    public void run() throws GameActionException {
        super.run();

        tryPanic();
        ///// COMMS FUNCTIONS /////
         
        // Update symmetry info.
        // TODO: Filter out squeaks from opposing team.
        Message[] incomingSqueaks = rc.readSqueaks(rc.getRoundNum() - 1);
        for (Message msg : incomingSqueaks) {
            comms.updateSymmetryInfo(msg.getBytes(), possibleSymmetries);
        }
        comms.writeSymmetryInfoSharedArray(possibleSymmetries);

        // Check for dead krats.
        String otherKratLocations = "";
        for(int i = 0; i < Constants.MAX_POSSIBLE_KRATS; i++) {
            if(i == kratIndex) continue; // skip self
            AllyKratInfo kratInfo = comms.getAllyKratLoc(i);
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
                comms.writeDeadAllyKrat(i);
                otherKratLocations += "Krat " + i + ": DEAD | ";
            }
        }

        Util.addToIndicatorString("AK: " + otherKratLocations);

        // Update self info.
        aliveIndices[kratIndex] = 1 - aliveIndices[kratIndex]; // flip to indicate alive
        comms.writeAllyKratLoc(new AllyKratInfo(this.myLoc, 1 - aliveIndices[kratIndex]), kratIndex);
        comms.commitWrite();

        // Building functions.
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
