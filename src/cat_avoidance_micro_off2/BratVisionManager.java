package cat_avoidance_micro_off2;

import battlecode.common.RobotController;
import battlecode.common.RobotInfo;
import battlecode.common.Team;
import battlecode.common.UnitType;

public class BratVisionManager {

    public static Brat brat;
    public static RobotController rc;
    public static int friendlies, enemies, cats;
    
    public static boolean friendlyKratNearby;
    public static boolean enemyKratNearby;

    public static RobotInfo[] nearbyRobots;
    public static RobotInfo[] nearbyFriendlies = new RobotInfo[23]; // 22 is maximum number of sensed infos
    public static RobotInfo[] nearbyEnemies = new RobotInfo[23];
    public static RobotInfo[] nearbyCats = new RobotInfo[23];

    public static void updateNearbyRobots() {
        nearbyRobots = rc.senseNearbyRobots();
        friendlies = 0;
        enemies = 0;
        cats = 0;
        friendlyKratNearby = false;
        enemyKratNearby = false;
        for (RobotInfo ri : nearbyRobots) {
            if (ri.getTeam() == Team.NEUTRAL) {
                nearbyCats[cats] = ri;
                int catMapIdx = MapManager.getMapLocationAsInt(ri.getLocation());
                LocalMapInfo catLocalMapInfo = brat.localMapInfos.getLocalMapInfo(catMapIdx);
                if(catLocalMapInfo == null)
                    brat.localMapInfos.setLocalMapInfo(catMapIdx, null, -1, 0);
                brat.localMapInfos.getLocalMapInfo(catMapIdx).catLoc = ri.getID();

                cats += 1;
            } else if (ri.getTeam() == brat.myTeam) {
                if (ri.type == UnitType.RAT_KING) {
                    friendlyKratNearby = true;
                }
                nearbyFriendlies[friendlies] = ri;
                friendlies += 1;
            } else {
                if (ri.type == UnitType.RAT_KING) {
                    enemyKratNearby = true;
                }
                nearbyEnemies[enemies] = ri;
                enemies += 1;
            }
        }
        nearbyCats[cats] = null;
        nearbyFriendlies[friendlies] = null;
        nearbyEnemies[enemies] = null;
    }
    
}
