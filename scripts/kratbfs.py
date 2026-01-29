for i in range()

locations = []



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


