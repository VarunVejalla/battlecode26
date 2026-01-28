package refactored_final3;

import battlecode.common.GameActionException;
import battlecode.common.GameConstants;
import battlecode.common.MapLocation;
import final3.Constants;
import final3.IntLinkedList;
import final3.Krat;
import final3.MapManager;

class CheeseMineInfo {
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
        if(!this.safe) {
            earliestSafeDepositRound = round;
        }
        this.lastDepositRound = round;
        this.numSafeDepositsInARow += 1;
        this.safe = true;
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

        int charAt = cheeseMineIdxString.indexOf(sectorId);
        if (charAt == -1) {
            charAt = cheeseMineIdxString.length();
            cheeseMineIdxString += (char)(sectorId);
            cheeseMineLastDeposit[charAt] = new CheeseMineInfo(sectorId, roundMined, safe, buildable);
        }

        if (safe) {
            cheeseMineLastDeposit[charAt].addSafeDeposit(roundMined);
        } else {
            cheeseMineLastDeposit[charAt].markUnsafe(roundMined);
        }
    }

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
            return -1;
        }

        // Don't build new krats too early, brats should spend time exploring.
        if(krat.rc.getRoundNum() < MIN_ROUND_NUM) {
            return -1;
        }

        // Check if we should even build a krat now.
        int currentRatCost = krat.rc.getCurrentRatCost();
        int numRatsLowerBound = (currentRatCost - GameConstants.BUILD_ROBOT_BASE_COST) * GameConstants.NUM_ROBOTS_FOR_COST_INCREASE / GameConstants.BUILD_ROBOT_COST_INCREASE;
        int numCheeseMines = krat.cheeseMineSectors.size();
        if (numRatsLowerBound - NUM_LEFTOVER_RATS < 2 * numCheeseMines) {
            return -1;
        }

        // Compute how much cheese it'll cost to build 7 brats. Make sure we have enough cheese (with some buffer) left over.
        int constructionCheeseCost = currentRatCost * 4 + (currentRatCost + GameConstants.BUILD_ROBOT_COST_INCREASE) * 4;
        if (krat.rc.getAllCheese() - constructionCheeseCost < NUM_LEFTOVER_CHEESE) {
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
                continue;
            }

            // Check if its safe enough to build a krat here.
            if((info.lastDepositRound - info.earliestSafeDepositRound) < MIN_SAFE_ROUNDS_IN_A_ROW || info.numSafeDepositsInARow < MIN_SAFE_DEPOSITS) {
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
    public static boolean tick() {
        if(cheeseMineBuildSector != -1) {
            // Spawn an extra rat for buffer.
            if(numBratsSpawnedForBuilding >= 8 && unassignedBrats.size() == 0) {
                // Finished building krat.
                cheeseMineBuildSector = -1;
                numBratsSpawnedForBuilding = -1;
                return false;
            }

            if(numBratsSpawnedForBuilding < 8) {
                spawnLogic();
            }
            if(unassignedBrats.size() > 0) {
                assignLogic();
            }
            krat.runSpawningLogic();
        } else {
            cheeseMineBuildSector = getCheeseMineToBuildKrat();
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
            unassignedBrats.add(krat.rc.senseRobotAtLocation(bestBuildLoc).getID());
        }
    }

}

    // Squeak mine status when depositing
    public void sendMineStatus(int sectorId, int roundMined, boolean safe, boolean buildable) throws GameActionException {
        int safeBit = safe ? 1 : 0;
        int buildableBit = buildable ? 1 : 0;
        int[] messageData = {
            MINE_STATUS_MESSAGE_TYPE,
            sectorId,
            roundMined,
            safeBit,
            buildableBit
        };
        int[] messageBitCounts = {
            MESSAGE_TYPE_NUM_BITS,
            SECTOR_ID_NUM_BITS,
            ROUND_NUM_NUM_BITS,
            1,
            1,
        };

        int message = constructMessage(messageData, messageBitCounts);
        squeakEncoded(message);
    }

    public int[] processCheeseMineStatus(int message) {
        int sectorId = extractMessage(message, MESSAGE_TYPE_NUM_BITS, SECTOR_ID_NUM_BITS);
        int roundMined = extractMessage(message, MESSAGE_TYPE_NUM_BITS + SECTOR_ID_NUM_BITS, ROUND_NUM_NUM_BITS);
        int safeBit = extractMessage(message, MESSAGE_TYPE_NUM_BITS + SECTOR_ID_NUM_BITS + ROUND_NUM_NUM_BITS, 1);
        int buildableBit = extractMessage(message, MESSAGE_TYPE_NUM_BITS + SECTOR_ID_NUM_BITS + ROUND_NUM_NUM_BITS + 1, 1);
        boolean safe = safeBit == 1;
        boolean buildable = buildableBit == 1;

        return new int[] {sectorId, roundMined, safe ? 1 : 0, buildable ? 1 : 0};
    }
