package avoiding_standoff;

import battlecode.common.*;

public class Floodfill {

    static Brat brat;
    static RobotController rc;


    public static int[] getFloodfillNeighborsNorth(int idx) {
        switch(idx) {            
            case 0: return new int[] {10, 11, 16, 20, 21};            
            case 1: return new int[] {15, 2, 5, 6, 7};            
            case 2: return new int[] {1, 3, 6, 7, 8};            
            case 3: return new int[] {2, 4, 7, 8, 9};            
            case 4: return new int[] {3, 8, 9};            
            case 5: return new int[] {15, 1, 6, 10, 11};            
            case 6: return new int[] {15, 1, 2, 5, 7, 10, 11, 12};            
            case 7: return new int[] {1, 2, 3, 6, 8, 11, 12, 13};            
            case 8: return new int[] {2, 3, 4, 7, 9, 12, 13, 14};            
            case 9: return new int[] {3, 4, 8, 13, 14};            
            case 10: return new int[] {5, 6, 11, 0, 16};            
            case 11: return new int[] {5, 6, 7, 10, 12, 0, 16, 17};            
            case 12: return new int[] {6, 7, 8, 11, 13, 16, 17, 18};            
            case 13: return new int[] {7, 8, 9, 12, 14, 17, 18, 19};            
            case 14: return new int[] {8, 9, 13, 18, 19};            
            case 15: return new int[] {1, 5, 6};            
            case 16: return new int[] {10, 11, 12, 0, 17, 20, 21, 22};            
            case 17: return new int[] {11, 12, 13, 16, 18, 21, 22, 23};            
            case 18: return new int[] {12, 13, 14, 17, 19, 22, 23, 24};            
            case 19: return new int[] {13, 14, 18, 23, 24};            
            case 20: return new int[] {0, 16, 21, 25, 26};            
            case 21: return new int[] {0, 16, 17, 20, 22, 25, 26, 27};            
            case 22: return new int[] {16, 17, 18, 21, 23, 26, 27, 28};            
            case 23: return new int[] {17, 18, 19, 22, 24, 27, 28, 29};            
            case 24: return new int[] {18, 19, 23, 28, 29};            
            case 25: return new int[] {20, 21, 26, 30, 31};            
            case 26: return new int[] {20, 21, 22, 25, 27, 30, 31, 32};            
            case 27: return new int[] {21, 22, 23, 26, 28, 31, 32, 33};            
            case 28: return new int[] {22, 23, 24, 27, 29, 32, 33, 34};            
            case 29: return new int[] {23, 24, 28, 33, 34};            
            case 30: return new int[] {25, 26, 31};            
            case 31: return new int[] {25, 26, 27, 30, 32};            
            case 32: return new int[] {26, 27, 28, 31, 33};            
            case 33: return new int[] {27, 28, 29, 32, 34};            
            case 34: return new int[] {28, 29, 33};
            default: return new int[] {};  
        }
    }
    


