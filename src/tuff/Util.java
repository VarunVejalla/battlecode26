package tuff;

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
        if(rc.getDirection() != dir){
            if(rc.canTurn()){
                rc.turn(dir);
                didSomething = true;
            }
        }
        if(rc.getDirection() == dir) {
            if(rc.canMoveForward()){
                rc.moveForward();
                robot.myLoc = rc.getLocation();
                didSomething = true;
            }
        }
        return didSomething;
    }

    public static int mapInfo2int(MapInfo mi) { //just a helper for symmetry checking for now
        if (mi.hasCheeseMine()) return 1;
        else if (mi.isWall()) return 2;
        return 0;
    }

    public static MapLocation projectLocationToEdge(MapLocation start, int dx, int dy) {
        // Calculate steps needed to reach each boundary
        int stepsToXEdge = (dx > 0) ? (robot.mapWidth - 1 - start.x) / dx : 
                        (dx < 0) ? -start.x / dx : Integer.MAX_VALUE;
        int stepsToYEdge = (dy > 0) ? (robot.mapHeight - 1 - start.y) / dy : 
                        (dy < 0) ? -start.y / dy : Integer.MAX_VALUE;
        
        // Take the minimum steps to reach any edge
        int steps = Math.min(stepsToXEdge, stepsToYEdge);
        return projectLocationToEdge(start, dx, dy, steps);
    }

    public static MapLocation projectLocationToEdge(MapLocation start, int dx, int dy, int steps) {
        // Calculate the last valid position
        int prevX = start.x + steps * dx;
        int prevY = start.y + steps * dy;
        int currX = prevX + dx;
        int currY = prevY + dy;

        if(currX < 0) {
            double percent = (double)prevX / (double)dx;
            currX = 0;
            currY = (int)(prevY + percent * dy);
        } else if(currX >= robot.mapWidth) {
            double percent = (double)(robot.mapWidth - 1 - prevX) / (double)dx;
            currX = robot.mapWidth - 1;
            currY = (int)(prevY + percent * dy);
        }
        
        if(currY < 0) {
            double percent = (double)prevY / (double)dy;
            currX = (int)(prevX + percent * dx);
            currY = 0;
        } else if(currY >= robot.mapHeight) {
            double percent = (double)(robot.mapHeight - 1 - prevY) / (double)dy;
            currX = (int)(prevX + percent * dx);
            currY = robot.mapHeight - 1;
        }

        return new MapLocation(currX, currY);
    }

    public static MapLocation getRandomUnexploredCellInSector(int sectorId) {
        int seenStatus = robot.seenStatuses[sectorId];
        MapLocation[] unexploredCells = new MapLocation[Constants.SECTOR_WIDTH * Constants.SECTOR_HEIGHT];
        int numUnexplored = 0;
        for(int i = 0; i < Constants.SECTOR_WIDTH * Constants.SECTOR_HEIGHT; i++) {
            if((seenStatus & (1 << i)) == 0) {
                unexploredCells[numUnexplored] = getSectorCell(sectorId, i);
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
                MapLocation cellLoc = getSectorCell(sectorId, i);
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

    public static boolean weHaveNewSymmetryInfo() throws GameActionException {
        return ((robot.possibleSymmetries[0] == null) && robot.sharedComms.getSymmetryPossible(0)) || 
               ((robot.possibleSymmetries[1] == null) && robot.sharedComms.getSymmetryPossible(1)) || 
               ((robot.possibleSymmetries[2] == null) && robot.sharedComms.getSymmetryPossible(2));
    }

    public static boolean sectorIsMarkedUnexplored(int sectorId) {
        return robot.sectorStatuses[sectorId] == 0;
    }

    public static boolean sectorIsMarkedCheeseMine(int sectorId) {
        return !sectorIsMarkedExplored(sectorId) && !sectorIsMarkedUnexplored(sectorId);
    }

    public static boolean sectorIsMarkedExplored(int sectorId) {
        return robot.sectorStatuses[sectorId] == SharedArrayComms.EXPLORED_MASKS[0];
    }

    public static void markSectorExplored(int sectorId) {
        robot.sectorStatuses[sectorId] = SharedArrayComms.EXPLORED_MASKS[0];
    }

    public static void markSectorCheeseMine(int sectorId, int locIdx) {
        robot.sectorStatuses[sectorId] = locIdx + 1;
    }

    public static int getSectorCheeseMineIdx(int sectorId) {
        return robot.sectorStatuses[sectorId] - 1;
    }

    public static MapLocation getSectorCheeseMineLoc(int sectorId) {
        int locIdx = getSectorCheeseMineIdx(sectorId);
        if(locIdx < 0 || locIdx >= 25) {
            return null;
        }
        return getSectorCell(sectorId, locIdx);
    }

    // NOTE: This may have to change if we change sector size.
    public static MapLocation getSectorCenter(int sector) {
        int sectorsPerRow = robot.mapWidth / Constants.SECTOR_WIDTH;
        int centerX = (sector % sectorsPerRow) * Constants.SECTOR_WIDTH + Constants.SECTOR_WIDTH / 2;
        int centerY = (sector / sectorsPerRow) * Constants.SECTOR_HEIGHT + Constants.SECTOR_HEIGHT / 2;
        return new MapLocation(centerX, centerY);
    }

    public static int getSectorIdFromLocation(MapLocation loc) {
        int sectorX = loc.x / Constants.SECTOR_WIDTH;
        int sectorY = loc.y / Constants.SECTOR_HEIGHT;
        int sectorsPerRow = robot.mapWidth / Constants.SECTOR_WIDTH;
        return sectorY * sectorsPerRow + sectorX;
    }

    // Sectors are 5x5 grids. Idxs are as follows:
    // 20 21 22 23 24
    // 15 16 17 18 19
    // 10 11 12 13 14
    // 05 06 07 08 09
    // 00 01 02 03 04
    public static int getSectorCellIndexFromLocation(MapLocation loc) {
        int sectorX = loc.x % Constants.SECTOR_WIDTH;
        int sectorY = loc.y % Constants.SECTOR_HEIGHT;
        return sectorY * Constants.SECTOR_WIDTH + sectorX;
    }

    public static MapLocation getSectorCell(int sectorId, int idx) {
        MapLocation center = getSectorCenter(sectorId);
        int dx = idx % Constants.SECTOR_WIDTH - 2;
        int dy = idx / Constants.SECTOR_WIDTH - 2;
        return center.translate(dx, dy);
    }

    public static int getMapLocationAsInt(MapLocation loc) {
        return loc.y * robot.mapWidth + loc.x;
    }

    public static MapLocation applySymmetry(MapLocation loc, SymmetryType type) {
        int width = rc.getMapWidth();
        int height = rc.getMapHeight();
        switch (type) {
            case HORIZONTAL:
                return new MapLocation(width - loc.x - 1, loc.y);
            case VERTICAL:
                return new MapLocation(loc.x, height - loc.y - 1);
            case ROTATIONAL:
                return new MapLocation(width - loc.x - 1, height - loc.y - 1);
        }
        return null;
    }

    public static MapLocation getRotationalReflection(MapLocation location) {
        double vx = rc.getMapWidth()/2.0 - location.x;
        double vy = rc.getMapHeight()/2.0 - location.y;

        double t = Double.MAX_VALUE;

        if (vx > 0) {
            t = Math.min(t, (rc.getMapWidth()-2-location.x)/vx);
        }
        if (vx < 0) {
            t = Math.min(t, (1-location.x)/vx);
        }
        if (vy > 0) {
            t = Math.min(t, (rc.getMapHeight()-2-location.y)/vy);
        }
        if (vy < 0) {
            t = Math.min(t, (1-location.y)/vy);
        }
        return new MapLocation((int)(location.x + vx * t), (int)(location.y + vy * t));
    }

    public static MapLocation getVerticalReflection(MapLocation current) {
        return new MapLocation(current.x, rc.getMapHeight()-1-current.y);
    }

    public static MapLocation getHorizontalReflection(MapLocation current) {
        return new MapLocation(rc.getMapWidth()-1-current.x, current.y);
    }

    public static void addToIndicatorString(String str) {
        robot.indicatorString += str + ";";
        rc.setIndicatorString(robot.indicatorString);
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

    public static MapLocation getRandomMapLocation() {
        return new MapLocation(robot.rng.nextInt(robot.mapWidth), robot.rng.nextInt(robot.mapHeight));
    }

    public static <T> boolean checkIfItemInArray(T item, T[] array) {
        return getItemIndexInArray(item, array) != -1;
    }

    public static void logArray(String name, int[] array) {
        // helper method to display array of ints to the logs
        String out = "";
        out += name + ": ";
        for (int i = 0; i < array.length; i++) {
            if (i == 0) { // first element
                out += "[" + array[i] + ", ";
            } else if (i == array.length - 1) { // last element
                out += array[i] + "]";
            } else { // other elements
                out += array[i] + ", ";
            }
        }
        Util.log(out);
    }

    public static <T> void logArray(String name, T[] array) {
        // helper method to display array of any type to the logs
        String out = "";
        out += name + ": ";
        for (int i = 0; i < array.length; i++) {
            if (i == 0) { // first element
                out += "[" + array[i] + ", ";
            } else if (i == array.length - 1) { // last element
                out += array[i] + "]";
            } else { // other elements
                out += array[i] + ", ";
            }
        }
        Util.log(out);
    }

    public static void log(String str) {
        // if(rc.getType() == UnitType.RAT_KING) {
        //     System.out.println(str);
        // }

        // if(rc.getID() == 11085) {
        //     System.out.println(str);
        // }

        System.out.println(str);
    }

    public static void logBytecode(String prefix) {
        Util.log(prefix + ": " + Clock.getBytecodesLeft());
    }

    public static void logError(String str) {
        System.out.println(str);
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

    public static int getThrowEstimate(Direction dir) {
        MapLocation loc = rc.getLocation().add(dir);
        int locIdx = Util.getMapLocationAsInt(loc);
        if(!rc.onTheMap(loc) || (robot.localMapInfos[locIdx] != null && robot.localMapInfos[locIdx].mapInfo != null && !robot.localMapInfos[locIdx].mapInfo.isPassable()) ) {
            return 1;
        }

        loc = rc.getLocation().add(dir);
        locIdx = Util.getMapLocationAsInt(loc);
        if(!rc.onTheMap(loc) || (robot.localMapInfos[locIdx] != null && robot.localMapInfos[locIdx].mapInfo != null && !robot.localMapInfos[locIdx].mapInfo.isPassable()) ) {
            return 1;
        }

        loc = rc.getLocation().add(dir);
        locIdx = Util.getMapLocationAsInt(loc);
        if(!rc.onTheMap(loc) || (robot.localMapInfos[locIdx] != null && robot.localMapInfos[locIdx].mapInfo != null && !robot.localMapInfos[locIdx].mapInfo.isPassable()) ) {
            return 2;
        }

        loc = rc.getLocation().add(dir);
        locIdx = Util.getMapLocationAsInt(loc);
        if(!rc.onTheMap(loc) || (robot.localMapInfos[locIdx] != null && robot.localMapInfos[locIdx].mapInfo != null && !robot.localMapInfos[locIdx].mapInfo.isPassable()) ) {
            return 2;
        }

        loc = rc.getLocation().add(dir);
        locIdx = Util.getMapLocationAsInt(loc);
        if(!rc.onTheMap(loc) || (robot.localMapInfos[locIdx] != null && robot.localMapInfos[locIdx].mapInfo != null && !robot.localMapInfos[locIdx].mapInfo.isPassable()) ) {
            return 3;
        }

        loc = rc.getLocation().add(dir);
        locIdx = Util.getMapLocationAsInt(loc);
        if(!rc.onTheMap(loc) || (robot.localMapInfos[locIdx] != null && robot.localMapInfos[locIdx].mapInfo != null && !robot.localMapInfos[locIdx].mapInfo.isPassable()) ) {
            return 3;
        }

        return 4;
    }

}