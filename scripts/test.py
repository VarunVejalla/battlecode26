# scripts/gen_chicken2.py

# string = "ringOpen[V1] = rc.canSenseLocation(myLoc.translate(V2, V3)) && rc.senseMapInfo(myLoc.translate(V2, V3)).isPassable();\n"

# full = ""
# i = 0
# for dx in range(-3, 4):
#     for dy in range(-3, 4):
#         full += string.replace("V1", str(i)).replace("V2", str(dx)).replace("V3", str(dy))
#         i += 1

mapping = {}
i = 0
for dx in range(-3, 4):
    for dy in range(-3, 4):
        mapping[(dx, dy)] = i
        i += 1


full = "switch(movementDir) {\n"

directions = ["NORTH", "SOUTH", "EAST", "WEST", "NORTHEAST", "NORTHWEST", "SOUTHEAST", "SOUTHWEST", "CENTER"]
direction_ds = [(0, 1), (0, -1), (1, 0), (-1, 0), (1, 1), (-1, 1), (1, -1), (-1, -1), (0, 0)]
for dir, (dx, dy) in zip(directions, direction_ds):
    case = []
    for x in range(-3, 4):
        for y in range(-3, 4):
            if abs(x - dx) > 2 or abs(y - dy) > 2 or (abs(x - dx) < 2 and abs(y - dy) < 2):
                continue
            
            print(dir, (x, y), dx, dy, abs(x - dx), abs(y - dy))
            case.append("(ringOpen[" + str(mapping[(x, y)]) + "] ? 1 : 0)")

    case.sort()
    full += "    case " + dir + ": return " + " + ".join(case) + ";\n"

full += "}"

with open("test.txt", "w+") as f:
    f.write(full)