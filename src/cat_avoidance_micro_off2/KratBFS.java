package cat_avoidance_micro_off2;

import battlecode.common.*;

/**
 * Lightweight navigation for Rat Kings (3x3 footprint).
 * Goals:
 *  - Use rc.canMove(dir) as the authoritative "hard passable" check for 3x3.
 *  - If blocked ONLY by friendlies, prefer waiting (do not detour into danger).
 *  - If blocked by dirt, be willing to remove dirt on the 5x5 ring in that direction.
 *  - No turning logic (kings have 360 vision and do not turn).
 */
public class KratBFS {
    
}
