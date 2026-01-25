package avoiding_standoff;

import battlecode.common.*;

public class Floodfill {

    static Brat brat;
    static RobotController rc;
    
    public static boolean[] visited;
    public static int[] parent;
    public static int[] queueArray;
    public static int queueIdx;
    public static int addIdx;
    public static boolean[] valid;
    
    public static void runFloodfill(Direction myDir) {
        visited = new boolean[36];
        parent = new int[36];
        queueArray = new int[36];
        valid = new boolean[36];
        getFloodfillValid(myDir);
        queueIdx = 0;
        addIdx = 1;

        Util.logBytecode("Here");
        while(queueIdx < addIdx) {
            int idx = queueArray[queueIdx++];
            incrementFloodfillNeighbors(myDir, idx);
        }
    }

    
    public static int relativeLocNorth(int dx, int dy) {
        switch(dx) {
            case -3: 
                switch(dy) {
                    case 0: return 15;
                    case 1: return 1;
                    case 2: return 2;
                    case 3: return 3;
                    case 4: return 4;
                   default: return -1;
               }

            case -2: 
                switch(dy) {
                    case 0: return 5;
                    case 1: return 6;
                    case 2: return 7;
                    case 3: return 8;
                    case 4: return 9;
                   default: return -1;
               }

            case -1: 
                switch(dy) {
                    case 0: return 10;
                    case 1: return 11;
                    case 2: return 12;
                    case 3: return 13;
                    case 4: return 14;
                   default: return -1;
               }

            case 0: 
                switch(dy) {
                    case 0: return 0;
                    case 1: return 16;
                    case 2: return 17;
                    case 3: return 18;
                    case 4: return 19;
                   default: return -1;
               }

            case 1: 
                switch(dy) {
                    case 0: return 20;
                    case 1: return 21;
                    case 2: return 22;
                    case 3: return 23;
                    case 4: return 24;
                   default: return -1;
               }

            case 2: 
                switch(dy) {
                    case 0: return 25;
                    case 1: return 26;
                    case 2: return 27;
                    case 3: return 28;
                    case 4: return 29;
                   default: return -1;
               }

            case 3: 
                switch(dy) {
                    case 0: return 30;
                    case 1: return 31;
                    case 2: return 32;
                    case 3: return 33;
                    case 4: return 34;
                    default: return -1;
                }
            default: return -1;
        }
    }

    public static int relativeLocSouth(int dx, int dy) {
        switch(dx) {
            case -3: 
                switch(dy) {
                    case -4: return 19;
                    case -3: return 1;
                    case -2: return 2;
                    case -1: return 3;
                    case 0: return 4;
                   default: return -1;
               }

            case -2: 
                switch(dy) {
                    case -4: return 5;
                    case -3: return 6;
                    case -2: return 7;
                    case -1: return 8;
                    case 0: return 9;
                   default: return -1;
               }

            case -1: 
                switch(dy) {
                    case -4: return 10;
                    case -3: return 11;
                    case -2: return 12;
                    case -1: return 13;
                    case 0: return 14;
                   default: return -1;
               }

            case 0: 
                switch(dy) {
                    case -4: return 15;
                    case -3: return 16;
                    case -2: return 17;
                    case -1: return 18;
                    case 0: return 0;
                   default: return -1;
               }

            case 1: 
                switch(dy) {
                    case -4: return 20;
                    case -3: return 21;
                    case -2: return 22;
                    case -1: return 23;
                    case 0: return 24;
                   default: return -1;
               }

            case 2: 
                switch(dy) {
                    case -4: return 25;
                    case -3: return 26;
                    case -2: return 27;
                    case -1: return 28;
                    case 0: return 29;
                   default: return -1;
               }

            case 3: 
                switch(dy) {
                    case -4: return 30;
                    case -3: return 31;
                    case -2: return 32;
                    case -1: return 33;
                    case 0: return 34;
                    default: return -1;
                }
            default: return -1;
        }
    }

    public static int relativeLocEast(int dx, int dy) {
        switch(dx) {
            case 0: 
                switch(dy) {
                    case -3: return 3;
                    case -2: return 1;
                    case -1: return 2;
                    case 0: return 0;
                    case 1: return 4;
                    case 2: return 5;
                    case 3: return 6;
                   default: return -1;
               }

            case 1: 
                switch(dy) {
                    case -3: return 7;
                    case -2: return 8;
                    case -1: return 9;
                    case 0: return 10;
                    case 1: return 11;
                    case 2: return 12;
                    case 3: return 13;
                   default: return -1;
               }

            case 2: 
                switch(dy) {
                    case -3: return 14;
                    case -2: return 15;
                    case -1: return 16;
                    case 0: return 17;
                    case 1: return 18;
                    case 2: return 19;
                    case 3: return 20;
                   default: return -1;
               }

            case 3: 
                switch(dy) {
                    case -3: return 21;
                    case -2: return 22;
                    case -1: return 23;
                    case 0: return 24;
                    case 1: return 25;
                    case 2: return 26;
                    case 3: return 27;
                   default: return -1;
               }

            case 4: 
                switch(dy) {
                    case -3: return 28;
                    case -2: return 29;
                    case -1: return 30;
                    case 0: return 31;
                    case 1: return 32;
                    case 2: return 33;
                    case 3: return 34;
                    default: return -1;
                }
            default: return -1;
        }
    }

    public static int relativeLocWest(int dx, int dy) {
        switch(dx) {
            case -4: 
                switch(dy) {
                    case -3: return 31;
                    case -2: return 1;
                    case -1: return 2;
                    case 0: return 3;
                    case 1: return 4;
                    case 2: return 5;
                    case 3: return 6;
                   default: return -1;
               }

            case -3: 
                switch(dy) {
                    case -3: return 7;
                    case -2: return 8;
                    case -1: return 9;
                    case 0: return 10;
                    case 1: return 11;
                    case 2: return 12;
                    case 3: return 13;
                   default: return -1;
               }

            case -2: 
                switch(dy) {
                    case -3: return 14;
                    case -2: return 15;
                    case -1: return 16;
                    case 0: return 17;
                    case 1: return 18;
                    case 2: return 19;
                    case 3: return 20;
                   default: return -1;
               }

            case -1: 
                switch(dy) {
                    case -3: return 21;
                    case -2: return 22;
                    case -1: return 23;
                    case 0: return 24;
                    case 1: return 25;
                    case 2: return 26;
                    case 3: return 27;
                   default: return -1;
               }

            case 0: 
                switch(dy) {
                    case -3: return 28;
                    case -2: return 29;
                    case -1: return 30;
                    case 0: return 0;
                    case 1: return 32;
                    case 2: return 33;
                    case 3: return 34;
                    default: return -1;
                }
            default: return -1;
        }
    }

    public static int relativeLocNortheast(int dx, int dy) {
        switch(dx) {
            case -2: 
                switch(dy) {
                    case 2: return 4;
                   default: return -1;
               }

            case -1: 
                switch(dy) {
                    case 1: return 1;
                    case 2: return 2;
                    case 3: return 3;
                   default: return -1;
               }

            case 0: 
                switch(dy) {
                    case 0: return 0;
                    case 1: return 5;
                    case 2: return 6;
                    case 3: return 7;
                    case 4: return 8;
                   default: return -1;
               }

            case 1: 
                switch(dy) {
                    case -1: return 9;
                    case 0: return 10;
                    case 1: return 11;
                    case 2: return 12;
                    case 3: return 13;
                    case 4: return 14;
                   default: return -1;
               }

            case 2: 
                switch(dy) {
                    case -2: return 15;
                    case -1: return 16;
                    case 0: return 17;
                    case 1: return 18;
                    case 2: return 19;
                    case 3: return 20;
                    case 4: return 21;
                   default: return -1;
               }

            case 3: 
                switch(dy) {
                    case -1: return 22;
                    case 0: return 23;
                    case 1: return 24;
                    case 2: return 25;
                    case 3: return 26;
                   default: return -1;
               }

            case 4: 
                switch(dy) {
                    case 0: return 27;
                    case 1: return 28;
                    case 2: return 29;
                    default: return -1;
                }
            default: return -1;
        }
    }

    public static int relativeLocNorthwest(int dx, int dy) {
        switch(dx) {
            case -4: 
                switch(dy) {
                    case 0: return 21;
                    case 1: return 1;
                    case 2: return 2;
                   default: return -1;
               }

            case -3: 
                switch(dy) {
                    case -1: return 3;
                    case 0: return 4;
                    case 1: return 5;
                    case 2: return 6;
                    case 3: return 7;
                   default: return -1;
               }

            case -2: 
                switch(dy) {
                    case -2: return 8;
                    case -1: return 9;
                    case 0: return 10;
                    case 1: return 11;
                    case 2: return 12;
                    case 3: return 13;
                    case 4: return 14;
                   default: return -1;
               }

            case -1: 
                switch(dy) {
                    case -1: return 15;
                    case 0: return 16;
                    case 1: return 17;
                    case 2: return 18;
                    case 3: return 19;
                    case 4: return 20;
                   default: return -1;
               }

            case 0: 
                switch(dy) {
                    case 0: return 0;
                    case 1: return 22;
                    case 2: return 23;
                    case 3: return 24;
                    case 4: return 25;
                   default: return -1;
               }

            case 1: 
                switch(dy) {
                    case 1: return 26;
                    case 2: return 27;
                    case 3: return 28;
                   default: return -1;
               }

            case 2: 
                switch(dy) {
                    case 2: return 29;
                    default: return -1;
                }
            default: return -1;
        }
    }

    public static int relativeLocSoutheast(int dx, int dy) {
        switch(dx) {
            case -2: 
                switch(dy) {
                    case -2: return 8;
                   default: return -1;
               }

            case -1: 
                switch(dy) {
                    case -3: return 1;
                    case -2: return 2;
                    case -1: return 3;
                   default: return -1;
               }

            case 0: 
                switch(dy) {
                    case -4: return 4;
                    case -3: return 5;
                    case -2: return 6;
                    case -1: return 7;
                    case 0: return 0;
                   default: return -1;
               }

            case 1: 
                switch(dy) {
                    case -4: return 9;
                    case -3: return 10;
                    case -2: return 11;
                    case -1: return 12;
                    case 0: return 13;
                    case 1: return 14;
                   default: return -1;
               }

            case 2: 
                switch(dy) {
                    case -4: return 15;
                    case -3: return 16;
                    case -2: return 17;
                    case -1: return 18;
                    case 0: return 19;
                    case 1: return 20;
                    case 2: return 21;
                   default: return -1;
               }

            case 3: 
                switch(dy) {
                    case -3: return 22;
                    case -2: return 23;
                    case -1: return 24;
                    case 0: return 25;
                    case 1: return 26;
                   default: return -1;
               }

            case 4: 
                switch(dy) {
                    case -2: return 27;
                    case -1: return 28;
                    case 0: return 29;
                    default: return -1;
                }
            default: return -1;
        }
    }

    public static int relativeLocSouthwest(int dx, int dy) {
        switch(dx) {
            case -4: 
                switch(dy) {
                    case -2: return 25;
                    case -1: return 1;
                    case 0: return 2;
                   default: return -1;
               }

            case -3: 
                switch(dy) {
                    case -3: return 3;
                    case -2: return 4;
                    case -1: return 5;
                    case 0: return 6;
                    case 1: return 7;
                   default: return -1;
               }

            case -2: 
                switch(dy) {
                    case -4: return 8;
                    case -3: return 9;
                    case -2: return 10;
                    case -1: return 11;
                    case 0: return 12;
                    case 1: return 13;
                    case 2: return 14;
                   default: return -1;
               }

            case -1: 
                switch(dy) {
                    case -4: return 15;
                    case -3: return 16;
                    case -2: return 17;
                    case -1: return 18;
                    case 0: return 19;
                    case 1: return 20;
                   default: return -1;
               }

            case 0: 
                switch(dy) {
                    case -4: return 21;
                    case -3: return 22;
                    case -2: return 23;
                    case -1: return 24;
                    case 0: return 0;
                   default: return -1;
               }

            case 1: 
                switch(dy) {
                    case -3: return 26;
                    case -2: return 27;
                    case -1: return 28;
                   default: return -1;
               }

            case 2: 
                switch(dy) {
                    case -2: return 29;
                    default: return -1;
                }
            default: return -1;
        }
    }


    public static int getRelativeLoc(Direction dir, int dx, int dy) {
        switch(dir) {
            case NORTH: return relativeLocNorth(dx, dy);
            case SOUTH: return relativeLocSouth(dx, dy);
            case EAST: return relativeLocEast(dx, dy);
            case WEST: return relativeLocWest(dx, dy);
            case NORTHEAST: return relativeLocNortheast(dx, dy);
            case NORTHWEST: return relativeLocNorthwest(dx, dy);
            case SOUTHEAST: return relativeLocSoutheast(dx, dy);
            case SOUTHWEST: return relativeLocSouthwest(dx, dy);
           default: return -1;
        }
    }

    public static void incrementFloodfillNeighbors(Direction dir, int idx) {
        switch(dir) {
            case NORTH: incrementFloodfillNeighborsNorth(idx); break;
            case SOUTH: incrementFloodfillNeighborsSouth(idx); break;
            case EAST: incrementFloodfillNeighborsEast(idx); break;
            case WEST: incrementFloodfillNeighborsWest(idx); break;
            case NORTHEAST: incrementFloodfillNeighborsNortheast(idx); break;
            case NORTHWEST: incrementFloodfillNeighborsNorthwest(idx); break;
            case SOUTHEAST: incrementFloodfillNeighborsSoutheast(idx); break;
            case SOUTHWEST: incrementFloodfillNeighborsSouthwest(idx); break;

        }
    }


