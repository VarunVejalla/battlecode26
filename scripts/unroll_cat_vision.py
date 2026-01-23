# Cardinal directions

north_bases = [(0, 1), (1, 1)]
south_bases = [(0, 0), (1, 0)]
west_bases = [(0, 0), (0, 1)]
east_bases = [(1, 0), (1, 1)]
widths = [4, 4, 3, 2]

dir_infos = [
    (north_bases, "North", (1, 0), (0, 1)),
    (south_bases, "South", (1, 0), (0, -1)),
    (west_bases, "West", (0, 1), (-1, 0)),
    (east_bases, "East", (0, 1), (1, 0))
]

visions = []
for bases, dir_name, (w_dx_sign, w_dy_sign), (h_dx_sign, h_dy_sign) in dir_infos:
    vision = """
    public static final MapLocation[] relativeCatLocsDIR_NAME = {
""".replace("DIR_NAME", dir_name)

    all_locs = set()
    for base_x, base_y in bases:
        for h, w in enumerate(widths):
            x = base_x + h * h_dx_sign
            y = base_y + h * h_dy_sign
            print(x, y)
            for d in range(w):
                all_locs.add((x + d * w_dx_sign, y + d * w_dy_sign))
                all_locs.add((x + d * -w_dx_sign, y + d * -w_dy_sign))
    
    sorted_locs = sorted(list(all_locs))
    for loc in sorted_locs:
        vision += f"        new MapLocation({loc[0]}, {loc[1]}),\n"
    vision += "    };\n"
    visions.append(vision)


# Non-cardinal directions




with open("outputs/catVisions.txt", "w+") as f:
    f.write("\n".join(visions))
