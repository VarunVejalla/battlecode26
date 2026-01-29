package cat_avoidance_micro_off2;

import battlecode.common.*;

public class Util {
    static RobotController rc;
    static Robot robot;

    public static boolean isCardinalDirection(Direction dir) {
        return dir == Direction.NORTH || dir == Direction.EAST || dir == Direction.SOUTH || dir == Direction.WEST;
}

    public static int minMovesToReach(MapLocation a, MapLocation b) {
        int dx = a.x - b.x;
        int dy = a.y - b.y;
        return Math.max(Math.abs(dx), Math.abs(dy));
    }

    // TODO: Update this if we want to use turning for sensing specifically and not movement.
    public static boolean tryMove(Direction dir) throws GameActionException {
        boolean didSomething = false;
        if(rc.getDirection() != dir && rc.canTurn()){
            rc.turn(dir);
            didSomething = true;
        }
        if(rc.canMove(dir)) {
            rc.move(dir);
            robot.myLoc = rc.getLocation();
            didSomething = true;
        }
        return didSomething;
    }

    public static int mapInfo2int(MapInfo mi) { //just a helper for symmetry checking for now
        if (mi.hasCheeseMine()) return 1;
        else if (mi.isWall()) return 2;
        return 0;
    }

    public static MapLocation getRandomUnexploredCellInSector(int sectorId) {
        int seenStatus = robot.seenStatuses[sectorId];
        MapLocation[] unexploredCells = new MapLocation[Constants.SECTOR_WIDTH * Constants.SECTOR_HEIGHT];
        int numUnexplored = 0;
        for(int i = 0; i < Constants.SECTOR_WIDTH * Constants.SECTOR_HEIGHT; i++) {
            if((seenStatus & (1 << i)) == 0) {
                unexploredCells[numUnexplored] = MapManager.getSectorCell(sectorId, i);
                numUnexplored += 1;
            }

        }

        if(numUnexplored == 0) {
            return null;
        }

        return unexploredCells[robot.rng.nextInt(numUnexplored)];
    }


    public static MapLocation getUnexploredCellInSector(int sectorId, MapLocation currentTargetLoc) {
        int seenStatus = robot.seenStatuses[sectorId];
        
        // Navigate to the farthest away point among the unseen cells.
        int bestHeuristic = -1;
        MapLocation bestTargetLoc = null;
        for(int i = 0; i < Constants.SECTOR_WIDTH * Constants.SECTOR_HEIGHT; i++) {
            if((seenStatus & (1 << i)) == 0) {
                MapLocation cellLoc = MapManager.getSectorCell(sectorId, i);
                if(cellLoc.equals(currentTargetLoc)) {
                    return cellLoc;
                }
                int heuristic = rc.getLocation().distanceSquaredTo(cellLoc);
                if(heuristic > bestHeuristic) {
                    bestHeuristic = heuristic;
                    bestTargetLoc = cellLoc;
                }
            }
        }

        return bestTargetLoc;
    }

    public static void addToIndicatorString(String str) {
        robot.indicatorString += str + ";";
        // rc.setIndicatorString(robot.indicatorString);
    }

    public static <T> int getItemIndexInArray(T item, T[] array) {
        // helper method to get the index of an item in an array
        for (int i = 0; i < array.length; i++) {
            T arrayItem = array[i];
            if (arrayItem != null && arrayItem.equals(item)) {
                return i;
            }
        }
        return -1;
    }

    public static <T> boolean checkIfItemInArray(T item, T[] array) {
        return getItemIndexInArray(item, array) != -1;
    }

    public static void log(String str) {
        // if(rc.getType() == UnitType.RAT_KING) {
        //     // System.out.println(str);
        // }

        // if(rc.getID() == 10766) {
        //     // System.out.println(str);
        // }

        // System.out.println(str);
    }

    public static void logBytecode(String prefix) {
        // Util.log(prefix + ": " + Clock.getBytecodesLeft());
    }

    public static void logError(String str) {
        // // Util.log(str);
        // System.out.println(str);
        // rc.resign();
    }

    public static Direction[] closeDirections(Direction dir) {
        return new Direction[] {
                dir,
                dir.rotateLeft(),
                dir.rotateRight(),
                dir.rotateLeft().rotateLeft(),
                dir.rotateRight().rotateRight(),
                dir.rotateLeft().rotateLeft().rotateLeft(),
                dir.rotateRight().rotateRight().rotateRight(),
                dir.opposite()
        };
    }


    public static MapLocation[] getLocationsAdjacentToBoth(MapLocation loc, MapLocation loc2) {
        MapLocation[] results = new MapLocation[8];
        int idx = 0;
        for(Direction dir : Constants.directions) {
            MapLocation newLoc = loc.add(dir);
            if(newLoc.isAdjacentTo(loc2)) {
                results[idx] = newLoc;
                idx++;
            }
        }
        return results;
    }

