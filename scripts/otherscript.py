# scripts/gen_chicken2.py

TOTAL = 3600
CHUNK = 1200  # ~1200 lines per method (exactly 1200 here)
METHODS = (TOTAL + CHUNK - 1) // CHUNK  # 4

out = []

# Optional dispatcher (useful if you want one entry point)
out.append("public static LocalMapInfo getLocalMapInfo(int val) {\n")
out.append("    switch (val / 1200) {\n")
for i in range(METHODS):
    out.append(f"        case {i}: return getLocalMapInfo_{i}(val);\n")
out.append("        default: return null;\n")
out.append("    }\n")
out.append("}\n\n")

# Chunked methods
for m in range(METHODS):
    start = m * CHUNK
    end = min(TOTAL, start + CHUNK)

    out.append(f"public static LocalMapInfo getLocalMapInfo_{m}(int val) {{\n")
    out.append("    switch (val) {\n")

    for v in range(start, end):
        # If you actually need cases, replace this with:
        # out.append(f"        case {v}: return localMapInfo{v};\n")
        # For now, matching your current output pattern:
        out.append(f"        LocalMapInfo localMapInfo{v};\n")

    out.append("        default: return null;\n")
    out.append("    }\n")
    out.append("}\n\n")

output = "".join(out)

with open("scripts/outputs/chicken2.txt", "w+", encoding="utf-8") as f:
    f.write(output)
