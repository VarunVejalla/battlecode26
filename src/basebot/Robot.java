package basebot;

import battlecode.common.*;

import java.util.Random;

public class Robot {
//    Constants constants = new Constants();
    RobotController rc;
    final int ID;
    Navigation nav;
    Bugnav bugnav;
    Comms comms;
    MapLocation myLoc; // current loc of robot
    MapInfo myLocInfo;
    int mapWidth, mapHeight;
    static Random rng;
    String indicatorString = "";
    Team myTeam;
    Team oppTeam;
    int roundSpawned;


    public Robot(RobotController rc) throws GameActionException {
        this.rc = rc;
        Util.rc = rc;
        Util.robot = this;
        this.ID = rc.getID();
        myTeam = rc.getTeam();
        oppTeam = rc.getTeam().opponent();
        this.nav = new Navigation(rc, this);
        this.bugnav = new Bugnav(rc, this);
        this.comms = new Comms(rc, this);
        rng = new Random(this.ID); // seed the random number generator with the id of the bot
        roundSpawned = rc.getRoundNum();
        this.myLoc = rc.getLocation();
        mapWidth = rc.getMapWidth();
        mapHeight = rc.getMapHeight();
    }

    public void run() throws GameActionException {
        indicatorString = "";
        myLoc = rc.getLocation();
    }
}