    public static Direction dirToHit(MapLocation from, MapLocation target) {
        int dx = target.x - from.x;
        int dy = target.y - from.y;

        if (dx == 0 && dy == 0) return null;

        int sx = Integer.signum(dx);
        int sy = Integer.signum(dy);

        // aligned in one of the 8 directions?
        if (dx == 0) {
            return (dy > 0) ? Direction.NORTH : Direction.SOUTH;
        }
        if (dy == 0) {
            return (dx > 0) ? Direction.EAST : Direction.WEST;
        }
        if (Math.abs(dx) == Math.abs(dy)) {
            if (sx == 1 && sy == 1) return Direction.NORTHEAST;
            if (sx == -1 && sy == 1) return Direction.NORTHWEST;
            if (sx == 1 && sy == -1) return Direction.SOUTHEAST;
            if (sx == -1 && sy == -1) return Direction.SOUTHWEST;
        }

        return null;
    }

    public static boolean otherRatCanSensePos(RobotInfo other, MapLocation pos) {
        Direction od = other.getDirection();
        if (od == null || od == Direction.CENTER) return true; // conservative

        Direction toPos = other.getLocation().directionTo(pos);
        return (toPos == od) || (toPos == od.rotateLeft()) || (toPos == od.rotateRight());
    }

    public static boolean targetFacingAwayFromPos(RobotInfo other, MapLocation pos) {
        return !otherRatCanSensePos(other, pos);
    }


    public static int directionToInt(Direction d) {
        switch (d) {
            case NORTH: return 0;
            case NORTHEAST: return 1;
            case EAST: return 2;
            case SOUTHEAST: return 3;
            case SOUTH: return 4;
            case SOUTHWEST: return 5;
            case WEST: return 6;
            case NORTHWEST: return 7;
            default: return 0;
        }
    }

    public static Direction intToDirection(int x) {
        switch (x & 7) {
            case 0: return Direction.NORTH;
            case 1: return Direction.NORTHEAST;
            case 2: return Direction.EAST;
            case 3: return Direction.SOUTHEAST;
            case 4: return Direction.SOUTH;
            case 5: return Direction.SOUTHWEST;
            case 6: return Direction.WEST;
            case 7: return Direction.NORTHWEST;
            default: return Direction.NORTH;
        }
    }

    // If queryLocation is a krat, returns it, otherwise finds nearest krat.
    public static MapLocation findNearestKrat(MapLocation queryLocation) throws GameActionException {
        int minDist = 61;
        MapLocation bestLoc = null;
        for (int i = 0; i < Constants.MAX_POSSIBLE_KRATS; i++) {
            AllyKratInfo kratInfo = robot.sharedComms.getAllyKratLoc(i);
            if (kratInfo == null) continue;
            if(kratInfo.location.equals(queryLocation)) return kratInfo.location;
            int dist = minMovesToReach(rc.getLocation(), kratInfo.location);
            if (dist < minDist) {
                minDist = dist;
                bestLoc = kratInfo.location;
            }
        }
        // if (bestLoc == null) // rc.resign(); //shouldn't happen
        return bestLoc;
    }

    public static boolean kratNeedsCheese() {
        // can krat survive 1/4 of the remaining game as is
        return (rc.getGlobalCheese() < 2*robot.numRatKings*(2000-rc.getRoundNum())/4);
    }

    public static int getMaxNumRatKings() {
        return rc.getRoundNum() <= GameConstants.RAT_KING_CUTOFF_ROUND ? GameConstants.MAX_NUMBER_OF_RAT_KINGS : GameConstants.MAX_NUMBER_OF_RAT_KINGS_AFTER_CUTOFF;
    }

    public static Direction[] adjacentVisibleDirections(Direction dir) {
        // dir is the direction you are facing
        // first direction will be the facing direction. no guarantees about the other two
        switch (dir) {
            case NORTH: return new Direction[]{Direction.NORTH, Direction.NORTHEAST, Direction.NORTHWEST};
            case NORTHEAST: return new Direction[]{Direction.NORTHEAST, Direction.NORTH, Direction.EAST};
            case EAST: return new Direction[]{Direction.EAST, Direction.NORTHEAST, Direction.SOUTHEAST};
            case SOUTHEAST: return new Direction[]{Direction.SOUTHEAST, Direction.EAST, Direction.SOUTH};
            case SOUTH: return new Direction[]{Direction.SOUTH, Direction.SOUTHEAST, Direction.SOUTHWEST};
            case SOUTHWEST: return new Direction[]{Direction.SOUTHWEST, Direction.SOUTH, Direction.WEST};
            case WEST: return new Direction[]{Direction.WEST, Direction.SOUTHWEST, Direction.NORTHWEST};
            case NORTHWEST: return new Direction[]{Direction.NORTHWEST, Direction.NORTH, Direction.WEST};
            default: return null;
        }
    }



}