    public static boolean[] getFloodfillValidNorth() {
        LocalMapInfo info;
        MapLocation loc;
        boolean[] valid = new boolean[35];

        loc = brat.myLoc.translate(0, 0);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[0] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-3, 1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[1] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-3, 2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[2] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-3, 3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[3] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-3, 4);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[4] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-2, 0);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[5] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-2, 1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[6] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-2, 2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[7] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-2, 3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[8] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-2, 4);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[9] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-1, 0);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[10] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-1, 1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[11] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-1, 2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[12] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-1, 3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[13] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-1, 4);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[14] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-3, 0);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[15] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(0, 1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[16] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(0, 2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[17] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(0, 3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[18] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(0, 4);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[19] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(1, 0);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[20] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(1, 1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[21] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(1, 2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[22] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(1, 3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[23] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(1, 4);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[24] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(2, 0);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[25] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(2, 1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[26] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(2, 2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[27] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(2, 3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[28] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(2, 4);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[29] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(3, 0);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[30] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(3, 1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[31] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(3, 2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[32] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(3, 3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[33] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(3, 4);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[34] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        return valid;
    }
    


    public static int[] getFloodfillNeighborsSouth(int idx) {
        switch(idx) {            
            case 0: return new int[] {13, 14, 18, 23, 24};            
            case 1: return new int[] {19, 2, 5, 6, 7};            
            case 2: return new int[] {1, 3, 6, 7, 8};            
            case 3: return new int[] {2, 4, 7, 8, 9};            
            case 4: return new int[] {3, 8, 9};            
            case 5: return new int[] {19, 1, 6, 10, 11};            
            case 6: return new int[] {19, 1, 2, 5, 7, 10, 11, 12};            
            case 7: return new int[] {1, 2, 3, 6, 8, 11, 12, 13};            
            case 8: return new int[] {2, 3, 4, 7, 9, 12, 13, 14};            
            case 9: return new int[] {3, 4, 8, 13, 14};            
            case 10: return new int[] {5, 6, 11, 15, 16};            
            case 11: return new int[] {5, 6, 7, 10, 12, 15, 16, 17};            
            case 12: return new int[] {6, 7, 8, 11, 13, 16, 17, 18};            
            case 13: return new int[] {7, 8, 9, 12, 14, 17, 18, 0};            
            case 14: return new int[] {8, 9, 13, 18, 0};            
            case 15: return new int[] {10, 11, 16, 20, 21};            
            case 16: return new int[] {10, 11, 12, 15, 17, 20, 21, 22};            
            case 17: return new int[] {11, 12, 13, 16, 18, 21, 22, 23};            
            case 18: return new int[] {12, 13, 14, 17, 0, 22, 23, 24};            
            case 19: return new int[] {1, 5, 6};            
            case 20: return new int[] {15, 16, 21, 25, 26};            
            case 21: return new int[] {15, 16, 17, 20, 22, 25, 26, 27};            
            case 22: return new int[] {16, 17, 18, 21, 23, 26, 27, 28};            
            case 23: return new int[] {17, 18, 0, 22, 24, 27, 28, 29};            
            case 24: return new int[] {18, 0, 23, 28, 29};            
            case 25: return new int[] {20, 21, 26, 30, 31};            
            case 26: return new int[] {20, 21, 22, 25, 27, 30, 31, 32};            
            case 27: return new int[] {21, 22, 23, 26, 28, 31, 32, 33};            
            case 28: return new int[] {22, 23, 24, 27, 29, 32, 33, 34};            
            case 29: return new int[] {23, 24, 28, 33, 34};            
            case 30: return new int[] {25, 26, 31};            
            case 31: return new int[] {25, 26, 27, 30, 32};            
            case 32: return new int[] {26, 27, 28, 31, 33};            
            case 33: return new int[] {27, 28, 29, 32, 34};            
            case 34: return new int[] {28, 29, 33};
            default: return new int[] {};  
        }
    }
    


    public static boolean[] getFloodfillValidSouth() {
        LocalMapInfo info;
        MapLocation loc;
        boolean[] valid = new boolean[35];

        loc = brat.myLoc.translate(0, 0);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[0] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-3, -3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[1] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-3, -2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[2] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-3, -1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[3] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-3, 0);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[4] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-2, -4);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[5] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-2, -3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[6] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-2, -2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[7] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-2, -1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[8] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-2, 0);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[9] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-1, -4);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[10] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-1, -3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[11] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-1, -2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[12] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-1, -1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[13] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-1, 0);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[14] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(0, -4);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[15] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(0, -3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[16] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(0, -2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[17] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(0, -1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[18] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-3, -4);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[19] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(1, -4);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[20] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(1, -3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[21] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(1, -2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[22] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(1, -1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[23] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(1, 0);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[24] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(2, -4);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[25] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(2, -3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[26] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(2, -2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[27] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(2, -1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[28] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(2, 0);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[29] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(3, -4);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[30] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(3, -3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[31] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(3, -2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[32] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(3, -1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[33] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(3, 0);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[34] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        return valid;
    }
    


    public static int[] getFloodfillNeighborsEast(int idx) {
        switch(idx) {            
            case 0: return new int[] {2, 4, 9, 10, 11};            
            case 1: return new int[] {3, 2, 7, 8, 9};            
            case 2: return new int[] {1, 0, 8, 9, 10};            
            case 3: return new int[] {1, 7, 8};            
            case 4: return new int[] {0, 5, 10, 11, 12};            
            case 5: return new int[] {4, 6, 11, 12, 13};            
            case 6: return new int[] {5, 12, 13};            
            case 7: return new int[] {3, 1, 8, 14, 15};            
            case 8: return new int[] {3, 1, 2, 7, 9, 14, 15, 16};            
            case 9: return new int[] {1, 2, 0, 8, 10, 15, 16, 17};            
            case 10: return new int[] {2, 0, 4, 9, 11, 16, 17, 18};            
            case 11: return new int[] {0, 4, 5, 10, 12, 17, 18, 19};            
            case 12: return new int[] {4, 5, 6, 11, 13, 18, 19, 20};            
            case 13: return new int[] {5, 6, 12, 19, 20};            
            case 14: return new int[] {7, 8, 15, 21, 22};            
            case 15: return new int[] {7, 8, 9, 14, 16, 21, 22, 23};            
            case 16: return new int[] {8, 9, 10, 15, 17, 22, 23, 24};            
            case 17: return new int[] {9, 10, 11, 16, 18, 23, 24, 25};            
            case 18: return new int[] {10, 11, 12, 17, 19, 24, 25, 26};            
            case 19: return new int[] {11, 12, 13, 18, 20, 25, 26, 27};            
            case 20: return new int[] {12, 13, 19, 26, 27};            
            case 21: return new int[] {14, 15, 22, 28, 29};            
            case 22: return new int[] {14, 15, 16, 21, 23, 28, 29, 30};            
            case 23: return new int[] {15, 16, 17, 22, 24, 29, 30, 31};            
            case 24: return new int[] {16, 17, 18, 23, 25, 30, 31, 32};            
            case 25: return new int[] {17, 18, 19, 24, 26, 31, 32, 33};            
            case 26: return new int[] {18, 19, 20, 25, 27, 32, 33, 34};            
            case 27: return new int[] {19, 20, 26, 33, 34};            
            case 28: return new int[] {21, 22, 29};            
            case 29: return new int[] {21, 22, 23, 28, 30};            
            case 30: return new int[] {22, 23, 24, 29, 31};            
            case 31: return new int[] {23, 24, 25, 30, 32};            
            case 32: return new int[] {24, 25, 26, 31, 33};            
            case 33: return new int[] {25, 26, 27, 32, 34};            
            case 34: return new int[] {26, 27, 33};
            default: return new int[] {};  
        }
    }
    


    public static boolean[] getFloodfillValidEast() {
        LocalMapInfo info;
        MapLocation loc;
        boolean[] valid = new boolean[35];

        loc = brat.myLoc.translate(0, 0);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[0] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(0, -2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[1] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(0, -1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[2] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(0, -3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[3] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(0, 1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[4] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(0, 2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[5] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(0, 3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[6] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(1, -3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[7] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(1, -2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[8] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(1, -1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[9] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(1, 0);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[10] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(1, 1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[11] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(1, 2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[12] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(1, 3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[13] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(2, -3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[14] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(2, -2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[15] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(2, -1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[16] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(2, 0);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[17] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(2, 1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[18] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(2, 2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[19] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(2, 3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[20] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(3, -3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[21] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(3, -2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[22] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(3, -1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[23] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(3, 0);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[24] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(3, 1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[25] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(3, 2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[26] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(3, 3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[27] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(4, -3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[28] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(4, -2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[29] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(4, -1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[30] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(4, 0);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[31] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(4, 1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[32] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(4, 2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[33] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(4, 3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[34] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        return valid;
    }
    


    public static int[] getFloodfillNeighborsWest(int idx) {
        switch(idx) {            
            case 0: return new int[] {23, 24, 25, 30, 32};            
            case 1: return new int[] {31, 2, 7, 8, 9};            
            case 2: return new int[] {1, 3, 8, 9, 10};            
            case 3: return new int[] {2, 4, 9, 10, 11};            
            case 4: return new int[] {3, 5, 10, 11, 12};            
            case 5: return new int[] {4, 6, 11, 12, 13};            
            case 6: return new int[] {5, 12, 13};            
            case 7: return new int[] {31, 1, 8, 14, 15};            
            case 8: return new int[] {31, 1, 2, 7, 9, 14, 15, 16};            
            case 9: return new int[] {1, 2, 3, 8, 10, 15, 16, 17};            
            case 10: return new int[] {2, 3, 4, 9, 11, 16, 17, 18};            
            case 11: return new int[] {3, 4, 5, 10, 12, 17, 18, 19};            
            case 12: return new int[] {4, 5, 6, 11, 13, 18, 19, 20};            
            case 13: return new int[] {5, 6, 12, 19, 20};            
            case 14: return new int[] {7, 8, 15, 21, 22};            
            case 15: return new int[] {7, 8, 9, 14, 16, 21, 22, 23};            
            case 16: return new int[] {8, 9, 10, 15, 17, 22, 23, 24};            
            case 17: return new int[] {9, 10, 11, 16, 18, 23, 24, 25};            
            case 18: return new int[] {10, 11, 12, 17, 19, 24, 25, 26};            
            case 19: return new int[] {11, 12, 13, 18, 20, 25, 26, 27};            
            case 20: return new int[] {12, 13, 19, 26, 27};            
            case 21: return new int[] {14, 15, 22, 28, 29};            
            case 22: return new int[] {14, 15, 16, 21, 23, 28, 29, 30};            
            case 23: return new int[] {15, 16, 17, 22, 24, 29, 30, 0};            
            case 24: return new int[] {16, 17, 18, 23, 25, 30, 0, 32};            
            case 25: return new int[] {17, 18, 19, 24, 26, 0, 32, 33};            
            case 26: return new int[] {18, 19, 20, 25, 27, 32, 33, 34};            
            case 27: return new int[] {19, 20, 26, 33, 34};            
            case 28: return new int[] {21, 22, 29};            
            case 29: return new int[] {21, 22, 23, 28, 30};            
            case 30: return new int[] {22, 23, 24, 29, 0};            
            case 31: return new int[] {1, 7, 8};            
            case 32: return new int[] {24, 25, 26, 0, 33};            
            case 33: return new int[] {25, 26, 27, 32, 34};            
            case 34: return new int[] {26, 27, 33};
            default: return new int[] {};  
        }
    }
    


    public static boolean[] getFloodfillValidWest() {
        LocalMapInfo info;
        MapLocation loc;
        boolean[] valid = new boolean[35];

        loc = brat.myLoc.translate(0, 0);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[0] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-4, -2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[1] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-4, -1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[2] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-4, 0);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[3] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-4, 1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[4] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-4, 2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[5] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-4, 3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[6] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-3, -3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[7] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-3, -2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[8] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-3, -1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[9] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-3, 0);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[10] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-3, 1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[11] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-3, 2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[12] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-3, 3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[13] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-2, -3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[14] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-2, -2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[15] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-2, -1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[16] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-2, 0);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[17] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-2, 1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[18] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-2, 2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[19] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-2, 3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[20] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-1, -3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[21] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-1, -2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[22] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-1, -1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[23] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-1, 0);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[24] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-1, 1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[25] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-1, 2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[26] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-1, 3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[27] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(0, -3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[28] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(0, -2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[29] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(0, -1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[30] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-4, -3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[31] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(0, 1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[32] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(0, 2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[33] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(0, 3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[34] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        return valid;
    }
    


    public static int[] getFloodfillNeighborsNortheast(int idx) {
        switch(idx) {            
            case 0: return new int[] {9, 11, 5, 10, 1};            
            case 1: return new int[] {6, 4, 5, 2, 0};            
            case 2: return new int[] {6, 4, 3, 5, 1, 7};            
            case 3: return new int[] {6, 4, 2, 8, 7};            
            case 4: return new int[] {3, 2, 1};            
            case 5: return new int[] {6, 11, 2, 10, 0, 1, 12};            
            case 6: return new int[] {3, 11, 5, 2, 13, 1, 7, 12};            
            case 7: return new int[] {6, 3, 14, 2, 8, 13, 12};            
            case 8: return new int[] {3, 14, 13, 7};            
            case 9: return new int[] {15, 16, 17, 10, 0};            
            case 10: return new int[] {16, 9, 18, 11, 5, 17, 0};            
            case 11: return new int[] {6, 18, 5, 17, 10, 19, 0, 12};            
            case 12: return new int[] {6, 18, 11, 5, 13, 20, 19, 7};            
            case 13: return new int[] {6, 21, 14, 8, 20, 19, 7, 12};            
            case 14: return new int[] {21, 8, 13, 20, 7};            
            case 15: return new int[] {16, 9, 22};            
            case 16: return new int[] {23, 15, 9, 17, 10, 22};            
            case 17: return new int[] {23, 16, 9, 18, 11, 10, 22, 24};            
            case 18: return new int[] {23, 11, 25, 17, 10, 19, 24, 12};            
            case 19: return new int[] {26, 18, 11, 25, 13, 20, 24, 12};            
            case 20: return new int[] {26, 21, 14, 25, 13, 19, 12};            
            case 21: return new int[] {26, 14, 13, 20};            
            case 22: return new int[] {23, 15, 16, 27, 17};            
            case 23: return new int[] {28, 16, 18, 27, 17, 22, 24};            
            case 24: return new int[] {23, 28, 18, 25, 27, 17, 19, 29};            
            case 25: return new int[] {26, 28, 18, 20, 19, 24, 29};            
            case 26: return new int[] {21, 25, 20, 19, 29};            
            case 27: return new int[] {23, 28, 22, 24};            
            case 28: return new int[] {23, 25, 27, 24, 29};            
            case 29: return new int[] {26, 28, 25, 24};
            default: return new int[] {};  
        }
    }
    


    public static boolean[] getFloodfillValidNortheast() {
        LocalMapInfo info;
        MapLocation loc;
        boolean[] valid = new boolean[30];

        loc = brat.myLoc.translate(0, 0);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[0] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-1, 1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[1] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-1, 2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[2] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-1, 3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[3] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-2, 2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[4] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(0, 1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[5] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(0, 2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[6] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(0, 3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[7] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(0, 4);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[8] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(1, -1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[9] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(1, 0);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[10] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(1, 1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[11] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(1, 2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[12] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(1, 3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[13] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(1, 4);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[14] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(2, -2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[15] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(2, -1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[16] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(2, 0);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[17] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(2, 1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[18] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(2, 2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[19] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(2, 3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[20] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(2, 4);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[21] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(3, -1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[22] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(3, 0);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[23] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(3, 1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[24] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(3, 2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[25] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(3, 3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[26] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(4, 0);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[27] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(4, 1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[28] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(4, 2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[29] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        return valid;
    }
    


    public static int[] getFloodfillNeighborsNorthwest(int idx) {
        switch(idx) {            
            case 0: return new int[] {15, 17, 22, 16, 26};            
            case 1: return new int[] {4, 6, 21, 5, 2};            
            case 2: return new int[] {7, 1, 6, 5};            
            case 3: return new int[] {4, 8, 9, 21, 10};            
            case 4: return new int[] {1, 9, 11, 21, 10, 3, 5};            
            case 5: return new int[] {4, 1, 11, 6, 21, 10, 12, 2};            
            case 6: return new int[] {7, 1, 11, 13, 12, 5, 2};            
            case 7: return new int[] {14, 6, 13, 12, 2};            
            case 8: return new int[] {9, 15, 3};            
            case 9: return new int[] {4, 8, 15, 10, 16, 3};            
            case 10: return new int[] {4, 9, 15, 11, 17, 16, 3, 5};            
            case 11: return new int[] {4, 17, 6, 10, 16, 12, 5, 18};            
            case 12: return new int[] {7, 11, 17, 6, 19, 13, 5, 18};            
            case 13: return new int[] {7, 14, 20, 6, 19, 12, 18};            
            case 14: return new int[] {7, 20, 19, 13};            
            case 15: return new int[] {8, 9, 10, 16, 0};            
            case 16: return new int[] {9, 15, 11, 17, 22, 10, 0};            
            case 17: return new int[] {23, 11, 22, 10, 16, 12, 0, 18};            
            case 18: return new int[] {23, 11, 17, 22, 19, 13, 12, 24};            
            case 19: return new int[] {23, 14, 20, 25, 13, 12, 24, 18};            
            case 20: return new int[] {14, 25, 19, 13, 24};            
            case 21: return new int[] {4, 1, 3, 5};            
            case 22: return new int[] {23, 17, 27, 16, 0, 26, 18};            
            case 23: return new int[] {28, 17, 22, 27, 19, 26, 24, 18};            
            case 24: return new int[] {23, 28, 20, 27, 25, 19, 18};            
            case 25: return new int[] {28, 20, 19, 24};            
            case 26: return new int[] {23, 29, 22, 27, 0};            
            case 27: return new int[] {23, 29, 28, 22, 26, 24};            
            case 28: return new int[] {23, 29, 27, 25, 24};            
            case 29: return new int[] {28, 27, 26};
            default: return new int[] {};  
        }
    }
    


    public static boolean[] getFloodfillValidNorthwest() {
        LocalMapInfo info;
        MapLocation loc;
        boolean[] valid = new boolean[30];

        loc = brat.myLoc.translate(0, 0);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[0] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-4, 1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[1] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-4, 2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[2] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-3, -1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[3] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-3, 0);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[4] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-3, 1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[5] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-3, 2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[6] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-3, 3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[7] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-2, -2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[8] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-2, -1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[9] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-2, 0);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[10] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-2, 1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[11] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-2, 2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[12] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-2, 3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[13] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-2, 4);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[14] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-1, -1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[15] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-1, 0);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[16] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-1, 1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[17] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-1, 2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[18] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-1, 3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[19] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-1, 4);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[20] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-4, 0);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[21] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(0, 1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[22] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(0, 2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[23] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(0, 3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[24] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(0, 4);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[25] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(1, 1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[26] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(1, 2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[27] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(1, 3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[28] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(2, 2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[29] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        return valid;
    }
    


    public static int[] getFloodfillNeighborsSoutheast(int idx) {
        switch(idx) {            
            case 0: return new int[] {14, 12, 7, 13, 3};            
            case 1: return new int[] {6, 8, 2, 4, 5};            
            case 2: return new int[] {6, 8, 1, 7, 3, 5};            
            case 3: return new int[] {6, 8, 7, 2, 0};            
            case 4: return new int[] {1, 9, 10, 5};            
            case 5: return new int[] {6, 1, 9, 2, 4, 10, 11};            
            case 6: return new int[] {1, 12, 7, 2, 10, 3, 5, 11};            
            case 7: return new int[] {6, 12, 2, 13, 0, 3, 11};            
            case 8: return new int[] {1, 2, 3};            
            case 9: return new int[] {15, 4, 10, 16, 5};            
            case 10: return new int[] {6, 15, 9, 4, 16, 17, 5, 11};            
            case 11: return new int[] {6, 18, 12, 7, 10, 16, 17, 5};            
            case 12: return new int[] {6, 18, 7, 19, 13, 17, 0, 11};            
            case 13: return new int[] {20, 14, 18, 12, 7, 19, 0};            
            case 14: return new int[] {21, 20, 19, 13, 0};            
            case 15: return new int[] {22, 9, 10, 16};            
            case 16: return new int[] {22, 15, 9, 23, 10, 17, 11};            
            case 17: return new int[] {22, 18, 12, 23, 10, 16, 24, 11};            
            case 18: return new int[] {25, 12, 23, 19, 13, 17, 24, 11};            
            case 19: return new int[] {25, 20, 14, 18, 12, 13, 26, 24};            
            case 20: return new int[] {25, 21, 14, 19, 13, 26};            
            case 21: return new int[] {20, 14, 26};            
            case 22: return new int[] {15, 23, 16, 17, 27};            
            case 23: return new int[] {22, 28, 18, 16, 17, 24, 27};            
            case 24: return new int[] {25, 28, 18, 23, 29, 19, 17, 27};            
            case 25: return new int[] {28, 20, 18, 29, 19, 26, 24};            
            case 26: return new int[] {25, 21, 20, 29, 19};            
            case 27: return new int[] {22, 28, 23, 24};            
            case 28: return new int[] {25, 23, 29, 24, 27};            
            case 29: return new int[] {25, 28, 26, 24};
            default: return new int[] {};  
        }
    }
    


    public static boolean[] getFloodfillValidSoutheast() {
        LocalMapInfo info;
        MapLocation loc;
        boolean[] valid = new boolean[30];

        loc = brat.myLoc.translate(0, 0);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[0] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-1, -3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[1] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-1, -2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[2] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-1, -1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[3] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(0, -4);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[4] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(0, -3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[5] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(0, -2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[6] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(0, -1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[7] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-2, -2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[8] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(1, -4);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[9] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(1, -3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[10] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(1, -2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[11] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(1, -1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[12] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(1, 0);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[13] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(1, 1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[14] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(2, -4);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[15] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(2, -3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[16] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(2, -2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[17] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(2, -1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[18] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(2, 0);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[19] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(2, 1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[20] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(2, 2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[21] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(3, -3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[22] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(3, -2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[23] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(3, -1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[24] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(3, 0);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[25] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(3, 1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[26] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(4, -2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[27] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(4, -1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[28] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(4, 0);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[29] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        return valid;
    }
    


    public static int[] getFloodfillNeighborsSouthwest(int idx) {
        switch(idx) {            
            case 0: return new int[] {20, 18, 24, 19, 28};            
            case 1: return new int[] {6, 4, 2, 5, 25};            
            case 2: return new int[] {6, 1, 7, 5};            
            case 3: return new int[] {8, 4, 9, 10, 25};            
            case 4: return new int[] {3, 1, 11, 9, 10, 5, 25};            
            case 5: return new int[] {6, 1, 11, 4, 2, 12, 10, 25};            
            case 6: return new int[] {1, 13, 11, 2, 12, 7, 5};            
            case 7: return new int[] {6, 14, 13, 2, 12};            
            case 8: return new int[] {3, 15, 16, 9};            
            case 9: return new int[] {3, 8, 15, 4, 16, 10, 17};            
            case 10: return new int[] {3, 11, 18, 4, 16, 9, 5, 17};            
            case 11: return new int[] {6, 18, 4, 12, 19, 10, 5, 17};            
            case 12: return new int[] {6, 13, 20, 11, 18, 19, 7, 5};            
            case 13: return new int[] {6, 14, 20, 12, 19, 7};            
            case 14: return new int[] {13, 20, 7};            
            case 15: return new int[] {8, 21, 16, 9, 22};            
            case 16: return new int[] {23, 8, 15, 21, 9, 10, 22, 17};            
            case 17: return new int[] {23, 11, 18, 24, 16, 9, 10, 22};            
            case 18: return new int[] {23, 11, 24, 12, 19, 10, 0, 17};            
            case 19: return new int[] {13, 20, 11, 18, 24, 12, 0};            
            case 20: return new int[] {14, 13, 12, 19, 0};            
            case 21: return new int[] {26, 15, 16, 22};            
            case 22: return new int[] {23, 26, 15, 27, 21, 16, 17};            
            case 23: return new int[] {26, 18, 24, 27, 16, 28, 22, 17};            
            case 24: return new int[] {23, 18, 27, 19, 0, 28, 17};            
            case 25: return new int[] {3, 1, 4, 5};            
            case 26: return new int[] {23, 29, 27, 21, 22};            
            case 27: return new int[] {23, 29, 26, 24, 28, 22};            
            case 28: return new int[] {23, 29, 24, 27, 0};            
            case 29: return new int[] {26, 27, 28};
            default: return new int[] {};  
        }
    }
    


    public static boolean[] getFloodfillValidSouthwest() {
        LocalMapInfo info;
        MapLocation loc;
        boolean[] valid = new boolean[30];

        loc = brat.myLoc.translate(0, 0);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[0] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-4, -1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[1] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-4, 0);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[2] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-3, -3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[3] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-3, -2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[4] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-3, -1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[5] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-3, 0);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[6] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-3, 1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[7] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-2, -4);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[8] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-2, -3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[9] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-2, -2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[10] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-2, -1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[11] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-2, 0);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[12] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-2, 1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[13] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-2, 2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[14] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-1, -4);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[15] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-1, -3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[16] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-1, -2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[17] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-1, -1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[18] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-1, 0);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[19] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-1, 1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[20] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(0, -4);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[21] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(0, -3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[22] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(0, -2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[23] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(0, -1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[24] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(-4, -2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[25] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(1, -3);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[26] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(1, -2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[27] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(1, -1);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[28] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        loc = brat.myLoc.translate(2, -2);            
        if(rc.onTheMap(loc)) {
            info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[29] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }

        return valid;
    }
    

    
}
