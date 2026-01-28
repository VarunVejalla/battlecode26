package refactored_final3;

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

        System.out.println("Got new cheese mine status. Sector id: " + sectorId + ", Round mined: " + roundMined + ", Safe: " + safe + ", Buildable: " + buildable);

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

    // TODO: Don't build if another krat is also currently building.
    // TODO: Potentially save up for the build?
    // TODO: Brats should mine dirt if its blocking the cheese mine box.
    public static int getCheeseMineToBuildKrat() {
        // Threshold constraints.
        int MIN_ROUND_NUM = 100;
        int MIN_SAFE_DEPOSITS = 5;
        int MIN_SAFE_ROUNDS_IN_A_ROW = 50;
        int NUM_LEFTOVER_RATS = 3; // (num rats - 2 * num cheesemines) >= this value.
        int NUM_LEFTOVER_CHEESE = 100;

        // Check if we have already hit the krat limit.
        int numRatKings = 0;
        for(int i = 0; i < Constants.MAX_POSSIBLE_KRATS; i++) {
            if(krat.sharedComms.getAllyKratLoc(i) != null) {
                numRatKings += 1;
            }
        }
        
        if (numRatKings >= GameConstants.MAX_NUMBER_OF_RAT_KINGS || (krat.rc.getRoundNum() >= GameConstants.RAT_KING_CUTOFF_ROUND && numRatKings >= GameConstants.MAX_NUMBER_OF_RAT_KINGS_AFTER_CUTOFF)) {
            System.out.println("NRK: " + numRatKings);
            return -1;
        }

        // Don't build new krats too early, brats should spend time exploring.
        if(krat.rc.getRoundNum() < MIN_ROUND_NUM) {
            System.out.println("MRN: " + krat.rc.getRoundNum());
            return -1;
        }

        // Check if we should even build a krat now. Don't know if this is the best one to have.
        int currentRatCost = krat.rc.getCurrentRatCost();
        int numRatsLowerBound = (currentRatCost - GameConstants.BUILD_ROBOT_BASE_COST) * GameConstants.NUM_ROBOTS_FOR_COST_INCREASE / GameConstants.BUILD_ROBOT_COST_INCREASE;
        int numCheeseMines = krat.cheeseMineSectors.size();
        if (numRatsLowerBound - NUM_LEFTOVER_RATS < 2 * numCheeseMines) {
            System.out.println("Low rats: " + numRatsLowerBound + ", 2CM: " + (2 * numCheeseMines));
            return -1;
        }

        // Compute how much cheese it'll cost to build 7 brats. Make sure we have enough cheese (with some buffer) left over.
        int constructionCheeseCost = currentRatCost * 4 + (currentRatCost + GameConstants.BUILD_ROBOT_COST_INCREASE) * 4;
        if (krat.rc.getAllCheese() - constructionCheeseCost < NUM_LEFTOVER_CHEESE) {
            System.out.println("Construction cost: " + constructionCheeseCost + ", total cheese: " + krat.rc.getAllCheese());
            return -1;
        }

        // Build cheese mine at the farthest away cheese mine that we have control over.
        // Choose best sector by heuristic, larger is better.
        int bestHeuristic = 0;
        int bestBuildSectorId = -1;

        for(int i = 0; i < cheeseMineIdxString.length(); i++) {
            // Check if this cheese mine is eligible.
            CheeseMineInfo info = cheeseMineLastDeposit[i];
            if(!info.safe || !info.buildable) {
                System.out.println("NSB: " + info.sectorId + ", " + info.safe + ", " + info.buildable);
                continue;
            }

            // Check if its safe enough to build a krat here.
            if((info.lastDepositRound - info.earliestSafeDepositRound) < MIN_SAFE_ROUNDS_IN_A_ROW || info.numSafeDepositsInARow < MIN_SAFE_DEPOSITS) {
                System.out.println("NSE: " + info.sectorId + ", " + (info.lastDepositRound - info.earliestSafeDepositRound) + ", " + info.numSafeDepositsInARow);
                continue;
            }

            // Compute heuristic. We prefer cheese mines that are farther away from us.
            int heuristic = krat.rc.getLocation().distanceSquaredTo(MapManager.getSectorCheeseMineLoc(info.sectorId));
            if(heuristic >= bestHeuristic) {
                bestHeuristic = heuristic;
                bestBuildSectorId = info.sectorId;
            }
        }

        return bestBuildSectorId;
    }

    // Returns whether or not a build is in progress.
    public static boolean tick() throws GameActionException {
        if(cheeseMineBuildSector != -1) {
            System.out.println("Building krat at sector: " + cheeseMineBuildSector + ", " + numBratsSpawnedForBuilding + ", " + unassignedBrats.size());
            // Spawn an extra rat for buffer.
            if(numBratsSpawnedForBuilding >= 8 && unassignedBrats.size() == 0) {
                // Finished building krat.
                cheeseMineBuildSector = -1;
                numBratsSpawnedForBuilding = 0;
                unassignedBrats = new IntLinkedList();
                return false;
            }

            if(numBratsSpawnedForBuilding < 8) {
                System.out.println("Running build spawning logic");
                spawnLogic();
            }
            if(unassignedBrats.size() > 0) {
                System.out.println("Running build assignment logic");
                int bratToAssignId = unassignedBrats.pop_front();
                BratAssignmentType modeToAssign = BratAssignmentType.BUILDER;
                int sectorToAssign = cheeseMineBuildSector;
                krat.squeakingComms.sendAssignmentResponse(modeToAssign, sectorToAssign, bratToAssignId);
            }
        } else {
            cheeseMineBuildSector = getCheeseMineToBuildKrat();
            System.out.println("Should i build next round? " + cheeseMineBuildSector);
            if(cheeseMineBuildSector != -1) {
                numBratsSpawnedForBuilding = 0;
                unassignedBrats = new IntLinkedList();
            }
        }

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
