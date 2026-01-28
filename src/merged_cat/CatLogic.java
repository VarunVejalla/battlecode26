package merged_cat;

import battlecode.common.Direction;
import battlecode.common.GameActionException;
import battlecode.common.GameConstants;
import battlecode.common.MapInfo;
import battlecode.common.MapLocation;
import battlecode.common.RobotController;
import battlecode.common.RobotInfo;
import battlecode.common.TrapType;
import battlecode.common.UnitType;

class ChasingCatInfo {
    RobotInfo catInfo;
    int lastSeen;
    Mode prevMode;
    int catTurningStartRound = -1;
    boolean catCircleComplete = false;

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
    int catTurningStartRound = -1;
    boolean catStrafed = false;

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

    int[] catIDsToIgnore = new int[10];
    int[] roundsToIgnoreCatID = new int[10];
    RobotInfo[] knownCats = new RobotInfo[10];
    int[] knownCatsLastRound = new int[10];
    int lastCatChasedId = -1;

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


    private boolean shouldChaseCat(RobotInfo cat) throws GameActionException {
        // --------------- Hard blocks (never chase) ---------------
        if (brat.mode == Mode.DEPOSITING || brat.mode == Mode.RETURNING_WITH_INFO) return false;

        // If we’re almost full, cheese is king: don’t get baited.
        if (rc.getRawCheese() >= Constants.CHEESE_THRESHOLD_TO_DEPOSIT - 5) return false;

        // --------------- CheeseScore ---------------
        int cheeseScore = 0;

        // Mining/exploring commitment: prefer not to abandon mines lightly.
        if (brat.mode == Mode.MINING) cheeseScore += 120;

        // Carrying cheese increases urgency to keep collecting / finish deposit cycle.
        cheeseScore += rc.getRawCheese() * 3;

        // If team is on low global cheese (your existing heuristic), boost cheese priority.
        if (brat.kratNeedsCheese()) cheeseScore += 150;

        // Nearby cheese pile value (bestCheese is sensed this turn in updateLocalMap()).
        if (brat.bestCheese != null && rc.canSenseLocation(brat.bestCheese)) {
            MapInfo mi = rc.senseMapInfo(brat.bestCheese);
            int amt = mi.getCheeseAmount();
            int moves = Util.minMovesToReach(rc.getLocation(), brat.bestCheese);
            cheeseScore += amt * 6 - moves * 10;
        }

        // If we have a mine target, add value for staying on that plan.
        if (brat.targetCheeseMine != null) {
            int movesMine = Util.minMovesToReach(rc.getLocation(), brat.targetCheeseMine);
            cheeseScore += 80 - movesMine * 6;
        }

        // --------------- CatScore ---------------
        int catScore = 0;

        int movesCat = Util.minMovesToReach(rc.getLocation(), cat.getLocation());
        // Fast-to-reach cats are much more worth it.
        catScore += 180 - movesCat * 25;

        // If we’re already in bite/trap range, it’s a real conversion opportunity.
        if (isCloseEnoughToAttackCat(cat.getLocation())) catScore += 120;

        // Health advantage matters: chasing while losing trades is usually bait.
        int hpDiff = rc.getHealth() - cat.getHealth();
        if (hpDiff > 0) catScore += Math.min(120, hpDiff * 6);
        else catScore += Math.max(-80, hpDiff * 4);

        // If cat is near your current mine target, chasing is “defensive” not indulgent.
        if (brat.targetCheeseMine != null) {
            int catToMine = Util.minMovesToReach(cat.getLocation(), brat.targetCheeseMine);
            if (catToMine <= 4) catScore += 120;
        }

        // --------------- Hysteresis (avoid thrashing) ---------------
        // If we’re already chasing THIS cat, keep chasing unless cheese clearly wins.
        int hysteresis =
            (brat.mode == Mode.CHASING_CAT && chasingCat != null && cat.getID() == chasingCat.catInfo.getID())
                ? -30   // easier to keep chasing
                : 40;   // harder to start chasing

        return (catScore + hysteresis) > cheeseScore;
    }

