package cat_avoidance_byte;

import battlecode.common.MapLocation;

public class MapManager {
    
    public static Robot robot;

    public static boolean sectorIsMarkedUnexplored(int sectorId) {
        return robot.sectorStatuses[sectorId] == 0;
    }

    public static boolean sectorIsMarkedCheeseMine(int sectorId) {
        return robot.sectorStatuses[sectorId] != 0 && robot.sectorStatuses[sectorId] != Constants.EXPLORED_SECTOR_VAL;
    }

    public static boolean sectorIsMarkedExplored(int sectorId) {
        return robot.sectorStatuses[sectorId] == Constants.EXPLORED_SECTOR_VAL;
    }

    public static void markSectorExplored(int sectorId) {
        robot.sectorStatuses[sectorId] = Constants.EXPLORED_SECTOR_VAL;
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

    public static MapLocation getIntAsMapLocation(int val) {
        return new MapLocation(val % robot.mapWidth, val / robot.mapWidth);
    }

    public static MapLocation getRandomMapLocation() {
        return new MapLocation(robot.rng.nextInt(robot.mapWidth), robot.rng.nextInt(robot.mapHeight));
    }

    public static MapLocation applySymmetry(MapLocation loc, SymmetryType type) {
        int width = robot.mapWidth;
        int height = robot.mapHeight;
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

}
