# scripts/gen_chicken_all.py
# Generates chunked getter + setter Java methods with ONE EXTRA TAB of indentation
# Output: scripts/outputs/chicken_all.txt

TOTAL = 3600
CHUNK = 1200
METHODS = (TOTAL + CHUNK - 1) // CHUNK  # 4
IND = "\t"  # one extra tab because you're pasting inside a class


def gen_getter():
    out = []

    # Dispatcher
    out.append(f"{IND}public LocalMapInfo getLocalMapInfo(int val) {{\n")
    out.append(f"{IND}\tswitch (val / {CHUNK}) {{\n")
    for i in range(METHODS):
        out.append(f"{IND}\t\tcase {i}: return getLocalMapInfo_{i}(val);\n")
    out.append(f"{IND}\t\tdefault: return null;\n")
    out.append(f"{IND}\t}}\n")
    out.append(f"{IND}}}\n\n")

    # Chunked methods
    for m in range(METHODS):
        start = m * CHUNK
        end = min(TOTAL, start + CHUNK)

        out.append(f"{IND}public LocalMapInfo getLocalMapInfo_{m}(int val) {{\n")
        out.append(f"{IND}\tswitch (val) {{\n")
        for v in range(start, end):
            out.append(f"{IND}\t\tcase {v}: return localMapInfo{v};\n")
        out.append(f"{IND}\t\tdefault: return null;\n")
        out.append(f"{IND}\t}}\n")
        out.append(f"{IND}}}\n\n")

    return "".join(out)


def gen_setter():
    out = []

    # Dispatcher
    out.append(f"{IND}public LocalMapInfo setLocalMapInfo(int val, MapInfo mapInfo, int symInfo, int state) {{\n")
    out.append(f"{IND}\tswitch (val / {CHUNK}) {{\n")
    for i in range(METHODS):
        out.append(f"{IND}\t\tcase {i}: return setLocalMapInfo_{i}(val, mapInfo, symInfo, state);\n")
    out.append(f"{IND}\t\tdefault: return null;\n")
    out.append(f"{IND}\t}}\n")
    out.append(f"{IND}}}\n\n")

    # Chunked methods
    for m in range(METHODS):
        start = m * CHUNK
        end = min(TOTAL, start + CHUNK)

        out.append(f"{IND}public LocalMapInfo setLocalMapInfo_{m}(int val, MapInfo mapInfo, int symInfo, int state) {{\n")
        out.append(f"{IND}\tswitch (val) {{\n")
        for v in range(start, end):
            out.append(
                f"{IND}\t\tcase {v}: localMapInfo{v} = new LocalMapInfo(mapInfo, symInfo, state); return localMapInfo{v};\n"
            )
        out.append(f"{IND}\t\tdefault: return null;\n")
        out.append(f"{IND}\t}}\n")
        out.append(f"{IND}}}\n\n")

    return "".join(out)


output = gen_getter() + gen_setter()

with open("scripts/outputs/chicken_all.txt", "w+", encoding="utf-8") as f:
    f.write(output)
