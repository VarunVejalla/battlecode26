package pathfinding_test;
// package final3;

// import battlecode.common.*;

// public class BugnavSolo {
//     RobotController rc;
//     Robot robot;
//     boolean allowTurning = true;

//     static final int IMPASSABLE = 0;
//     static final int PASSABLE = 1;
//     static final int DIRT = 2;

//     BugnavSolo(Robot robot){
//         this.robot = robot;
//         this.rc = robot.rc;
//     }

//     Boolean rotateRight = null; //if I should rotate right or left
//     boolean rotateRightDecided = false;
//     Direction lastDirMoved = null;
//     Direction deadEndDir = null;
//     MapLocation lastObstacleFound = null; //latest obstacle I've found in my way

//     int minDistToTarget = Constants.INF; //minimum distance I've been to the enemy while going around an obstacle
//     MapLocation minLocationToTarget = null;
//     MapLocation prevTarget = null; //previous target

//     int[] moveArray;

//     final int MIN_DIST_RESET = 3;
//     MapLocation prevLoc;
//     MapLocation prevLocRotateRight;
//     MapLocation[] lastThreeLocs = new MapLocation[3];
//     int lastThreeLocsIndex = 0;
//     String stateString = "";

//     // TODO: Make this work with krats too.
//     void update(MapLocation target, Direction[] disallowed) throws GameActionException {
//         if (!rc.isMovementReady()) return;
//         moveArray = new int[9];

//         LocalMapInfo info;

//         for (Direction dir : Constants.directions){
//             MapLocation adjLoc = rc.getLocation().add(dir);

//             if(rc.canMove(dir)) {
//                 moveArray[dir.ordinal()] = PASSABLE;
//             } else if(!rc.onTheMap(adjLoc)) {
//                 moveArray[dir.ordinal()] = IMPASSABLE;
//             } else {
//                 int adjLocMapIdx = MapManager.getMapLocationAsInt(adjLoc);
//                 info = robot.localMapInfos.getLocalMapInfo(adjLocMapIdx);
//                 // Dirt is allowed, robots are allowed.
//                 if(info != null && info.mapInfo != null && info.mapInfo.isDirt()) {
//                     moveArray[dir.ordinal()] = DIRT;
//                 } else {
//                     moveArray[dir.ordinal()] = IMPASSABLE;
//                 }
//             }
//         }

//         moveArray[Direction.CENTER.ordinal()] = PASSABLE;

//         // TODO: Pass in the disallowedDirections into BFS.
//         for(Direction dir : disallowed){
//             moveArray[dir.ordinal()] = IMPASSABLE;
//         }
//     }

//     boolean canMove(Direction dir){
//         return moveArray[dir.ordinal()] == PASSABLE;
//     }

//     boolean canMoveDirt(Direction dir){
//         return moveArray[dir.ordinal()] != IMPASSABLE;
//     }

//     public void tryMove(Direction dir) throws GameActionException{
//         MapLocation adjLoc = rc.getLocation().add(dir);
//         if(rc.canRemoveDirt(adjLoc)) {
//             rc.removeDirt(adjLoc);
//         }

//         if(rc.canTurn() && rc.getDirection() != dir && allowTurning) {
//             rc.turn(dir);
//         }

//         if(rc.canRemoveDirt(adjLoc)) {
//             rc.removeDirt(adjLoc);
//         }

//         if(rc.getDirection() == dir && rc.canMoveForward()) {
//             prevLoc = rc.getLocation();
//             prevLocRotateRight = rc.getLocation();
//             lastThreeLocs[lastThreeLocsIndex] = prevLoc;
//             lastThreeLocsIndex = (lastThreeLocsIndex + 1) % 3;
//             rc.moveForward();
//         } else if (rc.canMove(dir)) {
//             prevLoc = rc.getLocation();
//             prevLocRotateRight = rc.getLocation();
//             lastThreeLocs[lastThreeLocsIndex] = prevLoc;
//             lastThreeLocsIndex = (lastThreeLocsIndex + 1) % 3;
//             rc.move(dir);
//         }
//     }

