package ogbasebot5;

import battlecode.common.*;

public class Util {
    static RobotController rc;
    static Robot robot;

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

    public static MapInfo[] getFilledInMapInfoRK(MapInfo[] nearbyMapInfo) {
        // assuming that we are the center of the nearbyMapInfo, and we are still at the center
        int expectedLength = 81;
        if (nearbyMapInfo.length == expectedLength) {
            return nearbyMapInfo;
        }

        MapInfo[] filledInMapInfo = new MapInfo[expectedLength];
        MapLocation location;
        int intendedIndex;
        for (MapInfo mapInfo : nearbyMapInfo) {
            // get location of nearbyMapInfo[i]
            // figure out what index of filledInMapInfo it should go in
            location = mapInfo.getMapLocation();
            // need reverse lookup given Shifts.dx and Shifts.dy
            intendedIndex = getMapInfoIndexRK(location.x - robot.myLoc.x, location.y - robot.myLoc.y);
            filledInMapInfo[intendedIndex] = mapInfo;
        }
        return filledInMapInfo;
    }

    public static MapInfo[] getFilledInMapInfoBR(Direction dir, MapInfo[] nearbyMapInfo) {
        // assuming that we are the center of the nearbyMapInfo, and we are still at the center
        int expectedLength;
        if ((dir.dx == 0 || dir.dy == 0)) {
            expectedLength = 21;
            if (nearbyMapInfo.length == expectedLength) {
                return nearbyMapInfo;
            }
        }
        else {
            expectedLength = 22;
            if (nearbyMapInfo.length == expectedLength) {
                return nearbyMapInfo;
            }
        }

        MapInfo[] filledInMapInfo = new MapInfo[expectedLength];
        MapLocation location;
        int intendedIndex;
        for (MapInfo mapInfo : nearbyMapInfo) {
            // get location of nearbyMapInfo[i]
            // figure out what index of filledInMapInfo it should go in
            location = mapInfo.getMapLocation();
            // need reverse lookup given Shifts.dx and Shifts.dy
            intendedIndex = getMapInfoIndexBR(dir, location.x - robot.myLoc.x, location.y - robot.myLoc.y);
            filledInMapInfo[intendedIndex] = mapInfo;
        }
        return filledInMapInfo;
    }

    public static int getMapInfoIndexRK(int deltaX, int deltaY) {
        switch(deltaX){
            case -5:
                switch(deltaY) {
                    case 0: return 0;
                }
            case -4:
                switch(deltaY) {
                    case -3: return 1;
                    case -2: return 2;
                    case -1: return 3;
                    case 0: return 4;
                    case 1: return 5;
                    case 2: return 6;
                    case 3: return 7;}
            case -3:
                switch(deltaY) {
                    case -4: return 8;
                    case -3: return 9;
                    case -2: return 10;
                    case -1: return 11;
                    case 0: return 12;
                    case 1: return 13;
                    case 2: return 14;
                    case 3: return 15;
                    case 4: return 16;
                } 
            case -2:
                switch(deltaY) {
                    case -4: return 17;
                    case -3: return 18;
                    case -2: return 19;
                    case -1: return 20;
                    case 0: return 21;
                    case 1: return 22;
                    case 2: return 23;
                    case 3: return 24;
                    case 4: return 25;
                }
            case -1:
                switch(deltaY) {
                    case -4: return 26;
                    case -3: return 27;
                    case -2: return 28;
                    case -1: return 29;
                    case 0: return 30;
                    case 1: return 31;
                    case 2: return 32;
                    case 3: return 33;
                    case 4: return 34;
                }
            case 0:
                switch(deltaY) {
                    case -5: return 35;
                    case -4: return 36;
                    case -3: return 37;
                    case -2: return 38;
                    case -1: return 39;
                    case 0: return 40;
                    case 1: return 41;
                    case 2: return 42;
                    case 3: return 43;
                    case 4: return 44;
                    case 5: return 45;
                }
            case 1:
                switch(deltaY) {
                    case -4: return 46;
                    case -3: return 47;
                    case -2: return 48;
                    case -1: return 49;
                    case 0: return 50;
                    case 1: return 51;
                    case 2: return 52;
                    case 3: return 53;
                    case 4: return 54;
                }
            case 2:
                switch(deltaY) {
                    case -4: return 55;
                    case -3: return 56;
                    case -2: return 57;
                    case -1: return 58;
                    case 0: return 59;
                    case 1: return 60;
                    case 2: return 61;
                    case 3: return 62;
                    case 4: return 63;
                }
            case 3:
                switch(deltaY) {
                    case -4: return 64;
                    case -3: return 65;
                    case -2: return 66;
                    case -1: return 67;
                    case 0: return 68;
                    case 1: return 69;
                    case 2: return 70;
                    case 3: return 71;
                    case 4: return 72;
                }
            case 4:
                switch(deltaY) {
                    case -3: return 73;
                    case -2: return 74;
                    case -1: return 75;
                    case 0: return 76;
                    case 1: return 77;
                    case 2: return 78;
                    case 3: return 79;
                }
            case 5:
                switch(deltaY) {
                    case 0: return 80;
                }
        }
        return -1;
    }

