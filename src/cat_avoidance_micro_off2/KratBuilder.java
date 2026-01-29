package cat_avoidance_micro_off2;

import battlecode.common.*;

class CheeseMineInfo {
    static final int ROUNDS_FOR_SAFE_RESET = 200;

    int sectorId;
    int lastDepositRound;
    int earliestSafeDepositRound;
    int numSafeDepositsInARow;
    boolean safe;
    boolean buildable;

    public CheeseMineInfo(int sectorId, int lastDepositRound, boolean safe, boolean buildable) {
        this.sectorId = sectorId;
        this.lastDepositRound = lastDepositRound;
        this.earliestSafeDepositRound = lastDepositRound;
        this.safe = safe;
        this.buildable = buildable;
        this.numSafeDepositsInARow = safe ? 1 : 0;
    }


    public void addSafeDeposit(int round) {
        if(round - this.lastDepositRound > ROUNDS_FOR_SAFE_RESET) {
            this.numSafeDepositsInARow = 1;
            this.earliestSafeDepositRound = round;
        } else {
            if(!this.safe) {
                earliestSafeDepositRound = round;
            }
            this.numSafeDepositsInARow += 1;
        }

        this.safe = true;
        this.lastDepositRound = round;
    }

    public void markUnsafe(int round) {
        this.lastDepositRound = round;
        this.safe = false;
        this.numSafeDepositsInARow = 0;
        this.earliestSafeDepositRound = -1;
    }
}

public class KratBuilder {
    
    public static Krat krat;
    public static String cheeseMineIdxString = "";
    public static CheeseMineInfo[] cheeseMineLastDeposit;
    public static int currentKratConstructionIdx = -1;
    public static int cheeseMineBuildSector = -1;
    public static int numBratsSpawnedForBuilding = -1;
    public static IntLinkedList unassignedBrats;
    public static int buildStartRoundNum = -1000;

    public static void init(Krat k) {
        krat = k;
        cheeseMineIdxString = "";
        cheeseMineLastDeposit = new CheeseMineInfo[krat.numSectors];
        unassignedBrats = new IntLinkedList();
    }

    public static void processIncomingCheeseMineStatus(int message) {
        int[] statusInfo = krat.squeakingComms.processCheeseMineStatus(message);
        int sectorId = statusInfo[0];
        int roundMined = statusInfo[1];
        boolean safe = statusInfo[2] == 1;
        boolean buildable = statusInfo[3] == 1;

        // System.out.println("Got new cheese mine status. Sector id: " + sectorId + ", Round mined: " + roundMined + ", Safe: " + safe + ", Buildable: " + buildable);

        int charAt = cheeseMineIdxString.indexOf(sectorId);
        if (charAt == -1) {
            charAt = cheeseMineIdxString.length();
            cheeseMineIdxString += (char)(sectorId);
            cheeseMineLastDeposit[charAt] = new CheeseMineInfo(sectorId, roundMined, safe, buildable);
        }

        cheeseMineLastDeposit[charAt].buildable |= buildable;

        if (safe) {
            cheeseMineLastDeposit[charAt].addSafeDeposit(roundMined);
        } else {
            cheeseMineLastDeposit[charAt].markUnsafe(roundMined);
        }
    }