//     void resetObstacleAvoidance(){
//         lastObstacleFound = null;
//         rotateRight = null;
//         rotateRightDecided = false;
//         prevLoc = null;
//         Util.addToIndicatorString("reset obs!");
//     }

//     //clear some of the previous data
//     void resetPathfinding(){
//         Util.addToIndicatorString("reset!");
//         resetObstacleAvoidance();
//         prevLocRotateRight = null;
//         minDistToTarget = Constants.INF;
//         stateString = "";
//     }

//     boolean tryGreedyMove(boolean allowDirt) throws GameActionException {
//         Util.addToIndicatorString("Trying greedy: " + allowDirt);
//         int dist = rc.getLocation().distanceSquaredTo(prevTarget);
//         Direction dir = rc.getLocation().directionTo(prevTarget);
//         if (canMove(dir) || (allowDirt && canMoveDirt(dir))) {
//             tryMove(dir);
//             return true;
//         }

//         // Try movin left or right if it improves our distance to the goal.
//         Direction dir1 = dir.rotateRight(); Direction dir2 = dir.rotateLeft();
//         int dist1 = (canMove(dir1) || (allowDirt && canMoveDirt(dir1))) ? rc.getLocation().add(dir1).distanceSquaredTo(prevTarget) : Constants.INF;
//         int dist2 = (canMove(dir2) || (allowDirt && canMoveDirt(dir2))) ? rc.getLocation().add(dir2).distanceSquaredTo(prevTarget) : Constants.INF;

//         if (dist1 < dist && dist1 < dist2) {
//             tryMove(dir1);
//             return true;
//         }
//         else if (dist2 < dist && dist2 < dist1) {
//             tryMove(dir2);
//             return true;
//         }

//         return false;
//     }

//     public boolean goTo(MapLocation target, Direction[] disallowed) throws GameActionException {
//         // int startBytecode = Clock.getBytecodeNum();
//         //No target? ==> bye!
//         if (target == null) {
//             Util.logError("Why is target null??");
//             return false;
//         }

//         // different target? ==> previous data does not help!
//         if (prevTarget == null || prevTarget.distanceSquaredTo(target) >= MIN_DIST_RESET){
//             resetPathfinding();
//         }

//         // Update data
//         prevTarget = target;
//         update(target, disallowed);

//         // System.out.println("Bytecode 1: " + (Clock.getBytecodeNum() - startBytecode));
//         // startBytecode = Clock.getBytecodeNum();

//         int dist = rc.getLocation().distanceSquaredTo(target);
//         if (dist == 0){
//             return false;
//         }

//         // If you can go in the direction of the last obstacle, do so!

//         // If I'm at a minimum distance to the target, I'm free!
//         if (dist < minDistToTarget && (lastObstacleFound == null || dist < lastObstacleFound.distanceSquaredTo(target))){
//             resetObstacleAvoidance();
//             minDistToTarget = dist;
//             minLocationToTarget = rc.getLocation();
//         }

//         // System.out.println("Bytecode 2: " + (Clock.getBytecodeNum() - startBytecode));
//         // startBytecode = Clock.getBytecodeNum();

//         // Obstacle disappeared, sounds dope!
//         if(lastObstacleFound != null && rc.getLocation().equals(lastObstacleFound)) {
//             resetObstacleAvoidance();
//         }

//         // Try going directly to the target.
//         if (lastObstacleFound == null){
//             // Try moving forwards.
//             if(tryGreedyMove(false)) {
//                 Util.addToIndicatorString("Greedy move no dirt worked!");
//                 minDistToTarget = rc.getLocation().distanceSquaredTo(target);
//                 minLocationToTarget = rc.getLocation();
//                 return true;
//             }

//             if(tryGreedyMove(true)) {
//                 Util.addToIndicatorString("Greedy move with dirt worked!");
//                 minDistToTarget = rc.getLocation().distanceSquaredTo(target);
//                 minLocationToTarget = rc.getLocation();
//                 return true;
//             }