    public static int getMapInfoIndexBR(Direction dir, int deltaX, int deltaY) {
        switch(dir) {
            case Direction.NORTH:
                switch(deltaX) {
                    case -3:
                        switch(deltaY) {
                            case 3: return 0;
                        }
                    case -2:
                        switch(deltaY) {
                            case 2: return 1;
                            case 3: return 2;
                            case 4: return 3;
                        }
                    case -1:
                        switch(deltaY) {
                            case 1: return 4;
                            case 2: return 5;
                            case 3: return 6;
                            case 4: return 7;
                        }
                    case 0:
                        switch(deltaY) {
                            case 0: return 8;
                            case 1: return 9;
                            case 2: return 10;
                            case 3: return 11;
                            case 4: return 12;
                        }
                    case 1:
                        switch(deltaY) {
                            case 1: return 13;
                            case 2: return 14;
                            case 3: return 15;
                            case 4: return 16;
                        }
                    case 2:
                        switch(deltaY) {
                            case 2: return 17;
                            case 3: return 18;
                            case 4: return 19;
                        }
                    case 3:
                        switch(deltaY) {
                            case 3: return 20;
                        }
                }
            case Direction.SOUTH:
                switch(deltaX) {
                    case -3:
                        switch(deltaY) {
                            case -3: return 0;
                        }
                    case -2:
                        switch(deltaY) {
                            case -4: return 1;
                            case -3: return 2;
                            case -2: return 3;
                        }
                    case -1:
                        switch(deltaY) {
                            case -4: return 4;
                            case -3: return 5;
                            case -2: return 6;
                            case -1: return 7;
                        }
                    case 0:
                        switch(deltaY) {
                            case -4: return 8;
                            case -3: return 9;
                            case -2: return 10;
                            case -1: return 11;
                            case 0: return 12;
                        }
                    case 1:
                        switch(deltaY) {
                            case -4: return 13;
                            case -3: return 14;
                            case -2: return 15;
                            case -1: return 16;
                        }
                    case 2:
                        switch(deltaY) {
                            case -4: return 17;
                            case -3: return 18;
                            case -2: return 19;
                        }
                    case 3:
                        switch(deltaY) {
                            case -3: return 20;
                        }
                }
            case Direction.EAST:
                switch(deltaX) {
                    case 0:
                        switch(deltaY) {
                            case 0: return 0;
                        }
                    case 1:
                        switch(deltaY) {
                            case -1: return 1;
                            case 0: return 2;
                            case 1: return 3;
                        }
                    case 2:
                        switch(deltaY) {
                            case -2: return 4;
                            case -1: return 5;
                            case 0: return 6;
                            case 1: return 7;
                            case 2: return 8;
                        }
                    case 3:
                        switch(deltaY) {
                            case -3: return 9;
                            case -2: return 10;
                            case -1: return 11;
                            case 0: return 12;
                            case 1: return 13;
                            case 2: return 14;
                            case 3: return 15;
                        }
                    case 4:
                        switch(deltaY) {
                            case -2: return 16;
                            case -1: return 17;
                            case 0: return 18;
                            case 1: return 19;
                            case 2: return 20;
                        }
                }
            case Direction.WEST:
                switch(deltaX) {
                    case -4:
                        switch(deltaY) {
                            case -2: return 0;
                            case -1: return 1;
                            case 0: return 2;
                            case 1: return 3;
                            case 2: return 4;
                        }
                    case -3:
                        switch(deltaY) {
                            case -3: return 5;
                            case -2: return 6;
                            case -1: return 7;
                            case 0: return 8;
                            case 1: return 9;
                            case 2: return 10;
                            case 3: return 11;
                        }
                    case -2:
                        switch(deltaY) {
                            case -2: return 12;
                            case -1: return 13;
                            case 0: return 14;
                            case 1: return 15;
                            case 2: return 16;
                        }
                    case -1:
                        switch(deltaY) {
                            case -1: return 17;
                            case 0: return 18;
                            case 1: return 19;
                        }
                    case 0:
                        switch(deltaY) {
                            case 0: return 20;
                        }
                }
            case Direction.SOUTHEAST:
                switch(deltaX) {
                    case 0:
                        switch(deltaY) {
                            case 0: return 0;
                            case 1: return 1;
                            case 2: return 2;
                            case 3: return 3;
                            case 4: return 4;
                        }
                    case 1:
                        switch(deltaY) {
                            case 0: return 5;
                            case 1: return 6;
                            case 2: return 7;
                            case 3: return 8;
                            case 4: return 9;
                        }
                    case 2:
                        switch(deltaY) {
                            case 0: return 10;
                            case 1: return 11;
                            case 2: return 12;
                            case 3: return 13;
                            case 4: return 14;
                        }
                    case 3:
                        switch(deltaY) {
                            case 0: return 15;
                            case 1: return 16;
                            case 2: return 17;
                            case 3: return 18;
                        }
                    case 4:
                        switch(deltaY) {
                            case 0: return 19;
                            case 1: return 20;
                            case 2: return 21;
                        }
                }
            
            case Direction.NORTHEAST:
                switch(deltaX) {
                    case 0:
                        switch(deltaY) {
                            case -4: return 0;
                            case -3: return 1;
                            case -2: return 2;
                            case -1: return 3;
                            case 0: return 4;
                        }
                    case 1:
                        switch(deltaY) {
                            case -4: return 5;
                            case -3: return 6;
                            case -2: return 7;
                            case -1: return 8;
                            case 0: return 9;
                        }
                    case 2:
                        switch(deltaY) {
                            case -4: return 10;
                            case -3: return 11;
                            case -2: return 12;
                            case -1: return 13;
                            case 0: return 14;
                        }
                    case 3:
                        switch(deltaY) {
                            case -3: return 15;
                            case -2: return 16;
                            case -1: return 17;
                            case 0: return 18;
                        }
                    case 4:
                        switch(deltaY) {
                            case -2: return 19;
                            case -1: return 20;
                            case 0: return 21;
                        }
                }
            
            case Direction.NORTHWEST:
                switch(deltaX) {
                    case -4:
                        switch(deltaY) {
                            case -2: return 0;
                            case -1: return 1;
                            case 0: return 2;
                        }
                    case -3:
                        switch(deltaY) {
                            case -3: return 3;
                            case -2: return 4;
                            case -1: return 5;
                            case 0: return 6;
                        }
                    case -2:
                        switch(deltaY) {
                            case -4: return 7;
                            case -3: return 8;
                            case -2: return 9;
                            case -1: return 10;
                            case 0: return 11;
                        }
                    case -1:
                        switch(deltaY) {
                            case -4: return 12;
                            case -3: return 13;
                            case -2: return 14;
                            case -1: return 15;
                            case 0: return 16;
                        }
                    case 0:
                        switch(deltaY) {
                            case -4: return 17;
                            case -3: return 18;
                            case -2: return 19;
                            case -1: return 20;
                            case 0: return 21;
                        }
                }
            case Direction.SOUTHWEST:
                switch(deltaX) {
                    case -4:
                        switch(deltaY) {
                            case 0: return 0;
                            case 1: return 1;
                            case 2: return 2;
                        }
                    case -3:
                        switch(deltaY) {
                            case 0: return 3;
                            case 1: return 4;
                            case 2: return 5;
                            case 3: return 6;
                        }
                    case -2:
                        switch(deltaY) {
                            case 0: return 7;
                            case 1: return 8;
                            case 2: return 9;
                            case 3: return 10;
                            case 4: return 11;
                        }
                    case -1:
                        switch(deltaY) {
                            case 0: return 12;
                            case 1: return 13;
                            case 2: return 14;
                            case 3: return 15;
                            case 4: return 16;
                        }
                    case 0:
                        switch(deltaY) {
                            case 0: return 17;
                            case 1: return 18;
                            case 2: return 19;
                            case 3: return 20;
                            case 4: return 21;
                        }
                }

        }

        return -1;
    }

