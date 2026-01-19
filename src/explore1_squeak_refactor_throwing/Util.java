package explore1_squeak_refactor_throwing;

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
                didSomething = true;
            }
        }
        if(didSomething) {
            robot.myLoc = rc.getLocation();
            robot.myLocInfo = rc.senseMapInfo(robot.myLoc);
        }
        return didSomething;
    }

    public static int mapInfo2int(MapInfo mi) { //just a helper for symmetry checking for now
        if (mi.hasCheeseMine()) return 1;
        else if (mi.isWall()) return 2;
        return 0;
    }

    // TODO: Fix sectors on non-multiple of 3 map sizes.
    // TODO: Mark symmetrical sectors as explored too.

    public static int getRandomUnexploredSector() {
        int numBuffers = robot.sectorStatusesBuffer.length;
        // int[] numUnexploredPerBuffer = new int[numBuffers];
        int totalNumUnexplored = 0;
        for(int i = 0; i < numBuffers - 1; i++) {
            totalNumUnexplored += Unrolled.getNumUnexplored(robot.sectorStatusesBuffer[i]);
        }
        for(int sectorId = (numBuffers - 1) * 5; sectorId < robot.numSectors; sectorId++) {
            if(sectorIsMarkedUnexplored(sectorId)) {
                totalNumUnexplored += 1;
            }
        }

        // TODO: Why is this different from what krats publishing?
        Util.addToIndicatorString("NUnexp: " + totalNumUnexplored);

        int rng = robot.rng.nextInt(totalNumUnexplored) + 1;
        int prevRng = rng;
        for(int i = 0; i < numBuffers; i++) {
            rng -= Unrolled.getNumUnexplored(robot.sectorStatusesBuffer[i]);
            // pick from this buffer
            if(rng <= 0) {
                // Util.addToIndicatorString("i: " + i + ", Rng: " + rng + ", prevRng: " + prevRng);
                rng = prevRng;
                for(int sector = i * 5; sector < (i + 1) * 5; sector++) {
                    if(Util.sectorIsMarkedUnexplored(sector)) {
                        Util.addToIndicatorString("SRng: " + rng);
                        rng -= 1;
                    }
                    if(rng == 0) {
                        return sector;
                    }
                }
                Util.logError("THIS SHOULD NEVER HAPPEN??");
            }
            prevRng = rng;
        }
        return -1;
    }

    /**
     * Pick an unexplored sector from a krat-provided guidance list.
     *
     * Current implementation is deliberately simple: choose the first sector
     * that is still globally marked as unexplored. Callers should fall back to
     * getRandomUnexploredSector() if this returns -1.
     *
     * TODO: Replace selection with a real score function (frontier age,
     * travel cost, local congestion, etc.).
     */
    public static int pickGuidedUnexploredSector(int[] guidedSectorIds) {
        if (guidedSectorIds == null) return -1;
        for (int i = 0; i < guidedSectorIds.length; i++) {
            int sectorId = guidedSectorIds[i];
            if (sectorId < 0 || sectorId >= robot.numSectors) continue;
            if (sectorId == SharedArrayComms.GUIDANCE_EMPTY_SECTOR_ID) continue;
            if (sectorIsMarkedUnexploredGlobally(sectorId)) {
                return sectorId;
            }
        }
        return -1;
    }

    /**
     * Return up to k candidate unexplored sectors (duplicates avoided).
     *
     * Current implementation uses repeated random sampling.
     * TODO: Replace with frontier sampling / oldest-first heuristics.
     */
    public static int[] sampleUnexploredSectors(int k) {
        if (k <= 0) return new int[0];
        int[] out = new int[k];
        for (int i = 0; i < k; i++) out[i] = -1;

        // Since numSectors is at most 512 (by your sector-id encoding),
        // a small boolean array is inexpensive.
        boolean[] used = new boolean[robot.numSectors];
        int filled = 0;

        for (int tries = 0; tries < k * 6 && filled < k; tries++) {
            int sectorId = getRandomUnexploredSector();
            if (sectorId == -1) break;
            if (used[sectorId]) continue;
            used[sectorId] = true;
            out[filled++] = sectorId;
        }
        return out;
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
        return (robot.sectorStatusesBuffer[sectorId / 5] & SharedArrayComms.SECTOR_MASKS[sectorId % 5]) == 0;
    }

    public static boolean sectorIsMarkedUnexploredGlobally(int sectorId) {
        return (robot.sectorStatusesBufferGloballyUpdated[sectorId / 5] & SharedArrayComms.SECTOR_MASKS[sectorId % 5]) == 0;
    }

    public static boolean sectorIsMarkedCheeseMine(int sectorId) {
        return sectorId != -1 && (robot.sectorStatusesBuffer[sectorId / 5] & SharedArrayComms.SECTOR_MASKS[sectorId % 5]) == SharedArrayComms.SECTOR_INFO_CHEESE_MINE_MASKS[sectorId % 5];
    }

    public static boolean sectorIsMarkedExplored(int sectorId) {
        return sectorId != -1 && (robot.sectorStatusesBuffer[sectorId / 5] & SharedArrayComms.SECTOR_MASKS[sectorId % 5]) == SharedArrayComms.SECTOR_INFO_EXPLORED_MASKS[sectorId % 5];
    }

    public static void markSectorExplored(int sectorId) {
        robot.sectorStatusesBuffer[sectorId / 5] |= SharedArrayComms.SECTOR_INFO_EXPLORED_MASKS[sectorId % 5];
    }

    public static void markSectorCheeseMine(int sectorId) {
        robot.sectorStatusesBuffer[sectorId / 5] |= SharedArrayComms.SECTOR_INFO_CHEESE_MINE_MASKS[sectorId % 5];
    }

    public static void markSectorExploredGlobally(int sectorId) {
        robot.sectorStatusesBufferGloballyUpdated[sectorId / 5] |= SharedArrayComms.SECTOR_INFO_EXPLORED_MASKS[sectorId % 5];
    }

    public static void markSectorCheeseMineGlobally(int sectorId) {
        robot.sectorStatusesBufferGloballyUpdated[sectorId / 5] |= SharedArrayComms.SECTOR_INFO_CHEESE_MINE_MASKS[sectorId % 5];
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

    // Sectors are 3x3 grids. Idxs are as follows:
    // 6 7 8
    // 3 4 5
    // 0 1 2
    public static int getSectorCellIndexFromLocation(MapLocation loc) {
        int sectorX = loc.x % Constants.SECTOR_WIDTH;
        int sectorY = loc.y % Constants.SECTOR_HEIGHT;
        return sectorY * Constants.SECTOR_WIDTH + sectorX;
    }

    public static MapLocation getSectorCell(int sectorId, int idx) {
        MapLocation center = getSectorCenter(sectorId);
        switch(idx) {
            case 0:
                return new MapLocation(center.x - 1, center.y - 1);
            case 1:
                return new MapLocation(center.x, center.y - 1);
            case 2:
                return new MapLocation(center.x + 1, center.y - 1);
            case 3:
                return new MapLocation(center.x - 1, center.y);
            case 4:
                return new MapLocation(center.x, center.y);
            case 5:
                return new MapLocation(center.x + 1, center.y);
            case 6:
                return new MapLocation(center.x - 1, center.y + 1);
            case 7:
                return new MapLocation(center.x, center.y + 1);
            case 8:
                return new MapLocation(center.x + 1, center.y + 1);
        }
        return null;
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
        return new MapLocation((int) (Math.random() * rc.getMapWidth()), (int) (Math.random() * rc.getMapHeight()));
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

        if(rc.getID() == 14078 && rc.getRoundNum()<= 40 && rc.getRoundNum() >= 15) {
            System.out.println(str);
        }

        // System.out.println(str);
    }

    public static void logBytecode(String prefix) {
        Util.log(prefix + ": " + Clock.getBytecodesLeft());
    }

    public static void logError(String str) {
        System.out.println(str);
        rc.resign();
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


}