    public static void incrementFloodfillNeighborsNorth(int idx) {
        switch(idx) {            
            case 0: 
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[20] && !visited[20]) {
                    queueArray[addIdx++] = 20 + 1;
                    parent[20] = idx;
                    visited[20] = true;
                }
                                if(valid[21] && !visited[21]) {
                    queueArray[addIdx++] = 21 + 1;
                    parent[21] = idx;
                    visited[21] = true;
                }
            break;
            
            case 1: 
                                if(valid[15] && !visited[15]) {
                    queueArray[addIdx++] = 15 + 1;
                    parent[15] = idx;
                    visited[15] = true;
                }
                                if(valid[2] && !visited[2]) {
                    queueArray[addIdx++] = 2 + 1;
                    parent[2] = idx;
                    visited[2] = true;
                }
                                if(valid[5] && !visited[5]) {
                    queueArray[addIdx++] = 5 + 1;
                    parent[5] = idx;
                    visited[5] = true;
                }
                                if(valid[6] && !visited[6]) {
                    queueArray[addIdx++] = 6 + 1;
                    parent[6] = idx;
                    visited[6] = true;
                }
                                if(valid[7] && !visited[7]) {
                    queueArray[addIdx++] = 7 + 1;
                    parent[7] = idx;
                    visited[7] = true;
                }
            break;
            
            case 2: 
                                if(valid[1] && !visited[1]) {
                    queueArray[addIdx++] = 1 + 1;
                    parent[1] = idx;
                    visited[1] = true;
                }
                                if(valid[3] && !visited[3]) {
                    queueArray[addIdx++] = 3 + 1;
                    parent[3] = idx;
                    visited[3] = true;
                }
                                if(valid[6] && !visited[6]) {
                    queueArray[addIdx++] = 6 + 1;
                    parent[6] = idx;
                    visited[6] = true;
                }
                                if(valid[7] && !visited[7]) {
                    queueArray[addIdx++] = 7 + 1;
                    parent[7] = idx;
                    visited[7] = true;
                }
                                if(valid[8] && !visited[8]) {
                    queueArray[addIdx++] = 8 + 1;
                    parent[8] = idx;
                    visited[8] = true;
                }
            break;
            
            case 3: 
                                if(valid[2] && !visited[2]) {
                    queueArray[addIdx++] = 2 + 1;
                    parent[2] = idx;
                    visited[2] = true;
                }
                                if(valid[4] && !visited[4]) {
                    queueArray[addIdx++] = 4 + 1;
                    parent[4] = idx;
                    visited[4] = true;
                }
                                if(valid[7] && !visited[7]) {
                    queueArray[addIdx++] = 7 + 1;
                    parent[7] = idx;
                    visited[7] = true;
                }
                                if(valid[8] && !visited[8]) {
                    queueArray[addIdx++] = 8 + 1;
                    parent[8] = idx;
                    visited[8] = true;
                }
                                if(valid[9] && !visited[9]) {
                    queueArray[addIdx++] = 9 + 1;
                    parent[9] = idx;
                    visited[9] = true;
                }
            break;
            
            case 4: 
                                if(valid[3] && !visited[3]) {
                    queueArray[addIdx++] = 3 + 1;
                    parent[3] = idx;
                    visited[3] = true;
                }
                                if(valid[8] && !visited[8]) {
                    queueArray[addIdx++] = 8 + 1;
                    parent[8] = idx;
                    visited[8] = true;
                }
                                if(valid[9] && !visited[9]) {
                    queueArray[addIdx++] = 9 + 1;
                    parent[9] = idx;
                    visited[9] = true;
                }
            break;
            
            case 5: 
                                if(valid[15] && !visited[15]) {
                    queueArray[addIdx++] = 15 + 1;
                    parent[15] = idx;
                    visited[15] = true;
                }
                                if(valid[1] && !visited[1]) {
                    queueArray[addIdx++] = 1 + 1;
                    parent[1] = idx;
                    visited[1] = true;
                }
                                if(valid[6] && !visited[6]) {
                    queueArray[addIdx++] = 6 + 1;
                    parent[6] = idx;
                    visited[6] = true;
                }
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
            break;
            
            case 6: 
                                if(valid[15] && !visited[15]) {
                    queueArray[addIdx++] = 15 + 1;
                    parent[15] = idx;
                    visited[15] = true;
                }
                                if(valid[1] && !visited[1]) {
                    queueArray[addIdx++] = 1 + 1;
                    parent[1] = idx;
                    visited[1] = true;
                }
                                if(valid[2] && !visited[2]) {
                    queueArray[addIdx++] = 2 + 1;
                    parent[2] = idx;
                    visited[2] = true;
                }
                                if(valid[5] && !visited[5]) {
                    queueArray[addIdx++] = 5 + 1;
                    parent[5] = idx;
                    visited[5] = true;
                }
                                if(valid[7] && !visited[7]) {
                    queueArray[addIdx++] = 7 + 1;
                    parent[7] = idx;
                    visited[7] = true;
                }
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
            break;
            
            case 7: 
                                if(valid[1] && !visited[1]) {
                    queueArray[addIdx++] = 1 + 1;
                    parent[1] = idx;
                    visited[1] = true;
                }
                                if(valid[2] && !visited[2]) {
                    queueArray[addIdx++] = 2 + 1;
                    parent[2] = idx;
                    visited[2] = true;
                }
                                if(valid[3] && !visited[3]) {
                    queueArray[addIdx++] = 3 + 1;
                    parent[3] = idx;
                    visited[3] = true;
                }
                                if(valid[6] && !visited[6]) {
                    queueArray[addIdx++] = 6 + 1;
                    parent[6] = idx;
                    visited[6] = true;
                }
                                if(valid[8] && !visited[8]) {
                    queueArray[addIdx++] = 8 + 1;
                    parent[8] = idx;
                    visited[8] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
            break;
            
            case 8: 
                                if(valid[2] && !visited[2]) {
                    queueArray[addIdx++] = 2 + 1;
                    parent[2] = idx;
                    visited[2] = true;
                }
                                if(valid[3] && !visited[3]) {
                    queueArray[addIdx++] = 3 + 1;
                    parent[3] = idx;
                    visited[3] = true;
                }
                                if(valid[4] && !visited[4]) {
                    queueArray[addIdx++] = 4 + 1;
                    parent[4] = idx;
                    visited[4] = true;
                }
                                if(valid[7] && !visited[7]) {
                    queueArray[addIdx++] = 7 + 1;
                    parent[7] = idx;
                    visited[7] = true;
                }
                                if(valid[9] && !visited[9]) {
                    queueArray[addIdx++] = 9 + 1;
                    parent[9] = idx;
                    visited[9] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
                                if(valid[14] && !visited[14]) {
                    queueArray[addIdx++] = 14 + 1;
                    parent[14] = idx;
                    visited[14] = true;
                }
            break;
            
            case 9: 
                                if(valid[3] && !visited[3]) {
                    queueArray[addIdx++] = 3 + 1;
                    parent[3] = idx;
                    visited[3] = true;
                }
                                if(valid[4] && !visited[4]) {
                    queueArray[addIdx++] = 4 + 1;
                    parent[4] = idx;
                    visited[4] = true;
                }
                                if(valid[8] && !visited[8]) {
                    queueArray[addIdx++] = 8 + 1;
                    parent[8] = idx;
                    visited[8] = true;
                }
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
                                if(valid[14] && !visited[14]) {
                    queueArray[addIdx++] = 14 + 1;
                    parent[14] = idx;
                    visited[14] = true;
                }
            break;
            
            case 10: 
                                if(valid[5] && !visited[5]) {
                    queueArray[addIdx++] = 5 + 1;
                    parent[5] = idx;
                    visited[5] = true;
                }
                                if(valid[6] && !visited[6]) {
                    queueArray[addIdx++] = 6 + 1;
                    parent[6] = idx;
                    visited[6] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
                                if(valid[0] && !visited[0]) {
                    queueArray[addIdx++] = 0 + 1;
                    parent[0] = idx;
                    visited[0] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
            break;
            
            case 11: 
                                if(valid[5] && !visited[5]) {
                    queueArray[addIdx++] = 5 + 1;
                    parent[5] = idx;
                    visited[5] = true;
                }
                                if(valid[6] && !visited[6]) {
                    queueArray[addIdx++] = 6 + 1;
                    parent[6] = idx;
                    visited[6] = true;
                }
                                if(valid[7] && !visited[7]) {
                    queueArray[addIdx++] = 7 + 1;
                    parent[7] = idx;
                    visited[7] = true;
                }
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
                                if(valid[0] && !visited[0]) {
                    queueArray[addIdx++] = 0 + 1;
                    parent[0] = idx;
                    visited[0] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
            break;
            
            case 12: 
                                if(valid[6] && !visited[6]) {
                    queueArray[addIdx++] = 6 + 1;
                    parent[6] = idx;
                    visited[6] = true;
                }
                                if(valid[7] && !visited[7]) {
                    queueArray[addIdx++] = 7 + 1;
                    parent[7] = idx;
                    visited[7] = true;
                }
                                if(valid[8] && !visited[8]) {
                    queueArray[addIdx++] = 8 + 1;
                    parent[8] = idx;
                    visited[8] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
            break;
            
            case 13: 
                                if(valid[7] && !visited[7]) {
                    queueArray[addIdx++] = 7 + 1;
                    parent[7] = idx;
                    visited[7] = true;
                }
                                if(valid[8] && !visited[8]) {
                    queueArray[addIdx++] = 8 + 1;
                    parent[8] = idx;
                    visited[8] = true;
                }
                                if(valid[9] && !visited[9]) {
                    queueArray[addIdx++] = 9 + 1;
                    parent[9] = idx;
                    visited[9] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
                                if(valid[14] && !visited[14]) {
                    queueArray[addIdx++] = 14 + 1;
                    parent[14] = idx;
                    visited[14] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
            break;
            
            case 14: 
                                if(valid[8] && !visited[8]) {
                    queueArray[addIdx++] = 8 + 1;
                    parent[8] = idx;
                    visited[8] = true;
                }
                                if(valid[9] && !visited[9]) {
                    queueArray[addIdx++] = 9 + 1;
                    parent[9] = idx;
                    visited[9] = true;
                }
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
            break;
            
            case 15: 
                                if(valid[1] && !visited[1]) {
                    queueArray[addIdx++] = 1 + 1;
                    parent[1] = idx;
                    visited[1] = true;
                }
                                if(valid[5] && !visited[5]) {
                    queueArray[addIdx++] = 5 + 1;
                    parent[5] = idx;
                    visited[5] = true;
                }
                                if(valid[6] && !visited[6]) {
                    queueArray[addIdx++] = 6 + 1;
                    parent[6] = idx;
                    visited[6] = true;
                }
            break;
            
            case 16: 
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
                                if(valid[0] && !visited[0]) {
                    queueArray[addIdx++] = 0 + 1;
                    parent[0] = idx;
                    visited[0] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
                                if(valid[20] && !visited[20]) {
                    queueArray[addIdx++] = 20 + 1;
                    parent[20] = idx;
                    visited[20] = true;
                }
                                if(valid[21] && !visited[21]) {
                    queueArray[addIdx++] = 21 + 1;
                    parent[21] = idx;
                    visited[21] = true;
                }
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
            break;
            
            case 17: 
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
                                if(valid[21] && !visited[21]) {
                    queueArray[addIdx++] = 21 + 1;
                    parent[21] = idx;
                    visited[21] = true;
                }
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
            break;
            
            case 18: 
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
                                if(valid[14] && !visited[14]) {
                    queueArray[addIdx++] = 14 + 1;
                    parent[14] = idx;
                    visited[14] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
            break;
            
            case 19: 
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
                                if(valid[14] && !visited[14]) {
                    queueArray[addIdx++] = 14 + 1;
                    parent[14] = idx;
                    visited[14] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
            break;
            
            case 20: 
                                if(valid[0] && !visited[0]) {
                    queueArray[addIdx++] = 0 + 1;
                    parent[0] = idx;
                    visited[0] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[21] && !visited[21]) {
                    queueArray[addIdx++] = 21 + 1;
                    parent[21] = idx;
                    visited[21] = true;
                }
                                if(valid[25] && !visited[25]) {
                    queueArray[addIdx++] = 25 + 1;
                    parent[25] = idx;
                    visited[25] = true;
                }
                                if(valid[26] && !visited[26]) {
                    queueArray[addIdx++] = 26 + 1;
                    parent[26] = idx;
                    visited[26] = true;
                }
            break;
            
            case 21: 
                                if(valid[0] && !visited[0]) {
                    queueArray[addIdx++] = 0 + 1;
                    parent[0] = idx;
                    visited[0] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
                                if(valid[20] && !visited[20]) {
                    queueArray[addIdx++] = 20 + 1;
                    parent[20] = idx;
                    visited[20] = true;
                }
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
                                if(valid[25] && !visited[25]) {
                    queueArray[addIdx++] = 25 + 1;
                    parent[25] = idx;
                    visited[25] = true;
                }
                                if(valid[26] && !visited[26]) {
                    queueArray[addIdx++] = 26 + 1;
                    parent[26] = idx;
                    visited[26] = true;
                }
                                if(valid[27] && !visited[27]) {
                    queueArray[addIdx++] = 27 + 1;
                    parent[27] = idx;
                    visited[27] = true;
                }
            break;
            
            case 22: 
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
                                if(valid[21] && !visited[21]) {
                    queueArray[addIdx++] = 21 + 1;
                    parent[21] = idx;
                    visited[21] = true;
                }
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[26] && !visited[26]) {
                    queueArray[addIdx++] = 26 + 1;
                    parent[26] = idx;
                    visited[26] = true;
                }
                                if(valid[27] && !visited[27]) {
                    queueArray[addIdx++] = 27 + 1;
                    parent[27] = idx;
                    visited[27] = true;
                }
                                if(valid[28] && !visited[28]) {
                    queueArray[addIdx++] = 28 + 1;
                    parent[28] = idx;
                    visited[28] = true;
                }
            break;
            
            case 23: 
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
                                if(valid[27] && !visited[27]) {
                    queueArray[addIdx++] = 27 + 1;
                    parent[27] = idx;
                    visited[27] = true;
                }
                                if(valid[28] && !visited[28]) {
                    queueArray[addIdx++] = 28 + 1;
                    parent[28] = idx;
                    visited[28] = true;
                }
                                if(valid[29] && !visited[29]) {
                    queueArray[addIdx++] = 29 + 1;
                    parent[29] = idx;
                    visited[29] = true;
                }
            break;
            
            case 24: 
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[28] && !visited[28]) {
                    queueArray[addIdx++] = 28 + 1;
                    parent[28] = idx;
                    visited[28] = true;
                }
                                if(valid[29] && !visited[29]) {
                    queueArray[addIdx++] = 29 + 1;
                    parent[29] = idx;
                    visited[29] = true;
                }
            break;
            
            case 25: 
                                if(valid[20] && !visited[20]) {
                    queueArray[addIdx++] = 20 + 1;
                    parent[20] = idx;
                    visited[20] = true;
                }
                                if(valid[21] && !visited[21]) {
                    queueArray[addIdx++] = 21 + 1;
                    parent[21] = idx;
                    visited[21] = true;
                }
                                if(valid[26] && !visited[26]) {
                    queueArray[addIdx++] = 26 + 1;
                    parent[26] = idx;
                    visited[26] = true;
                }
                                if(valid[30] && !visited[30]) {
                    queueArray[addIdx++] = 30 + 1;
                    parent[30] = idx;
                    visited[30] = true;
                }
                                if(valid[31] && !visited[31]) {
                    queueArray[addIdx++] = 31 + 1;
                    parent[31] = idx;
                    visited[31] = true;
                }
            break;
            
            case 26: 
                                if(valid[20] && !visited[20]) {
                    queueArray[addIdx++] = 20 + 1;
                    parent[20] = idx;
                    visited[20] = true;
                }
                                if(valid[21] && !visited[21]) {
                    queueArray[addIdx++] = 21 + 1;
                    parent[21] = idx;
                    visited[21] = true;
                }
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
                                if(valid[25] && !visited[25]) {
                    queueArray[addIdx++] = 25 + 1;
                    parent[25] = idx;
                    visited[25] = true;
                }
                                if(valid[27] && !visited[27]) {
                    queueArray[addIdx++] = 27 + 1;
                    parent[27] = idx;
                    visited[27] = true;
                }
                                if(valid[30] && !visited[30]) {
                    queueArray[addIdx++] = 30 + 1;
                    parent[30] = idx;
                    visited[30] = true;
                }
                                if(valid[31] && !visited[31]) {
                    queueArray[addIdx++] = 31 + 1;
                    parent[31] = idx;
                    visited[31] = true;
                }
                                if(valid[32] && !visited[32]) {
                    queueArray[addIdx++] = 32 + 1;
                    parent[32] = idx;
                    visited[32] = true;
                }
            break;
            
            case 27: 
                                if(valid[21] && !visited[21]) {
                    queueArray[addIdx++] = 21 + 1;
                    parent[21] = idx;
                    visited[21] = true;
                }
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[26] && !visited[26]) {
                    queueArray[addIdx++] = 26 + 1;
                    parent[26] = idx;
                    visited[26] = true;
                }
                                if(valid[28] && !visited[28]) {
                    queueArray[addIdx++] = 28 + 1;
                    parent[28] = idx;
                    visited[28] = true;
                }
                                if(valid[31] && !visited[31]) {
                    queueArray[addIdx++] = 31 + 1;
                    parent[31] = idx;
                    visited[31] = true;
                }
                                if(valid[32] && !visited[32]) {
                    queueArray[addIdx++] = 32 + 1;
                    parent[32] = idx;
                    visited[32] = true;
                }
                                if(valid[33] && !visited[33]) {
                    queueArray[addIdx++] = 33 + 1;
                    parent[33] = idx;
                    visited[33] = true;
                }
            break;
            
            case 28: 
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
                                if(valid[27] && !visited[27]) {
                    queueArray[addIdx++] = 27 + 1;
                    parent[27] = idx;
                    visited[27] = true;
                }
                                if(valid[29] && !visited[29]) {
                    queueArray[addIdx++] = 29 + 1;
                    parent[29] = idx;
                    visited[29] = true;
                }
                                if(valid[32] && !visited[32]) {
                    queueArray[addIdx++] = 32 + 1;
                    parent[32] = idx;
                    visited[32] = true;
                }
                                if(valid[33] && !visited[33]) {
                    queueArray[addIdx++] = 33 + 1;
                    parent[33] = idx;
                    visited[33] = true;
                }
                                if(valid[34] && !visited[34]) {
                    queueArray[addIdx++] = 34 + 1;
                    parent[34] = idx;
                    visited[34] = true;
                }
            break;
            
            case 29: 
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
                                if(valid[28] && !visited[28]) {
                    queueArray[addIdx++] = 28 + 1;
                    parent[28] = idx;
                    visited[28] = true;
                }
                                if(valid[33] && !visited[33]) {
                    queueArray[addIdx++] = 33 + 1;
                    parent[33] = idx;
                    visited[33] = true;
                }
                                if(valid[34] && !visited[34]) {
                    queueArray[addIdx++] = 34 + 1;
                    parent[34] = idx;
                    visited[34] = true;
                }
            break;
            
            case 30: 
                                if(valid[25] && !visited[25]) {
                    queueArray[addIdx++] = 25 + 1;
                    parent[25] = idx;
                    visited[25] = true;
                }
                                if(valid[26] && !visited[26]) {
                    queueArray[addIdx++] = 26 + 1;
                    parent[26] = idx;
                    visited[26] = true;
                }
                                if(valid[31] && !visited[31]) {
                    queueArray[addIdx++] = 31 + 1;
                    parent[31] = idx;
                    visited[31] = true;
                }
            break;
            
            case 31: 
                                if(valid[25] && !visited[25]) {
                    queueArray[addIdx++] = 25 + 1;
                    parent[25] = idx;
                    visited[25] = true;
                }
                                if(valid[26] && !visited[26]) {
                    queueArray[addIdx++] = 26 + 1;
                    parent[26] = idx;
                    visited[26] = true;
                }
                                if(valid[27] && !visited[27]) {
                    queueArray[addIdx++] = 27 + 1;
                    parent[27] = idx;
                    visited[27] = true;
                }
                                if(valid[30] && !visited[30]) {
                    queueArray[addIdx++] = 30 + 1;
                    parent[30] = idx;
                    visited[30] = true;
                }
                                if(valid[32] && !visited[32]) {
                    queueArray[addIdx++] = 32 + 1;
                    parent[32] = idx;
                    visited[32] = true;
                }
            break;
            
            case 32: 
                                if(valid[26] && !visited[26]) {
                    queueArray[addIdx++] = 26 + 1;
                    parent[26] = idx;
                    visited[26] = true;
                }
                                if(valid[27] && !visited[27]) {
                    queueArray[addIdx++] = 27 + 1;
                    parent[27] = idx;
                    visited[27] = true;
                }
                                if(valid[28] && !visited[28]) {
                    queueArray[addIdx++] = 28 + 1;
                    parent[28] = idx;
                    visited[28] = true;
                }
                                if(valid[31] && !visited[31]) {
                    queueArray[addIdx++] = 31 + 1;
                    parent[31] = idx;
                    visited[31] = true;
                }
                                if(valid[33] && !visited[33]) {
                    queueArray[addIdx++] = 33 + 1;
                    parent[33] = idx;
                    visited[33] = true;
                }
            break;
            
            case 33: 
                                if(valid[27] && !visited[27]) {
                    queueArray[addIdx++] = 27 + 1;
                    parent[27] = idx;
                    visited[27] = true;
                }
                                if(valid[28] && !visited[28]) {
                    queueArray[addIdx++] = 28 + 1;
                    parent[28] = idx;
                    visited[28] = true;
                }
                                if(valid[29] && !visited[29]) {
                    queueArray[addIdx++] = 29 + 1;
                    parent[29] = idx;
                    visited[29] = true;
                }
                                if(valid[32] && !visited[32]) {
                    queueArray[addIdx++] = 32 + 1;
                    parent[32] = idx;
                    visited[32] = true;
                }
                                if(valid[34] && !visited[34]) {
                    queueArray[addIdx++] = 34 + 1;
                    parent[34] = idx;
                    visited[34] = true;
                }
            break;
            
            case 34: 
                                if(valid[28] && !visited[28]) {
                    queueArray[addIdx++] = 28 + 1;
                    parent[28] = idx;
                    visited[28] = true;
                }
                                if(valid[29] && !visited[29]) {
                    queueArray[addIdx++] = 29 + 1;
                    parent[29] = idx;
                    visited[29] = true;
                }
                                if(valid[33] && !visited[33]) {
                    queueArray[addIdx++] = 33 + 1;
                    parent[33] = idx;
                    visited[33] = true;
                }
            break;

        }
    }
    
    public static void incrementFloodfillNeighborsSouth(int idx) {
        switch(idx) {            
            case 0: 
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
                                if(valid[14] && !visited[14]) {
                    queueArray[addIdx++] = 14 + 1;
                    parent[14] = idx;
                    visited[14] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
            break;
            
            case 1: 
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
                                if(valid[2] && !visited[2]) {
                    queueArray[addIdx++] = 2 + 1;
                    parent[2] = idx;
                    visited[2] = true;
                }
                                if(valid[5] && !visited[5]) {
                    queueArray[addIdx++] = 5 + 1;
                    parent[5] = idx;
                    visited[5] = true;
                }
                                if(valid[6] && !visited[6]) {
                    queueArray[addIdx++] = 6 + 1;
                    parent[6] = idx;
                    visited[6] = true;
                }
                                if(valid[7] && !visited[7]) {
                    queueArray[addIdx++] = 7 + 1;
                    parent[7] = idx;
                    visited[7] = true;
                }
            break;
            
            case 2: 
                                if(valid[1] && !visited[1]) {
                    queueArray[addIdx++] = 1 + 1;
                    parent[1] = idx;
                    visited[1] = true;
                }
                                if(valid[3] && !visited[3]) {
                    queueArray[addIdx++] = 3 + 1;
                    parent[3] = idx;
                    visited[3] = true;
                }
                                if(valid[6] && !visited[6]) {
                    queueArray[addIdx++] = 6 + 1;
                    parent[6] = idx;
                    visited[6] = true;
                }
                                if(valid[7] && !visited[7]) {
                    queueArray[addIdx++] = 7 + 1;
                    parent[7] = idx;
                    visited[7] = true;
                }
                                if(valid[8] && !visited[8]) {
                    queueArray[addIdx++] = 8 + 1;
                    parent[8] = idx;
                    visited[8] = true;
                }
            break;
            
            case 3: 
                                if(valid[2] && !visited[2]) {
                    queueArray[addIdx++] = 2 + 1;
                    parent[2] = idx;
                    visited[2] = true;
                }
                                if(valid[4] && !visited[4]) {
                    queueArray[addIdx++] = 4 + 1;
                    parent[4] = idx;
                    visited[4] = true;
                }
                                if(valid[7] && !visited[7]) {
                    queueArray[addIdx++] = 7 + 1;
                    parent[7] = idx;
                    visited[7] = true;
                }
                                if(valid[8] && !visited[8]) {
                    queueArray[addIdx++] = 8 + 1;
                    parent[8] = idx;
                    visited[8] = true;
                }
                                if(valid[9] && !visited[9]) {
                    queueArray[addIdx++] = 9 + 1;
                    parent[9] = idx;
                    visited[9] = true;
                }
            break;
            
            case 4: 
                                if(valid[3] && !visited[3]) {
                    queueArray[addIdx++] = 3 + 1;
                    parent[3] = idx;
                    visited[3] = true;
                }
                                if(valid[8] && !visited[8]) {
                    queueArray[addIdx++] = 8 + 1;
                    parent[8] = idx;
                    visited[8] = true;
                }
                                if(valid[9] && !visited[9]) {
                    queueArray[addIdx++] = 9 + 1;
                    parent[9] = idx;
                    visited[9] = true;
                }
            break;
            
            case 5: 
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
                                if(valid[1] && !visited[1]) {
                    queueArray[addIdx++] = 1 + 1;
                    parent[1] = idx;
                    visited[1] = true;
                }
                                if(valid[6] && !visited[6]) {
                    queueArray[addIdx++] = 6 + 1;
                    parent[6] = idx;
                    visited[6] = true;
                }
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
            break;
            
            case 6: 
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
                                if(valid[1] && !visited[1]) {
                    queueArray[addIdx++] = 1 + 1;
                    parent[1] = idx;
                    visited[1] = true;
                }
                                if(valid[2] && !visited[2]) {
                    queueArray[addIdx++] = 2 + 1;
                    parent[2] = idx;
                    visited[2] = true;
                }
                                if(valid[5] && !visited[5]) {
                    queueArray[addIdx++] = 5 + 1;
                    parent[5] = idx;
                    visited[5] = true;
                }
                                if(valid[7] && !visited[7]) {
                    queueArray[addIdx++] = 7 + 1;
                    parent[7] = idx;
                    visited[7] = true;
                }
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
            break;
            
            case 7: 
                                if(valid[1] && !visited[1]) {
                    queueArray[addIdx++] = 1 + 1;
                    parent[1] = idx;
                    visited[1] = true;
                }
                                if(valid[2] && !visited[2]) {
                    queueArray[addIdx++] = 2 + 1;
                    parent[2] = idx;
                    visited[2] = true;
                }
                                if(valid[3] && !visited[3]) {
                    queueArray[addIdx++] = 3 + 1;
                    parent[3] = idx;
                    visited[3] = true;
                }
                                if(valid[6] && !visited[6]) {
                    queueArray[addIdx++] = 6 + 1;
                    parent[6] = idx;
                    visited[6] = true;
                }
                                if(valid[8] && !visited[8]) {
                    queueArray[addIdx++] = 8 + 1;
                    parent[8] = idx;
                    visited[8] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
            break;
            
            case 8: 
                                if(valid[2] && !visited[2]) {
                    queueArray[addIdx++] = 2 + 1;
                    parent[2] = idx;
                    visited[2] = true;
                }
                                if(valid[3] && !visited[3]) {
                    queueArray[addIdx++] = 3 + 1;
                    parent[3] = idx;
                    visited[3] = true;
                }
                                if(valid[4] && !visited[4]) {
                    queueArray[addIdx++] = 4 + 1;
                    parent[4] = idx;
                    visited[4] = true;
                }
                                if(valid[7] && !visited[7]) {
                    queueArray[addIdx++] = 7 + 1;
                    parent[7] = idx;
                    visited[7] = true;
                }
                                if(valid[9] && !visited[9]) {
                    queueArray[addIdx++] = 9 + 1;
                    parent[9] = idx;
                    visited[9] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
                                if(valid[14] && !visited[14]) {
                    queueArray[addIdx++] = 14 + 1;
                    parent[14] = idx;
                    visited[14] = true;
                }
            break;
            
            case 9: 
                                if(valid[3] && !visited[3]) {
                    queueArray[addIdx++] = 3 + 1;
                    parent[3] = idx;
                    visited[3] = true;
                }
                                if(valid[4] && !visited[4]) {
                    queueArray[addIdx++] = 4 + 1;
                    parent[4] = idx;
                    visited[4] = true;
                }
                                if(valid[8] && !visited[8]) {
                    queueArray[addIdx++] = 8 + 1;
                    parent[8] = idx;
                    visited[8] = true;
                }
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
                                if(valid[14] && !visited[14]) {
                    queueArray[addIdx++] = 14 + 1;
                    parent[14] = idx;
                    visited[14] = true;
                }
            break;
            
            case 10: 
                                if(valid[5] && !visited[5]) {
                    queueArray[addIdx++] = 5 + 1;
                    parent[5] = idx;
                    visited[5] = true;
                }
                                if(valid[6] && !visited[6]) {
                    queueArray[addIdx++] = 6 + 1;
                    parent[6] = idx;
                    visited[6] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
                                if(valid[15] && !visited[15]) {
                    queueArray[addIdx++] = 15 + 1;
                    parent[15] = idx;
                    visited[15] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
            break;
            
            case 11: 
                                if(valid[5] && !visited[5]) {
                    queueArray[addIdx++] = 5 + 1;
                    parent[5] = idx;
                    visited[5] = true;
                }
                                if(valid[6] && !visited[6]) {
                    queueArray[addIdx++] = 6 + 1;
                    parent[6] = idx;
                    visited[6] = true;
                }
                                if(valid[7] && !visited[7]) {
                    queueArray[addIdx++] = 7 + 1;
                    parent[7] = idx;
                    visited[7] = true;
                }
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
                                if(valid[15] && !visited[15]) {
                    queueArray[addIdx++] = 15 + 1;
                    parent[15] = idx;
                    visited[15] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
            break;
            
            case 12: 
                                if(valid[6] && !visited[6]) {
                    queueArray[addIdx++] = 6 + 1;
                    parent[6] = idx;
                    visited[6] = true;
                }
                                if(valid[7] && !visited[7]) {
                    queueArray[addIdx++] = 7 + 1;
                    parent[7] = idx;
                    visited[7] = true;
                }
                                if(valid[8] && !visited[8]) {
                    queueArray[addIdx++] = 8 + 1;
                    parent[8] = idx;
                    visited[8] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
            break;
            
            case 13: 
                                if(valid[7] && !visited[7]) {
                    queueArray[addIdx++] = 7 + 1;
                    parent[7] = idx;
                    visited[7] = true;
                }
                                if(valid[8] && !visited[8]) {
                    queueArray[addIdx++] = 8 + 1;
                    parent[8] = idx;
                    visited[8] = true;
                }
                                if(valid[9] && !visited[9]) {
                    queueArray[addIdx++] = 9 + 1;
                    parent[9] = idx;
                    visited[9] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
                                if(valid[14] && !visited[14]) {
                    queueArray[addIdx++] = 14 + 1;
                    parent[14] = idx;
                    visited[14] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
                                if(valid[0] && !visited[0]) {
                    queueArray[addIdx++] = 0 + 1;
                    parent[0] = idx;
                    visited[0] = true;
                }
            break;
            
            case 14: 
                                if(valid[8] && !visited[8]) {
                    queueArray[addIdx++] = 8 + 1;
                    parent[8] = idx;
                    visited[8] = true;
                }
                                if(valid[9] && !visited[9]) {
                    queueArray[addIdx++] = 9 + 1;
                    parent[9] = idx;
                    visited[9] = true;
                }
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
                                if(valid[0] && !visited[0]) {
                    queueArray[addIdx++] = 0 + 1;
                    parent[0] = idx;
                    visited[0] = true;
                }
            break;
            
            case 15: 
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[20] && !visited[20]) {
                    queueArray[addIdx++] = 20 + 1;
                    parent[20] = idx;
                    visited[20] = true;
                }
                                if(valid[21] && !visited[21]) {
                    queueArray[addIdx++] = 21 + 1;
                    parent[21] = idx;
                    visited[21] = true;
                }
            break;
            
            case 16: 
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
                                if(valid[15] && !visited[15]) {
                    queueArray[addIdx++] = 15 + 1;
                    parent[15] = idx;
                    visited[15] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
                                if(valid[20] && !visited[20]) {
                    queueArray[addIdx++] = 20 + 1;
                    parent[20] = idx;
                    visited[20] = true;
                }
                                if(valid[21] && !visited[21]) {
                    queueArray[addIdx++] = 21 + 1;
                    parent[21] = idx;
                    visited[21] = true;
                }
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
            break;
            
            case 17: 
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
                                if(valid[21] && !visited[21]) {
                    queueArray[addIdx++] = 21 + 1;
                    parent[21] = idx;
                    visited[21] = true;
                }
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
            break;
            
            case 18: 
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
                                if(valid[14] && !visited[14]) {
                    queueArray[addIdx++] = 14 + 1;
                    parent[14] = idx;
                    visited[14] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
                                if(valid[0] && !visited[0]) {
                    queueArray[addIdx++] = 0 + 1;
                    parent[0] = idx;
                    visited[0] = true;
                }
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
            break;
            
            case 19: 
                                if(valid[1] && !visited[1]) {
                    queueArray[addIdx++] = 1 + 1;
                    parent[1] = idx;
                    visited[1] = true;
                }
                                if(valid[5] && !visited[5]) {
                    queueArray[addIdx++] = 5 + 1;
                    parent[5] = idx;
                    visited[5] = true;
                }
                                if(valid[6] && !visited[6]) {
                    queueArray[addIdx++] = 6 + 1;
                    parent[6] = idx;
                    visited[6] = true;
                }
            break;
            
            case 20: 
                                if(valid[15] && !visited[15]) {
                    queueArray[addIdx++] = 15 + 1;
                    parent[15] = idx;
                    visited[15] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[21] && !visited[21]) {
                    queueArray[addIdx++] = 21 + 1;
                    parent[21] = idx;
                    visited[21] = true;
                }
                                if(valid[25] && !visited[25]) {
                    queueArray[addIdx++] = 25 + 1;
                    parent[25] = idx;
                    visited[25] = true;
                }
                                if(valid[26] && !visited[26]) {
                    queueArray[addIdx++] = 26 + 1;
                    parent[26] = idx;
                    visited[26] = true;
                }
            break;
            
            case 21: 
                                if(valid[15] && !visited[15]) {
                    queueArray[addIdx++] = 15 + 1;
                    parent[15] = idx;
                    visited[15] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
                                if(valid[20] && !visited[20]) {
                    queueArray[addIdx++] = 20 + 1;
                    parent[20] = idx;
                    visited[20] = true;
                }
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
                                if(valid[25] && !visited[25]) {
                    queueArray[addIdx++] = 25 + 1;
                    parent[25] = idx;
                    visited[25] = true;
                }
                                if(valid[26] && !visited[26]) {
                    queueArray[addIdx++] = 26 + 1;
                    parent[26] = idx;
                    visited[26] = true;
                }
                                if(valid[27] && !visited[27]) {
                    queueArray[addIdx++] = 27 + 1;
                    parent[27] = idx;
                    visited[27] = true;
                }
            break;
            
            case 22: 
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
                                if(valid[21] && !visited[21]) {
                    queueArray[addIdx++] = 21 + 1;
                    parent[21] = idx;
                    visited[21] = true;
                }
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[26] && !visited[26]) {
                    queueArray[addIdx++] = 26 + 1;
                    parent[26] = idx;
                    visited[26] = true;
                }
                                if(valid[27] && !visited[27]) {
                    queueArray[addIdx++] = 27 + 1;
                    parent[27] = idx;
                    visited[27] = true;
                }
                                if(valid[28] && !visited[28]) {
                    queueArray[addIdx++] = 28 + 1;
                    parent[28] = idx;
                    visited[28] = true;
                }
            break;
            
            case 23: 
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
                                if(valid[0] && !visited[0]) {
                    queueArray[addIdx++] = 0 + 1;
                    parent[0] = idx;
                    visited[0] = true;
                }
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
                                if(valid[27] && !visited[27]) {
                    queueArray[addIdx++] = 27 + 1;
                    parent[27] = idx;
                    visited[27] = true;
                }
                                if(valid[28] && !visited[28]) {
                    queueArray[addIdx++] = 28 + 1;
                    parent[28] = idx;
                    visited[28] = true;
                }
                                if(valid[29] && !visited[29]) {
                    queueArray[addIdx++] = 29 + 1;
                    parent[29] = idx;
                    visited[29] = true;
                }
            break;
            
            case 24: 
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
                                if(valid[0] && !visited[0]) {
                    queueArray[addIdx++] = 0 + 1;
                    parent[0] = idx;
                    visited[0] = true;
                }
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[28] && !visited[28]) {
                    queueArray[addIdx++] = 28 + 1;
                    parent[28] = idx;
                    visited[28] = true;
                }
                                if(valid[29] && !visited[29]) {
                    queueArray[addIdx++] = 29 + 1;
                    parent[29] = idx;
                    visited[29] = true;
                }
            break;
            
            case 25: 
                                if(valid[20] && !visited[20]) {
                    queueArray[addIdx++] = 20 + 1;
                    parent[20] = idx;
                    visited[20] = true;
                }
                                if(valid[21] && !visited[21]) {
                    queueArray[addIdx++] = 21 + 1;
                    parent[21] = idx;
                    visited[21] = true;
                }
                                if(valid[26] && !visited[26]) {
                    queueArray[addIdx++] = 26 + 1;
                    parent[26] = idx;
                    visited[26] = true;
                }
                                if(valid[30] && !visited[30]) {
                    queueArray[addIdx++] = 30 + 1;
                    parent[30] = idx;
                    visited[30] = true;
                }
                                if(valid[31] && !visited[31]) {
                    queueArray[addIdx++] = 31 + 1;
                    parent[31] = idx;
                    visited[31] = true;
                }
            break;
            
            case 26: 
                                if(valid[20] && !visited[20]) {
                    queueArray[addIdx++] = 20 + 1;
                    parent[20] = idx;
                    visited[20] = true;
                }
                                if(valid[21] && !visited[21]) {
                    queueArray[addIdx++] = 21 + 1;
                    parent[21] = idx;
                    visited[21] = true;
                }
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
                                if(valid[25] && !visited[25]) {
                    queueArray[addIdx++] = 25 + 1;
                    parent[25] = idx;
                    visited[25] = true;
                }
                                if(valid[27] && !visited[27]) {
                    queueArray[addIdx++] = 27 + 1;
                    parent[27] = idx;
                    visited[27] = true;
                }
                                if(valid[30] && !visited[30]) {
                    queueArray[addIdx++] = 30 + 1;
                    parent[30] = idx;
                    visited[30] = true;
                }
                                if(valid[31] && !visited[31]) {
                    queueArray[addIdx++] = 31 + 1;
                    parent[31] = idx;
                    visited[31] = true;
                }
                                if(valid[32] && !visited[32]) {
                    queueArray[addIdx++] = 32 + 1;
                    parent[32] = idx;
                    visited[32] = true;
                }
            break;
            
            case 27: 
                                if(valid[21] && !visited[21]) {
                    queueArray[addIdx++] = 21 + 1;
                    parent[21] = idx;
                    visited[21] = true;
                }
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[26] && !visited[26]) {
                    queueArray[addIdx++] = 26 + 1;
                    parent[26] = idx;
                    visited[26] = true;
                }
                                if(valid[28] && !visited[28]) {
                    queueArray[addIdx++] = 28 + 1;
                    parent[28] = idx;
                    visited[28] = true;
                }
                                if(valid[31] && !visited[31]) {
                    queueArray[addIdx++] = 31 + 1;
                    parent[31] = idx;
                    visited[31] = true;
                }
                                if(valid[32] && !visited[32]) {
                    queueArray[addIdx++] = 32 + 1;
                    parent[32] = idx;
                    visited[32] = true;
                }
                                if(valid[33] && !visited[33]) {
                    queueArray[addIdx++] = 33 + 1;
                    parent[33] = idx;
                    visited[33] = true;
                }
            break;
            
            case 28: 
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
                                if(valid[27] && !visited[27]) {
                    queueArray[addIdx++] = 27 + 1;
                    parent[27] = idx;
                    visited[27] = true;
                }
                                if(valid[29] && !visited[29]) {
                    queueArray[addIdx++] = 29 + 1;
                    parent[29] = idx;
                    visited[29] = true;
                }
                                if(valid[32] && !visited[32]) {
                    queueArray[addIdx++] = 32 + 1;
                    parent[32] = idx;
                    visited[32] = true;
                }
                                if(valid[33] && !visited[33]) {
                    queueArray[addIdx++] = 33 + 1;
                    parent[33] = idx;
                    visited[33] = true;
                }
                                if(valid[34] && !visited[34]) {
                    queueArray[addIdx++] = 34 + 1;
                    parent[34] = idx;
                    visited[34] = true;
                }
            break;
            
            case 29: 
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
                                if(valid[28] && !visited[28]) {
                    queueArray[addIdx++] = 28 + 1;
                    parent[28] = idx;
                    visited[28] = true;
                }
                                if(valid[33] && !visited[33]) {
                    queueArray[addIdx++] = 33 + 1;
                    parent[33] = idx;
                    visited[33] = true;
                }
                                if(valid[34] && !visited[34]) {
                    queueArray[addIdx++] = 34 + 1;
                    parent[34] = idx;
                    visited[34] = true;
                }
            break;
            
            case 30: 
                                if(valid[25] && !visited[25]) {
                    queueArray[addIdx++] = 25 + 1;
                    parent[25] = idx;
                    visited[25] = true;
                }
                                if(valid[26] && !visited[26]) {
                    queueArray[addIdx++] = 26 + 1;
                    parent[26] = idx;
                    visited[26] = true;
                }
                                if(valid[31] && !visited[31]) {
                    queueArray[addIdx++] = 31 + 1;
                    parent[31] = idx;
                    visited[31] = true;
                }
            break;
            
            case 31: 
                                if(valid[25] && !visited[25]) {
                    queueArray[addIdx++] = 25 + 1;
                    parent[25] = idx;
                    visited[25] = true;
                }
                                if(valid[26] && !visited[26]) {
                    queueArray[addIdx++] = 26 + 1;
                    parent[26] = idx;
                    visited[26] = true;
                }
                                if(valid[27] && !visited[27]) {
                    queueArray[addIdx++] = 27 + 1;
                    parent[27] = idx;
                    visited[27] = true;
                }
                                if(valid[30] && !visited[30]) {
                    queueArray[addIdx++] = 30 + 1;
                    parent[30] = idx;
                    visited[30] = true;
                }
                                if(valid[32] && !visited[32]) {
                    queueArray[addIdx++] = 32 + 1;
                    parent[32] = idx;
                    visited[32] = true;
                }
            break;
            
            case 32: 
                                if(valid[26] && !visited[26]) {
                    queueArray[addIdx++] = 26 + 1;
                    parent[26] = idx;
                    visited[26] = true;
                }
                                if(valid[27] && !visited[27]) {
                    queueArray[addIdx++] = 27 + 1;
                    parent[27] = idx;
                    visited[27] = true;
                }
                                if(valid[28] && !visited[28]) {
                    queueArray[addIdx++] = 28 + 1;
                    parent[28] = idx;
                    visited[28] = true;
                }
                                if(valid[31] && !visited[31]) {
                    queueArray[addIdx++] = 31 + 1;
                    parent[31] = idx;
                    visited[31] = true;
                }
                                if(valid[33] && !visited[33]) {
                    queueArray[addIdx++] = 33 + 1;
                    parent[33] = idx;
                    visited[33] = true;
                }
            break;
            
            case 33: 
                                if(valid[27] && !visited[27]) {
                    queueArray[addIdx++] = 27 + 1;
                    parent[27] = idx;
                    visited[27] = true;
                }
                                if(valid[28] && !visited[28]) {
                    queueArray[addIdx++] = 28 + 1;
                    parent[28] = idx;
                    visited[28] = true;
                }
                                if(valid[29] && !visited[29]) {
                    queueArray[addIdx++] = 29 + 1;
                    parent[29] = idx;
                    visited[29] = true;
                }
                                if(valid[32] && !visited[32]) {
                    queueArray[addIdx++] = 32 + 1;
                    parent[32] = idx;
                    visited[32] = true;
                }
                                if(valid[34] && !visited[34]) {
                    queueArray[addIdx++] = 34 + 1;
                    parent[34] = idx;
                    visited[34] = true;
                }
            break;
            
            case 34: 
                                if(valid[28] && !visited[28]) {
                    queueArray[addIdx++] = 28 + 1;
                    parent[28] = idx;
                    visited[28] = true;
                }
                                if(valid[29] && !visited[29]) {
                    queueArray[addIdx++] = 29 + 1;
                    parent[29] = idx;
                    visited[29] = true;
                }
                                if(valid[33] && !visited[33]) {
                    queueArray[addIdx++] = 33 + 1;
                    parent[33] = idx;
                    visited[33] = true;
                }
            break;

        }
    }
    
    public static void incrementFloodfillNeighborsEast(int idx) {
        switch(idx) {            
            case 0: 
                                if(valid[2] && !visited[2]) {
                    queueArray[addIdx++] = 2 + 1;
                    parent[2] = idx;
                    visited[2] = true;
                }
                                if(valid[4] && !visited[4]) {
                    queueArray[addIdx++] = 4 + 1;
                    parent[4] = idx;
                    visited[4] = true;
                }
                                if(valid[9] && !visited[9]) {
                    queueArray[addIdx++] = 9 + 1;
                    parent[9] = idx;
                    visited[9] = true;
                }
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
            break;
            
            case 1: 
                                if(valid[3] && !visited[3]) {
                    queueArray[addIdx++] = 3 + 1;
                    parent[3] = idx;
                    visited[3] = true;
                }
                                if(valid[2] && !visited[2]) {
                    queueArray[addIdx++] = 2 + 1;
                    parent[2] = idx;
                    visited[2] = true;
                }
                                if(valid[7] && !visited[7]) {
                    queueArray[addIdx++] = 7 + 1;
                    parent[7] = idx;
                    visited[7] = true;
                }
                                if(valid[8] && !visited[8]) {
                    queueArray[addIdx++] = 8 + 1;
                    parent[8] = idx;
                    visited[8] = true;
                }
                                if(valid[9] && !visited[9]) {
                    queueArray[addIdx++] = 9 + 1;
                    parent[9] = idx;
                    visited[9] = true;
                }
            break;
            
            case 2: 
                                if(valid[1] && !visited[1]) {
                    queueArray[addIdx++] = 1 + 1;
                    parent[1] = idx;
                    visited[1] = true;
                }
                                if(valid[0] && !visited[0]) {
                    queueArray[addIdx++] = 0 + 1;
                    parent[0] = idx;
                    visited[0] = true;
                }
                                if(valid[8] && !visited[8]) {
                    queueArray[addIdx++] = 8 + 1;
                    parent[8] = idx;
                    visited[8] = true;
                }
                                if(valid[9] && !visited[9]) {
                    queueArray[addIdx++] = 9 + 1;
                    parent[9] = idx;
                    visited[9] = true;
                }
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
            break;
            
            case 3: 
                                if(valid[1] && !visited[1]) {
                    queueArray[addIdx++] = 1 + 1;
                    parent[1] = idx;
                    visited[1] = true;
                }
                                if(valid[7] && !visited[7]) {
                    queueArray[addIdx++] = 7 + 1;
                    parent[7] = idx;
                    visited[7] = true;
                }
                                if(valid[8] && !visited[8]) {
                    queueArray[addIdx++] = 8 + 1;
                    parent[8] = idx;
                    visited[8] = true;
                }
            break;
            
            case 4: 
                                if(valid[0] && !visited[0]) {
                    queueArray[addIdx++] = 0 + 1;
                    parent[0] = idx;
                    visited[0] = true;
                }
                                if(valid[5] && !visited[5]) {
                    queueArray[addIdx++] = 5 + 1;
                    parent[5] = idx;
                    visited[5] = true;
                }
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
            break;
            
            case 5: 
                                if(valid[4] && !visited[4]) {
                    queueArray[addIdx++] = 4 + 1;
                    parent[4] = idx;
                    visited[4] = true;
                }
                                if(valid[6] && !visited[6]) {
                    queueArray[addIdx++] = 6 + 1;
                    parent[6] = idx;
                    visited[6] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
            break;
            
            case 6: 
                                if(valid[5] && !visited[5]) {
                    queueArray[addIdx++] = 5 + 1;
                    parent[5] = idx;
                    visited[5] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
            break;
            
            case 7: 
                                if(valid[3] && !visited[3]) {
                    queueArray[addIdx++] = 3 + 1;
                    parent[3] = idx;
                    visited[3] = true;
                }
                                if(valid[1] && !visited[1]) {
                    queueArray[addIdx++] = 1 + 1;
                    parent[1] = idx;
                    visited[1] = true;
                }
                                if(valid[8] && !visited[8]) {
                    queueArray[addIdx++] = 8 + 1;
                    parent[8] = idx;
                    visited[8] = true;
                }
                                if(valid[14] && !visited[14]) {
                    queueArray[addIdx++] = 14 + 1;
                    parent[14] = idx;
                    visited[14] = true;
                }
                                if(valid[15] && !visited[15]) {
                    queueArray[addIdx++] = 15 + 1;
                    parent[15] = idx;
                    visited[15] = true;
                }
            break;
            
            case 8: 
                                if(valid[3] && !visited[3]) {
                    queueArray[addIdx++] = 3 + 1;
                    parent[3] = idx;
                    visited[3] = true;
                }
                                if(valid[1] && !visited[1]) {
                    queueArray[addIdx++] = 1 + 1;
                    parent[1] = idx;
                    visited[1] = true;
                }
                                if(valid[2] && !visited[2]) {
                    queueArray[addIdx++] = 2 + 1;
                    parent[2] = idx;
                    visited[2] = true;
                }
                                if(valid[7] && !visited[7]) {
                    queueArray[addIdx++] = 7 + 1;
                    parent[7] = idx;
                    visited[7] = true;
                }
                                if(valid[9] && !visited[9]) {
                    queueArray[addIdx++] = 9 + 1;
                    parent[9] = idx;
                    visited[9] = true;
                }
                                if(valid[14] && !visited[14]) {
                    queueArray[addIdx++] = 14 + 1;
                    parent[14] = idx;
                    visited[14] = true;
                }
                                if(valid[15] && !visited[15]) {
                    queueArray[addIdx++] = 15 + 1;
                    parent[15] = idx;
                    visited[15] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
            break;
            
            case 9: 
                                if(valid[1] && !visited[1]) {
                    queueArray[addIdx++] = 1 + 1;
                    parent[1] = idx;
                    visited[1] = true;
                }
                                if(valid[2] && !visited[2]) {
                    queueArray[addIdx++] = 2 + 1;
                    parent[2] = idx;
                    visited[2] = true;
                }
                                if(valid[0] && !visited[0]) {
                    queueArray[addIdx++] = 0 + 1;
                    parent[0] = idx;
                    visited[0] = true;
                }
                                if(valid[8] && !visited[8]) {
                    queueArray[addIdx++] = 8 + 1;
                    parent[8] = idx;
                    visited[8] = true;
                }
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[15] && !visited[15]) {
                    queueArray[addIdx++] = 15 + 1;
                    parent[15] = idx;
                    visited[15] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
            break;
            
            case 10: 
                                if(valid[2] && !visited[2]) {
                    queueArray[addIdx++] = 2 + 1;
                    parent[2] = idx;
                    visited[2] = true;
                }
                                if(valid[0] && !visited[0]) {
                    queueArray[addIdx++] = 0 + 1;
                    parent[0] = idx;
                    visited[0] = true;
                }
                                if(valid[4] && !visited[4]) {
                    queueArray[addIdx++] = 4 + 1;
                    parent[4] = idx;
                    visited[4] = true;
                }
                                if(valid[9] && !visited[9]) {
                    queueArray[addIdx++] = 9 + 1;
                    parent[9] = idx;
                    visited[9] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
            break;
            
            case 11: 
                                if(valid[0] && !visited[0]) {
                    queueArray[addIdx++] = 0 + 1;
                    parent[0] = idx;
                    visited[0] = true;
                }
                                if(valid[4] && !visited[4]) {
                    queueArray[addIdx++] = 4 + 1;
                    parent[4] = idx;
                    visited[4] = true;
                }
                                if(valid[5] && !visited[5]) {
                    queueArray[addIdx++] = 5 + 1;
                    parent[5] = idx;
                    visited[5] = true;
                }
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
            break;
            
            case 12: 
                                if(valid[4] && !visited[4]) {
                    queueArray[addIdx++] = 4 + 1;
                    parent[4] = idx;
                    visited[4] = true;
                }
                                if(valid[5] && !visited[5]) {
                    queueArray[addIdx++] = 5 + 1;
                    parent[5] = idx;
                    visited[5] = true;
                }
                                if(valid[6] && !visited[6]) {
                    queueArray[addIdx++] = 6 + 1;
                    parent[6] = idx;
                    visited[6] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
                                if(valid[20] && !visited[20]) {
                    queueArray[addIdx++] = 20 + 1;
                    parent[20] = idx;
                    visited[20] = true;
                }
            break;
            
            case 13: 
                                if(valid[5] && !visited[5]) {
                    queueArray[addIdx++] = 5 + 1;
                    parent[5] = idx;
                    visited[5] = true;
                }
                                if(valid[6] && !visited[6]) {
                    queueArray[addIdx++] = 6 + 1;
                    parent[6] = idx;
                    visited[6] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
                                if(valid[20] && !visited[20]) {
                    queueArray[addIdx++] = 20 + 1;
                    parent[20] = idx;
                    visited[20] = true;
                }
            break;
            
            case 14: 
                                if(valid[7] && !visited[7]) {
                    queueArray[addIdx++] = 7 + 1;
                    parent[7] = idx;
                    visited[7] = true;
                }
                                if(valid[8] && !visited[8]) {
                    queueArray[addIdx++] = 8 + 1;
                    parent[8] = idx;
                    visited[8] = true;
                }
                                if(valid[15] && !visited[15]) {
                    queueArray[addIdx++] = 15 + 1;
                    parent[15] = idx;
                    visited[15] = true;
                }
                                if(valid[21] && !visited[21]) {
                    queueArray[addIdx++] = 21 + 1;
                    parent[21] = idx;
                    visited[21] = true;
                }
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
            break;
            
            case 15: 
                                if(valid[7] && !visited[7]) {
                    queueArray[addIdx++] = 7 + 1;
                    parent[7] = idx;
                    visited[7] = true;
                }
                                if(valid[8] && !visited[8]) {
                    queueArray[addIdx++] = 8 + 1;
                    parent[8] = idx;
                    visited[8] = true;
                }
                                if(valid[9] && !visited[9]) {
                    queueArray[addIdx++] = 9 + 1;
                    parent[9] = idx;
                    visited[9] = true;
                }
                                if(valid[14] && !visited[14]) {
                    queueArray[addIdx++] = 14 + 1;
                    parent[14] = idx;
                    visited[14] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[21] && !visited[21]) {
                    queueArray[addIdx++] = 21 + 1;
                    parent[21] = idx;
                    visited[21] = true;
                }
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
            break;
            
            case 16: 
                                if(valid[8] && !visited[8]) {
                    queueArray[addIdx++] = 8 + 1;
                    parent[8] = idx;
                    visited[8] = true;
                }
                                if(valid[9] && !visited[9]) {
                    queueArray[addIdx++] = 9 + 1;
                    parent[9] = idx;
                    visited[9] = true;
                }
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[15] && !visited[15]) {
                    queueArray[addIdx++] = 15 + 1;
                    parent[15] = idx;
                    visited[15] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
            break;
            
            case 17: 
                                if(valid[9] && !visited[9]) {
                    queueArray[addIdx++] = 9 + 1;
                    parent[9] = idx;
                    visited[9] = true;
                }
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
                                if(valid[25] && !visited[25]) {
                    queueArray[addIdx++] = 25 + 1;
                    parent[25] = idx;
                    visited[25] = true;
                }
            break;
            
            case 18: 
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
                                if(valid[25] && !visited[25]) {
                    queueArray[addIdx++] = 25 + 1;
                    parent[25] = idx;
                    visited[25] = true;
                }
                                if(valid[26] && !visited[26]) {
                    queueArray[addIdx++] = 26 + 1;
                    parent[26] = idx;
                    visited[26] = true;
                }
            break;
            
            case 19: 
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
                                if(valid[20] && !visited[20]) {
                    queueArray[addIdx++] = 20 + 1;
                    parent[20] = idx;
                    visited[20] = true;
                }
                                if(valid[25] && !visited[25]) {
                    queueArray[addIdx++] = 25 + 1;
                    parent[25] = idx;
                    visited[25] = true;
                }
                                if(valid[26] && !visited[26]) {
                    queueArray[addIdx++] = 26 + 1;
                    parent[26] = idx;
                    visited[26] = true;
                }
                                if(valid[27] && !visited[27]) {
                    queueArray[addIdx++] = 27 + 1;
                    parent[27] = idx;
                    visited[27] = true;
                }
            break;
            
            case 20: 
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
                                if(valid[26] && !visited[26]) {
                    queueArray[addIdx++] = 26 + 1;
                    parent[26] = idx;
                    visited[26] = true;
                }
                                if(valid[27] && !visited[27]) {
                    queueArray[addIdx++] = 27 + 1;
                    parent[27] = idx;
                    visited[27] = true;
                }
            break;
            
            case 21: 
                                if(valid[14] && !visited[14]) {
                    queueArray[addIdx++] = 14 + 1;
                    parent[14] = idx;
                    visited[14] = true;
                }
                                if(valid[15] && !visited[15]) {
                    queueArray[addIdx++] = 15 + 1;
                    parent[15] = idx;
                    visited[15] = true;
                }
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
                                if(valid[28] && !visited[28]) {
                    queueArray[addIdx++] = 28 + 1;
                    parent[28] = idx;
                    visited[28] = true;
                }
                                if(valid[29] && !visited[29]) {
                    queueArray[addIdx++] = 29 + 1;
                    parent[29] = idx;
                    visited[29] = true;
                }
            break;
            
            case 22: 
                                if(valid[14] && !visited[14]) {
                    queueArray[addIdx++] = 14 + 1;
                    parent[14] = idx;
                    visited[14] = true;
                }
                                if(valid[15] && !visited[15]) {
                    queueArray[addIdx++] = 15 + 1;
                    parent[15] = idx;
                    visited[15] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[21] && !visited[21]) {
                    queueArray[addIdx++] = 21 + 1;
                    parent[21] = idx;
                    visited[21] = true;
                }
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[28] && !visited[28]) {
                    queueArray[addIdx++] = 28 + 1;
                    parent[28] = idx;
                    visited[28] = true;
                }
                                if(valid[29] && !visited[29]) {
                    queueArray[addIdx++] = 29 + 1;
                    parent[29] = idx;
                    visited[29] = true;
                }
                                if(valid[30] && !visited[30]) {
                    queueArray[addIdx++] = 30 + 1;
                    parent[30] = idx;
                    visited[30] = true;
                }
            break;
            
            case 23: 
                                if(valid[15] && !visited[15]) {
                    queueArray[addIdx++] = 15 + 1;
                    parent[15] = idx;
                    visited[15] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
                                if(valid[29] && !visited[29]) {
                    queueArray[addIdx++] = 29 + 1;
                    parent[29] = idx;
                    visited[29] = true;
                }
                                if(valid[30] && !visited[30]) {
                    queueArray[addIdx++] = 30 + 1;
                    parent[30] = idx;
                    visited[30] = true;
                }
                                if(valid[31] && !visited[31]) {
                    queueArray[addIdx++] = 31 + 1;
                    parent[31] = idx;
                    visited[31] = true;
                }
            break;
            
            case 24: 
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[25] && !visited[25]) {
                    queueArray[addIdx++] = 25 + 1;
                    parent[25] = idx;
                    visited[25] = true;
                }
                                if(valid[30] && !visited[30]) {
                    queueArray[addIdx++] = 30 + 1;
                    parent[30] = idx;
                    visited[30] = true;
                }
                                if(valid[31] && !visited[31]) {
                    queueArray[addIdx++] = 31 + 1;
                    parent[31] = idx;
                    visited[31] = true;
                }
                                if(valid[32] && !visited[32]) {
                    queueArray[addIdx++] = 32 + 1;
                    parent[32] = idx;
                    visited[32] = true;
                }
            break;
            
            case 25: 
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
                                if(valid[26] && !visited[26]) {
                    queueArray[addIdx++] = 26 + 1;
                    parent[26] = idx;
                    visited[26] = true;
                }
                                if(valid[31] && !visited[31]) {
                    queueArray[addIdx++] = 31 + 1;
                    parent[31] = idx;
                    visited[31] = true;
                }
                                if(valid[32] && !visited[32]) {
                    queueArray[addIdx++] = 32 + 1;
                    parent[32] = idx;
                    visited[32] = true;
                }
                                if(valid[33] && !visited[33]) {
                    queueArray[addIdx++] = 33 + 1;
                    parent[33] = idx;
                    visited[33] = true;
                }
            break;
            
            case 26: 
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
                                if(valid[20] && !visited[20]) {
                    queueArray[addIdx++] = 20 + 1;
                    parent[20] = idx;
                    visited[20] = true;
                }
                                if(valid[25] && !visited[25]) {
                    queueArray[addIdx++] = 25 + 1;
                    parent[25] = idx;
                    visited[25] = true;
                }
                                if(valid[27] && !visited[27]) {
                    queueArray[addIdx++] = 27 + 1;
                    parent[27] = idx;
                    visited[27] = true;
                }
                                if(valid[32] && !visited[32]) {
                    queueArray[addIdx++] = 32 + 1;
                    parent[32] = idx;
                    visited[32] = true;
                }
                                if(valid[33] && !visited[33]) {
                    queueArray[addIdx++] = 33 + 1;
                    parent[33] = idx;
                    visited[33] = true;
                }
                                if(valid[34] && !visited[34]) {
                    queueArray[addIdx++] = 34 + 1;
                    parent[34] = idx;
                    visited[34] = true;
                }
            break;
            
            case 27: 
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
                                if(valid[20] && !visited[20]) {
                    queueArray[addIdx++] = 20 + 1;
                    parent[20] = idx;
                    visited[20] = true;
                }
                                if(valid[26] && !visited[26]) {
                    queueArray[addIdx++] = 26 + 1;
                    parent[26] = idx;
                    visited[26] = true;
                }
                                if(valid[33] && !visited[33]) {
                    queueArray[addIdx++] = 33 + 1;
                    parent[33] = idx;
                    visited[33] = true;
                }
                                if(valid[34] && !visited[34]) {
                    queueArray[addIdx++] = 34 + 1;
                    parent[34] = idx;
                    visited[34] = true;
                }
            break;
            
            case 28: 
                                if(valid[21] && !visited[21]) {
                    queueArray[addIdx++] = 21 + 1;
                    parent[21] = idx;
                    visited[21] = true;
                }
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
                                if(valid[29] && !visited[29]) {
                    queueArray[addIdx++] = 29 + 1;
                    parent[29] = idx;
                    visited[29] = true;
                }
            break;
            
            case 29: 
                                if(valid[21] && !visited[21]) {
                    queueArray[addIdx++] = 21 + 1;
                    parent[21] = idx;
                    visited[21] = true;
                }
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[28] && !visited[28]) {
                    queueArray[addIdx++] = 28 + 1;
                    parent[28] = idx;
                    visited[28] = true;
                }
                                if(valid[30] && !visited[30]) {
                    queueArray[addIdx++] = 30 + 1;
                    parent[30] = idx;
                    visited[30] = true;
                }
            break;
            
            case 30: 
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
                                if(valid[29] && !visited[29]) {
                    queueArray[addIdx++] = 29 + 1;
                    parent[29] = idx;
                    visited[29] = true;
                }
                                if(valid[31] && !visited[31]) {
                    queueArray[addIdx++] = 31 + 1;
                    parent[31] = idx;
                    visited[31] = true;
                }
            break;
            
            case 31: 
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
                                if(valid[25] && !visited[25]) {
                    queueArray[addIdx++] = 25 + 1;
                    parent[25] = idx;
                    visited[25] = true;
                }
                                if(valid[30] && !visited[30]) {
                    queueArray[addIdx++] = 30 + 1;
                    parent[30] = idx;
                    visited[30] = true;
                }
                                if(valid[32] && !visited[32]) {
                    queueArray[addIdx++] = 32 + 1;
                    parent[32] = idx;
                    visited[32] = true;
                }
            break;
            
            case 32: 
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
                                if(valid[25] && !visited[25]) {
                    queueArray[addIdx++] = 25 + 1;
                    parent[25] = idx;
                    visited[25] = true;
                }
                                if(valid[26] && !visited[26]) {
                    queueArray[addIdx++] = 26 + 1;
                    parent[26] = idx;
                    visited[26] = true;
                }
                                if(valid[31] && !visited[31]) {
                    queueArray[addIdx++] = 31 + 1;
                    parent[31] = idx;
                    visited[31] = true;
                }
                                if(valid[33] && !visited[33]) {
                    queueArray[addIdx++] = 33 + 1;
                    parent[33] = idx;
                    visited[33] = true;
                }
            break;
            
            case 33: 
                                if(valid[25] && !visited[25]) {
                    queueArray[addIdx++] = 25 + 1;
                    parent[25] = idx;
                    visited[25] = true;
                }
                                if(valid[26] && !visited[26]) {
                    queueArray[addIdx++] = 26 + 1;
                    parent[26] = idx;
                    visited[26] = true;
                }
                                if(valid[27] && !visited[27]) {
                    queueArray[addIdx++] = 27 + 1;
                    parent[27] = idx;
                    visited[27] = true;
                }
                                if(valid[32] && !visited[32]) {
                    queueArray[addIdx++] = 32 + 1;
                    parent[32] = idx;
                    visited[32] = true;
                }
                                if(valid[34] && !visited[34]) {
                    queueArray[addIdx++] = 34 + 1;
                    parent[34] = idx;
                    visited[34] = true;
                }
            break;
            
            case 34: 
                                if(valid[26] && !visited[26]) {
                    queueArray[addIdx++] = 26 + 1;
                    parent[26] = idx;
                    visited[26] = true;
                }
                                if(valid[27] && !visited[27]) {
                    queueArray[addIdx++] = 27 + 1;
                    parent[27] = idx;
                    visited[27] = true;
                }
                                if(valid[33] && !visited[33]) {
                    queueArray[addIdx++] = 33 + 1;
                    parent[33] = idx;
                    visited[33] = true;
                }
            break;

        }
    }
    
    public static void incrementFloodfillNeighborsWest(int idx) {
        switch(idx) {            
            case 0: 
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
                                if(valid[25] && !visited[25]) {
                    queueArray[addIdx++] = 25 + 1;
                    parent[25] = idx;
                    visited[25] = true;
                }
                                if(valid[30] && !visited[30]) {
                    queueArray[addIdx++] = 30 + 1;
                    parent[30] = idx;
                    visited[30] = true;
                }
                                if(valid[32] && !visited[32]) {
                    queueArray[addIdx++] = 32 + 1;
                    parent[32] = idx;
                    visited[32] = true;
                }
            break;
            
            case 1: 
                                if(valid[31] && !visited[31]) {
                    queueArray[addIdx++] = 31 + 1;
                    parent[31] = idx;
                    visited[31] = true;
                }
                                if(valid[2] && !visited[2]) {
                    queueArray[addIdx++] = 2 + 1;
                    parent[2] = idx;
                    visited[2] = true;
                }
                                if(valid[7] && !visited[7]) {
                    queueArray[addIdx++] = 7 + 1;
                    parent[7] = idx;
                    visited[7] = true;
                }
                                if(valid[8] && !visited[8]) {
                    queueArray[addIdx++] = 8 + 1;
                    parent[8] = idx;
                    visited[8] = true;
                }
                                if(valid[9] && !visited[9]) {
                    queueArray[addIdx++] = 9 + 1;
                    parent[9] = idx;
                    visited[9] = true;
                }
            break;
            
            case 2: 
                                if(valid[1] && !visited[1]) {
                    queueArray[addIdx++] = 1 + 1;
                    parent[1] = idx;
                    visited[1] = true;
                }
                                if(valid[3] && !visited[3]) {
                    queueArray[addIdx++] = 3 + 1;
                    parent[3] = idx;
                    visited[3] = true;
                }
                                if(valid[8] && !visited[8]) {
                    queueArray[addIdx++] = 8 + 1;
                    parent[8] = idx;
                    visited[8] = true;
                }
                                if(valid[9] && !visited[9]) {
                    queueArray[addIdx++] = 9 + 1;
                    parent[9] = idx;
                    visited[9] = true;
                }
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
            break;
            
            case 3: 
                                if(valid[2] && !visited[2]) {
                    queueArray[addIdx++] = 2 + 1;
                    parent[2] = idx;
                    visited[2] = true;
                }
                                if(valid[4] && !visited[4]) {
                    queueArray[addIdx++] = 4 + 1;
                    parent[4] = idx;
                    visited[4] = true;
                }
                                if(valid[9] && !visited[9]) {
                    queueArray[addIdx++] = 9 + 1;
                    parent[9] = idx;
                    visited[9] = true;
                }
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
            break;
            
            case 4: 
                                if(valid[3] && !visited[3]) {
                    queueArray[addIdx++] = 3 + 1;
                    parent[3] = idx;
                    visited[3] = true;
                }
                                if(valid[5] && !visited[5]) {
                    queueArray[addIdx++] = 5 + 1;
                    parent[5] = idx;
                    visited[5] = true;
                }
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
            break;
            
            case 5: 
                                if(valid[4] && !visited[4]) {
                    queueArray[addIdx++] = 4 + 1;
                    parent[4] = idx;
                    visited[4] = true;
                }
                                if(valid[6] && !visited[6]) {
                    queueArray[addIdx++] = 6 + 1;
                    parent[6] = idx;
                    visited[6] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
            break;
            
            case 6: 
                                if(valid[5] && !visited[5]) {
                    queueArray[addIdx++] = 5 + 1;
                    parent[5] = idx;
                    visited[5] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
            break;
            
            case 7: 
                                if(valid[31] && !visited[31]) {
                    queueArray[addIdx++] = 31 + 1;
                    parent[31] = idx;
                    visited[31] = true;
                }
                                if(valid[1] && !visited[1]) {
                    queueArray[addIdx++] = 1 + 1;
                    parent[1] = idx;
                    visited[1] = true;
                }
                                if(valid[8] && !visited[8]) {
                    queueArray[addIdx++] = 8 + 1;
                    parent[8] = idx;
                    visited[8] = true;
                }
                                if(valid[14] && !visited[14]) {
                    queueArray[addIdx++] = 14 + 1;
                    parent[14] = idx;
                    visited[14] = true;
                }
                                if(valid[15] && !visited[15]) {
                    queueArray[addIdx++] = 15 + 1;
                    parent[15] = idx;
                    visited[15] = true;
                }
            break;
            
            case 8: 
                                if(valid[31] && !visited[31]) {
                    queueArray[addIdx++] = 31 + 1;
                    parent[31] = idx;
                    visited[31] = true;
                }
                                if(valid[1] && !visited[1]) {
                    queueArray[addIdx++] = 1 + 1;
                    parent[1] = idx;
                    visited[1] = true;
                }
                                if(valid[2] && !visited[2]) {
                    queueArray[addIdx++] = 2 + 1;
                    parent[2] = idx;
                    visited[2] = true;
                }
                                if(valid[7] && !visited[7]) {
                    queueArray[addIdx++] = 7 + 1;
                    parent[7] = idx;
                    visited[7] = true;
                }
                                if(valid[9] && !visited[9]) {
                    queueArray[addIdx++] = 9 + 1;
                    parent[9] = idx;
                    visited[9] = true;
                }
                                if(valid[14] && !visited[14]) {
                    queueArray[addIdx++] = 14 + 1;
                    parent[14] = idx;
                    visited[14] = true;
                }
                                if(valid[15] && !visited[15]) {
                    queueArray[addIdx++] = 15 + 1;
                    parent[15] = idx;
                    visited[15] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
            break;
            
            case 9: 
                                if(valid[1] && !visited[1]) {
                    queueArray[addIdx++] = 1 + 1;
                    parent[1] = idx;
                    visited[1] = true;
                }
                                if(valid[2] && !visited[2]) {
                    queueArray[addIdx++] = 2 + 1;
                    parent[2] = idx;
                    visited[2] = true;
                }
                                if(valid[3] && !visited[3]) {
                    queueArray[addIdx++] = 3 + 1;
                    parent[3] = idx;
                    visited[3] = true;
                }
                                if(valid[8] && !visited[8]) {
                    queueArray[addIdx++] = 8 + 1;
                    parent[8] = idx;
                    visited[8] = true;
                }
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[15] && !visited[15]) {
                    queueArray[addIdx++] = 15 + 1;
                    parent[15] = idx;
                    visited[15] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
            break;
            
            case 10: 
                                if(valid[2] && !visited[2]) {
                    queueArray[addIdx++] = 2 + 1;
                    parent[2] = idx;
                    visited[2] = true;
                }
                                if(valid[3] && !visited[3]) {
                    queueArray[addIdx++] = 3 + 1;
                    parent[3] = idx;
                    visited[3] = true;
                }
                                if(valid[4] && !visited[4]) {
                    queueArray[addIdx++] = 4 + 1;
                    parent[4] = idx;
                    visited[4] = true;
                }
                                if(valid[9] && !visited[9]) {
                    queueArray[addIdx++] = 9 + 1;
                    parent[9] = idx;
                    visited[9] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
            break;
            
            case 11: 
                                if(valid[3] && !visited[3]) {
                    queueArray[addIdx++] = 3 + 1;
                    parent[3] = idx;
                    visited[3] = true;
                }
                                if(valid[4] && !visited[4]) {
                    queueArray[addIdx++] = 4 + 1;
                    parent[4] = idx;
                    visited[4] = true;
                }
                                if(valid[5] && !visited[5]) {
                    queueArray[addIdx++] = 5 + 1;
                    parent[5] = idx;
                    visited[5] = true;
                }
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
            break;
            
            case 12: 
                                if(valid[4] && !visited[4]) {
                    queueArray[addIdx++] = 4 + 1;
                    parent[4] = idx;
                    visited[4] = true;
                }
                                if(valid[5] && !visited[5]) {
                    queueArray[addIdx++] = 5 + 1;
                    parent[5] = idx;
                    visited[5] = true;
                }
                                if(valid[6] && !visited[6]) {
                    queueArray[addIdx++] = 6 + 1;
                    parent[6] = idx;
                    visited[6] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
                                if(valid[20] && !visited[20]) {
                    queueArray[addIdx++] = 20 + 1;
                    parent[20] = idx;
                    visited[20] = true;
                }
            break;
            
            case 13: 
                                if(valid[5] && !visited[5]) {
                    queueArray[addIdx++] = 5 + 1;
                    parent[5] = idx;
                    visited[5] = true;
                }
                                if(valid[6] && !visited[6]) {
                    queueArray[addIdx++] = 6 + 1;
                    parent[6] = idx;
                    visited[6] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
                                if(valid[20] && !visited[20]) {
                    queueArray[addIdx++] = 20 + 1;
                    parent[20] = idx;
                    visited[20] = true;
                }
            break;
            
            case 14: 
                                if(valid[7] && !visited[7]) {
                    queueArray[addIdx++] = 7 + 1;
                    parent[7] = idx;
                    visited[7] = true;
                }
                                if(valid[8] && !visited[8]) {
                    queueArray[addIdx++] = 8 + 1;
                    parent[8] = idx;
                    visited[8] = true;
                }
                                if(valid[15] && !visited[15]) {
                    queueArray[addIdx++] = 15 + 1;
                    parent[15] = idx;
                    visited[15] = true;
                }
                                if(valid[21] && !visited[21]) {
                    queueArray[addIdx++] = 21 + 1;
                    parent[21] = idx;
                    visited[21] = true;
                }
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
            break;
            
            case 15: 
                                if(valid[7] && !visited[7]) {
                    queueArray[addIdx++] = 7 + 1;
                    parent[7] = idx;
                    visited[7] = true;
                }
                                if(valid[8] && !visited[8]) {
                    queueArray[addIdx++] = 8 + 1;
                    parent[8] = idx;
                    visited[8] = true;
                }
                                if(valid[9] && !visited[9]) {
                    queueArray[addIdx++] = 9 + 1;
                    parent[9] = idx;
                    visited[9] = true;
                }
                                if(valid[14] && !visited[14]) {
                    queueArray[addIdx++] = 14 + 1;
                    parent[14] = idx;
                    visited[14] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[21] && !visited[21]) {
                    queueArray[addIdx++] = 21 + 1;
                    parent[21] = idx;
                    visited[21] = true;
                }
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
            break;
            
            case 16: 
                                if(valid[8] && !visited[8]) {
                    queueArray[addIdx++] = 8 + 1;
                    parent[8] = idx;
                    visited[8] = true;
                }
                                if(valid[9] && !visited[9]) {
                    queueArray[addIdx++] = 9 + 1;
                    parent[9] = idx;
                    visited[9] = true;
                }
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[15] && !visited[15]) {
                    queueArray[addIdx++] = 15 + 1;
                    parent[15] = idx;
                    visited[15] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
            break;
            
            case 17: 
                                if(valid[9] && !visited[9]) {
                    queueArray[addIdx++] = 9 + 1;
                    parent[9] = idx;
                    visited[9] = true;
                }
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
                                if(valid[25] && !visited[25]) {
                    queueArray[addIdx++] = 25 + 1;
                    parent[25] = idx;
                    visited[25] = true;
                }
            break;
            
            case 18: 
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
                                if(valid[25] && !visited[25]) {
                    queueArray[addIdx++] = 25 + 1;
                    parent[25] = idx;
                    visited[25] = true;
                }
                                if(valid[26] && !visited[26]) {
                    queueArray[addIdx++] = 26 + 1;
                    parent[26] = idx;
                    visited[26] = true;
                }
            break;
            
            case 19: 
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
                                if(valid[20] && !visited[20]) {
                    queueArray[addIdx++] = 20 + 1;
                    parent[20] = idx;
                    visited[20] = true;
                }
                                if(valid[25] && !visited[25]) {
                    queueArray[addIdx++] = 25 + 1;
                    parent[25] = idx;
                    visited[25] = true;
                }
                                if(valid[26] && !visited[26]) {
                    queueArray[addIdx++] = 26 + 1;
                    parent[26] = idx;
                    visited[26] = true;
                }
                                if(valid[27] && !visited[27]) {
                    queueArray[addIdx++] = 27 + 1;
                    parent[27] = idx;
                    visited[27] = true;
                }
            break;
            
            case 20: 
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
                                if(valid[26] && !visited[26]) {
                    queueArray[addIdx++] = 26 + 1;
                    parent[26] = idx;
                    visited[26] = true;
                }
                                if(valid[27] && !visited[27]) {
                    queueArray[addIdx++] = 27 + 1;
                    parent[27] = idx;
                    visited[27] = true;
                }
            break;
            
            case 21: 
                                if(valid[14] && !visited[14]) {
                    queueArray[addIdx++] = 14 + 1;
                    parent[14] = idx;
                    visited[14] = true;
                }
                                if(valid[15] && !visited[15]) {
                    queueArray[addIdx++] = 15 + 1;
                    parent[15] = idx;
                    visited[15] = true;
                }
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
                                if(valid[28] && !visited[28]) {
                    queueArray[addIdx++] = 28 + 1;
                    parent[28] = idx;
                    visited[28] = true;
                }
                                if(valid[29] && !visited[29]) {
                    queueArray[addIdx++] = 29 + 1;
                    parent[29] = idx;
                    visited[29] = true;
                }
            break;
            
            case 22: 
                                if(valid[14] && !visited[14]) {
                    queueArray[addIdx++] = 14 + 1;
                    parent[14] = idx;
                    visited[14] = true;
                }
                                if(valid[15] && !visited[15]) {
                    queueArray[addIdx++] = 15 + 1;
                    parent[15] = idx;
                    visited[15] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[21] && !visited[21]) {
                    queueArray[addIdx++] = 21 + 1;
                    parent[21] = idx;
                    visited[21] = true;
                }
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[28] && !visited[28]) {
                    queueArray[addIdx++] = 28 + 1;
                    parent[28] = idx;
                    visited[28] = true;
                }
                                if(valid[29] && !visited[29]) {
                    queueArray[addIdx++] = 29 + 1;
                    parent[29] = idx;
                    visited[29] = true;
                }
                                if(valid[30] && !visited[30]) {
                    queueArray[addIdx++] = 30 + 1;
                    parent[30] = idx;
                    visited[30] = true;
                }
            break;
            
            case 23: 
                                if(valid[15] && !visited[15]) {
                    queueArray[addIdx++] = 15 + 1;
                    parent[15] = idx;
                    visited[15] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
                                if(valid[29] && !visited[29]) {
                    queueArray[addIdx++] = 29 + 1;
                    parent[29] = idx;
                    visited[29] = true;
                }
                                if(valid[30] && !visited[30]) {
                    queueArray[addIdx++] = 30 + 1;
                    parent[30] = idx;
                    visited[30] = true;
                }
                                if(valid[0] && !visited[0]) {
                    queueArray[addIdx++] = 0 + 1;
                    parent[0] = idx;
                    visited[0] = true;
                }
            break;
            
            case 24: 
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[25] && !visited[25]) {
                    queueArray[addIdx++] = 25 + 1;
                    parent[25] = idx;
                    visited[25] = true;
                }
                                if(valid[30] && !visited[30]) {
                    queueArray[addIdx++] = 30 + 1;
                    parent[30] = idx;
                    visited[30] = true;
                }
                                if(valid[0] && !visited[0]) {
                    queueArray[addIdx++] = 0 + 1;
                    parent[0] = idx;
                    visited[0] = true;
                }
                                if(valid[32] && !visited[32]) {
                    queueArray[addIdx++] = 32 + 1;
                    parent[32] = idx;
                    visited[32] = true;
                }
            break;
            
            case 25: 
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
                                if(valid[26] && !visited[26]) {
                    queueArray[addIdx++] = 26 + 1;
                    parent[26] = idx;
                    visited[26] = true;
                }
                                if(valid[0] && !visited[0]) {
                    queueArray[addIdx++] = 0 + 1;
                    parent[0] = idx;
                    visited[0] = true;
                }
                                if(valid[32] && !visited[32]) {
                    queueArray[addIdx++] = 32 + 1;
                    parent[32] = idx;
                    visited[32] = true;
                }
                                if(valid[33] && !visited[33]) {
                    queueArray[addIdx++] = 33 + 1;
                    parent[33] = idx;
                    visited[33] = true;
                }
            break;
            
            case 26: 
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
                                if(valid[20] && !visited[20]) {
                    queueArray[addIdx++] = 20 + 1;
                    parent[20] = idx;
                    visited[20] = true;
                }
                                if(valid[25] && !visited[25]) {
                    queueArray[addIdx++] = 25 + 1;
                    parent[25] = idx;
                    visited[25] = true;
                }
                                if(valid[27] && !visited[27]) {
                    queueArray[addIdx++] = 27 + 1;
                    parent[27] = idx;
                    visited[27] = true;
                }
                                if(valid[32] && !visited[32]) {
                    queueArray[addIdx++] = 32 + 1;
                    parent[32] = idx;
                    visited[32] = true;
                }
                                if(valid[33] && !visited[33]) {
                    queueArray[addIdx++] = 33 + 1;
                    parent[33] = idx;
                    visited[33] = true;
                }
                                if(valid[34] && !visited[34]) {
                    queueArray[addIdx++] = 34 + 1;
                    parent[34] = idx;
                    visited[34] = true;
                }
            break;
            
            case 27: 
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
                                if(valid[20] && !visited[20]) {
                    queueArray[addIdx++] = 20 + 1;
                    parent[20] = idx;
                    visited[20] = true;
                }
                                if(valid[26] && !visited[26]) {
                    queueArray[addIdx++] = 26 + 1;
                    parent[26] = idx;
                    visited[26] = true;
                }
                                if(valid[33] && !visited[33]) {
                    queueArray[addIdx++] = 33 + 1;
                    parent[33] = idx;
                    visited[33] = true;
                }
                                if(valid[34] && !visited[34]) {
                    queueArray[addIdx++] = 34 + 1;
                    parent[34] = idx;
                    visited[34] = true;
                }
            break;
            
            case 28: 
                                if(valid[21] && !visited[21]) {
                    queueArray[addIdx++] = 21 + 1;
                    parent[21] = idx;
                    visited[21] = true;
                }
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
                                if(valid[29] && !visited[29]) {
                    queueArray[addIdx++] = 29 + 1;
                    parent[29] = idx;
                    visited[29] = true;
                }
            break;
            
            case 29: 
                                if(valid[21] && !visited[21]) {
                    queueArray[addIdx++] = 21 + 1;
                    parent[21] = idx;
                    visited[21] = true;
                }
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[28] && !visited[28]) {
                    queueArray[addIdx++] = 28 + 1;
                    parent[28] = idx;
                    visited[28] = true;
                }
                                if(valid[30] && !visited[30]) {
                    queueArray[addIdx++] = 30 + 1;
                    parent[30] = idx;
                    visited[30] = true;
                }
            break;
            
            case 30: 
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
                                if(valid[29] && !visited[29]) {
                    queueArray[addIdx++] = 29 + 1;
                    parent[29] = idx;
                    visited[29] = true;
                }
                                if(valid[0] && !visited[0]) {
                    queueArray[addIdx++] = 0 + 1;
                    parent[0] = idx;
                    visited[0] = true;
                }
            break;
            
            case 31: 
                                if(valid[1] && !visited[1]) {
                    queueArray[addIdx++] = 1 + 1;
                    parent[1] = idx;
                    visited[1] = true;
                }
                                if(valid[7] && !visited[7]) {
                    queueArray[addIdx++] = 7 + 1;
                    parent[7] = idx;
                    visited[7] = true;
                }
                                if(valid[8] && !visited[8]) {
                    queueArray[addIdx++] = 8 + 1;
                    parent[8] = idx;
                    visited[8] = true;
                }
            break;
            
            case 32: 
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
                                if(valid[25] && !visited[25]) {
                    queueArray[addIdx++] = 25 + 1;
                    parent[25] = idx;
                    visited[25] = true;
                }
                                if(valid[26] && !visited[26]) {
                    queueArray[addIdx++] = 26 + 1;
                    parent[26] = idx;
                    visited[26] = true;
                }
                                if(valid[0] && !visited[0]) {
                    queueArray[addIdx++] = 0 + 1;
                    parent[0] = idx;
                    visited[0] = true;
                }
                                if(valid[33] && !visited[33]) {
                    queueArray[addIdx++] = 33 + 1;
                    parent[33] = idx;
                    visited[33] = true;
                }
            break;
            
            case 33: 
                                if(valid[25] && !visited[25]) {
                    queueArray[addIdx++] = 25 + 1;
                    parent[25] = idx;
                    visited[25] = true;
                }
                                if(valid[26] && !visited[26]) {
                    queueArray[addIdx++] = 26 + 1;
                    parent[26] = idx;
                    visited[26] = true;
                }
                                if(valid[27] && !visited[27]) {
                    queueArray[addIdx++] = 27 + 1;
                    parent[27] = idx;
                    visited[27] = true;
                }
                                if(valid[32] && !visited[32]) {
                    queueArray[addIdx++] = 32 + 1;
                    parent[32] = idx;
                    visited[32] = true;
                }
                                if(valid[34] && !visited[34]) {
                    queueArray[addIdx++] = 34 + 1;
                    parent[34] = idx;
                    visited[34] = true;
                }
            break;
            
            case 34: 
                                if(valid[26] && !visited[26]) {
                    queueArray[addIdx++] = 26 + 1;
                    parent[26] = idx;
                    visited[26] = true;
                }
                                if(valid[27] && !visited[27]) {
                    queueArray[addIdx++] = 27 + 1;
                    parent[27] = idx;
                    visited[27] = true;
                }
                                if(valid[33] && !visited[33]) {
                    queueArray[addIdx++] = 33 + 1;
                    parent[33] = idx;
                    visited[33] = true;
                }
            break;

        }
    }
    
    public static void incrementFloodfillNeighborsNortheast(int idx) {
        switch(idx) {            
            case 0: 
                                if(valid[9] && !visited[9]) {
                    queueArray[addIdx++] = 9 + 1;
                    parent[9] = idx;
                    visited[9] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
                                if(valid[5] && !visited[5]) {
                    queueArray[addIdx++] = 5 + 1;
                    parent[5] = idx;
                    visited[5] = true;
                }
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[1] && !visited[1]) {
                    queueArray[addIdx++] = 1 + 1;
                    parent[1] = idx;
                    visited[1] = true;
                }
            break;
            
            case 1: 
                                if(valid[6] && !visited[6]) {
                    queueArray[addIdx++] = 6 + 1;
                    parent[6] = idx;
                    visited[6] = true;
                }
                                if(valid[4] && !visited[4]) {
                    queueArray[addIdx++] = 4 + 1;
                    parent[4] = idx;
                    visited[4] = true;
                }
                                if(valid[5] && !visited[5]) {
                    queueArray[addIdx++] = 5 + 1;
                    parent[5] = idx;
                    visited[5] = true;
                }
                                if(valid[2] && !visited[2]) {
                    queueArray[addIdx++] = 2 + 1;
                    parent[2] = idx;
                    visited[2] = true;
                }
                                if(valid[0] && !visited[0]) {
                    queueArray[addIdx++] = 0 + 1;
                    parent[0] = idx;
                    visited[0] = true;
                }
            break;
            
            case 2: 
                                if(valid[6] && !visited[6]) {
                    queueArray[addIdx++] = 6 + 1;
                    parent[6] = idx;
                    visited[6] = true;
                }
                                if(valid[4] && !visited[4]) {
                    queueArray[addIdx++] = 4 + 1;
                    parent[4] = idx;
                    visited[4] = true;
                }
                                if(valid[3] && !visited[3]) {
                    queueArray[addIdx++] = 3 + 1;
                    parent[3] = idx;
                    visited[3] = true;
                }
                                if(valid[5] && !visited[5]) {
                    queueArray[addIdx++] = 5 + 1;
                    parent[5] = idx;
                    visited[5] = true;
                }
                                if(valid[1] && !visited[1]) {
                    queueArray[addIdx++] = 1 + 1;
                    parent[1] = idx;
                    visited[1] = true;
                }
                                if(valid[7] && !visited[7]) {
                    queueArray[addIdx++] = 7 + 1;
                    parent[7] = idx;
                    visited[7] = true;
                }
            break;
            
            case 3: 
                                if(valid[6] && !visited[6]) {
                    queueArray[addIdx++] = 6 + 1;
                    parent[6] = idx;
                    visited[6] = true;
                }
                                if(valid[4] && !visited[4]) {
                    queueArray[addIdx++] = 4 + 1;
                    parent[4] = idx;
                    visited[4] = true;
                }
                                if(valid[2] && !visited[2]) {
                    queueArray[addIdx++] = 2 + 1;
                    parent[2] = idx;
                    visited[2] = true;
                }
                                if(valid[8] && !visited[8]) {
                    queueArray[addIdx++] = 8 + 1;
                    parent[8] = idx;
                    visited[8] = true;
                }
                                if(valid[7] && !visited[7]) {
                    queueArray[addIdx++] = 7 + 1;
                    parent[7] = idx;
                    visited[7] = true;
                }
            break;
            
            case 4: 
                                if(valid[3] && !visited[3]) {
                    queueArray[addIdx++] = 3 + 1;
                    parent[3] = idx;
                    visited[3] = true;
                }
                                if(valid[2] && !visited[2]) {
                    queueArray[addIdx++] = 2 + 1;
                    parent[2] = idx;
                    visited[2] = true;
                }
                                if(valid[1] && !visited[1]) {
                    queueArray[addIdx++] = 1 + 1;
                    parent[1] = idx;
                    visited[1] = true;
                }
            break;
            
            case 5: 
                                if(valid[6] && !visited[6]) {
                    queueArray[addIdx++] = 6 + 1;
                    parent[6] = idx;
                    visited[6] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
                                if(valid[2] && !visited[2]) {
                    queueArray[addIdx++] = 2 + 1;
                    parent[2] = idx;
                    visited[2] = true;
                }
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[0] && !visited[0]) {
                    queueArray[addIdx++] = 0 + 1;
                    parent[0] = idx;
                    visited[0] = true;
                }
                                if(valid[1] && !visited[1]) {
                    queueArray[addIdx++] = 1 + 1;
                    parent[1] = idx;
                    visited[1] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
            break;
            
            case 6: 
                                if(valid[3] && !visited[3]) {
                    queueArray[addIdx++] = 3 + 1;
                    parent[3] = idx;
                    visited[3] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
                                if(valid[5] && !visited[5]) {
                    queueArray[addIdx++] = 5 + 1;
                    parent[5] = idx;
                    visited[5] = true;
                }
                                if(valid[2] && !visited[2]) {
                    queueArray[addIdx++] = 2 + 1;
                    parent[2] = idx;
                    visited[2] = true;
                }
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
                                if(valid[1] && !visited[1]) {
                    queueArray[addIdx++] = 1 + 1;
                    parent[1] = idx;
                    visited[1] = true;
                }
                                if(valid[7] && !visited[7]) {
                    queueArray[addIdx++] = 7 + 1;
                    parent[7] = idx;
                    visited[7] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
            break;
            
            case 7: 
                                if(valid[6] && !visited[6]) {
                    queueArray[addIdx++] = 6 + 1;
                    parent[6] = idx;
                    visited[6] = true;
                }
                                if(valid[3] && !visited[3]) {
                    queueArray[addIdx++] = 3 + 1;
                    parent[3] = idx;
                    visited[3] = true;
                }
                                if(valid[14] && !visited[14]) {
                    queueArray[addIdx++] = 14 + 1;
                    parent[14] = idx;
                    visited[14] = true;
                }
                                if(valid[2] && !visited[2]) {
                    queueArray[addIdx++] = 2 + 1;
                    parent[2] = idx;
                    visited[2] = true;
                }
                                if(valid[8] && !visited[8]) {
                    queueArray[addIdx++] = 8 + 1;
                    parent[8] = idx;
                    visited[8] = true;
                }
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
            break;
            
            case 8: 
                                if(valid[3] && !visited[3]) {
                    queueArray[addIdx++] = 3 + 1;
                    parent[3] = idx;
                    visited[3] = true;
                }
                                if(valid[14] && !visited[14]) {
                    queueArray[addIdx++] = 14 + 1;
                    parent[14] = idx;
                    visited[14] = true;
                }
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
                                if(valid[7] && !visited[7]) {
                    queueArray[addIdx++] = 7 + 1;
                    parent[7] = idx;
                    visited[7] = true;
                }
            break;
            
            case 9: 
                                if(valid[15] && !visited[15]) {
                    queueArray[addIdx++] = 15 + 1;
                    parent[15] = idx;
                    visited[15] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[0] && !visited[0]) {
                    queueArray[addIdx++] = 0 + 1;
                    parent[0] = idx;
                    visited[0] = true;
                }
            break;
            
            case 10: 
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[9] && !visited[9]) {
                    queueArray[addIdx++] = 9 + 1;
                    parent[9] = idx;
                    visited[9] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
                                if(valid[5] && !visited[5]) {
                    queueArray[addIdx++] = 5 + 1;
                    parent[5] = idx;
                    visited[5] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
                                if(valid[0] && !visited[0]) {
                    queueArray[addIdx++] = 0 + 1;
                    parent[0] = idx;
                    visited[0] = true;
                }
            break;
            
            case 11: 
                                if(valid[6] && !visited[6]) {
                    queueArray[addIdx++] = 6 + 1;
                    parent[6] = idx;
                    visited[6] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
                                if(valid[5] && !visited[5]) {
                    queueArray[addIdx++] = 5 + 1;
                    parent[5] = idx;
                    visited[5] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
                                if(valid[0] && !visited[0]) {
                    queueArray[addIdx++] = 0 + 1;
                    parent[0] = idx;
                    visited[0] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
            break;
            
            case 12: 
                                if(valid[6] && !visited[6]) {
                    queueArray[addIdx++] = 6 + 1;
                    parent[6] = idx;
                    visited[6] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
                                if(valid[5] && !visited[5]) {
                    queueArray[addIdx++] = 5 + 1;
                    parent[5] = idx;
                    visited[5] = true;
                }
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
                                if(valid[20] && !visited[20]) {
                    queueArray[addIdx++] = 20 + 1;
                    parent[20] = idx;
                    visited[20] = true;
                }
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
                                if(valid[7] && !visited[7]) {
                    queueArray[addIdx++] = 7 + 1;
                    parent[7] = idx;
                    visited[7] = true;
                }
            break;
            
            case 13: 
                                if(valid[6] && !visited[6]) {
                    queueArray[addIdx++] = 6 + 1;
                    parent[6] = idx;
                    visited[6] = true;
                }
                                if(valid[21] && !visited[21]) {
                    queueArray[addIdx++] = 21 + 1;
                    parent[21] = idx;
                    visited[21] = true;
                }
                                if(valid[14] && !visited[14]) {
                    queueArray[addIdx++] = 14 + 1;
                    parent[14] = idx;
                    visited[14] = true;
                }
                                if(valid[8] && !visited[8]) {
                    queueArray[addIdx++] = 8 + 1;
                    parent[8] = idx;
                    visited[8] = true;
                }
                                if(valid[20] && !visited[20]) {
                    queueArray[addIdx++] = 20 + 1;
                    parent[20] = idx;
                    visited[20] = true;
                }
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
                                if(valid[7] && !visited[7]) {
                    queueArray[addIdx++] = 7 + 1;
                    parent[7] = idx;
                    visited[7] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
            break;
            
            case 14: 
                                if(valid[21] && !visited[21]) {
                    queueArray[addIdx++] = 21 + 1;
                    parent[21] = idx;
                    visited[21] = true;
                }
                                if(valid[8] && !visited[8]) {
                    queueArray[addIdx++] = 8 + 1;
                    parent[8] = idx;
                    visited[8] = true;
                }
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
                                if(valid[20] && !visited[20]) {
                    queueArray[addIdx++] = 20 + 1;
                    parent[20] = idx;
                    visited[20] = true;
                }
                                if(valid[7] && !visited[7]) {
                    queueArray[addIdx++] = 7 + 1;
                    parent[7] = idx;
                    visited[7] = true;
                }
            break;
            
            case 15: 
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[9] && !visited[9]) {
                    queueArray[addIdx++] = 9 + 1;
                    parent[9] = idx;
                    visited[9] = true;
                }
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
            break;
            
            case 16: 
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[15] && !visited[15]) {
                    queueArray[addIdx++] = 15 + 1;
                    parent[15] = idx;
                    visited[15] = true;
                }
                                if(valid[9] && !visited[9]) {
                    queueArray[addIdx++] = 9 + 1;
                    parent[9] = idx;
                    visited[9] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
            break;
            
            case 17: 
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[9] && !visited[9]) {
                    queueArray[addIdx++] = 9 + 1;
                    parent[9] = idx;
                    visited[9] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
            break;
            
            case 18: 
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
                                if(valid[25] && !visited[25]) {
                    queueArray[addIdx++] = 25 + 1;
                    parent[25] = idx;
                    visited[25] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
            break;
            
            case 19: 
                                if(valid[26] && !visited[26]) {
                    queueArray[addIdx++] = 26 + 1;
                    parent[26] = idx;
                    visited[26] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
                                if(valid[25] && !visited[25]) {
                    queueArray[addIdx++] = 25 + 1;
                    parent[25] = idx;
                    visited[25] = true;
                }
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
                                if(valid[20] && !visited[20]) {
                    queueArray[addIdx++] = 20 + 1;
                    parent[20] = idx;
                    visited[20] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
            break;
            
            case 20: 
                                if(valid[26] && !visited[26]) {
                    queueArray[addIdx++] = 26 + 1;
                    parent[26] = idx;
                    visited[26] = true;
                }
                                if(valid[21] && !visited[21]) {
                    queueArray[addIdx++] = 21 + 1;
                    parent[21] = idx;
                    visited[21] = true;
                }
                                if(valid[14] && !visited[14]) {
                    queueArray[addIdx++] = 14 + 1;
                    parent[14] = idx;
                    visited[14] = true;
                }
                                if(valid[25] && !visited[25]) {
                    queueArray[addIdx++] = 25 + 1;
                    parent[25] = idx;
                    visited[25] = true;
                }
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
            break;
            
            case 21: 
                                if(valid[26] && !visited[26]) {
                    queueArray[addIdx++] = 26 + 1;
                    parent[26] = idx;
                    visited[26] = true;
                }
                                if(valid[14] && !visited[14]) {
                    queueArray[addIdx++] = 14 + 1;
                    parent[14] = idx;
                    visited[14] = true;
                }
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
                                if(valid[20] && !visited[20]) {
                    queueArray[addIdx++] = 20 + 1;
                    parent[20] = idx;
                    visited[20] = true;
                }
            break;
            
            case 22: 
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[15] && !visited[15]) {
                    queueArray[addIdx++] = 15 + 1;
                    parent[15] = idx;
                    visited[15] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[27] && !visited[27]) {
                    queueArray[addIdx++] = 27 + 1;
                    parent[27] = idx;
                    visited[27] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
            break;
            
            case 23: 
                                if(valid[28] && !visited[28]) {
                    queueArray[addIdx++] = 28 + 1;
                    parent[28] = idx;
                    visited[28] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
                                if(valid[27] && !visited[27]) {
                    queueArray[addIdx++] = 27 + 1;
                    parent[27] = idx;
                    visited[27] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
            break;
            
            case 24: 
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[28] && !visited[28]) {
                    queueArray[addIdx++] = 28 + 1;
                    parent[28] = idx;
                    visited[28] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
                                if(valid[25] && !visited[25]) {
                    queueArray[addIdx++] = 25 + 1;
                    parent[25] = idx;
                    visited[25] = true;
                }
                                if(valid[27] && !visited[27]) {
                    queueArray[addIdx++] = 27 + 1;
                    parent[27] = idx;
                    visited[27] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
                                if(valid[29] && !visited[29]) {
                    queueArray[addIdx++] = 29 + 1;
                    parent[29] = idx;
                    visited[29] = true;
                }
            break;
            
            case 25: 
                                if(valid[26] && !visited[26]) {
                    queueArray[addIdx++] = 26 + 1;
                    parent[26] = idx;
                    visited[26] = true;
                }
                                if(valid[28] && !visited[28]) {
                    queueArray[addIdx++] = 28 + 1;
                    parent[28] = idx;
                    visited[28] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
                                if(valid[20] && !visited[20]) {
                    queueArray[addIdx++] = 20 + 1;
                    parent[20] = idx;
                    visited[20] = true;
                }
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
                                if(valid[29] && !visited[29]) {
                    queueArray[addIdx++] = 29 + 1;
                    parent[29] = idx;
                    visited[29] = true;
                }
            break;
            
            case 26: 
                                if(valid[21] && !visited[21]) {
                    queueArray[addIdx++] = 21 + 1;
                    parent[21] = idx;
                    visited[21] = true;
                }
                                if(valid[25] && !visited[25]) {
                    queueArray[addIdx++] = 25 + 1;
                    parent[25] = idx;
                    visited[25] = true;
                }
                                if(valid[20] && !visited[20]) {
                    queueArray[addIdx++] = 20 + 1;
                    parent[20] = idx;
                    visited[20] = true;
                }
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
                                if(valid[29] && !visited[29]) {
                    queueArray[addIdx++] = 29 + 1;
                    parent[29] = idx;
                    visited[29] = true;
                }
            break;
            
            case 27: 
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[28] && !visited[28]) {
                    queueArray[addIdx++] = 28 + 1;
                    parent[28] = idx;
                    visited[28] = true;
                }
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
            break;
            
            case 28: 
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[25] && !visited[25]) {
                    queueArray[addIdx++] = 25 + 1;
                    parent[25] = idx;
                    visited[25] = true;
                }
                                if(valid[27] && !visited[27]) {
                    queueArray[addIdx++] = 27 + 1;
                    parent[27] = idx;
                    visited[27] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
                                if(valid[29] && !visited[29]) {
                    queueArray[addIdx++] = 29 + 1;
                    parent[29] = idx;
                    visited[29] = true;
                }
            break;
            
            case 29: 
                                if(valid[26] && !visited[26]) {
                    queueArray[addIdx++] = 26 + 1;
                    parent[26] = idx;
                    visited[26] = true;
                }
                                if(valid[28] && !visited[28]) {
                    queueArray[addIdx++] = 28 + 1;
                    parent[28] = idx;
                    visited[28] = true;
                }
                                if(valid[25] && !visited[25]) {
                    queueArray[addIdx++] = 25 + 1;
                    parent[25] = idx;
                    visited[25] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
            break;

        }
    }
    
    public static void incrementFloodfillNeighborsNorthwest(int idx) {
        switch(idx) {            
            case 0: 
                                if(valid[15] && !visited[15]) {
                    queueArray[addIdx++] = 15 + 1;
                    parent[15] = idx;
                    visited[15] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[26] && !visited[26]) {
                    queueArray[addIdx++] = 26 + 1;
                    parent[26] = idx;
                    visited[26] = true;
                }
            break;
            
            case 1: 
                                if(valid[4] && !visited[4]) {
                    queueArray[addIdx++] = 4 + 1;
                    parent[4] = idx;
                    visited[4] = true;
                }
                                if(valid[6] && !visited[6]) {
                    queueArray[addIdx++] = 6 + 1;
                    parent[6] = idx;
                    visited[6] = true;
                }
                                if(valid[21] && !visited[21]) {
                    queueArray[addIdx++] = 21 + 1;
                    parent[21] = idx;
                    visited[21] = true;
                }
                                if(valid[5] && !visited[5]) {
                    queueArray[addIdx++] = 5 + 1;
                    parent[5] = idx;
                    visited[5] = true;
                }
                                if(valid[2] && !visited[2]) {
                    queueArray[addIdx++] = 2 + 1;
                    parent[2] = idx;
                    visited[2] = true;
                }
            break;
            
            case 2: 
                                if(valid[7] && !visited[7]) {
                    queueArray[addIdx++] = 7 + 1;
                    parent[7] = idx;
                    visited[7] = true;
                }
                                if(valid[1] && !visited[1]) {
                    queueArray[addIdx++] = 1 + 1;
                    parent[1] = idx;
                    visited[1] = true;
                }
                                if(valid[6] && !visited[6]) {
                    queueArray[addIdx++] = 6 + 1;
                    parent[6] = idx;
                    visited[6] = true;
                }
                                if(valid[5] && !visited[5]) {
                    queueArray[addIdx++] = 5 + 1;
                    parent[5] = idx;
                    visited[5] = true;
                }
            break;
            
            case 3: 
                                if(valid[4] && !visited[4]) {
                    queueArray[addIdx++] = 4 + 1;
                    parent[4] = idx;
                    visited[4] = true;
                }
                                if(valid[8] && !visited[8]) {
                    queueArray[addIdx++] = 8 + 1;
                    parent[8] = idx;
                    visited[8] = true;
                }
                                if(valid[9] && !visited[9]) {
                    queueArray[addIdx++] = 9 + 1;
                    parent[9] = idx;
                    visited[9] = true;
                }
                                if(valid[21] && !visited[21]) {
                    queueArray[addIdx++] = 21 + 1;
                    parent[21] = idx;
                    visited[21] = true;
                }
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
            break;
            
            case 4: 
                                if(valid[1] && !visited[1]) {
                    queueArray[addIdx++] = 1 + 1;
                    parent[1] = idx;
                    visited[1] = true;
                }
                                if(valid[9] && !visited[9]) {
                    queueArray[addIdx++] = 9 + 1;
                    parent[9] = idx;
                    visited[9] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
                                if(valid[21] && !visited[21]) {
                    queueArray[addIdx++] = 21 + 1;
                    parent[21] = idx;
                    visited[21] = true;
                }
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[3] && !visited[3]) {
                    queueArray[addIdx++] = 3 + 1;
                    parent[3] = idx;
                    visited[3] = true;
                }
                                if(valid[5] && !visited[5]) {
                    queueArray[addIdx++] = 5 + 1;
                    parent[5] = idx;
                    visited[5] = true;
                }
            break;
            
            case 5: 
                                if(valid[4] && !visited[4]) {
                    queueArray[addIdx++] = 4 + 1;
                    parent[4] = idx;
                    visited[4] = true;
                }
                                if(valid[1] && !visited[1]) {
                    queueArray[addIdx++] = 1 + 1;
                    parent[1] = idx;
                    visited[1] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
                                if(valid[6] && !visited[6]) {
                    queueArray[addIdx++] = 6 + 1;
                    parent[6] = idx;
                    visited[6] = true;
                }
                                if(valid[21] && !visited[21]) {
                    queueArray[addIdx++] = 21 + 1;
                    parent[21] = idx;
                    visited[21] = true;
                }
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
                                if(valid[2] && !visited[2]) {
                    queueArray[addIdx++] = 2 + 1;
                    parent[2] = idx;
                    visited[2] = true;
                }
            break;
            
            case 6: 
                                if(valid[7] && !visited[7]) {
                    queueArray[addIdx++] = 7 + 1;
                    parent[7] = idx;
                    visited[7] = true;
                }
                                if(valid[1] && !visited[1]) {
                    queueArray[addIdx++] = 1 + 1;
                    parent[1] = idx;
                    visited[1] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
                                if(valid[5] && !visited[5]) {
                    queueArray[addIdx++] = 5 + 1;
                    parent[5] = idx;
                    visited[5] = true;
                }
                                if(valid[2] && !visited[2]) {
                    queueArray[addIdx++] = 2 + 1;
                    parent[2] = idx;
                    visited[2] = true;
                }
            break;
            
            case 7: 
                                if(valid[14] && !visited[14]) {
                    queueArray[addIdx++] = 14 + 1;
                    parent[14] = idx;
                    visited[14] = true;
                }
                                if(valid[6] && !visited[6]) {
                    queueArray[addIdx++] = 6 + 1;
                    parent[6] = idx;
                    visited[6] = true;
                }
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
                                if(valid[2] && !visited[2]) {
                    queueArray[addIdx++] = 2 + 1;
                    parent[2] = idx;
                    visited[2] = true;
                }
            break;
            
            case 8: 
                                if(valid[9] && !visited[9]) {
                    queueArray[addIdx++] = 9 + 1;
                    parent[9] = idx;
                    visited[9] = true;
                }
                                if(valid[15] && !visited[15]) {
                    queueArray[addIdx++] = 15 + 1;
                    parent[15] = idx;
                    visited[15] = true;
                }
                                if(valid[3] && !visited[3]) {
                    queueArray[addIdx++] = 3 + 1;
                    parent[3] = idx;
                    visited[3] = true;
                }
            break;
            
            case 9: 
                                if(valid[4] && !visited[4]) {
                    queueArray[addIdx++] = 4 + 1;
                    parent[4] = idx;
                    visited[4] = true;
                }
                                if(valid[8] && !visited[8]) {
                    queueArray[addIdx++] = 8 + 1;
                    parent[8] = idx;
                    visited[8] = true;
                }
                                if(valid[15] && !visited[15]) {
                    queueArray[addIdx++] = 15 + 1;
                    parent[15] = idx;
                    visited[15] = true;
                }
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[3] && !visited[3]) {
                    queueArray[addIdx++] = 3 + 1;
                    parent[3] = idx;
                    visited[3] = true;
                }
            break;
            
            case 10: 
                                if(valid[4] && !visited[4]) {
                    queueArray[addIdx++] = 4 + 1;
                    parent[4] = idx;
                    visited[4] = true;
                }
                                if(valid[9] && !visited[9]) {
                    queueArray[addIdx++] = 9 + 1;
                    parent[9] = idx;
                    visited[9] = true;
                }
                                if(valid[15] && !visited[15]) {
                    queueArray[addIdx++] = 15 + 1;
                    parent[15] = idx;
                    visited[15] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[3] && !visited[3]) {
                    queueArray[addIdx++] = 3 + 1;
                    parent[3] = idx;
                    visited[3] = true;
                }
                                if(valid[5] && !visited[5]) {
                    queueArray[addIdx++] = 5 + 1;
                    parent[5] = idx;
                    visited[5] = true;
                }
            break;
            
            case 11: 
                                if(valid[4] && !visited[4]) {
                    queueArray[addIdx++] = 4 + 1;
                    parent[4] = idx;
                    visited[4] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
                                if(valid[6] && !visited[6]) {
                    queueArray[addIdx++] = 6 + 1;
                    parent[6] = idx;
                    visited[6] = true;
                }
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
                                if(valid[5] && !visited[5]) {
                    queueArray[addIdx++] = 5 + 1;
                    parent[5] = idx;
                    visited[5] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
            break;
            
            case 12: 
                                if(valid[7] && !visited[7]) {
                    queueArray[addIdx++] = 7 + 1;
                    parent[7] = idx;
                    visited[7] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
                                if(valid[6] && !visited[6]) {
                    queueArray[addIdx++] = 6 + 1;
                    parent[6] = idx;
                    visited[6] = true;
                }
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
                                if(valid[5] && !visited[5]) {
                    queueArray[addIdx++] = 5 + 1;
                    parent[5] = idx;
                    visited[5] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
            break;
            
            case 13: 
                                if(valid[7] && !visited[7]) {
                    queueArray[addIdx++] = 7 + 1;
                    parent[7] = idx;
                    visited[7] = true;
                }
                                if(valid[14] && !visited[14]) {
                    queueArray[addIdx++] = 14 + 1;
                    parent[14] = idx;
                    visited[14] = true;
                }
                                if(valid[20] && !visited[20]) {
                    queueArray[addIdx++] = 20 + 1;
                    parent[20] = idx;
                    visited[20] = true;
                }
                                if(valid[6] && !visited[6]) {
                    queueArray[addIdx++] = 6 + 1;
                    parent[6] = idx;
                    visited[6] = true;
                }
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
            break;
            
            case 14: 
                                if(valid[7] && !visited[7]) {
                    queueArray[addIdx++] = 7 + 1;
                    parent[7] = idx;
                    visited[7] = true;
                }
                                if(valid[20] && !visited[20]) {
                    queueArray[addIdx++] = 20 + 1;
                    parent[20] = idx;
                    visited[20] = true;
                }
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
            break;
            
            case 15: 
                                if(valid[8] && !visited[8]) {
                    queueArray[addIdx++] = 8 + 1;
                    parent[8] = idx;
                    visited[8] = true;
                }
                                if(valid[9] && !visited[9]) {
                    queueArray[addIdx++] = 9 + 1;
                    parent[9] = idx;
                    visited[9] = true;
                }
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[0] && !visited[0]) {
                    queueArray[addIdx++] = 0 + 1;
                    parent[0] = idx;
                    visited[0] = true;
                }
            break;
            
            case 16: 
                                if(valid[9] && !visited[9]) {
                    queueArray[addIdx++] = 9 + 1;
                    parent[9] = idx;
                    visited[9] = true;
                }
                                if(valid[15] && !visited[15]) {
                    queueArray[addIdx++] = 15 + 1;
                    parent[15] = idx;
                    visited[15] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[0] && !visited[0]) {
                    queueArray[addIdx++] = 0 + 1;
                    parent[0] = idx;
                    visited[0] = true;
                }
            break;
            
            case 17: 
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
                                if(valid[0] && !visited[0]) {
                    queueArray[addIdx++] = 0 + 1;
                    parent[0] = idx;
                    visited[0] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
            break;
            
            case 18: 
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
            break;
            
            case 19: 
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[14] && !visited[14]) {
                    queueArray[addIdx++] = 14 + 1;
                    parent[14] = idx;
                    visited[14] = true;
                }
                                if(valid[20] && !visited[20]) {
                    queueArray[addIdx++] = 20 + 1;
                    parent[20] = idx;
                    visited[20] = true;
                }
                                if(valid[25] && !visited[25]) {
                    queueArray[addIdx++] = 25 + 1;
                    parent[25] = idx;
                    visited[25] = true;
                }
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
            break;
            
            case 20: 
                                if(valid[14] && !visited[14]) {
                    queueArray[addIdx++] = 14 + 1;
                    parent[14] = idx;
                    visited[14] = true;
                }
                                if(valid[25] && !visited[25]) {
                    queueArray[addIdx++] = 25 + 1;
                    parent[25] = idx;
                    visited[25] = true;
                }
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
            break;
            
            case 21: 
                                if(valid[4] && !visited[4]) {
                    queueArray[addIdx++] = 4 + 1;
                    parent[4] = idx;
                    visited[4] = true;
                }
                                if(valid[1] && !visited[1]) {
                    queueArray[addIdx++] = 1 + 1;
                    parent[1] = idx;
                    visited[1] = true;
                }
                                if(valid[3] && !visited[3]) {
                    queueArray[addIdx++] = 3 + 1;
                    parent[3] = idx;
                    visited[3] = true;
                }
                                if(valid[5] && !visited[5]) {
                    queueArray[addIdx++] = 5 + 1;
                    parent[5] = idx;
                    visited[5] = true;
                }
            break;
            
            case 22: 
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
                                if(valid[27] && !visited[27]) {
                    queueArray[addIdx++] = 27 + 1;
                    parent[27] = idx;
                    visited[27] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[0] && !visited[0]) {
                    queueArray[addIdx++] = 0 + 1;
                    parent[0] = idx;
                    visited[0] = true;
                }
                                if(valid[26] && !visited[26]) {
                    queueArray[addIdx++] = 26 + 1;
                    parent[26] = idx;
                    visited[26] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
            break;
            
            case 23: 
                                if(valid[28] && !visited[28]) {
                    queueArray[addIdx++] = 28 + 1;
                    parent[28] = idx;
                    visited[28] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
                                if(valid[27] && !visited[27]) {
                    queueArray[addIdx++] = 27 + 1;
                    parent[27] = idx;
                    visited[27] = true;
                }
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
                                if(valid[26] && !visited[26]) {
                    queueArray[addIdx++] = 26 + 1;
                    parent[26] = idx;
                    visited[26] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
            break;
            
            case 24: 
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[28] && !visited[28]) {
                    queueArray[addIdx++] = 28 + 1;
                    parent[28] = idx;
                    visited[28] = true;
                }
                                if(valid[20] && !visited[20]) {
                    queueArray[addIdx++] = 20 + 1;
                    parent[20] = idx;
                    visited[20] = true;
                }
                                if(valid[27] && !visited[27]) {
                    queueArray[addIdx++] = 27 + 1;
                    parent[27] = idx;
                    visited[27] = true;
                }
                                if(valid[25] && !visited[25]) {
                    queueArray[addIdx++] = 25 + 1;
                    parent[25] = idx;
                    visited[25] = true;
                }
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
            break;
            
            case 25: 
                                if(valid[28] && !visited[28]) {
                    queueArray[addIdx++] = 28 + 1;
                    parent[28] = idx;
                    visited[28] = true;
                }
                                if(valid[20] && !visited[20]) {
                    queueArray[addIdx++] = 20 + 1;
                    parent[20] = idx;
                    visited[20] = true;
                }
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
            break;
            
            case 26: 
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[29] && !visited[29]) {
                    queueArray[addIdx++] = 29 + 1;
                    parent[29] = idx;
                    visited[29] = true;
                }
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
                                if(valid[27] && !visited[27]) {
                    queueArray[addIdx++] = 27 + 1;
                    parent[27] = idx;
                    visited[27] = true;
                }
                                if(valid[0] && !visited[0]) {
                    queueArray[addIdx++] = 0 + 1;
                    parent[0] = idx;
                    visited[0] = true;
                }
            break;
            
            case 27: 
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[29] && !visited[29]) {
                    queueArray[addIdx++] = 29 + 1;
                    parent[29] = idx;
                    visited[29] = true;
                }
                                if(valid[28] && !visited[28]) {
                    queueArray[addIdx++] = 28 + 1;
                    parent[28] = idx;
                    visited[28] = true;
                }
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
                                if(valid[26] && !visited[26]) {
                    queueArray[addIdx++] = 26 + 1;
                    parent[26] = idx;
                    visited[26] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
            break;
            
            case 28: 
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[29] && !visited[29]) {
                    queueArray[addIdx++] = 29 + 1;
                    parent[29] = idx;
                    visited[29] = true;
                }
                                if(valid[27] && !visited[27]) {
                    queueArray[addIdx++] = 27 + 1;
                    parent[27] = idx;
                    visited[27] = true;
                }
                                if(valid[25] && !visited[25]) {
                    queueArray[addIdx++] = 25 + 1;
                    parent[25] = idx;
                    visited[25] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
            break;
            
            case 29: 
                                if(valid[28] && !visited[28]) {
                    queueArray[addIdx++] = 28 + 1;
                    parent[28] = idx;
                    visited[28] = true;
                }
                                if(valid[27] && !visited[27]) {
                    queueArray[addIdx++] = 27 + 1;
                    parent[27] = idx;
                    visited[27] = true;
                }
                                if(valid[26] && !visited[26]) {
                    queueArray[addIdx++] = 26 + 1;
                    parent[26] = idx;
                    visited[26] = true;
                }
            break;

        }
    }
    
    public static void incrementFloodfillNeighborsSoutheast(int idx) {
        switch(idx) {            
            case 0: 
                                if(valid[14] && !visited[14]) {
                    queueArray[addIdx++] = 14 + 1;
                    parent[14] = idx;
                    visited[14] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
                                if(valid[7] && !visited[7]) {
                    queueArray[addIdx++] = 7 + 1;
                    parent[7] = idx;
                    visited[7] = true;
                }
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
                                if(valid[3] && !visited[3]) {
                    queueArray[addIdx++] = 3 + 1;
                    parent[3] = idx;
                    visited[3] = true;
                }
            break;
            
            case 1: 
                                if(valid[6] && !visited[6]) {
                    queueArray[addIdx++] = 6 + 1;
                    parent[6] = idx;
                    visited[6] = true;
                }
                                if(valid[8] && !visited[8]) {
                    queueArray[addIdx++] = 8 + 1;
                    parent[8] = idx;
                    visited[8] = true;
                }
                                if(valid[2] && !visited[2]) {
                    queueArray[addIdx++] = 2 + 1;
                    parent[2] = idx;
                    visited[2] = true;
                }
                                if(valid[4] && !visited[4]) {
                    queueArray[addIdx++] = 4 + 1;
                    parent[4] = idx;
                    visited[4] = true;
                }
                                if(valid[5] && !visited[5]) {
                    queueArray[addIdx++] = 5 + 1;
                    parent[5] = idx;
                    visited[5] = true;
                }
            break;
            
            case 2: 
                                if(valid[6] && !visited[6]) {
                    queueArray[addIdx++] = 6 + 1;
                    parent[6] = idx;
                    visited[6] = true;
                }
                                if(valid[8] && !visited[8]) {
                    queueArray[addIdx++] = 8 + 1;
                    parent[8] = idx;
                    visited[8] = true;
                }
                                if(valid[1] && !visited[1]) {
                    queueArray[addIdx++] = 1 + 1;
                    parent[1] = idx;
                    visited[1] = true;
                }
                                if(valid[7] && !visited[7]) {
                    queueArray[addIdx++] = 7 + 1;
                    parent[7] = idx;
                    visited[7] = true;
                }
                                if(valid[3] && !visited[3]) {
                    queueArray[addIdx++] = 3 + 1;
                    parent[3] = idx;
                    visited[3] = true;
                }
                                if(valid[5] && !visited[5]) {
                    queueArray[addIdx++] = 5 + 1;
                    parent[5] = idx;
                    visited[5] = true;
                }
            break;
            
            case 3: 
                                if(valid[6] && !visited[6]) {
                    queueArray[addIdx++] = 6 + 1;
                    parent[6] = idx;
                    visited[6] = true;
                }
                                if(valid[8] && !visited[8]) {
                    queueArray[addIdx++] = 8 + 1;
                    parent[8] = idx;
                    visited[8] = true;
                }
                                if(valid[7] && !visited[7]) {
                    queueArray[addIdx++] = 7 + 1;
                    parent[7] = idx;
                    visited[7] = true;
                }
                                if(valid[2] && !visited[2]) {
                    queueArray[addIdx++] = 2 + 1;
                    parent[2] = idx;
                    visited[2] = true;
                }
                                if(valid[0] && !visited[0]) {
                    queueArray[addIdx++] = 0 + 1;
                    parent[0] = idx;
                    visited[0] = true;
                }
            break;
            
            case 4: 
                                if(valid[1] && !visited[1]) {
                    queueArray[addIdx++] = 1 + 1;
                    parent[1] = idx;
                    visited[1] = true;
                }
                                if(valid[9] && !visited[9]) {
                    queueArray[addIdx++] = 9 + 1;
                    parent[9] = idx;
                    visited[9] = true;
                }
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[5] && !visited[5]) {
                    queueArray[addIdx++] = 5 + 1;
                    parent[5] = idx;
                    visited[5] = true;
                }
            break;
            
            case 5: 
                                if(valid[6] && !visited[6]) {
                    queueArray[addIdx++] = 6 + 1;
                    parent[6] = idx;
                    visited[6] = true;
                }
                                if(valid[1] && !visited[1]) {
                    queueArray[addIdx++] = 1 + 1;
                    parent[1] = idx;
                    visited[1] = true;
                }
                                if(valid[9] && !visited[9]) {
                    queueArray[addIdx++] = 9 + 1;
                    parent[9] = idx;
                    visited[9] = true;
                }
                                if(valid[2] && !visited[2]) {
                    queueArray[addIdx++] = 2 + 1;
                    parent[2] = idx;
                    visited[2] = true;
                }
                                if(valid[4] && !visited[4]) {
                    queueArray[addIdx++] = 4 + 1;
                    parent[4] = idx;
                    visited[4] = true;
                }
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
            break;
            
            case 6: 
                                if(valid[1] && !visited[1]) {
                    queueArray[addIdx++] = 1 + 1;
                    parent[1] = idx;
                    visited[1] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
                                if(valid[7] && !visited[7]) {
                    queueArray[addIdx++] = 7 + 1;
                    parent[7] = idx;
                    visited[7] = true;
                }
                                if(valid[2] && !visited[2]) {
                    queueArray[addIdx++] = 2 + 1;
                    parent[2] = idx;
                    visited[2] = true;
                }
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[3] && !visited[3]) {
                    queueArray[addIdx++] = 3 + 1;
                    parent[3] = idx;
                    visited[3] = true;
                }
                                if(valid[5] && !visited[5]) {
                    queueArray[addIdx++] = 5 + 1;
                    parent[5] = idx;
                    visited[5] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
            break;
            
            case 7: 
                                if(valid[6] && !visited[6]) {
                    queueArray[addIdx++] = 6 + 1;
                    parent[6] = idx;
                    visited[6] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
                                if(valid[2] && !visited[2]) {
                    queueArray[addIdx++] = 2 + 1;
                    parent[2] = idx;
                    visited[2] = true;
                }
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
                                if(valid[0] && !visited[0]) {
                    queueArray[addIdx++] = 0 + 1;
                    parent[0] = idx;
                    visited[0] = true;
                }
                                if(valid[3] && !visited[3]) {
                    queueArray[addIdx++] = 3 + 1;
                    parent[3] = idx;
                    visited[3] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
            break;
            
            case 8: 
                                if(valid[1] && !visited[1]) {
                    queueArray[addIdx++] = 1 + 1;
                    parent[1] = idx;
                    visited[1] = true;
                }
                                if(valid[2] && !visited[2]) {
                    queueArray[addIdx++] = 2 + 1;
                    parent[2] = idx;
                    visited[2] = true;
                }
                                if(valid[3] && !visited[3]) {
                    queueArray[addIdx++] = 3 + 1;
                    parent[3] = idx;
                    visited[3] = true;
                }
            break;
            
            case 9: 
                                if(valid[15] && !visited[15]) {
                    queueArray[addIdx++] = 15 + 1;
                    parent[15] = idx;
                    visited[15] = true;
                }
                                if(valid[4] && !visited[4]) {
                    queueArray[addIdx++] = 4 + 1;
                    parent[4] = idx;
                    visited[4] = true;
                }
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[5] && !visited[5]) {
                    queueArray[addIdx++] = 5 + 1;
                    parent[5] = idx;
                    visited[5] = true;
                }
            break;
            
            case 10: 
                                if(valid[6] && !visited[6]) {
                    queueArray[addIdx++] = 6 + 1;
                    parent[6] = idx;
                    visited[6] = true;
                }
                                if(valid[15] && !visited[15]) {
                    queueArray[addIdx++] = 15 + 1;
                    parent[15] = idx;
                    visited[15] = true;
                }
                                if(valid[9] && !visited[9]) {
                    queueArray[addIdx++] = 9 + 1;
                    parent[9] = idx;
                    visited[9] = true;
                }
                                if(valid[4] && !visited[4]) {
                    queueArray[addIdx++] = 4 + 1;
                    parent[4] = idx;
                    visited[4] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
                                if(valid[5] && !visited[5]) {
                    queueArray[addIdx++] = 5 + 1;
                    parent[5] = idx;
                    visited[5] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
            break;
            
            case 11: 
                                if(valid[6] && !visited[6]) {
                    queueArray[addIdx++] = 6 + 1;
                    parent[6] = idx;
                    visited[6] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
                                if(valid[7] && !visited[7]) {
                    queueArray[addIdx++] = 7 + 1;
                    parent[7] = idx;
                    visited[7] = true;
                }
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
                                if(valid[5] && !visited[5]) {
                    queueArray[addIdx++] = 5 + 1;
                    parent[5] = idx;
                    visited[5] = true;
                }
            break;
            
            case 12: 
                                if(valid[6] && !visited[6]) {
                    queueArray[addIdx++] = 6 + 1;
                    parent[6] = idx;
                    visited[6] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
                                if(valid[7] && !visited[7]) {
                    queueArray[addIdx++] = 7 + 1;
                    parent[7] = idx;
                    visited[7] = true;
                }
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
                                if(valid[0] && !visited[0]) {
                    queueArray[addIdx++] = 0 + 1;
                    parent[0] = idx;
                    visited[0] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
            break;
            
            case 13: 
                                if(valid[20] && !visited[20]) {
                    queueArray[addIdx++] = 20 + 1;
                    parent[20] = idx;
                    visited[20] = true;
                }
                                if(valid[14] && !visited[14]) {
                    queueArray[addIdx++] = 14 + 1;
                    parent[14] = idx;
                    visited[14] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
                                if(valid[7] && !visited[7]) {
                    queueArray[addIdx++] = 7 + 1;
                    parent[7] = idx;
                    visited[7] = true;
                }
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
                                if(valid[0] && !visited[0]) {
                    queueArray[addIdx++] = 0 + 1;
                    parent[0] = idx;
                    visited[0] = true;
                }
            break;
            
            case 14: 
                                if(valid[21] && !visited[21]) {
                    queueArray[addIdx++] = 21 + 1;
                    parent[21] = idx;
                    visited[21] = true;
                }
                                if(valid[20] && !visited[20]) {
                    queueArray[addIdx++] = 20 + 1;
                    parent[20] = idx;
                    visited[20] = true;
                }
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
                                if(valid[0] && !visited[0]) {
                    queueArray[addIdx++] = 0 + 1;
                    parent[0] = idx;
                    visited[0] = true;
                }
            break;
            
            case 15: 
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
                                if(valid[9] && !visited[9]) {
                    queueArray[addIdx++] = 9 + 1;
                    parent[9] = idx;
                    visited[9] = true;
                }
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
            break;
            
            case 16: 
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
                                if(valid[15] && !visited[15]) {
                    queueArray[addIdx++] = 15 + 1;
                    parent[15] = idx;
                    visited[15] = true;
                }
                                if(valid[9] && !visited[9]) {
                    queueArray[addIdx++] = 9 + 1;
                    parent[9] = idx;
                    visited[9] = true;
                }
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
            break;
            
            case 17: 
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
            break;
            
            case 18: 
                                if(valid[25] && !visited[25]) {
                    queueArray[addIdx++] = 25 + 1;
                    parent[25] = idx;
                    visited[25] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
            break;
            
            case 19: 
                                if(valid[25] && !visited[25]) {
                    queueArray[addIdx++] = 25 + 1;
                    parent[25] = idx;
                    visited[25] = true;
                }
                                if(valid[20] && !visited[20]) {
                    queueArray[addIdx++] = 20 + 1;
                    parent[20] = idx;
                    visited[20] = true;
                }
                                if(valid[14] && !visited[14]) {
                    queueArray[addIdx++] = 14 + 1;
                    parent[14] = idx;
                    visited[14] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
                                if(valid[26] && !visited[26]) {
                    queueArray[addIdx++] = 26 + 1;
                    parent[26] = idx;
                    visited[26] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
            break;
            
            case 20: 
                                if(valid[25] && !visited[25]) {
                    queueArray[addIdx++] = 25 + 1;
                    parent[25] = idx;
                    visited[25] = true;
                }
                                if(valid[21] && !visited[21]) {
                    queueArray[addIdx++] = 21 + 1;
                    parent[21] = idx;
                    visited[21] = true;
                }
                                if(valid[14] && !visited[14]) {
                    queueArray[addIdx++] = 14 + 1;
                    parent[14] = idx;
                    visited[14] = true;
                }
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
                                if(valid[26] && !visited[26]) {
                    queueArray[addIdx++] = 26 + 1;
                    parent[26] = idx;
                    visited[26] = true;
                }
            break;
            
            case 21: 
                                if(valid[20] && !visited[20]) {
                    queueArray[addIdx++] = 20 + 1;
                    parent[20] = idx;
                    visited[20] = true;
                }
                                if(valid[14] && !visited[14]) {
                    queueArray[addIdx++] = 14 + 1;
                    parent[14] = idx;
                    visited[14] = true;
                }
                                if(valid[26] && !visited[26]) {
                    queueArray[addIdx++] = 26 + 1;
                    parent[26] = idx;
                    visited[26] = true;
                }
            break;
            
            case 22: 
                                if(valid[15] && !visited[15]) {
                    queueArray[addIdx++] = 15 + 1;
                    parent[15] = idx;
                    visited[15] = true;
                }
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
                                if(valid[27] && !visited[27]) {
                    queueArray[addIdx++] = 27 + 1;
                    parent[27] = idx;
                    visited[27] = true;
                }
            break;
            
            case 23: 
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
                                if(valid[28] && !visited[28]) {
                    queueArray[addIdx++] = 28 + 1;
                    parent[28] = idx;
                    visited[28] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
                                if(valid[27] && !visited[27]) {
                    queueArray[addIdx++] = 27 + 1;
                    parent[27] = idx;
                    visited[27] = true;
                }
            break;
            
            case 24: 
                                if(valid[25] && !visited[25]) {
                    queueArray[addIdx++] = 25 + 1;
                    parent[25] = idx;
                    visited[25] = true;
                }
                                if(valid[28] && !visited[28]) {
                    queueArray[addIdx++] = 28 + 1;
                    parent[28] = idx;
                    visited[28] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[29] && !visited[29]) {
                    queueArray[addIdx++] = 29 + 1;
                    parent[29] = idx;
                    visited[29] = true;
                }
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
                                if(valid[27] && !visited[27]) {
                    queueArray[addIdx++] = 27 + 1;
                    parent[27] = idx;
                    visited[27] = true;
                }
            break;
            
            case 25: 
                                if(valid[28] && !visited[28]) {
                    queueArray[addIdx++] = 28 + 1;
                    parent[28] = idx;
                    visited[28] = true;
                }
                                if(valid[20] && !visited[20]) {
                    queueArray[addIdx++] = 20 + 1;
                    parent[20] = idx;
                    visited[20] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
                                if(valid[29] && !visited[29]) {
                    queueArray[addIdx++] = 29 + 1;
                    parent[29] = idx;
                    visited[29] = true;
                }
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
                                if(valid[26] && !visited[26]) {
                    queueArray[addIdx++] = 26 + 1;
                    parent[26] = idx;
                    visited[26] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
            break;
            
            case 26: 
                                if(valid[25] && !visited[25]) {
                    queueArray[addIdx++] = 25 + 1;
                    parent[25] = idx;
                    visited[25] = true;
                }
                                if(valid[21] && !visited[21]) {
                    queueArray[addIdx++] = 21 + 1;
                    parent[21] = idx;
                    visited[21] = true;
                }
                                if(valid[20] && !visited[20]) {
                    queueArray[addIdx++] = 20 + 1;
                    parent[20] = idx;
                    visited[20] = true;
                }
                                if(valid[29] && !visited[29]) {
                    queueArray[addIdx++] = 29 + 1;
                    parent[29] = idx;
                    visited[29] = true;
                }
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
            break;
            
            case 27: 
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
                                if(valid[28] && !visited[28]) {
                    queueArray[addIdx++] = 28 + 1;
                    parent[28] = idx;
                    visited[28] = true;
                }
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
            break;
            
            case 28: 
                                if(valid[25] && !visited[25]) {
                    queueArray[addIdx++] = 25 + 1;
                    parent[25] = idx;
                    visited[25] = true;
                }
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[29] && !visited[29]) {
                    queueArray[addIdx++] = 29 + 1;
                    parent[29] = idx;
                    visited[29] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
                                if(valid[27] && !visited[27]) {
                    queueArray[addIdx++] = 27 + 1;
                    parent[27] = idx;
                    visited[27] = true;
                }
            break;
            
            case 29: 
                                if(valid[25] && !visited[25]) {
                    queueArray[addIdx++] = 25 + 1;
                    parent[25] = idx;
                    visited[25] = true;
                }
                                if(valid[28] && !visited[28]) {
                    queueArray[addIdx++] = 28 + 1;
                    parent[28] = idx;
                    visited[28] = true;
                }
                                if(valid[26] && !visited[26]) {
                    queueArray[addIdx++] = 26 + 1;
                    parent[26] = idx;
                    visited[26] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
            break;

        }
    }
    
    public static void incrementFloodfillNeighborsSouthwest(int idx) {
        switch(idx) {            
            case 0: 
                                if(valid[20] && !visited[20]) {
                    queueArray[addIdx++] = 20 + 1;
                    parent[20] = idx;
                    visited[20] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
                                if(valid[28] && !visited[28]) {
                    queueArray[addIdx++] = 28 + 1;
                    parent[28] = idx;
                    visited[28] = true;
                }
            break;
            
            case 1: 
                                if(valid[6] && !visited[6]) {
                    queueArray[addIdx++] = 6 + 1;
                    parent[6] = idx;
                    visited[6] = true;
                }
                                if(valid[4] && !visited[4]) {
                    queueArray[addIdx++] = 4 + 1;
                    parent[4] = idx;
                    visited[4] = true;
                }
                                if(valid[2] && !visited[2]) {
                    queueArray[addIdx++] = 2 + 1;
                    parent[2] = idx;
                    visited[2] = true;
                }
                                if(valid[5] && !visited[5]) {
                    queueArray[addIdx++] = 5 + 1;
                    parent[5] = idx;
                    visited[5] = true;
                }
                                if(valid[25] && !visited[25]) {
                    queueArray[addIdx++] = 25 + 1;
                    parent[25] = idx;
                    visited[25] = true;
                }
            break;
            
            case 2: 
                                if(valid[6] && !visited[6]) {
                    queueArray[addIdx++] = 6 + 1;
                    parent[6] = idx;
                    visited[6] = true;
                }
                                if(valid[1] && !visited[1]) {
                    queueArray[addIdx++] = 1 + 1;
                    parent[1] = idx;
                    visited[1] = true;
                }
                                if(valid[7] && !visited[7]) {
                    queueArray[addIdx++] = 7 + 1;
                    parent[7] = idx;
                    visited[7] = true;
                }
                                if(valid[5] && !visited[5]) {
                    queueArray[addIdx++] = 5 + 1;
                    parent[5] = idx;
                    visited[5] = true;
                }
            break;
            
            case 3: 
                                if(valid[8] && !visited[8]) {
                    queueArray[addIdx++] = 8 + 1;
                    parent[8] = idx;
                    visited[8] = true;
                }
                                if(valid[4] && !visited[4]) {
                    queueArray[addIdx++] = 4 + 1;
                    parent[4] = idx;
                    visited[4] = true;
                }
                                if(valid[9] && !visited[9]) {
                    queueArray[addIdx++] = 9 + 1;
                    parent[9] = idx;
                    visited[9] = true;
                }
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[25] && !visited[25]) {
                    queueArray[addIdx++] = 25 + 1;
                    parent[25] = idx;
                    visited[25] = true;
                }
            break;
            
            case 4: 
                                if(valid[3] && !visited[3]) {
                    queueArray[addIdx++] = 3 + 1;
                    parent[3] = idx;
                    visited[3] = true;
                }
                                if(valid[1] && !visited[1]) {
                    queueArray[addIdx++] = 1 + 1;
                    parent[1] = idx;
                    visited[1] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
                                if(valid[9] && !visited[9]) {
                    queueArray[addIdx++] = 9 + 1;
                    parent[9] = idx;
                    visited[9] = true;
                }
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[5] && !visited[5]) {
                    queueArray[addIdx++] = 5 + 1;
                    parent[5] = idx;
                    visited[5] = true;
                }
                                if(valid[25] && !visited[25]) {
                    queueArray[addIdx++] = 25 + 1;
                    parent[25] = idx;
                    visited[25] = true;
                }
            break;
            
            case 5: 
                                if(valid[6] && !visited[6]) {
                    queueArray[addIdx++] = 6 + 1;
                    parent[6] = idx;
                    visited[6] = true;
                }
                                if(valid[1] && !visited[1]) {
                    queueArray[addIdx++] = 1 + 1;
                    parent[1] = idx;
                    visited[1] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
                                if(valid[4] && !visited[4]) {
                    queueArray[addIdx++] = 4 + 1;
                    parent[4] = idx;
                    visited[4] = true;
                }
                                if(valid[2] && !visited[2]) {
                    queueArray[addIdx++] = 2 + 1;
                    parent[2] = idx;
                    visited[2] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[25] && !visited[25]) {
                    queueArray[addIdx++] = 25 + 1;
                    parent[25] = idx;
                    visited[25] = true;
                }
            break;
            
            case 6: 
                                if(valid[1] && !visited[1]) {
                    queueArray[addIdx++] = 1 + 1;
                    parent[1] = idx;
                    visited[1] = true;
                }
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
                                if(valid[2] && !visited[2]) {
                    queueArray[addIdx++] = 2 + 1;
                    parent[2] = idx;
                    visited[2] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
                                if(valid[7] && !visited[7]) {
                    queueArray[addIdx++] = 7 + 1;
                    parent[7] = idx;
                    visited[7] = true;
                }
                                if(valid[5] && !visited[5]) {
                    queueArray[addIdx++] = 5 + 1;
                    parent[5] = idx;
                    visited[5] = true;
                }
            break;
            
            case 7: 
                                if(valid[6] && !visited[6]) {
                    queueArray[addIdx++] = 6 + 1;
                    parent[6] = idx;
                    visited[6] = true;
                }
                                if(valid[14] && !visited[14]) {
                    queueArray[addIdx++] = 14 + 1;
                    parent[14] = idx;
                    visited[14] = true;
                }
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
                                if(valid[2] && !visited[2]) {
                    queueArray[addIdx++] = 2 + 1;
                    parent[2] = idx;
                    visited[2] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
            break;
            
            case 8: 
                                if(valid[3] && !visited[3]) {
                    queueArray[addIdx++] = 3 + 1;
                    parent[3] = idx;
                    visited[3] = true;
                }
                                if(valid[15] && !visited[15]) {
                    queueArray[addIdx++] = 15 + 1;
                    parent[15] = idx;
                    visited[15] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[9] && !visited[9]) {
                    queueArray[addIdx++] = 9 + 1;
                    parent[9] = idx;
                    visited[9] = true;
                }
            break;
            
            case 9: 
                                if(valid[3] && !visited[3]) {
                    queueArray[addIdx++] = 3 + 1;
                    parent[3] = idx;
                    visited[3] = true;
                }
                                if(valid[8] && !visited[8]) {
                    queueArray[addIdx++] = 8 + 1;
                    parent[8] = idx;
                    visited[8] = true;
                }
                                if(valid[15] && !visited[15]) {
                    queueArray[addIdx++] = 15 + 1;
                    parent[15] = idx;
                    visited[15] = true;
                }
                                if(valid[4] && !visited[4]) {
                    queueArray[addIdx++] = 4 + 1;
                    parent[4] = idx;
                    visited[4] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
            break;
            
            case 10: 
                                if(valid[3] && !visited[3]) {
                    queueArray[addIdx++] = 3 + 1;
                    parent[3] = idx;
                    visited[3] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
                                if(valid[4] && !visited[4]) {
                    queueArray[addIdx++] = 4 + 1;
                    parent[4] = idx;
                    visited[4] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[9] && !visited[9]) {
                    queueArray[addIdx++] = 9 + 1;
                    parent[9] = idx;
                    visited[9] = true;
                }
                                if(valid[5] && !visited[5]) {
                    queueArray[addIdx++] = 5 + 1;
                    parent[5] = idx;
                    visited[5] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
            break;
            
            case 11: 
                                if(valid[6] && !visited[6]) {
                    queueArray[addIdx++] = 6 + 1;
                    parent[6] = idx;
                    visited[6] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
                                if(valid[4] && !visited[4]) {
                    queueArray[addIdx++] = 4 + 1;
                    parent[4] = idx;
                    visited[4] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[5] && !visited[5]) {
                    queueArray[addIdx++] = 5 + 1;
                    parent[5] = idx;
                    visited[5] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
            break;
            
            case 12: 
                                if(valid[6] && !visited[6]) {
                    queueArray[addIdx++] = 6 + 1;
                    parent[6] = idx;
                    visited[6] = true;
                }
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
                                if(valid[20] && !visited[20]) {
                    queueArray[addIdx++] = 20 + 1;
                    parent[20] = idx;
                    visited[20] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
                                if(valid[7] && !visited[7]) {
                    queueArray[addIdx++] = 7 + 1;
                    parent[7] = idx;
                    visited[7] = true;
                }
                                if(valid[5] && !visited[5]) {
                    queueArray[addIdx++] = 5 + 1;
                    parent[5] = idx;
                    visited[5] = true;
                }
            break;
            
            case 13: 
                                if(valid[6] && !visited[6]) {
                    queueArray[addIdx++] = 6 + 1;
                    parent[6] = idx;
                    visited[6] = true;
                }
                                if(valid[14] && !visited[14]) {
                    queueArray[addIdx++] = 14 + 1;
                    parent[14] = idx;
                    visited[14] = true;
                }
                                if(valid[20] && !visited[20]) {
                    queueArray[addIdx++] = 20 + 1;
                    parent[20] = idx;
                    visited[20] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
                                if(valid[7] && !visited[7]) {
                    queueArray[addIdx++] = 7 + 1;
                    parent[7] = idx;
                    visited[7] = true;
                }
            break;
            
            case 14: 
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
                                if(valid[20] && !visited[20]) {
                    queueArray[addIdx++] = 20 + 1;
                    parent[20] = idx;
                    visited[20] = true;
                }
                                if(valid[7] && !visited[7]) {
                    queueArray[addIdx++] = 7 + 1;
                    parent[7] = idx;
                    visited[7] = true;
                }
            break;
            
            case 15: 
                                if(valid[8] && !visited[8]) {
                    queueArray[addIdx++] = 8 + 1;
                    parent[8] = idx;
                    visited[8] = true;
                }
                                if(valid[21] && !visited[21]) {
                    queueArray[addIdx++] = 21 + 1;
                    parent[21] = idx;
                    visited[21] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[9] && !visited[9]) {
                    queueArray[addIdx++] = 9 + 1;
                    parent[9] = idx;
                    visited[9] = true;
                }
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
            break;
            
            case 16: 
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[8] && !visited[8]) {
                    queueArray[addIdx++] = 8 + 1;
                    parent[8] = idx;
                    visited[8] = true;
                }
                                if(valid[15] && !visited[15]) {
                    queueArray[addIdx++] = 15 + 1;
                    parent[15] = idx;
                    visited[15] = true;
                }
                                if(valid[21] && !visited[21]) {
                    queueArray[addIdx++] = 21 + 1;
                    parent[21] = idx;
                    visited[21] = true;
                }
                                if(valid[9] && !visited[9]) {
                    queueArray[addIdx++] = 9 + 1;
                    parent[9] = idx;
                    visited[9] = true;
                }
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
            break;
            
            case 17: 
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[9] && !visited[9]) {
                    queueArray[addIdx++] = 9 + 1;
                    parent[9] = idx;
                    visited[9] = true;
                }
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
            break;
            
            case 18: 
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
                                if(valid[10] && !visited[10]) {
                    queueArray[addIdx++] = 10 + 1;
                    parent[10] = idx;
                    visited[10] = true;
                }
                                if(valid[0] && !visited[0]) {
                    queueArray[addIdx++] = 0 + 1;
                    parent[0] = idx;
                    visited[0] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
            break;
            
            case 19: 
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
                                if(valid[20] && !visited[20]) {
                    queueArray[addIdx++] = 20 + 1;
                    parent[20] = idx;
                    visited[20] = true;
                }
                                if(valid[11] && !visited[11]) {
                    queueArray[addIdx++] = 11 + 1;
                    parent[11] = idx;
                    visited[11] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
                                if(valid[0] && !visited[0]) {
                    queueArray[addIdx++] = 0 + 1;
                    parent[0] = idx;
                    visited[0] = true;
                }
            break;
            
            case 20: 
                                if(valid[14] && !visited[14]) {
                    queueArray[addIdx++] = 14 + 1;
                    parent[14] = idx;
                    visited[14] = true;
                }
                                if(valid[13] && !visited[13]) {
                    queueArray[addIdx++] = 13 + 1;
                    parent[13] = idx;
                    visited[13] = true;
                }
                                if(valid[12] && !visited[12]) {
                    queueArray[addIdx++] = 12 + 1;
                    parent[12] = idx;
                    visited[12] = true;
                }
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
                                if(valid[0] && !visited[0]) {
                    queueArray[addIdx++] = 0 + 1;
                    parent[0] = idx;
                    visited[0] = true;
                }
            break;
            
            case 21: 
                                if(valid[26] && !visited[26]) {
                    queueArray[addIdx++] = 26 + 1;
                    parent[26] = idx;
                    visited[26] = true;
                }
                                if(valid[15] && !visited[15]) {
                    queueArray[addIdx++] = 15 + 1;
                    parent[15] = idx;
                    visited[15] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
            break;
            
            case 22: 
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[26] && !visited[26]) {
                    queueArray[addIdx++] = 26 + 1;
                    parent[26] = idx;
                    visited[26] = true;
                }
                                if(valid[15] && !visited[15]) {
                    queueArray[addIdx++] = 15 + 1;
                    parent[15] = idx;
                    visited[15] = true;
                }
                                if(valid[27] && !visited[27]) {
                    queueArray[addIdx++] = 27 + 1;
                    parent[27] = idx;
                    visited[27] = true;
                }
                                if(valid[21] && !visited[21]) {
                    queueArray[addIdx++] = 21 + 1;
                    parent[21] = idx;
                    visited[21] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
            break;
            
            case 23: 
                                if(valid[26] && !visited[26]) {
                    queueArray[addIdx++] = 26 + 1;
                    parent[26] = idx;
                    visited[26] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
                                if(valid[27] && !visited[27]) {
                    queueArray[addIdx++] = 27 + 1;
                    parent[27] = idx;
                    visited[27] = true;
                }
                                if(valid[16] && !visited[16]) {
                    queueArray[addIdx++] = 16 + 1;
                    parent[16] = idx;
                    visited[16] = true;
                }
                                if(valid[28] && !visited[28]) {
                    queueArray[addIdx++] = 28 + 1;
                    parent[28] = idx;
                    visited[28] = true;
                }
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
            break;
            
            case 24: 
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[18] && !visited[18]) {
                    queueArray[addIdx++] = 18 + 1;
                    parent[18] = idx;
                    visited[18] = true;
                }
                                if(valid[27] && !visited[27]) {
                    queueArray[addIdx++] = 27 + 1;
                    parent[27] = idx;
                    visited[27] = true;
                }
                                if(valid[19] && !visited[19]) {
                    queueArray[addIdx++] = 19 + 1;
                    parent[19] = idx;
                    visited[19] = true;
                }
                                if(valid[0] && !visited[0]) {
                    queueArray[addIdx++] = 0 + 1;
                    parent[0] = idx;
                    visited[0] = true;
                }
                                if(valid[28] && !visited[28]) {
                    queueArray[addIdx++] = 28 + 1;
                    parent[28] = idx;
                    visited[28] = true;
                }
                                if(valid[17] && !visited[17]) {
                    queueArray[addIdx++] = 17 + 1;
                    parent[17] = idx;
                    visited[17] = true;
                }
            break;
            
            case 25: 
                                if(valid[3] && !visited[3]) {
                    queueArray[addIdx++] = 3 + 1;
                    parent[3] = idx;
                    visited[3] = true;
                }
                                if(valid[1] && !visited[1]) {
                    queueArray[addIdx++] = 1 + 1;
                    parent[1] = idx;
                    visited[1] = true;
                }
                                if(valid[4] && !visited[4]) {
                    queueArray[addIdx++] = 4 + 1;
                    parent[4] = idx;
                    visited[4] = true;
                }
                                if(valid[5] && !visited[5]) {
                    queueArray[addIdx++] = 5 + 1;
                    parent[5] = idx;
                    visited[5] = true;
                }
            break;
            
            case 26: 
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[29] && !visited[29]) {
                    queueArray[addIdx++] = 29 + 1;
                    parent[29] = idx;
                    visited[29] = true;
                }
                                if(valid[27] && !visited[27]) {
                    queueArray[addIdx++] = 27 + 1;
                    parent[27] = idx;
                    visited[27] = true;
                }
                                if(valid[21] && !visited[21]) {
                    queueArray[addIdx++] = 21 + 1;
                    parent[21] = idx;
                    visited[21] = true;
                }
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
            break;
            
            case 27: 
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[29] && !visited[29]) {
                    queueArray[addIdx++] = 29 + 1;
                    parent[29] = idx;
                    visited[29] = true;
                }
                                if(valid[26] && !visited[26]) {
                    queueArray[addIdx++] = 26 + 1;
                    parent[26] = idx;
                    visited[26] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
                                if(valid[28] && !visited[28]) {
                    queueArray[addIdx++] = 28 + 1;
                    parent[28] = idx;
                    visited[28] = true;
                }
                                if(valid[22] && !visited[22]) {
                    queueArray[addIdx++] = 22 + 1;
                    parent[22] = idx;
                    visited[22] = true;
                }
            break;
            
            case 28: 
                                if(valid[23] && !visited[23]) {
                    queueArray[addIdx++] = 23 + 1;
                    parent[23] = idx;
                    visited[23] = true;
                }
                                if(valid[29] && !visited[29]) {
                    queueArray[addIdx++] = 29 + 1;
                    parent[29] = idx;
                    visited[29] = true;
                }
                                if(valid[24] && !visited[24]) {
                    queueArray[addIdx++] = 24 + 1;
                    parent[24] = idx;
                    visited[24] = true;
                }
                                if(valid[27] && !visited[27]) {
                    queueArray[addIdx++] = 27 + 1;
                    parent[27] = idx;
                    visited[27] = true;
                }
                                if(valid[0] && !visited[0]) {
                    queueArray[addIdx++] = 0 + 1;
                    parent[0] = idx;
                    visited[0] = true;
                }
            break;
            
            case 29: 
                                if(valid[26] && !visited[26]) {
                    queueArray[addIdx++] = 26 + 1;
                    parent[26] = idx;
                    visited[26] = true;
                }
                                if(valid[27] && !visited[27]) {
                    queueArray[addIdx++] = 27 + 1;
                    parent[27] = idx;
                    visited[27] = true;
                }
                                if(valid[28] && !visited[28]) {
                    queueArray[addIdx++] = 28 + 1;
                    parent[28] = idx;
                    visited[28] = true;
                }
            break;

        }
    }
    
    public static void getFloodfillValid(Direction dir) {
        switch(dir) {
            case NORTH: getFloodfillValidNorth(); break;
            case SOUTH: getFloodfillValidSouth(); break;
            case EAST: getFloodfillValidEast(); break;
            case WEST: getFloodfillValidWest(); break;
            case NORTHEAST: getFloodfillValidNortheast(); break;
            case NORTHWEST: getFloodfillValidNorthwest(); break;
            case SOUTHEAST: getFloodfillValidSoutheast(); break;
            case SOUTHWEST: getFloodfillValidSouthwest(); break;

        }
    }


    public static void getFloodfillValidNorth() {
        MapLocation loc;

        loc = brat.myLoc.translate(0, 0);            
        valid[0] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-3, 1);            
        valid[1] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-3, 2);            
        valid[2] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-3, 3);            
        valid[3] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-3, 4);            
        valid[4] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-2, 0);            
        valid[5] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-2, 1);            
        valid[6] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-2, 2);            
        valid[7] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-2, 3);            
        valid[8] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-2, 4);            
        valid[9] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-1, 0);            
        valid[10] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-1, 1);            
        valid[11] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-1, 2);            
        valid[12] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-1, 3);            
        valid[13] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-1, 4);            
        valid[14] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-3, 0);            
        valid[15] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(0, 1);            
        valid[16] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(0, 2);            
        valid[17] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(0, 3);            
        valid[18] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(0, 4);            
        valid[19] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(1, 0);            
        valid[20] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(1, 1);            
        valid[21] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(1, 2);            
        valid[22] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(1, 3);            
        valid[23] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(1, 4);            
        valid[24] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(2, 0);            
        valid[25] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(2, 1);            
        valid[26] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(2, 2);            
        valid[27] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(2, 3);            
        valid[28] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(2, 4);            
        valid[29] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(3, 0);            
        valid[30] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(3, 1);            
        valid[31] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(3, 2);            
        valid[32] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(3, 3);            
        valid[33] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(3, 4);            
        valid[34] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

    }
    
    public static void getFloodfillValidSouth() {
        MapLocation loc;

        loc = brat.myLoc.translate(0, 0);            
        valid[0] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-3, -3);            
        valid[1] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-3, -2);            
        valid[2] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-3, -1);            
        valid[3] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-3, 0);            
        valid[4] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-2, -4);            
        valid[5] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-2, -3);            
        valid[6] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-2, -2);            
        valid[7] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-2, -1);            
        valid[8] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-2, 0);            
        valid[9] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-1, -4);            
        valid[10] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-1, -3);            
        valid[11] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-1, -2);            
        valid[12] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-1, -1);            
        valid[13] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-1, 0);            
        valid[14] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(0, -4);            
        valid[15] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(0, -3);            
        valid[16] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(0, -2);            
        valid[17] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(0, -1);            
        valid[18] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-3, -4);            
        valid[19] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(1, -4);            
        valid[20] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(1, -3);            
        valid[21] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(1, -2);            
        valid[22] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(1, -1);            
        valid[23] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(1, 0);            
        valid[24] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(2, -4);            
        valid[25] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(2, -3);            
        valid[26] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(2, -2);            
        valid[27] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(2, -1);            
        valid[28] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(2, 0);            
        valid[29] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(3, -4);            
        valid[30] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(3, -3);            
        valid[31] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(3, -2);            
        valid[32] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(3, -1);            
        valid[33] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(3, 0);            
        valid[34] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

    }
    
    public static void getFloodfillValidEast() {
        MapLocation loc;

        loc = brat.myLoc.translate(0, 0);            
        valid[0] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(0, -2);            
        valid[1] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(0, -1);            
        valid[2] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(0, -3);            
        valid[3] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(0, 1);            
        valid[4] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(0, 2);            
        valid[5] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(0, 3);            
        valid[6] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(1, -3);            
        valid[7] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(1, -2);            
        valid[8] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(1, -1);            
        valid[9] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(1, 0);            
        valid[10] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(1, 1);            
        valid[11] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(1, 2);            
        valid[12] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(1, 3);            
        valid[13] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(2, -3);            
        valid[14] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(2, -2);            
        valid[15] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(2, -1);            
        valid[16] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(2, 0);            
        valid[17] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(2, 1);            
        valid[18] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(2, 2);            
        valid[19] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(2, 3);            
        valid[20] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(3, -3);            
        valid[21] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(3, -2);            
        valid[22] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(3, -1);            
        valid[23] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(3, 0);            
        valid[24] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(3, 1);            
        valid[25] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(3, 2);            
        valid[26] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(3, 3);            
        valid[27] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(4, -3);            
        valid[28] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(4, -2);            
        valid[29] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(4, -1);            
        valid[30] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(4, 0);            
        valid[31] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(4, 1);            
        valid[32] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(4, 2);            
        valid[33] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(4, 3);            
        valid[34] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

    }
    
    public static void getFloodfillValidWest() {
        MapLocation loc;

        loc = brat.myLoc.translate(0, 0);            
        valid[0] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-4, -2);            
        valid[1] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-4, -1);            
        valid[2] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-4, 0);            
        valid[3] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-4, 1);            
        valid[4] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-4, 2);            
        valid[5] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-4, 3);            
        valid[6] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-3, -3);            
        valid[7] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-3, -2);            
        valid[8] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-3, -1);            
        valid[9] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-3, 0);            
        valid[10] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-3, 1);            
        valid[11] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-3, 2);            
        valid[12] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-3, 3);            
        valid[13] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-2, -3);            
        valid[14] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-2, -2);            
        valid[15] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-2, -1);            
        valid[16] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-2, 0);            
        valid[17] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-2, 1);            
        valid[18] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-2, 2);            
        valid[19] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-2, 3);            
        valid[20] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-1, -3);            
        valid[21] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-1, -2);            
        valid[22] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-1, -1);            
        valid[23] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-1, 0);            
        valid[24] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-1, 1);            
        valid[25] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-1, 2);            
        valid[26] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-1, 3);            
        valid[27] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(0, -3);            
        valid[28] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(0, -2);            
        valid[29] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(0, -1);            
        valid[30] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-4, -3);            
        valid[31] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(0, 1);            
        valid[32] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(0, 2);            
        valid[33] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(0, 3);            
        valid[34] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

    }
    
    public static void getFloodfillValidNortheast() {
        MapLocation loc;

        loc = brat.myLoc.translate(0, 0);            
        valid[0] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-1, 1);            
        valid[1] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-1, 2);            
        valid[2] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-1, 3);            
        valid[3] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-2, 2);            
        valid[4] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(0, 1);            
        valid[5] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(0, 2);            
        valid[6] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(0, 3);            
        valid[7] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(0, 4);            
        valid[8] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(1, -1);            
        valid[9] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(1, 0);            
        valid[10] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(1, 1);            
        valid[11] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(1, 2);            
        valid[12] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(1, 3);            
        valid[13] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(1, 4);            
        valid[14] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(2, -2);            
        valid[15] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(2, -1);            
        valid[16] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(2, 0);            
        valid[17] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(2, 1);            
        valid[18] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(2, 2);            
        valid[19] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(2, 3);            
        valid[20] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(2, 4);            
        valid[21] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(3, -1);            
        valid[22] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(3, 0);            
        valid[23] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(3, 1);            
        valid[24] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(3, 2);            
        valid[25] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(3, 3);            
        valid[26] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(4, 0);            
        valid[27] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(4, 1);            
        valid[28] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(4, 2);            
        valid[29] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

    }
    
    public static void getFloodfillValidNorthwest() {
        MapLocation loc;

        loc = brat.myLoc.translate(0, 0);            
        valid[0] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-4, 1);            
        valid[1] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-4, 2);            
        valid[2] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-3, -1);            
        valid[3] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-3, 0);            
        valid[4] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-3, 1);            
        valid[5] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-3, 2);            
        valid[6] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-3, 3);            
        valid[7] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-2, -2);            
        valid[8] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-2, -1);            
        valid[9] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-2, 0);            
        valid[10] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-2, 1);            
        valid[11] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-2, 2);            
        valid[12] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-2, 3);            
        valid[13] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-2, 4);            
        valid[14] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-1, -1);            
        valid[15] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-1, 0);            
        valid[16] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-1, 1);            
        valid[17] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-1, 2);            
        valid[18] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-1, 3);            
        valid[19] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-1, 4);            
        valid[20] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-4, 0);            
        valid[21] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(0, 1);            
        valid[22] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(0, 2);            
        valid[23] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(0, 3);            
        valid[24] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(0, 4);            
        valid[25] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(1, 1);            
        valid[26] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(1, 2);            
        valid[27] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(1, 3);            
        valid[28] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(2, 2);            
        valid[29] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

    }
    
    public static void getFloodfillValidSoutheast() {
        MapLocation loc;

        loc = brat.myLoc.translate(0, 0);            
        valid[0] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-1, -3);            
        valid[1] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-1, -2);            
        valid[2] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-1, -1);            
        valid[3] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(0, -4);            
        valid[4] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(0, -3);            
        valid[5] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(0, -2);            
        valid[6] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(0, -1);            
        valid[7] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-2, -2);            
        valid[8] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(1, -4);            
        valid[9] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(1, -3);            
        valid[10] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(1, -2);            
        valid[11] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(1, -1);            
        valid[12] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(1, 0);            
        valid[13] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(1, 1);            
        valid[14] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(2, -4);            
        valid[15] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(2, -3);            
        valid[16] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(2, -2);            
        valid[17] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(2, -1);            
        valid[18] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(2, 0);            
        valid[19] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(2, 1);            
        valid[20] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(2, 2);            
        valid[21] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(3, -3);            
        valid[22] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(3, -2);            
        valid[23] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(3, -1);            
        valid[24] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(3, 0);            
        valid[25] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(3, 1);            
        valid[26] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(4, -2);            
        valid[27] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(4, -1);            
        valid[28] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(4, 0);            
        valid[29] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

    }
    
    public static void getFloodfillValidSouthwest() {
        MapLocation loc;

        loc = brat.myLoc.translate(0, 0);            
        valid[0] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-4, -1);            
        valid[1] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-4, 0);            
        valid[2] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-3, -3);            
        valid[3] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-3, -2);            
        valid[4] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-3, -1);            
        valid[5] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-3, 0);            
        valid[6] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-3, 1);            
        valid[7] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-2, -4);            
        valid[8] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-2, -3);            
        valid[9] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-2, -2);            
        valid[10] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-2, -1);            
        valid[11] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-2, 0);            
        valid[12] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-2, 1);            
        valid[13] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-2, 2);            
        valid[14] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-1, -4);            
        valid[15] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-1, -3);            
        valid[16] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-1, -2);            
        valid[17] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-1, -1);            
        valid[18] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-1, 0);            
        valid[19] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-1, 1);            
        valid[20] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(0, -4);            
        valid[21] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(0, -3);            
        valid[22] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(0, -2);            
        valid[23] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(0, -1);            
        valid[24] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(-4, -2);            
        valid[25] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(1, -3);            
        valid[26] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(1, -2);            
        valid[27] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(1, -1);            
        valid[28] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

        loc = brat.myLoc.translate(2, -2);            
        valid[29] = rc.onTheMap(loc) && (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;

    }
    }
