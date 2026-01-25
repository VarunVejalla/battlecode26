package miner_macro_1;
// import battlecode.common.*;

// public class MinerStuff {

//     RobotController rc;
//     Brat brat;
//     int[] lastDepositFrom;
//     int defaultLastDepositFrom;

//     public MinerStuff(RobotController rc, Brat brat){
//         this.rc = rc;
//         this.brat = brat;
//         this.lastDepositFrom = new int[brat.numSectors];
//         defaultLastDepositFrom = rc.getRoundNum();
//     }

//     private int detourScore(MapLocation targetLocation, MapLocation mine){ //maybe make it return zero if we want to be just finding any cheese mine and have no target
//         // int straight = Util.minMovesToReach(brat.myLoc, targetLocation);
//         // int detoured = Util.minMovesToReach(brat.myLoc, mine) + Util.minMovesToReach(mine, targetLocation);

//         int straight = (int)Math.sqrt(brat.myLoc.distanceSquaredTo(targetLocation));
//         int detoured = (int)Math.sqrt(brat.myLoc.distanceSquaredTo(mine)) + (int)Math.sqrt(mine.distanceSquaredTo(targetLocation));

//         return straight - detoured; //maybe normalize this by dividing by straight?
//     }

//     private double mineHeuristic(MapLocation targetLocation, int sectorId){
//         int rounds_since_deposit = rc.getRoundNum() - brat.lastDepositFrom[sectorId];
//         int detour_score = detourScore(targetLocation, Util.getSectorCheeseMineLoc(sectorId));
//         double heuristic = (double)rounds_since_deposit * Constants.MINER_HEURISTIC_ALPHA + (double)detour_score * Constants.MINER_HEURISTIC_BETA;
//         return heuristic;
//     }

//     private void adjustProbConstant(){
//         //adjust the constant ever round based on whatever criteria you want
//     }

//     private double heuristicToProb(double h){ //atm arbitrary, unmotivated formula
//         double p = 1.0 / (1.0 + Math.exp(-(h + probConstant)));
//         return p;
//     }

//     public MapLocation chooseCheeseMine(MapLocation targetLocation){
//         int cand_id = -1;
//         double best = -1e10;

//         for(int sectorId = 0; sectorId < brat.ignoringCheeseMines.length; sectorId++) {
//             if(Util.sectorIsMarkedCheeseMine(sectorId) && brat.shouldGoCheeseMine(sectorId)) {
//                 double heuristic = mineHeuristic(targetLocation, sectorId);
//                 if(heuristic > best){
//                     best = heuristic;
//                     cand_id =  sectorId;
//                 }
//             }
//         }

//         if(best == -1e10){
//             return null;
//         } else{
//             double p = heuristicToProb(best);
//             if(brat.rng.nextDouble() < p){
//                 return Util.getSectorCenter(cand_id);
//             } else{
//                 return null;
//             }
//         }
//     }


// }