//             rotateRightDecided = false;
//             deadEndDir = null;
//             Util.addToIndicatorString("Settin to false!");
//             checkRotate(rc.getLocation().directionTo(prevTarget), true);
//         }

//         // if(!rotateRightDecided && lastDirMoved != null) {
//         //     decideRotation(lastDirMoved);
//         // }

//         // Util.addToIndicatorString("Rotate right decided: " + rotateRightDecided + ", deadEndDir: " + deadEndDir);

//         if(!rotateRightDecided && deadEndDir != null) {
//             checkRotate(deadEndDir, false);
//             if(rotateRightDecided) {
//                 Util.addToIndicatorString("Decided!!");
//                 Direction dir = rotateRight ? deadEndDir.rotateRight() : deadEndDir.rotateLeft();
//                 int i = 8;
//                 while (--i >= 0) {
//                     if (!canMoveDirt(rotateRight ? dir.rotateRight() : dir.rotateLeft())) dir = rotateRight ? dir.rotateRight() : dir.rotateLeft();
//                     else break;
//                 }

//                 lastObstacleFound = rc.getLocation().add(dir);
//                 Util.addToIndicatorString("RR: " + rotateRight);
//                 Util.addToIndicatorString("LOF: " + lastObstacleFound);
//                 deadEndDir = null;
//             }
//         }

//         // System.out.println("Bytecode 3: " + (Clock.getBytecodeNum() - startBytecode));
//         // startBytecode = Clock.getBytecodeNum();

//         // If there's an obstacle I try to go around it [until I'm free] instead of going to the target directly
//         Direction dirToObs = (lastObstacleFound == null) ? rc.getLocation().directionTo(prevTarget) : rc.getLocation().directionTo(lastObstacleFound);
//         if(lastObstacleFound != null && rc.onTheMap(lastObstacleFound)) rc.setIndicatorDot(lastObstacleFound, 0, 255, 0);

//         // I rotate clockwise or counterclockwise (depends on 'rotateRight'). If I try to go out of the map I change the orientation
//         // Note that we have to try at most 16 times since we can switch orientation in the middle of the loop. (It can be done more efficiently)
//         // There's two options here: either I try to go only on passable terrain, or I try to go on dirt too.
//         Direction dirtDir = null;
//         Boolean dirtRotateRight = null;
//         MapLocation dirtLastObstacleFound = null;
//         int i = 16;
//         Util.addToIndicatorString("rotateRight start: " + rotateRight + ", obs: " + lastObstacleFound);

//         // If we've alr been at this state, swap direction of rotateRight.
//         System.out.println("State string: " + stateString);
//         if(checkStateSeen(rc.getLocation(), lastObstacleFound, rotateRight) && !checkStateSeen(rc.getLocation(), lastObstacleFound, !rotateRight)) {
//             Util.addToIndicatorString("Switching dir!");
//             rotateRight = !rotateRight;
//         }

//         MapLocation lastObsFoundBeforeMove = lastObstacleFound;

//         while (i-- > 0) {
//             if (canMove(dirToObs)) {
//                 // Decide dirt vs. non-dirt path
//                 Util.addToIndicatorString("Can move in dir: " + dirToObs + ", dirtDir: " + dirtDir);
//                 Util.addToIndicatorString("rotateRight now: " + rotateRight + ", dirtRotateRight: " + dirtRotateRight);

