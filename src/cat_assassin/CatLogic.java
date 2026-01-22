package cat_assassin;

import battlecode.common.Direction;
import battlecode.common.GameActionException;
import battlecode.common.GameConstants;
import battlecode.common.MapLocation;
import battlecode.common.RobotController;
import battlecode.common.RobotInfo;
import battlecode.common.UnitType;

class ChasingCatInfo {
    RobotInfo catInfo;
    int lastSeen;
    Mode prevMode;
    int catTurningStartRound = -1;

    public ChasingCatInfo(RobotInfo catInfo, int lastSeen, Mode prevMode) {
        this.catInfo = catInfo;
        this.lastSeen = lastSeen;
        this.prevMode = prevMode;
    }
}

class RunningFromCatInfo {
    RobotInfo catInfo;
    int lastSeen;
    Mode prevMode;

    public RunningFromCatInfo(RobotInfo catInfo, int lastSeen, Mode prevMode) {
        this.catInfo = catInfo;
        this.lastSeen = lastSeen;
        this.prevMode = prevMode;
    }
}

public class CatLogic {
    Brat brat;
    RobotController rc;

    ChasingCatInfo chasingCat = null;
    RunningFromCatInfo runningFromCat = null;

    MapLocation[] optimalRelLocsChirality0 = new MapLocation[9];
    MapLocation[] optimalRelLocsChirality1 = new MapLocation[9];

    public CatLogic(Brat brat) {
        this.brat = brat;
        this.rc = brat.rc;

        optimalRelLocsChirality0[Direction.SOUTH.ordinal()] = new MapLocation(2, 1);
        optimalRelLocsChirality0[Direction.SOUTHWEST.ordinal()] = new MapLocation(2, 0);
        optimalRelLocsChirality0[Direction.WEST.ordinal()] = new MapLocation(1, -1);
        optimalRelLocsChirality0[Direction.NORTHWEST.ordinal()] = new MapLocation(0, -1);
        optimalRelLocsChirality0[Direction.NORTH.ordinal()] = new MapLocation(-1, 0);
        optimalRelLocsChirality0[Direction.NORTHEAST.ordinal()] = new MapLocation(-1, 1);
        optimalRelLocsChirality0[Direction.EAST.ordinal()] = new MapLocation(0, 2);
        optimalRelLocsChirality0[Direction.SOUTHEAST.ordinal()] = new MapLocation(1, 2);

        optimalRelLocsChirality1[Direction.SOUTH.ordinal()] = new MapLocation(-1, 1);
        optimalRelLocsChirality1[Direction.SOUTHEAST.ordinal()] = new MapLocation(-1, 0);
        optimalRelLocsChirality1[Direction.EAST.ordinal()] = new MapLocation(0, -1);
        optimalRelLocsChirality1[Direction.NORTHEAST.ordinal()] = new MapLocation(2, 1);
        optimalRelLocsChirality1[Direction.NORTH.ordinal()] = new MapLocation(2, 0);
        optimalRelLocsChirality1[Direction.NORTHWEST.ordinal()] = new MapLocation(2, 1);
        optimalRelLocsChirality1[Direction.WEST.ordinal()] = new MapLocation(1, 2);
        optimalRelLocsChirality1[Direction.SOUTHWEST.ordinal()] = new MapLocation(0, 2);
    }

