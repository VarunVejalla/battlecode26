tab = "    "
casetabs = 3
updatetabs = 4

output = ""
for val in range(1024):
    binary = bin(val)[2:].zfill(10)
    output += tab*casetabs + f"case {val}:\n"
    idxs = [[-2, 0], [-4, -2], [-6, -4], [-8, -6], [-10, -8]]
    num = 0
    num_unexplored = (
        int(binary[:2] == '00') + 
        int(binary[2:4] == '00') + 
        int(binary[4:6] == '00') + 
        int(binary[6:8] == '00') + 
        int(binary[8:] == '00')
    )
    print(val, num_unexplored, binary)
    output += tab * updatetabs + f"return {num_unexplored};\n"

file = open("unrolled_txts/unroll_get_empty_sectors.txt", "w+")
file.write(output)
file.close()