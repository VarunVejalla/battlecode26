output = "    public static long[] idxMask = {"

shifteds = []
for val in range(64):
    shifted = 1 << val
    shifteds.append(shifted)

output += ", ".join([str(shifted) + 'L' for shifted in shifteds])
output += "};\n"

output += "    public static long[] idxMaskInv = {"

inv_shifteds = []
for shifted in shifteds:
    binary = bin(shifted)[2:]
    binary_full = binary.zfill(61)
    binary_inv = ''.join(['0' if c == '1' else '1' for c in binary_full])
    inv_shifted = int(binary_inv, 2)
    inv_shifteds.append(inv_shifted)

output += ", ".join([str(inv_shifted) + 'L' for inv_shifted in inv_shifteds])
output += "};\n"

with open("outputs/idxMask.txt", "w+") as f:
    f.write(output)