    // TODO: Verify that getNearestKrat and checking if allied krats died logic is working.
    // TODO: Update writing info for having multiple krats.
    // TODO: Brats should abandon build if they were there for X number of rounds and krat isn't built yet.
    // TODO: Check if income is healthy and will be able to support the new krat after building as a criteria.
    // TODO: Don't build at the same location that another krat is building to (need to comm this info), or at the same time another krat is building.
    // TODO: Don't try building at a location you've already tried building at? Prolly indicates that this location is unsafe? Or maybe this can just be added to the heuristic.
    // TODO: Check if about to die (prioritize building krat if we're about to die or are at low health and we're the only krat, maybe reduce some of the other thresholds if so).
    // TODO: Potentially save up for the build?
    // TODO: Don't run away from enemies / cats that are behind a wall (floodfill yay!).
    // TODO: Check if the cheese is reachable while mining (floodfill yay!).
    // TODO: Bytecode optimizations
    // TODO: Publish mine safety squeaks to shared comms so other krats are updated as well.
    // TODO: Alternative comming of build strategy, i.e. via shared comms.
    public static int getCheeseMineToBuildKrat() {
        // Threshold constraints.
        int MIN_ROUND_NUM = 100;
        int MIN_SAFE_DEPOSITS = 5;
        int MIN_SAFE_ROUNDS_IN_A_ROW = 50;
        int NUM_LEFTOVER_RATS = 3; // (num rats - 2 * num cheesemines) >= this value.
        int NUM_LEFTOVER_CHEESE = 100;
        int MIN_KRAT_SEPARATION_DISTANCE_SQUARED = 5*5;
        int MIN_WAIT_TIME_BETWEEN_BUILDS = 100;

        // Check if we have already hit the krat limit.        
        if (krat.numRatKings >= Util.getMaxNumRatKings()) {
            // System.out.println("NRK: " + krat.numRatKings);
            return -1;
        }

        // Don't build new krats too early, brats should spend time exploring.
        if(krat.rc.getRoundNum() < MIN_ROUND_NUM) {
            // System.out.println("MRN: " + krat.rc.getRoundNum());
            return -1;
        }

        // Check if we should even build a krat now. Don't know if this is the best one to have.
        int currentRatCost = krat.rc.getCurrentRatCost();
        int numRatsLowerBound = (currentRatCost - GameConstants.BUILD_ROBOT_BASE_COST) * GameConstants.NUM_ROBOTS_FOR_COST_INCREASE / GameConstants.BUILD_ROBOT_COST_INCREASE;
        int numCheeseMines = krat.cheeseMineSectors.size();
        if (numRatsLowerBound - NUM_LEFTOVER_RATS < 2 * numCheeseMines) {
            // System.out.println("Low rats: " + numRatsLowerBound + ", 2CM: " + (2 * numCheeseMines));
            return -1;
        }

        // Compute how much cheese it'll cost to build 7 brats. Make sure we have enough cheese (with some buffer) left over.
        int constructionCheeseCost = currentRatCost * 4 + (currentRatCost + GameConstants.BUILD_ROBOT_COST_INCREASE) * 4 + GameConstants.RAT_KING_UPGRADE_CHEESE_COST;
        if (krat.rc.getAllCheese() - constructionCheeseCost < NUM_LEFTOVER_CHEESE) {
            // System.out.println("Construction cost: " + constructionCheeseCost + ", total cheese: " + krat.rc.getAllCheese());
            return -1;
        }

        // Check if we've waited long enough since the last build.
        if(buildStartRoundNum > 0 && krat.rc.getRoundNum() - buildStartRoundNum < MIN_WAIT_TIME_BETWEEN_BUILDS) {
            // System.out.println("Waiting between builds: " + (krat.rc.getRoundNum() - buildStartRoundNum));
            return -1;
        }

        // Build cheese mine at the farthest away cheese mine that we have control over.
        // Choose best sector by heuristic, larger is better.
        int bestHeuristic = 0;
        int bestBuildSectorId = -1;

        // Don't build too close to an existing king.
        int closestCheesemineSectorId = MapManager.getSectorIdFromLocation(krat.closestCheeseMine);
        String debugString = "";

        for(int i = 0; i < cheeseMineIdxString.length(); i++) {
            // Check if this cheese mine is eligible.
            CheeseMineInfo info = cheeseMineLastDeposit[i];
            if(info.sectorId == closestCheesemineSectorId) {
                debugString += "My sector: " + info.sectorId + "; ";
                continue;
            }

            if(!info.safe || !info.buildable) {
                debugString += "Unsafe / unbuildable: " + info.sectorId + ", " + info.safe + ", " + info.buildable;
                continue;
            }

            // Check if its safe enough to build a krat here.
            if((info.lastDepositRound - info.earliestSafeDepositRound) < MIN_SAFE_ROUNDS_IN_A_ROW || info.numSafeDepositsInARow < MIN_SAFE_DEPOSITS) {
                debugString += "Not safe long enough: " + info.sectorId + ", " + (info.lastDepositRound - info.earliestSafeDepositRound) + ", " + info.numSafeDepositsInARow;
                continue;
            }

            // Compute heuristic. We prefer cheese mines that are farther away from the closest king.
            int heuristic = Integer.MAX_VALUE;
            for(int j = 0; j < Constants.MAX_POSSIBLE_KRATS; j++) {
                AllyKratInfo kratInfo = krat.sharedComms.getAllyKratLoc(j);
                if(kratInfo != null) {
                    heuristic = Math.min(heuristic, kratInfo.location.distanceSquaredTo(MapManager.getSectorCheeseMineLoc(info.sectorId)));
                }
            }

            // Don't build too close to an existing king.
            if(heuristic < MIN_KRAT_SEPARATION_DISTANCE_SQUARED) {
                debugString += "Too close: " + info.sectorId + ", " + heuristic;
                continue;
            }

            if(heuristic >= bestHeuristic) {
                bestHeuristic = heuristic;
                bestBuildSectorId = info.sectorId;
            }
        }

        // System.out.println("Krat build debug: " + debugString);

        return bestBuildSectorId;
    }

