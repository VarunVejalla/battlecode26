package merged_cat_balance_old;

import battlecode.common.*;

public class KeyInfoHandler {

    Brat brat;
    InfoLinkedList newImportantInfo;
    int closestToKratWhileReturning = Integer.MAX_VALUE;

    public KeyInfoHandler(Brat brat) {
        this.brat = brat;
        newImportantInfo = new InfoLinkedList();
    }

    void addNewInvalidSymmetryInfo(int symmetryIdx) {
        Info info = Info.createInvalidSymmetryInfo(symmetryIdx);
        newImportantInfo.add(info);
    }

    void addNewCheeseMine(int sectorId) {
        Info info = Info.createSectorIdInfo(sectorId);
        newImportantInfo.add(info);
    }

    // If we're within squeaking distance to krat, include info that was previously considered ignored.
    public boolean hasNewImportantInfo(MapLocation kratLocation) throws GameActionException {
        boolean withinSqueakingDistToKrat = brat.rc.getLocation().distanceSquaredTo(kratLocation) <= GameConstants.SQUEAK_RADIUS_SQUARED;
        return getNewImportantInfo(false, withinSqueakingDistToKrat) != null;
    }

    public boolean checkInfoGloballyUpdated(Info info) throws GameActionException {
        if(info.sectorId != -1 && brat.sectorStatusesGloballyUpdated[info.sectorId]) {
            Util.addToIndicatorString("Sector info alr logged " + info.sectorId);
            return true;
        } else if(info.invalidSymmetryIdx != -1 && !brat.sharedComms.getSymmetryPossible(info.invalidSymmetryIdx)) {
            Util.addToIndicatorString("Symmetry info alr logged " + info.invalidSymmetryIdx);
            return true;
        }
        return false;
    }

    public Info getNewImportantInfo(boolean delete, boolean includeIgnored) throws GameActionException {
        int size = newImportantInfo.size();
        for(int i = 0; i < size; i++) {
            Info info = newImportantInfo.peek();

            // Check if sector has already been globally updated.
            if(checkInfoGloballyUpdated(info)) {
                newImportantInfo.pop_front();
                continue;
            }

            // Check if sector should be skipped for now.
            if(!includeIgnored && brat.rc.getRoundNum() <= info.roundsToIgnoreUntil) {
                // Util.addToIndicatorString("Ignoring info " + info.sectorId + ", " + info.invalidSymmetryIdx + " until round " + info.roundsToIgnoreUntil);
                newImportantInfo.pop_front();
                newImportantInfo.add(info);
                continue;
            }

            if(delete) {
                // Util.addToIndicatorString("Deleting info during return: " + info.sectorId + ", " + info.invalidSymmetryIdx + ", " + info.roundsToIgnoreUntil);
                newImportantInfo.pop_front();
            }

            return info;
        }
        return null;
    }

    public Info getCurrentCorrespondingInfo(Info messageInfo) {
        int infoSize = newImportantInfo.size();
        for(int i = 0; i < infoSize; i++) {
            Info info = newImportantInfo.pop_front();
            newImportantInfo.add(info);
            if(messageInfo.sectorId != -1 && info.sectorId == messageInfo.sectorId) {
                return info;
            } else if(messageInfo.invalidSymmetryIdx != -1 && info.invalidSymmetryIdx == messageInfo.invalidSymmetryIdx) {
                return info;
            }
        }
        return null;
    }

