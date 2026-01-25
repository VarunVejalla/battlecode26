from unittest import case


def generate_cardinal_locations(min_x, max_x, min_y, max_y):
    locations = []
    for dx in range(min_x, max_x + 1):
        for dy in range(min_y, max_y + 1):
            locations.append((dx, dy))
    return locations


def generate_diamond_locations(center, radius):
    locations = []
    for x in range(-radius, radius + 1):
        for y in range(-radius, radius + 1):
            if abs(x) + abs(y) <= radius:
                locations.append((center[0] + x, center[1] + y))
    return locations


# Cardinal
north_locs = generate_cardinal_locations(-3, 3, 0, 4)
south_locs = generate_cardinal_locations(-3, 3, -4, 0)
east_locs = generate_cardinal_locations(0, 4, -3, 3)
west_locs = generate_cardinal_locations(-4, 0, -3, 3)

# Noncardinal
northwest_locs = list({
    *generate_diamond_locations((-2, 0), 2),
    *generate_diamond_locations((0, 2), 2),
    (-4, 1), (-4, 2), (-3, 2), (-3, 3), (-2, 3), (-2, 4), (-1, 4)
})
northeast_locs = [(-x, y) for (x, y) in northwest_locs]
southwest_locs = [(x, -y) for (x, y) in northwest_locs]
southeast_locs = [(-x, -y) for (x, y) in northwest_locs]

locs = [north_locs, south_locs, east_locs, west_locs, northeast_locs, northwest_locs, southeast_locs, southwest_locs]
names = ["North", "South", "East", "West", "Northeast", "Northwest", "Southeast", "Southwest"]

f = open(f"outputs/floodfill.txt", "w+")

f.write("""package avoiding_standoff;

import battlecode.common.*;

public class Floodfill {

    static Brat brat;
    static RobotController rc;
""")

mapping_strings = []
nbr_methods = []
valid_methods = []

for loc_list, name in zip(locs, names):
    nbr_lookup = {}
    for loc in loc_list:
        nbrs = []
        for loc2 in loc_list:
            if abs(loc2[0] - loc[0]) <= 1 and abs(loc2[1] - loc[1]) <= 1 and loc2 != loc:
                nbrs.append(loc2)
        nbr_lookup[loc] = nbrs
    
    locs_sorted = sorted(loc_list)
    zero_zero = locs_sorted.index((0, 0))
    locs_sorted[zero_zero], locs_sorted[0] = locs_sorted[0], locs_sorted[zero_zero]
    loc_to_index = {loc: idx for idx, loc in enumerate(locs_sorted)}

    nbr_string = """
    public static int[] getFloodfillNeighbors{name}(int idx) {{
        switch(idx) {{""".format(name=name)

    for idx, loc in enumerate(locs_sorted):
        temp_nbr_lookup = nbr_lookup[loc].copy()
        ret_string = ', '.join([str(loc_to_index[nbr]) for nbr in temp_nbr_lookup])
        nbr_string += """            
            case {idx}: return new int[] {{{ret_string}}};""".format(idx=idx, ret_string=ret_string)

    nbr_string += """
            default: return new int[] {};  
        }
    }
    """

    # relative_locs_string = "    public static final MapLocation[] relativeLocs{name} = {{".format(name=name) + ", ".join(["new MapLocation({x}, {y})".format(x=loc[0], y=loc[1]) for loc in locs_sorted]) + "};\n"
    relative_locs_string = """    public static int relativeLoc{name}(int dx, int dy) {{
        switch(dx) {{
""".format(name=name)

    locs_with_idx = [ (loc, idx) for idx, loc in enumerate(locs_sorted) ]
    locs_with_idx.sort()
    prev_x = None
    for loc, idx in locs_with_idx:
        if loc[0] != prev_x:
            if prev_x is not None:
                relative_locs_string += "                   default: return -1;\n               }\n\n"
            prev_x = loc[0]
            relative_locs_string += "            case {x}: \n                switch(dy) {{\n".format(x=loc[0])
        relative_locs_string += "                    case {y}: return {idx};\n".format(y=loc[1], idx=idx)

    relative_locs_string += """                    default: return -1;
                }
            default: return -1;
        }
    }

"""

    size = len(locs_sorted)
    valid_string = """
    public static boolean[] getFloodfillValid{name}() {{
        LocalMapInfo info;
        MapLocation loc;
        boolean[] valid = new boolean[{size}];
""".format(name=name, size=size)

    for idx, loc in enumerate(locs_sorted):
        ret_string = ', '.join([str(loc_to_index[nbr]) for nbr in nbr_lookup[loc]])
        valid_string += """
        loc = brat.myLoc.translate({loc[0]}, {loc[1]});            
        if(rc.onTheMap(loc)) {{
            valid[{idx}] = (Passable.passableCache[loc.x % 60] & Unrolled.idxMask[loc.y]) != 0;
        }}
""".format(loc=loc, idx=idx)


            # info = brat.localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            # valid[{idx}] = info != null && info.mapInfo != null && info.mapInfo.isPassable();

    valid_string += """
        return valid;
    }
    """
    
    mapping_strings.append(relative_locs_string)
    nbr_methods.append(nbr_string)
    valid_methods.append(valid_string)


