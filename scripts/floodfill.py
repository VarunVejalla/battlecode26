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
    public int[] getFloodfillNeighbors{name}(int idx) {{
        switch(idx) {{""".format(name=name)

    for idx, loc in enumerate(locs_sorted):
        ret_string = ', '.join([str(loc_to_index[nbr]) for nbr in nbr_lookup[loc]])
        nbr_string += """            
            case {idx}: return new int[] {{{ret_string}}};""".format(idx=idx, ret_string=ret_string)

    nbr_string += """
            default: return new int[] {};  
        }
    }
    """

    size = len(locs_sorted)
    valid_string = """
    public boolean[] getFloodfillValid{name}() {{
        LocalMapInfo info;
        MapLocation loc;
        boolean[] valid = new boolean[{size}];
""".format(name=name, size=size)

    for idx, loc in enumerate(locs_sorted):
        ret_string = ', '.join([str(loc_to_index[nbr]) for nbr in nbr_lookup[loc]])
        valid_string += """
        loc = brat.myLoc.translate({loc[0]}, {loc[1]});            
        if(rc.onTheMap(loc)) {{
            info = localMapInfos.getLocalMapInfo(Util.getMapLocationAsInt(loc));
            valid[{idx}] = info != null && info.mapInfo != null && info.mapInfo.isPassable();
        }}
""".format(loc=loc, idx=idx)

    valid_string += """
        return valid;
    }
    """

    f.write(nbr_string)
    f.write("\n\n")
    f.write(valid_string)
    f.write("\n\n")

f.close()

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
