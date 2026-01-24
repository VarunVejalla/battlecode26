package stupid;

import java.util.Random;

import battlecode.common.*;

public class RobotPlayer {
    /**
     * run() is the method that is called when a robot is instantiated in the
     * Battlecode world.
     * It is like the main function for your robot. If this method returns, the
     * robot dies!
     *
     * @param rc The RobotController object. You use it to perform actions from this
     *           robot, and to get
     *           information on its current status. Essentially your portal to
     *           interacting with the world.
     **/
    @SuppressWarnings("unused")
    public static void run(RobotController rc) throws Exception {
        // Robot robot = switch (rc.getType()) {
        //     case BABY_RAT -> new Brat(rc);
        //     case RAT_KING -> new Krat(rc);
        //     default -> new Brat(rc);
        // };
        Random rng = new Random(rc.getID());

        while (true) {
            int currentTurn = rc.getRoundNum();

            

            // if (currentTurn > 100) {
            //     rc.resign();
            // }

            try {
                int width = rc.getMapWidth();
                int height = rc.getMapHeight();
                MapLocation[] looping = new MapLocation[144];
                System.out.println("start:"+Clock.getBytecodesLeft());
                for(int i = 0; i < 144; i += 1) {
                    looping[i] = new MapLocation(rng.nextInt(width), rng.nextInt(height));
                }
                System.out.println("mid:"+Clock.getBytecodesLeft());

                int counter = 0;
                counter += looping[0].x+looping[0].y;
counter += looping[1].x+looping[1].y;
counter += looping[2].x+looping[2].y;
counter += looping[3].x+looping[3].y;
counter += looping[4].x+looping[4].y;
counter += looping[5].x+looping[5].y;
counter += looping[6].x+looping[6].y;
counter += looping[7].x+looping[7].y;
counter += looping[8].x+looping[8].y;
counter += looping[9].x+looping[9].y;
counter += looping[10].x+looping[10].y;
counter += looping[11].x+looping[11].y;
counter += looping[12].x+looping[12].y;
counter += looping[13].x+looping[13].y;
counter += looping[14].x+looping[14].y;
counter += looping[15].x+looping[15].y;
counter += looping[16].x+looping[16].y;
counter += looping[17].x+looping[17].y;
counter += looping[18].x+looping[18].y;
counter += looping[19].x+looping[19].y;
counter += looping[20].x+looping[20].y;
counter += looping[21].x+looping[21].y;
counter += looping[22].x+looping[22].y;
counter += looping[23].x+looping[23].y;
counter += looping[24].x+looping[24].y;
counter += looping[25].x+looping[25].y;
counter += looping[26].x+looping[26].y;
counter += looping[27].x+looping[27].y;
counter += looping[28].x+looping[28].y;
counter += looping[29].x+looping[29].y;
counter += looping[30].x+looping[30].y;
counter += looping[31].x+looping[31].y;
counter += looping[32].x+looping[32].y;
counter += looping[33].x+looping[33].y;
counter += looping[34].x+looping[34].y;
counter += looping[35].x+looping[35].y;
counter += looping[36].x+looping[36].y;
counter += looping[37].x+looping[37].y;
counter += looping[38].x+looping[38].y;
counter += looping[39].x+looping[39].y;
counter += looping[40].x+looping[40].y;
counter += looping[41].x+looping[41].y;
counter += looping[42].x+looping[42].y;
counter += looping[43].x+looping[43].y;
counter += looping[44].x+looping[44].y;
counter += looping[45].x+looping[45].y;
counter += looping[46].x+looping[46].y;
counter += looping[47].x+looping[47].y;
counter += looping[48].x+looping[48].y;
counter += looping[49].x+looping[49].y;
counter += looping[50].x+looping[50].y;
counter += looping[51].x+looping[51].y;
counter += looping[52].x+looping[52].y;
counter += looping[53].x+looping[53].y;
counter += looping[54].x+looping[54].y;
counter += looping[55].x+looping[55].y;
counter += looping[56].x+looping[56].y;
counter += looping[57].x+looping[57].y;
counter += looping[58].x+looping[58].y;
counter += looping[59].x+looping[59].y;
counter += looping[60].x+looping[60].y;
counter += looping[61].x+looping[61].y;
counter += looping[62].x+looping[62].y;
counter += looping[63].x+looping[63].y;
counter += looping[64].x+looping[64].y;
counter += looping[65].x+looping[65].y;
counter += looping[66].x+looping[66].y;
counter += looping[67].x+looping[67].y;
counter += looping[68].x+looping[68].y;
counter += looping[69].x+looping[69].y;
counter += looping[70].x+looping[70].y;
counter += looping[71].x+looping[71].y;
counter += looping[72].x+looping[72].y;
counter += looping[73].x+looping[73].y;
counter += looping[74].x+looping[74].y;
counter += looping[75].x+looping[75].y;
counter += looping[76].x+looping[76].y;
counter += looping[77].x+looping[77].y;
counter += looping[78].x+looping[78].y;
counter += looping[79].x+looping[79].y;
counter += looping[80].x+looping[80].y;
counter += looping[81].x+looping[81].y;
counter += looping[82].x+looping[82].y;
counter += looping[83].x+looping[83].y;
counter += looping[84].x+looping[84].y;
counter += looping[85].x+looping[85].y;
counter += looping[86].x+looping[86].y;
counter += looping[87].x+looping[87].y;
counter += looping[88].x+looping[88].y;
counter += looping[89].x+looping[89].y;
counter += looping[90].x+looping[90].y;
counter += looping[91].x+looping[91].y;
counter += looping[92].x+looping[92].y;
counter += looping[93].x+looping[93].y;
counter += looping[94].x+looping[94].y;
counter += looping[95].x+looping[95].y;
counter += looping[96].x+looping[96].y;
counter += looping[97].x+looping[97].y;
counter += looping[98].x+looping[98].y;
counter += looping[99].x+looping[99].y;
counter += looping[100].x+looping[100].y;
counter += looping[101].x+looping[101].y;
counter += looping[102].x+looping[102].y;
counter += looping[103].x+looping[103].y;
counter += looping[104].x+looping[104].y;
counter += looping[105].x+looping[105].y;
counter += looping[106].x+looping[106].y;
counter += looping[107].x+looping[107].y;
counter += looping[108].x+looping[108].y;
counter += looping[109].x+looping[109].y;
counter += looping[110].x+looping[110].y;
counter += looping[111].x+looping[111].y;
counter += looping[112].x+looping[112].y;
counter += looping[113].x+looping[113].y;
counter += looping[114].x+looping[114].y;
counter += looping[115].x+looping[115].y;
counter += looping[116].x+looping[116].y;
counter += looping[117].x+looping[117].y;
counter += looping[118].x+looping[118].y;
counter += looping[119].x+looping[119].y;
counter += looping[120].x+looping[120].y;
counter += looping[121].x+looping[121].y;
counter += looping[122].x+looping[122].y;
counter += looping[123].x+looping[123].y;
counter += looping[124].x+looping[124].y;
counter += looping[125].x+looping[125].y;
counter += looping[126].x+looping[126].y;
counter += looping[127].x+looping[127].y;
counter += looping[128].x+looping[128].y;
counter += looping[129].x+looping[129].y;
counter += looping[130].x+looping[130].y;
counter += looping[131].x+looping[131].y;
counter += looping[132].x+looping[132].y;
counter += looping[133].x+looping[133].y;
counter += looping[134].x+looping[134].y;
counter += looping[135].x+looping[135].y;
counter += looping[136].x+looping[136].y;
counter += looping[137].x+looping[137].y;
counter += looping[138].x+looping[138].y;
counter += looping[139].x+looping[139].y;
counter += looping[140].x+looping[140].y;
counter += looping[141].x+looping[141].y;
counter += looping[142].x+looping[142].y;
counter += looping[143].x+looping[143].y;

                System.out.println("end:"+Clock.getBytecodesLeft());


                // robot.run();
                // if (rc.getRoundNum() != currentTurn) {
                //     // System.out.println("BYTECODE EXCEEDED");
                //     Util.logError("BYTECODE EXCEEDED!!");
                // }

                // End early for debugging.
            //    if (currentTurn > 20) {
            //        Util.logError("Resigning early for debugging!");
            //    }
            } catch (Exception e) {
                e.printStackTrace();
            } finally {
                Clock.yield();
            }
        }
    }
}