    public void checkForNewInfo() throws GameActionException {
        Message[] incomingSqueaks = brat.rc.readSqueaks(brat.rc.getRoundNum() - 1);
        Util.addToIndicatorString("Number of incoming squeaks: " + incomingSqueaks.length);
        for (Message msg : incomingSqueaks) {
            int message = msg.getBytes();
            Util.addToIndicatorString("ID: " + msg.getSenderID());
            // Util.log("Msg: " + msg);
            if(!brat.squeakingComms.verifyMessage(message)) {
                Util.log("INVALID MESSAGE??");
                continue;
            }
            message = brat.squeakingComms.removeSqueakCode(message);
            switch(brat.squeakingComms.getSqueakType(message)) {
                case SqueakingComms.RETURNING_WITH_SYMMETRY_INFO_MESSAGE_TYPE:
                case SqueakingComms.RETURNING_WITH_CHEESE_MINE_INFO_MESSAGE_TYPE:
                    int minDistToKrat;
                    Info messageInfo;
                    Util.log("Incoming message: " + message);
                    if(brat.squeakingComms.getSqueakType(message) == SqueakingComms.RETURNING_WITH_SYMMETRY_INFO_MESSAGE_TYPE) {
                        int symmetryIdx = brat.squeakingComms.extractMessage(message, SqueakingComms.MESSAGE_TYPE_NUM_BITS, 2);
                        brat.possibleSymmetries[symmetryIdx] = null; // Mark symmetry as invalid immediately
                        minDistToKrat = brat.squeakingComms.extractMessage(message, SqueakingComms.MESSAGE_TYPE_NUM_BITS + 2, SqueakingComms.RETURNING_WITH_INFO_CLOSEST_DIST_TO_KRAT_NUM_BITS);
                        messageInfo = Info.createInvalidSymmetryInfo(symmetryIdx);
                    } else {
                        int sectorId = brat.squeakingComms.extractMessage(message, SqueakingComms.MESSAGE_TYPE_NUM_BITS, SqueakingComms.SECTOR_ID_NUM_BITS);
                        int locIdx = brat.squeakingComms.extractMessage(message, SqueakingComms.MESSAGE_TYPE_NUM_BITS + SqueakingComms.SECTOR_ID_NUM_BITS, SqueakingComms.SECTOR_LOC_IDX_NUM_BITS);
                        messageInfo = Info.createSectorIdInfo(sectorId);
                        minDistToKrat = brat.squeakingComms.extractMessage(message, SqueakingComms.MESSAGE_TYPE_NUM_BITS + SqueakingComms.SECTOR_ID_NUM_BITS + SqueakingComms.SECTOR_LOC_IDX_NUM_BITS, SqueakingComms.RETURNING_WITH_INFO_CLOSEST_DIST_TO_KRAT_NUM_BITS);
                        Util.markSectorCheeseMine(sectorId, locIdx);
                    }

                    if(checkInfoGloballyUpdated(messageInfo)) {
                        Util.addToIndicatorString("Stale info: " + messageInfo.sectorId + ", " + messageInfo.invalidSymmetryIdx + ", " + minDistToKrat);
                        break;
                    }

                    // Yo we got some new info, add that shit.
                    Info currentCorrespondingInfo = getCurrentCorrespondingInfo(messageInfo);
                    if(currentCorrespondingInfo == null) {
                        currentCorrespondingInfo = messageInfo;
                        newImportantInfo.add(messageInfo);
                        Util.addToIndicatorString("Message info is new: " + messageInfo.sectorId + ", " + messageInfo.invalidSymmetryIdx + ", " + minDistToKrat);
                        // continue;
                    }

                    // Other guy is closer, ignore this message for the next X number of rounds to avoid returning too often.
                    // int currDistToKrat = Util.minMovesToReach(brat.rc.getLocation(), brat.findNearestKrat(null));
                    int currDistToKrat = closestToKratWhileReturning;
                    if(minDistToKrat < Math.min(closestToKratWhileReturning, currDistToKrat)) {
                        currentCorrespondingInfo.lastRoundSqueaked = brat.rc.getRoundNum();
                        currentCorrespondingInfo.roundsToIgnoreUntil = brat.rc.getRoundNum() + 100;
                        // Util.addToIndicatorString("Ignoring " + currentCorrespondingInfo.sectorId + ", " + currentCorrespondingInfo.invalidSymmetryIdx + " until " + currentCorrespondingInfo.roundsToIgnoreUntil + ", " + minDistToKrat + " vs " + closestToKratWhileReturning + ", " + currDistToKrat);
                    } else {
                        // Util.addToIndicatorString("Not ignoring " + currentCorrespondingInfo.sectorId + ", " + currentCorrespondingInfo.invalidSymmetryIdx + ", " + minDistToKrat + " vs " + closestToKratWhileReturning + ", " + currDistToKrat);
                        closestToKratWhileReturning = Math.min(closestToKratWhileReturning, currDistToKrat);
                    }
                    break;
            }
        }
    }

    public void squeakNewInfoToKing() throws GameActionException {
        Info newInfo = getNewImportantInfo(true, true);
        if(newInfo == null) {
            return;
        }

        if(newInfo.invalidSymmetryIdx != -1) {
            brat.squeakingComms.sendSymmetryInfo(brat.possibleSymmetries);
            Util.addToIndicatorString("Sent sym info");
        } else {
            int locIdx = Util.getSectorCheeseMineIdx(newInfo.sectorId);
            brat.squeakingComms.sendCheeseMineLoc(newInfo.sectorId, locIdx);
            Util.addToIndicatorString("Sent mine info");
        }
    }

    public void squeakLeastRecentlySqueakedInfo() throws GameActionException {
        Info leastRecentlySqueaked = null;
        int infoSize = newImportantInfo.size();
        for(int i = 0; i < infoSize; i++) {
            Info info = newImportantInfo.pop_front();
            if(checkInfoGloballyUpdated(info)) {
                continue;
            }
            newImportantInfo.add(info);
            if(brat.rc.getRoundNum() >= info.roundsToIgnoreUntil && (leastRecentlySqueaked == null || info.lastRoundSqueaked < leastRecentlySqueaked.lastRoundSqueaked)) {
                leastRecentlySqueaked = info;
            }
        }

        if(leastRecentlySqueaked == null) {
            return;
        }

        if(leastRecentlySqueaked.invalidSymmetryIdx != -1) {
            brat.squeakingComms.sendReturningWithSymmetryInfo(leastRecentlySqueaked.invalidSymmetryIdx, closestToKratWhileReturning);
        } else {
            int locIdx = Util.getSectorCheeseMineIdx(leastRecentlySqueaked.sectorId);
            brat.squeakingComms.sendReturningWithCheeseMineInfo(leastRecentlySqueaked.sectorId, locIdx, closestToKratWhileReturning);
        }
        leastRecentlySqueaked.lastRoundSqueaked = brat.rc.getRoundNum();
    }

}
