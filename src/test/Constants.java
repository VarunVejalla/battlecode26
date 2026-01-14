package test;

import battlecode.common.Direction;

public class Constants {
    
    final static int INF = 1000000000;

    final static int DEBUG_BUGPATH = 0;
    /**
     * Array containing all the possible movement directions.
     */
    static final Direction[] directions = {
            Direction.NORTH,
            Direction.NORTHEAST,
            Direction.EAST,
            Direction.SOUTHEAST,
            Direction.SOUTH,
            Direction.SOUTHWEST,
            Direction.WEST,
            Direction.NORTHWEST,
    };

    static final int MAX_POSSIBLE_KRATS = 5;
    static final int BITE_RADIUS_SQUARED = 2;

    static final int SECTOR_WIDTH = 3;
    static final int SECTOR_HEIGHT = 3;
    static final int SECTOR_FULLY_EXPLORED = 0b111111111;
    static final int SECTOR_HAS_CHEESE_MINE = -1;
}