//                 MapLocation newLoc = rc.getLocation().add(dirToObs);
//                 // if(dirtDir == null || newLoc.distanceSquaredTo(target) <= rc.getLocation().add(dirtDir).distanceSquaredTo(target)) {
//                 // if(dirtDir == null || newLoc.distanceSquaredTo(target) < rc.getLocation().distanceSquaredTo(target) || newLoc.distanceSquaredTo(target) < rc.getLocation().add(dirtDir).distanceSquaredTo(target)) {
//                 if(dirtDir == null || (newLoc.distanceSquaredTo(target) < rc.getLocation().distanceSquaredTo(target) && !newLoc.equals(prevLoc))) { // Don't go backwards!
//                     Util.addToIndicatorString("Chose pass dir: " + dirToObs);
//                     MapLocation locBeforeMove = rc.getLocation();
//                     tryMove(dirToObs);
//                     if(rc.getLocation() != locBeforeMove) {
//                         addState(locBeforeMove, lastObsFoundBeforeMove, rotateRight);
//                     }
//                     lastDirMoved = dirToObs;
//                     return true;
//                 } else {
//                     // MapLocation dirtLoc = rc.getLocation().add(dirtDir);
//                     // Util.addToIndicatorString("Target: " + target);
//                     // Util.addToIndicatorString("Locs: " + newLoc + ", " + dirtLoc);
//                     // Util.addToIndicatorString("Dists: " + newLoc.distanceSquaredTo(target) + ", " + dirtLoc.distanceSquaredTo(target));
//                     Util.addToIndicatorString("Chose dirt dir: " + dirtDir);
//                     MapLocation locBeforeMove = rc.getLocation();
//                     tryMove(dirtDir);
//                     if(rc.getLocation() != locBeforeMove) {
//                         addState(locBeforeMove, lastObsFoundBeforeMove, rotateRight);
//                     }
//                     lastDirMoved = dirtDir;
//                     rotateRight = dirtRotateRight;
//                     lastObstacleFound = dirtLastObstacleFound;
//                     Util.addToIndicatorString("Set rotate right: " + rotateRight);
//                     return true;
//                 }
//             } else if (canMoveDirt(dirToObs) && dirtDir == null) {
//                 dirtDir = dirToObs;
//                 dirtRotateRight = rotateRight;
//             }

//             // If newLoc is off the map, change rotation direction
//             MapLocation newLoc = rc.getLocation().add(dirToObs);
//             if (!rc.onTheMap(newLoc)) {
//                 rotateRight = !rotateRight;
//             }

//             // If I could not go in that direction and it was not outside of the map, then this is the latest obstacle found
//             else {
//                 lastObstacleFound = newLoc;
//                 if(dirtDir == null) {
//                     dirtLastObstacleFound = newLoc;
//                 }
//             }

//             dirToObs = rotateRight ? dirToObs.rotateRight() : dirToObs.rotateLeft();
//         }

//         // System.out.println("Bytecode 4: " + (Clock.getBytecodeNum() - startBytecode));
//         // startBytecode = Clock.getBytecodeNum();

//         return true;
//     }

//     // void decideRotation(Direction lastMovementDir) {
//     //     Direction dirLeft = lastMovementDir.rotateLeft();
//     //     Direction dirRight = lastMovementDir.rotateRight();
//     //     Util.addToIndicatorString("Deciding! " + dirLeft + ", " + dirRight);
//     //     if(canMoveDirt(dirLeft) && !canMoveDirt(dirRight)) {
//     //         Util.addToIndicatorString("A!");
//     //         rotateRight = false;
//     //         rotateRightDecided = true;
//     //     } else if (!canMoveDirt(dirLeft) && canMoveDirt(dirRight)) {
//     //         Util.addToIndicatorString("B!");
//     //         rotateRight = true;
//     //         rotateRightDecided = true;
//     //     } else if(canMoveDirt(dirLeft) && canMoveDirt(dirRight)) {
//     //         Util.addToIndicatorString("C!");
//     //         // Both are possible, choose based on distance to target.
//     //         MapLocation locLeft = rc.getLocation().add(dirLeft);
//     //         MapLocation locRight = rc.getLocation().add(dirRight);
//     //         Util.addToIndicatorString("Loc left: " + locLeft + ", " + locRight);
//     //         int distLeft = locLeft.distanceSquaredTo(prevTarget), distRight = locRight.distanceSquaredTo(prevTarget);
//     //         Util.addToIndicatorString("Dist left: " + distLeft + ", " + distRight);
//     //         boolean prevRotateRight = rotateRight;
//     //         if (distRight < distLeft) rotateRight = true;
//     //         else rotateRight = false;
//     //         // Swap obstacle that we're following based on what we just set rotate right to.
//     //         rotateRightDecided = true;
//     //     }
//     // }