    public void updateModes(RobotInfo[] nearbyCats) throws GameActionException {
        if(chasingCat != null && chasingCat.catInfo != null && rc.canSenseRobot(chasingCat.catInfo.getID())) {
            RobotInfo newInfo = rc.senseRobot(chasingCat.catInfo.getID());
            if(newInfo.getLocation().equals(chasingCat.catInfo.getLocation()) && !newInfo.getDirection().equals(chasingCat.catInfo.getDirection())) {
                chasingCat.catTurningStartRound = rc.getRoundNum();
            }
            chasingCat.catInfo = newInfo;
            chasingCat.lastSeen = rc.getRoundNum();
        }

        // Run away from cats logic.
        for(RobotInfo cat: nearbyCats){
            if(cat == null) {
                break;
            }
            Util.addToIndicatorString("Cat: " + cat.getID() + ", " + cat.getChirality() + ", " + cat.getLocation());
            if(catCanSeeMeInOneTurn(rc.getLocation(), cat.getLocation(), cat.getDirection(), cat.getChirality())) {
                // If you were chasing this cat and you're adjacent to it, try circling it.
                if(chasingCat != null && cat.getID() == chasingCat.catInfo.getID() && isCloseEnoughToAttackCat(cat.getLocation()) && chasingCat.catTurningStartRound != -1) {
                    Util.addToIndicatorString("Shld prob circle");
                    continue;
                }

                Util.addToIndicatorString("Oh hell nah");
                if(runningFromCat != null) {
                    runningFromCat.catInfo = cat;
                    runningFromCat.lastSeen = rc.getRoundNum();
                } else {
                    runningFromCat = new RunningFromCatInfo(cat, rc.getRoundNum(), brat.mode);
                }
                brat.mode = Mode.RUN_AWAY_FROM_CAT;
            }
        }

        // Chase cats logic.
        if(brat.mode == Mode.EXPLORING || brat.mode == Mode.MINING || brat.mode == Mode.CHASING_CAT) {
            for(RobotInfo cat : nearbyCats) {
                if(cat == null) {
                    break;
                }
                if(!catCanSeeMeInOneTurn(rc.getLocation(), cat.getLocation(), cat.getDirection(), cat.getChirality())) {
                    Util.addToIndicatorString("Chasing cat!");
                    if(brat.mode == Mode.CHASING_CAT) {
                        chasingCat.catInfo = cat;
                        chasingCat.lastSeen = rc.getRoundNum();
                    } else {
                        chasingCat = new ChasingCatInfo(cat, rc.getRoundNum(), brat.mode);
                        brat.mode = Mode.CHASING_CAT;
                    }
                }
            }
        }
    }

    // If directly in cat's path, need to move out asap.
    // In general try to navigate to a safe square.
    public void runAwayFromCat() throws GameActionException{
        Util.addToIndicatorString("running!");     
        // TODO: should this block be here?
        if(runningFromCat == null){
            Util.logError("How is this even here?? RAC");
            brat.mode = Mode.EXPLORING;
        } 
        // TODO: Be smarter here, move away from where its looking / where its gonna be looking.
        else if(rc.getRoundNum() <= runningFromCat.lastSeen + Constants.TIME_RUNNING_AWAY_FROM_CATS){ 
            // move away in opposite direction of the cat 
            // System.out.println(last_seen_cat_Location);
            Util.addToIndicatorString("RUN FROM: " + runningFromCat.catInfo.getLocation());
            brat.nav.moveAwayFrom(runningFromCat.catInfo.getLocation());
        }
        else {
            Util.addToIndicatorString("lowkey its chill now");
            brat.mode = runningFromCat.prevMode;
            runningFromCat = null;
        }
    }

    // TODO: Picking up traps!