    public void updateModes(RobotInfo[] nearbyCats) throws GameActionException {
        Util.logBytecode("Update modes start");
        if(chasingCat != null && chasingCat.catInfo != null && rc.canSenseRobot(chasingCat.catInfo.getID())) {
            RobotInfo newInfo = rc.senseRobot(chasingCat.catInfo.getID());
            if(newInfo.getLocation().equals(chasingCat.catInfo.getLocation()) && !newInfo.getDirection().equals(chasingCat.catInfo.getDirection())) {
                chasingCat.catTurningStartRound = rc.getRoundNum();
            }

            MapLocation catPredFromBefore = getPredictedCatLocation(chasingCat.catInfo, chasingCat.lastSeen);
            MapLocation catLoc = newInfo.getLocation();
            Direction catDir = chasingCat.catInfo.getDirection();
            Util.addToIndicatorString("Cat before loc: " + chasingCat.catInfo.getLocation() + ", pred: " + catPredFromBefore + ", cat loc: " + catLoc + ", cat dir: " + catDir);
            if(!catLoc.equals(catPredFromBefore) && !catLoc.equals(catPredFromBefore.subtract(catDir)) && !catLoc.equals(catPredFromBefore.add(catDir))) {
                Util.addToIndicatorString("Cat strafed!! gtfo");
                runningFromCat = new RunningFromCatInfo(newInfo, rc.getRoundNum(), chasingCat.prevMode);
                runningFromCat.catTurningStartRound = chasingCat.catTurningStartRound;
                runningFromCat.catStrafed = true;
                chasingCat = null;
                brat.mode = Mode.RUN_AWAY_FROM_CAT;
            } else {
                chasingCat.catInfo = newInfo;
                chasingCat.lastSeen = rc.getRoundNum();
            }
        }

        Util.logBytecode("After first if");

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

                Util.addToIndicatorString("OHN");
                if(runningFromCat != null && cat.getID() == runningFromCat.catInfo.getID()) {
                    Util.addToIndicatorString("WAR");
                    // Check if the cat started turning (entered attack mode).
                    if(runningFromCat.catInfo.getDirection() != cat.getDirection() && runningFromCat.catInfo.getLocation().equals(cat.getLocation())) {
                        if(runningFromCat.catTurningStartRound == -1) {
                            runningFromCat.catTurningStartRound = rc.getRoundNum();
                        }
                    } else {
                        runningFromCat.catTurningStartRound = -1;
                    }

                    MapLocation catPredFromBefore = getPredictedCatLocation(runningFromCat.catInfo, runningFromCat.lastSeen);
                    MapLocation catLoc = cat.getLocation();
                    Direction catDir = runningFromCat.catInfo.getDirection();
                    Util.addToIndicatorString("Cat before loc: " + runningFromCat.catInfo.getLocation() + ", pred: " + catPredFromBefore + ", cat loc: " + catLoc + ", cat dir: " + catDir);
                    if(!catLoc.equals(catPredFromBefore) && !catLoc.equals(catPredFromBefore.subtract(catDir)) && !catLoc.equals(catPredFromBefore.add(catDir))) {
                        Util.addToIndicatorString("Cat strafed!!");
                        runningFromCat.catStrafed = true;
                    }

                    // Check if the cat is moving forwards naively.
                    runningFromCat.catInfo = cat;
                    runningFromCat.lastSeen = rc.getRoundNum();
                } else if(chasingCat != null && cat.getID() == chasingCat.catInfo.getID()) {
                    Util.addToIndicatorString("Was previously chasing");
                    runningFromCat = new RunningFromCatInfo(cat, rc.getRoundNum(), chasingCat.prevMode);
                    runningFromCat.catTurningStartRound = chasingCat.catTurningStartRound;
                    chasingCat = null;
                } else {
                    Util.addToIndicatorString("Completely new cat");
                    Mode prevMode = (brat.mode == Mode.CHASING_CAT) ? chasingCat.prevMode : (brat.mode == Mode.RUN_AWAY_FROM_CAT) ? runningFromCat.prevMode : brat.mode;
                    runningFromCat = new RunningFromCatInfo(cat, rc.getRoundNum(), prevMode);
                }
                brat.mode = Mode.RUN_AWAY_FROM_CAT;
            }
        }

        Util.logBytecode("After first loop");

        if(brat.mode != Mode.CHASING_CAT) {
            for(RobotInfo cat : nearbyCats){
                if(cat == null) {
                    break;
                }
                MapLocation[] catSquare = getCatSquare(cat.getLocation());
                for(MapLocation loc : catSquare) {
                    MapLocation behindLoc = loc.subtract(cat.getDirection());
                    if(rc.canSenseLocation(behindLoc)) {
                        RobotInfo info = rc.senseRobotAtLocation(behindLoc);
                        if(info != null && info.getType() == UnitType.BABY_RAT && info.getTeam() == rc.getTeam()) {
                            Util.addToIndicatorString("Bros got it covered: " + info.getID() + "! Ignoring cat");
                            addCatToIgnoreList(cat.getID());
                        }
                    }
                }
            }
        }

        Util.logBytecode("After check chasing");

        if(brat.mode == Mode.RUN_AWAY_FROM_CAT) {
            if(rc.canSenseRobot(runningFromCat.catInfo.getID())) {
                RobotInfo info = rc.senseRobot(runningFromCat.catInfo.getID());
                if(!catCanSeeMeInOneTurn(rc.getLocation(), info.getLocation(), info.getDirection(), info.getChirality()) && shouldChaseCat(info)) {
                    if(shouldIgnoreCat(runningFromCat.catInfo.getID())) {
                        Util.addToIndicatorString("Safe now, ignoring cat");
                        brat.mode = runningFromCat.prevMode;
                        runningFromCat = null;
                    } else {
                        Util.addToIndicatorString("Safe now, gonna chase");
                        chasingCat = new ChasingCatInfo(info, rc.getRoundNum(), runningFromCat.prevMode);
                        chasingCat.catTurningStartRound = runningFromCat.catTurningStartRound;
                        lastCatChasedId = chasingCat.catInfo.getID();
                        runningFromCat = null;
                        brat.mode = Mode.CHASING_CAT;
                    }
                }
            }
        }

        Util.logBytecode("After check running");

        // Chase cats logic.
        if(brat.mode == Mode.EXPLORING || brat.mode == Mode.MINING || brat.mode == Mode.CHASING_CAT) {
            for(RobotInfo cat : nearbyCats) {
                if(cat == null) {
                    break;
                }
                if(shouldIgnoreCat(cat.getID())) {
                    Util.addToIndicatorString("Ignoring!");
                    continue;
                }
                if(!catCanSeeMeInOneTurn(rc.getLocation(), cat.getLocation(), cat.getDirection(), cat.getChirality())) {
                    Util.addToIndicatorString("Chasing cat!");
                    if(brat.mode == Mode.CHASING_CAT) {
                        if(cat.getID() != chasingCat.catInfo.getID()) {
                            chasingCat.catTurningStartRound = -1;
                            chasingCat.catCircleComplete = false;
                        }
                        chasingCat.catInfo = cat;
                        chasingCat.lastSeen = rc.getRoundNum();
                    } else {
                        chasingCat = new ChasingCatInfo(cat, rc.getRoundNum(), brat.mode);
                        brat.mode = Mode.CHASING_CAT;
                    }
                    lastCatChasedId = cat.getID();
                }
            }
        }

        Util.logBytecode("After chasing loop");

        for(RobotInfo cat : nearbyCats) {
            if(cat == null) {
                break;
            }
            int bestIdx = 0;
            int lowestVal = Integer.MIN_VALUE;
            for(int i = 0; i < knownCats.length; i++) {
                if(knownCats[i] != null && knownCats[i].getID() == cat.getID()) {
                    bestIdx = i;
                    break;
                }
                if(knownCatsLastRound[i] < lowestVal) {
                    bestIdx = i;
                    lowestVal = knownCatsLastRound[i];
                }
            }

            knownCats[bestIdx] = cat;
            knownCatsLastRound[bestIdx] = rc.getRoundNum();
        }

        Util.logBytecode("After direction loop");

        Direction[] defaultDisallowedDirections = new Direction[8];
        int numDisallowed = 0;
        for(Direction dir : Direction.allDirections()) {
            if(dir == Direction.CENTER) {
                continue;
            }
            for(int i = 0; i < knownCats.length; i++) {
                if(knownCats[i] == null || knownCatsLastRound[i] < rc.getRoundNum() - 10) {
                    break;
                }
                MapLocation catPredLoc = getPredictedCatLocation(knownCats[i], knownCatsLastRound[i]);
                if(catHitsMeNextTurn(rc.getLocation().add(dir), catPredLoc, knownCats[i].getDirection())) {
                    defaultDisallowedDirections[numDisallowed] = dir;
                    numDisallowed++;                    
                }
            }
        }

        Direction[] finalDisallowed = new Direction[numDisallowed];
        for(int i = 0; i < numDisallowed; i++) {
            finalDisallowed[i] = defaultDisallowedDirections[i];
        }
        brat.nav.defaultDisallowedDirections = finalDisallowed;

        Util.logBytecode("End");
    }

    // If directly in cat's path, need to move out asap.
    // In general try to navigate to a safe square.
    public void runAwayFromCat() throws GameActionException{
        Util.addToIndicatorString("running!");     
        if(runningFromCat == null){
            Util.logError("How is this even here?? RAC");
            brat.mode = Mode.EXPLORING;
            return;
        }

        if(rc.getRoundNum() > runningFromCat.lastSeen + Constants.TIME_RUNNING_AWAY_FROM_CATS) {
            Util.addToIndicatorString("lowkey its chill now");
            brat.mode = runningFromCat.prevMode;
            runningFromCat = null;
            return;
        }

        if(runningFromCat.catTurningStartRound != -1 && rc.getRoundNum() > runningFromCat.catTurningStartRound + Constants.CAT_TURNING_NUM_ROUNDS) {
            runningFromCat.catTurningStartRound = -1;
        }

        // If cat is turning, just move away normally.
        // Otherwise its moving forwards, so try to move to a safe square.
        MapLocation catPredLocation = getPredictedCatLocation(runningFromCat.catInfo, runningFromCat.lastSeen);
        // if(runningFromCat.catTurningStartRound == -1 && runningFromCat.catInfo.direction != Direction.CENTER) {
        if(false) {
            // Get behind cat.
            MapLocation targetLoc = null;
            int bestDist = Integer.MAX_VALUE;
            MapLocation[] catSquare = getCatSquare(catPredLocation);
            for(MapLocation loc : catSquare) {
                MapLocation candidateLoc = loc.subtract(runningFromCat.catInfo.direction);
                if(catHitsMeNextTurn(candidateLoc, catPredLocation, runningFromCat.catInfo.direction)) {
                    continue;
                }

                int dist = rc.getLocation().distanceSquaredTo(candidateLoc);
                if(dist < bestDist) {
                    targetLoc = candidateLoc;
                    bestDist = dist;
                }
            }

            Util.addToIndicatorString("Going behind " + targetLoc);
            if(targetLoc == null) {
                Util.logError("No safe behind location found?? RAC");
                return;
            }
            runFromCatSafe(targetLoc, catPredLocation, runningFromCat.catInfo.direction, false);
            if(rc.canTurn()) {
                rc.turn(rc.getLocation().directionTo(catPredLocation));
            }
        } else {
            // Run away from cat if its in attack mode.
            Direction oppositeDir = catPredLocation.directionTo(rc.getLocation());
            MapLocation targetLoc = rc.getLocation().translate(oppositeDir.dx * 5, oppositeDir.dy * 5);
            Util.addToIndicatorString("Running to " + targetLoc);
            runFromCatSafe(targetLoc, catPredLocation, runningFromCat.catInfo.direction, true);
        }
    }

    // TODO: Picking up traps for cats that have since died.

    public void chaseCat() throws GameActionException {
        Util.addToIndicatorString("chasing!");
        if(chasingCat == null) {
            Util.logError("How is this even here?? CAC");
            brat.mode = Mode.EXPLORING;
        } 
        else if(chasingCat.catTurningStartRound != -1 || rc.getRoundNum() <= chasingCat.lastSeen + Constants.TIME_CHASING_CATS_WITHOUT_SEEING) { 
            chasingCat.catCircleComplete = false;

            // If we are chasing a cat that is not turning but we lost sight of it, predict its location and go there safely.
            Util.addToIndicatorString("A");
            if(chasingCat.catTurningStartRound == -1 && !rc.canSenseRobot(chasingCat.catInfo.getID())) {
                MapLocation catPredLocation = getPredictedCatLocation(chasingCat.catInfo, chasingCat.lastSeen);
                Util.addToIndicatorString("Cat pred loc: " + catPredLocation + ", " + chasingCat.catInfo.direction);
                goToSafeChasing(catPredLocation, catPredLocation, chasingCat.catInfo.direction, chasingCat.catInfo.chirality);
            }

            Util.addToIndicatorString("B");
            // Check if the cat has completed its circle (8 turns).
            boolean catCircleComplete = false;
            if(chasingCat.catTurningStartRound != -1 && rc.getRoundNum() - chasingCat.catTurningStartRound >= Constants.CAT_TURNING_NUM_ROUNDS) {
                catCircleComplete = true;
                chasingCat.catTurningStartRound = -1;
            }

            Util.addToIndicatorString("C");
            Util.addToIndicatorString(catCircleComplete + ", " + chasingCat.catTurningStartRound + ", " + rc.getRoundNum());
            // Move away once the cat has completed its circle.
            if(catCircleComplete) {
                chasingCat.catCircleComplete = true;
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
                // If we're right next to the cat, try circling it normally.
                Direction catDirectionPrediction = chasingCat.catInfo.direction;
                for(int i = chasingCat.catTurningStartRound; i < rc.getRoundNum(); i += 1) {
                    catDirectionPrediction = (chasingCat.catInfo.chirality == 0) ? catDirectionPrediction.rotateRight() : catDirectionPrediction.rotateLeft();
                }
                Util.addToIndicatorString("Cat is turning, predicted " + catDirectionPrediction);
                if(isCloseEnoughToAttackCat(chasingCat.catInfo.getLocation())) {
                    Util.addToIndicatorString("Circling");
                    circleCat(chasingCat.catInfo.getLocation(), catDirectionPrediction, chasingCat.catInfo.chirality);
                } else {
                    // Otherwise try circling it, but safely ig idk.
                    Util.addToIndicatorString("Circling safely?");
                    MapLocation optimalRelLoc = (chasingCat.catInfo.chirality == 0) ? optimalRelLocsChirality0[chasingCat.catInfo.direction.ordinal()] : optimalRelLocsChirality1[chasingCat.catInfo.direction.ordinal()];
                    goToSafeChasing(chasingCat.catInfo.getLocation().translate(optimalRelLoc.x, optimalRelLoc.y), chasingCat.catInfo.getLocation(), catDirectionPrediction, chasingCat.catInfo.chirality);
                }
            } else {
                // Try attacking the cat
                MapLocation catPredLocation = getPredictedCatLocation(chasingCat.catInfo, chasingCat.lastSeen);
                Util.addToIndicatorString("D");
                if(!tryAttackingCat(chasingCat.catInfo.getLocation())) {
                    // If not close enough to attack the cat, move towards predicted location safely.
                    if(!isCloseEnoughToAttackCat(catPredLocation)) {
                        goToSafeChasing(catPredLocation, catPredLocation, chasingCat.catInfo.direction, chasingCat.catInfo.chirality);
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
            if(dir == Direction.CENTER) {
                continue;
            }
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
    public void runFromCatSafe(MapLocation target, MapLocation catPredLocation, Direction catDir, boolean allowTurning) throws GameActionException {
        Direction[] disallowed = new Direction[8];
        int numDisallowed = 0;
        
        for(Direction dir : Direction.allDirections()) {
            if(dir == Direction.CENTER) {
                continue;
            }
            if(catHitsMeNextTurn(rc.getLocation().add(dir), catPredLocation, catDir)) {
                disallowed[numDisallowed] = dir;
                numDisallowed++;
            }
        }

        Direction[] finalDisallowed = new Direction[numDisallowed];
        for(int i = 0; i < numDisallowed; i++) {
            finalDisallowed[i] = disallowed[i];
        }

        brat.nav.allowTurning = allowTurning;
        brat.nav.goTo(target, NavigationMode.BUGNAV, finalDisallowed);
        brat.nav.allowTurning = true;
    }


    // NOTE: Assumes that ur currently already safe from the cat. If not, this may just result in freezing behavior!
    // When chasing the cat, we're behind it, so we're realistically only worried about getting seen once it starts turning.
    public void goToSafeChasing(MapLocation target, MapLocation catPredLocation, Direction catDir, int catChirality) throws GameActionException {
        Direction[] disallowed = new Direction[8];
        int numDisallowed = 0;
        for(Direction dir : Direction.allDirections()) {
            if(dir == Direction.CENTER) {
                continue;
            }
            if(catCanSeeMeInOneTurn(rc.getLocation().add(dir), catPredLocation, catDir, catChirality)) {
                Util.addToIndicatorString("DIS: " + dir + ", " + rc.getLocation().add(dir));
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

    public boolean catCanSeeMeInOneTurn(MapLocation myLoc, MapLocation catLoc, Direction catDir, int chirality) {
        // Copied from engine code.
        // if (this.chirality == 0)
        //     this.controller.turn(this.dir.rotateRight());
        // else
        //     this.controller.turn(this.dir.rotateLeft());
        Direction[] testDirs = {
            catDir,
            (chirality == 0) ? catDir.rotateRight() : catDir.rotateLeft(),
        };

        for(Direction dir : testDirs) {
            if(catLoc.isWithinDistanceSquared(myLoc, UnitType.CAT.visionConeRadiusSquared, dir,
            UnitType.CAT.visionConeAngle, true)) {
                return true;
            }
        }

        return false;
    }

    public MapLocation[] getCatSquare(MapLocation catLoc) {
        return new MapLocation[] {
            catLoc,
            catLoc.add(Direction.NORTH),
            catLoc.add(Direction.EAST),
            catLoc.add(Direction.NORTHEAST)
        };        
    }

    public boolean catHitsMeNextTurn(MapLocation myLoc, MapLocation catLoc, Direction catDir) {
        // Copied from engine code.
        MapLocation[] currentCatLocs = getCatSquare(catLoc);

        for(MapLocation loc : currentCatLocs) {
            if(loc.equals(myLoc) || loc.add(catDir).equals(myLoc) || loc.add(catDir).add(catDir).equals(myLoc)) {
                return true;
            }
        }

        return false;
    }

    public boolean shouldIgnoreCat(int catID) {
        if(catID == lastCatChasedId) {
            return false;
        }
        for(int i = 0; i < catIDsToIgnore.length; i++) {
            if(catIDsToIgnore[i] == catID && rc.getRoundNum() <= roundsToIgnoreCatID[i]) {
                return true;
            }
        }
        return false;
    }

    public void addCatToIgnoreList(int catID) {
        int bestIdx = 0;
        int lowestVal = Integer.MAX_VALUE;
        for(int i = 0; i < catIDsToIgnore.length; i++) {
            if(catIDsToIgnore[i] == catID) {
                bestIdx = i;
                break;
            }
            if(roundsToIgnoreCatID[i] < lowestVal) {
                lowestVal = roundsToIgnoreCatID[i];
                bestIdx = i;
            }
        }

        catIDsToIgnore[bestIdx] = catID;
        roundsToIgnoreCatID[bestIdx] = rc.getRoundNum() + Constants.TIME_TO_IGNORE_CATS;
    }

    // Trapping logic
    public boolean isCatProbablyStillAlive(int id) {
        for(int i = 0; i < knownCats.length; i++) {
            if(knownCats[i] != null && knownCats[i].getID() == id) {
                return rc.getRoundNum() <= (knownCatsLastRound[i] + Constants.NUM_ROUNDS_UNTIL_CAT_CONSIDERED_DEAD);
            }
        }
        return false;
    }

    public void placeCatTrap() throws GameActionException {
        for(Direction dir : Direction.values()) {
            MapLocation adjLoc = brat.myLoc.add(dir);
            if(!rc.canPlaceCatTrap(adjLoc)) continue;
            int adjIdx = Util.getMapLocationAsInt(adjLoc);
            LocalMapInfo localMapInfo = brat.localMapInfos.getLocalMapInfo(adjIdx);
            if(localMapInfo == null) continue;
            if(localMapInfo.catLoc == -1) continue;
            if(!isCatProbablyStillAlive(localMapInfo.catLoc)) continue;
            rc.placeCatTrap(adjLoc);
            return;
        }
    }

    public void pickUpStaleCatTrap() throws GameActionException {
        if(!rc.isCooperation()) {
            return;
        }
        for(Direction dir : Direction.values()) {
            MapLocation adjLoc = brat.myLoc.add(dir);
            if(!rc.onTheMap(adjLoc)) continue;
            if(!rc.canRemoveCatTrap(adjLoc)) continue;
            if(!rc.canSenseLocation(adjLoc)) continue;
            int adjIdx = Util.getMapLocationAsInt(adjLoc);
            LocalMapInfo localMapInfo = brat.localMapInfos.getLocalMapInfo(adjIdx);
            if(localMapInfo == null) continue;
            if(localMapInfo.catTrapPlacedRound == -1) continue;
            Util.log("Considering picking up cat trap at " + adjLoc + " placed at round " + localMapInfo.catTrapPlacedRound);
            if(rc.getRoundNum() - localMapInfo.catTrapPlacedRound > Constants.CAT_TRAP_STALE_NUM_ROUNDS) {
                rc.removeCatTrap(adjLoc);
            }
        }
    }

}