//     void checkRotate(Direction targetDir, boolean allowFirst) throws GameActionException {
//         Direction dirLeft = targetDir;
//         Direction dirRight = targetDir;
//         if(!allowFirst) {
//             dirLeft = dirLeft.rotateLeft();
//             dirRight = dirRight.rotateRight();
//         }
//         int i = 8;
//         while (--i >= 0) {
//             if (!canMoveDirt(dirLeft)) dirLeft = dirLeft.rotateLeft();
//             else break;
//         }
//         i = 8;
//         while (--i >= 0){
//             if (!canMoveDirt(dirRight)) dirRight = dirRight.rotateRight();
//             else break;
//         }

//         // Disincentivize going backwards.
//         MapLocation locLeft = rc.getLocation().add(dirLeft);
//         MapLocation locRight = rc.getLocation().add(dirRight);
//         // boolean leftInLastThree = (locLeft.equals(lastThreeLocs[0]) || locLeft.equals(lastThreeLocs[1]) || locLeft.equals(lastThreeLocs[2]));
//         // boolean rightInLastThree = (locRight.equals(lastThreeLocs[0]) || locRight.equals(lastThreeLocs[1]) || locRight.equals(lastThreeLocs[2]));
//         // Util.addToIndicatorString("LLoc: " + locLeft + ", RLoc: " + locRight + ", " + lastThreeLocs[0] + ", " + lastThreeLocs[1] + ", " + lastThreeLocs[2]);
//         // Util.addToIndicatorString("LI3: " + leftInLastThree + ", RI3: " + rightInLastThree);
//         // if(leftInLastThree && !rightInLastThree) {
//         //     rotateRight = true;
//         //     return;
//         // } else if (rightInLastThree && !leftInLastThree) {
//         //     rotateRight = false;
//         //     return;
//         // }

//         // int distLeft = locLeft.distanceSquaredTo(prevTarget), distRight = locRight.distanceSquaredTo(prevTarget);
//         // if (distRight < distLeft) rotateRight = true;
//         // else rotateRight = false;

//         // Avoid going backwards during wall following.
//         // Util.addToIndicatorString("Dir left: " + dirLeft + ", dir right: " + dirRight);
//         if(prevLocRotateRight != null && allowFirst) {
//             int distLeft = locLeft.distanceSquaredTo(prevLocRotateRight), distRight = locRight.distanceSquaredTo(prevLocRotateRight);
//             rotateRightDecided = dirLeft != dirRight;
//             if(!rotateRightDecided) {
//                 deadEndDir = targetDir;
//             }
//             if (distRight < distLeft) rotateRight = false;
//             else rotateRight = true;
//         } else {
//             // int distLeft = locLeft.distanceSquaredTo(prevLoc), distRight = locRight.distanceSquaredTo(prevLoc);
//             int distLeft = locLeft.distanceSquaredTo(prevTarget), distRight = locRight.distanceSquaredTo(prevTarget);
//             rotateRightDecided = dirLeft != dirRight;
//             if(!rotateRightDecided) {
//                 deadEndDir = targetDir;
//             }
//             if (distRight < distLeft) rotateRight = true;
//             else rotateRight = false;
//         }

//     }

//     boolean checkStateSeen(MapLocation loc, MapLocation obs, Boolean rr){
//         return stateString.contains(loc.x + "," + loc.y + "," + obs + "," + rr);
//     }

//     void addState(MapLocation loc, MapLocation obs, Boolean rr){
//         stateString += loc.x + "," + loc.y + "," + obs + "," + rr + ";";
//     }

// }