    public void chaseCat() throws GameActionException {
        Util.addToIndicatorString("chasing!");
        if(chasingCat == null) {
            Util.logError("How is this even here?? CAC");
            brat.mode = Mode.EXPLORING;
        } 
        else if(chasingCat.catTurningStartRound != -1 || rc.getRoundNum() <= chasingCat.lastSeen + Constants.TIME_CHASING_CATS_WITHOUT_SEEING) { 
            Util.addToIndicatorString("A");
            if(chasingCat.catTurningStartRound == -1 && !rc.canSenseRobot(chasingCat.catInfo.getID())) {
                MapLocation catPredLocation = getPredictedCatLocation(chasingCat.catInfo, chasingCat.lastSeen);
                goToSafe(catPredLocation, catPredLocation, chasingCat.catInfo.direction, chasingCat.catInfo.chirality);
                // brat.nav.goTo(catPredLocation, NavigationMode.BUGNAV);
            }

            Util.addToIndicatorString("B");
            // Dodge the circling cat
            boolean catCircleComplete = false;
            if(chasingCat.catTurningStartRound != -1 && rc.getRoundNum() - chasingCat.catTurningStartRound >= Constants.CAT_TURNING_NUM_ROUNDS) {
                catCircleComplete = true;
                chasingCat.catTurningStartRound = -1;
            }

            Util.addToIndicatorString("C");
            Util.addToIndicatorString(catCircleComplete + ", " + chasingCat.catTurningStartRound + ", " + rc.getRoundNum());
            if(catCircleComplete) {
                // Move away from cat and face the cat.
                brat.nav.allowTurning = false;
                brat.nav.moveAwayFrom(chasingCat.catInfo.getLocation());
                brat.nav.allowTurning = true;
                Direction dirToCat = rc.getLocation().directionTo(chasingCat.catInfo.getLocation());
                if(rc.canTurn(dirToCat)) {
                    rc.turn(dirToCat);
                }
            }
            else if(chasingCat.catTurningStartRound != -1) {
                if(isCloseEnoughToAttackCat(chasingCat.catInfo.getLocation())) {
                    Direction catDirectionPrediction = chasingCat.catInfo.direction;
                    for(int i = chasingCat.catTurningStartRound; i < rc.getRoundNum(); i += 1) {
                        catDirectionPrediction = (chasingCat.catInfo.chirality == 0) ? catDirectionPrediction.rotateRight() : catDirectionPrediction.rotateLeft();
                    }
                    Util.addToIndicatorString("Cat is turning, predicted " + catDirectionPrediction);
                    circleCat(chasingCat.catInfo.getLocation(), catDirectionPrediction, chasingCat.catInfo.chirality);
                }
            } else {
                // Try attacking the cat
                MapLocation catPredLocation = getPredictedCatLocation(chasingCat.catInfo, chasingCat.lastSeen);
                Util.addToIndicatorString("D");
                if(!tryAttackingCat(chasingCat.catInfo.getLocation())) {
                    if(!isCloseEnoughToAttackCat(catPredLocation)) {
                        goToSafe(catPredLocation, catPredLocation, chasingCat.catInfo.direction, chasingCat.catInfo.chirality);
                    } 
                }
                Util.addToIndicatorString("Cat is turning: " + chasingCat.catTurningStartRound);
            }
        } else {
            brat.mode = chasingCat.prevMode;
            chasingCat = null;
            Util.addToIndicatorString("SETTIN TO NULL: " + brat.mode);
        }
    }

    public boolean isCloseEnoughToAttackCat(MapLocation catLoc) {
        return rc.getLocation().distanceSquaredTo(catLoc) <= GameConstants.ATTACK_DISTANCE_SQUARED ||
               rc.getLocation().distanceSquaredTo(catLoc.translate(1, 0)) <= GameConstants.ATTACK_DISTANCE_SQUARED ||
               rc.getLocation().distanceSquaredTo(catLoc.translate(0, 1)) <= GameConstants.ATTACK_DISTANCE_SQUARED ||
               rc.getLocation().distanceSquaredTo(catLoc.translate(1, 1)) <= GameConstants.ATTACK_DISTANCE_SQUARED;
    }

    public void circleCat(MapLocation catLoc, Direction catDir, int catChirality) throws GameActionException {
        MapLocation[] optimalRelLocs = (catChirality == 0) ? optimalRelLocsChirality0 : optimalRelLocsChirality1;
        MapLocation optimalRelLoc = optimalRelLocs[catDir.ordinal()];
        MapLocation targetLoc = catLoc.translate(optimalRelLoc.x, optimalRelLoc.y);

        Direction[] disallowed = new Direction[8];
        int numDisallowed = 0;
        for(Direction dir : Direction.allDirections()) {
            if(catCanSeeMeInOneTurn(rc.getLocation().add(dir), catLoc, catDir, catChirality)) {
                Util.addToIndicatorString("Dis " + dir + " bc " + rc.getLocation().add(dir) + ", " + catLoc + ", " + catDir + ", " + catChirality);
                disallowed[numDisallowed] = dir;
                numDisallowed++;
            }
        }

        Direction[] finalDisallowed = new Direction[numDisallowed];
        for(int i = 0; i < numDisallowed; i++) {
            finalDisallowed[i] = disallowed[i];
        }

        brat.nav.goTo(targetLoc, NavigationMode.BUGNAV, finalDisallowed);
    }