    // Returns whether or not a build is in progress.
    public static boolean tick() throws GameActionException {
        if(cheeseMineBuildSector != -1) {
            // System.out.println("Building krat at sector: " + cheeseMineBuildSector + ", " + numBratsSpawnedForBuilding + ", " + unassignedBrats.size());
            // Spawn an extra rat for buffer.
            if(numBratsSpawnedForBuilding >= 8 && unassignedBrats.size() == 0) {
                // Finished building krat.
                cheeseMineBuildSector = -1;
                numBratsSpawnedForBuilding = 0;
                unassignedBrats = new IntLinkedList();
                buildStartRoundNum = krat.rc.getRoundNum();
                return false;
            }

            if(numBratsSpawnedForBuilding < 8) {
                spawnLogic();
            }
            if(unassignedBrats.size() > 0) {
                int bratToAssignId = unassignedBrats.pop_front();
                BratAssignmentType modeToAssign = BratAssignmentType.BUILDER;
                int sectorToAssign = cheeseMineBuildSector;
                krat.squeakingComms.sendAssignmentResponse(modeToAssign, sectorToAssign, bratToAssignId);
            }
        } else {
            cheeseMineBuildSector = getCheeseMineToBuildKrat();
            if(cheeseMineBuildSector != -1) {
                numBratsSpawnedForBuilding = 0;
                unassignedBrats = new IntLinkedList();
            }
        }

        Util.addToIndicatorString("Build sector: " + cheeseMineBuildSector);

        return cheeseMineBuildSector != -1;
    }

    public static void spawnLogic() throws GameActionException{
        MapLocation mineLoc = MapManager.getSectorCheeseMineLoc(cheeseMineBuildSector);
        MapLocation bestBuildLoc = null;
        int bestHeuristic = Integer.MAX_VALUE;
        MapLocation myLoc = krat.rc.getLocation();

        for (MapLocation relLoc : krat.relativeBuildLocs) {
            MapLocation buildLoc = myLoc.translate(relLoc.x, relLoc.y);
            if(krat.rc.canBuildRat(buildLoc)) {
                int heuristic = buildLoc.distanceSquaredTo(mineLoc);
                if(heuristic < bestHeuristic) {
                    bestHeuristic = heuristic;
                    bestBuildLoc = buildLoc;
                }
            }
        }

        if(bestBuildLoc != null) {
            krat.rc.buildRat(bestBuildLoc);
            numBratsSpawnedForBuilding += 1;
            unassignedBrats.add(krat.rc.senseRobotAtLocation(bestBuildLoc).getID());
        }
    }

}