rel_loc_helper = """    public static int getRelativeLoc(Direction dir, int dx, int dy) {
        switch(dir) {
"""
nbr_helper = """    public static int[] getFloodfillNeighbors(Direction dir, int idx) {
        switch(dir) {
"""
valid_helper = """    public static boolean[] getFloodfillValid(Direction dir) {
        switch(dir) {
"""

for name in names:
    rel_loc_helper += "            case {caps}: return relativeLoc{name}(dx, dy);\n".format(caps=name.upper(), name=name)
    nbr_helper += "            case {caps}: return getFloodfillNeighbors{name}(idx);\n".format(caps=name.upper(), name=name)
    valid_helper += "            case {caps}: return getFloodfillValid{name}();\n".format(caps=name.upper(), name=name)

rel_loc_helper += """           default: return -1;
        }
    }
"""

nbr_helper += """           default: return new int[] {};
        }
    }
"""

valid_helper += """           default: return new boolean[] {};
        }
    }
"""

for mapping_string in mapping_strings:
    f.write(mapping_string)

f.write("\n")

f.write(rel_loc_helper)

f.write("\n")

f.write(nbr_helper)

f.write("\n")

for nbr_string in nbr_methods:
    f.write(nbr_string)

f.write("\n")

f.write(valid_helper)

f.write("\n")

for valid_string in valid_methods:
    f.write(valid_string)

f.write("}\n")

f.close()


ifstatement = ""

numtabs = 0
for i in range(8):
    ifstatement += """
            if(nbrs.length <= {i1}) {{
                if(!visited[nbrs[{i}]]) {{
                    queueArray[addIdx++] = nbrs[{i}] + 1;
                    parent[nbrs[{i}]] = idx;
                    visited[nbrs[{i}]] = true;
                }}
""".format(i=i, i1=i+1)

for i in range(8):
    ifstatement += "            }\n"

with open("outputs/floodfill_unrolled.txt", "w+") as f:
    f.write(ifstatement)

# import matplotlib.pyplot as plt

# markers = ["o", "s", "^", "v", "D", "P", "X", "*"]

# # Plot
# for name, loc_list, marker in zip(names, locs, markers):
#     xs = [x for x, y in loc_list]
#     ys = [y for x, y in loc_list]
#     plt.figure()
#     plt.scatter(xs, ys, marker=marker, label=name)

#     plt.axhline(0)
#     plt.axvline(0)
#     plt.gca().set_aspect("equal", adjustable="box")
#     plt.grid(True)
#     plt.legend()
#     plt.xlabel("x")
#     plt.ylabel("y")
#     plt.title("Directional Location Masks")

# plt.show()