    public boolean tryAttackingCat(MapLocation catLoc) throws GameActionException {
        if(rc.canAttack(catLoc)) {
            rc.attack(catLoc);
            return true;
        }
        if(rc.canAttack(catLoc.translate(1, 0))) {
            rc.attack(catLoc.translate(1, 0));
            return true;
        }
        if(rc.canAttack(catLoc.translate(0, 1))) {
            rc.attack(catLoc.translate(0, 1));
            return true;
        }
        if(rc.canAttack(catLoc.translate(1, 1))) {
            rc.attack(catLoc.translate(1, 1));
            return true;
        }

        return false;
    }

    // NOTE: Assumes that ur currently already safe from the cat. If not, this may just result in freezing behavior!
    public void goToSafe(MapLocation target, MapLocation catPredLocation, Direction catDir, int catChirality) throws GameActionException {
        Direction[] disallowed = new Direction[8];
        int numDisallowed = 0;
        for(Direction dir : Direction.allDirections()) {
            if(catCanSeeMeInOneTurn(rc.getLocation().add(dir), catPredLocation, catDir, catChirality)) {
                disallowed[numDisallowed] = dir;
                numDisallowed++;
            }
        }

        Direction[] finalDisallowed = new Direction[numDisallowed];
        for(int i = 0; i < numDisallowed; i++) {
            finalDisallowed[i] = disallowed[i];
        }
        brat.nav.goTo(target, NavigationMode.BUGNAV, finalDisallowed);
    }


    public MapLocation getPredictedCatLocation(RobotInfo catInfo, int lastSeen) {
        Direction catDir = catInfo.getDirection();
        MapLocation catPredLocation = catInfo.getLocation();
        int numSteps = (rc.getRoundNum() - lastSeen) / 2;
        catPredLocation = catPredLocation.translate(numSteps * catDir.dx, numSteps * catDir.dy);
        return catPredLocation;
    }

    // Pick up cat traps if that cat has died.
    public void chaseCatSafe() throws GameActionException {
        Direction bestDir = null;
        int bestHeuristic = Integer.MAX_VALUE;
        MapLocation catPredLocation = getPredictedCatLocation(chasingCat.catInfo, chasingCat.lastSeen);

        for(Direction dir : Direction.allDirections()){
            if(!rc.canMove(dir)) {
                continue;
            }
            MapLocation newLoc = rc.getLocation().add(dir);

            // Check if newLoc is safe from cat vision in two turns.
            if(catCanSeeMeInOneTurn(newLoc, catPredLocation, chasingCat.catInfo.direction, chasingCat.catInfo.chirality)) {
                continue;
            }

            // if(catPredLocation.isWithinDistanceSquared(newLoc, UnitType.CAT.visionConeRadiusSquared, catDir,
            //     UnitType.CAT.visionConeAngle, true)) {
            //     continue;
            // }

            int heuristic = catPredLocation.distanceSquaredTo(newLoc);
            if(heuristic < bestHeuristic){
                bestHeuristic = heuristic;
                bestDir = dir;
            }
        }

        if(bestDir != null){
            Util.tryMove(bestDir, true);
            // MapLocation newLoc = rc.getLocation().add(bestDir);
            // Direction facingCat = newLoc.directionTo(catPredLocation);
            // rc.turn(facingCat);
            // if(rc.getLocation().add(rc.getDirection()).equals(newLoc)) {
            //     rc.moveForward();
            //     brat.myLoc = rc.getLocation();
            // } else {
            //     rc.move(bestDir);
            //     brat.myLoc = rc.getLocation();
            // }
        }
    }

    public boolean catCanSeeMeInOneTurn(MapLocation myLoc, MapLocation catLoc, Direction catDir, int chirality) {
        // Copied from engine code.
        // if (this.chirality == 0)
        //     this.controller.turn(this.dir.rotateRight());
        // else
        //     this.controller.turn(this.dir.rotateLeft());
        Direction[] testDirs = {
            catDir,
            (chirality == 0) ? catDir.rotateRight() : catDir.rotateLeft(),
            // (chirality == 0) ? catDir.rotateRight().rotateRight() : catDir.rotateLeft().rotateLeft()
        };

        for(Direction dir : testDirs) {
            if(catLoc.isWithinDistanceSquared(myLoc, UnitType.CAT.visionConeRadiusSquared, dir,
            UnitType.CAT.visionConeAngle, true)) {
                return true;
            }
        }

        return false;
    }


}
