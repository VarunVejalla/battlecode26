package fewerratspermine;

import battlecode.common.Direction;

public class Constants {
    
    final static int INF = 1000000000;

    final static int DEBUG_BUGPATH = 0;

    static final boolean MUTE = false;
    static final int DEBUG_BOT_ID = 12049;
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
    static final int TIME_RUNNING_AWAY_FROM_CATS = 5;

    static final int CODE_BITS = 7;
    static final int A_CODE = 9;
    static final int B_CODE = 107;
    
    

}