    // public static int[] getNewVisionIndicesAfterMove(Direction direction){
    //     int[] dx = null;
    //     int[] dy = null;
    //     switch(direction) {
    //         case null:
    //             return new int[]{0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23, 24, 25, 26, 27, 28, 29, 30, 31, 32, 33, 34, 35, 36, 37, 38, 39, 40, 41, 42, 43, 44, 45, 46, 47, 48, 49, 50, 51, 52, 53, 54, 55, 56, 57, 58, 59, 60, 61, 62, 63, 64, 65, 66, 67, 68};
    //         case Direction.EAST:
    //             dx = new int[]{2, 2, 3, 3, 4, 4, 4, 4, 4};
    //             dy = new int[]{-4, 4, -3, 3, -2, -1, 0, 1, 2};
    //             break;
    //         case Direction.WEST:
    //             dx = new int[]{-4, -4, -4, -4, -4, -3, -3, -2, -2};
    //             dy = new int[]{-2, -1, 0, 1, 2, -3, 3, -4, 4};
    //             break;
    //         case Direction.NORTH:
    //             dx = new int[]{-4, -3, -2, -1, 0, 1, 2, 3, 4};
    //             dy = new int[]{2, 3, 4, 4, 4, 4, 4, 3, 2};
    //             break;
    //         case Direction.SOUTH:
    //             dx = new int[]{-4, -3, -2, -1, 0, 1, 2, 3, 4};
    //             dy = new int[]{-2, -3, -4, -4, -4, -4, -4, -3, -2};
    //             break;
    //         case Direction.NORTHEAST:
    //             dx = new int[]{-2, -1, 0, 1, 2, 2, 3, 3, 4, 4, 4, 4, 4};
    //             dy = new int[]{4, 4, 4, 4, 3, 4, 2, 3, -2, -1, 0, 1, 2};
    //             break;
    //         case Direction.NORTHWEST:
    //             dx = new int[]{-4, -4, -4, -4, -4, -3, -3, -2, -2, -1, 0, 1, 2};
    //             dy = new int[]{-2, -1, 0, 1, 2, 2, 3, 3, 4, 4, 4, 4, 4};
    //             break;
    //         case Direction.SOUTHEAST:
    //             dx = new int[]{-2, -1, 0, 1, 2, 2, 3, 3, 4, 4, 4, 4, 4};
    //             dy = new int[]{-4, -4, -4, -4, -4, -3, -3, -2, -2, -1, 0, 1, 2};
    //             break;
    //         case Direction.SOUTHWEST:
    //             dx = new int[]{-4, -4, -4, -4, -4, -3, -3, -2, -2, -1, 0, 1, 2};
    //             dy = new int[]{-2, -1, 0, 1, 2, -3, -2, -4, -3, -4, -4, -4, -4};
    //             break;
    //         case Direction.CENTER:
    //             // No movement.
    //             return new int[]{};
    //     }
    //     int[] indices = new int[dx.length];
    //     for(int i = 0; i < indices.length; i++){
    //         indices[i] = getMapInfoIndex(dx[i], dy[i]);
    //     }
    //     return indices;
    // }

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
//         if(Constants.MUTE || (rc.getID() != Constants.DEBUG_BOT_ID)){
// //        if(Constants.MUTE){
// //        if(true){
//             return;
//         }
        System.out.println(str);
    }

    public static void logBytecode(String prefix) {
        Util.log(prefix + ": " + Clock.getBytecodesLeft());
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

}