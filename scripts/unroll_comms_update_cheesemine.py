output1 = """
    public static int getCheeseMineLocIdxFirst(int bufferVal) {
        switch(bufferVal) {
"""

output2 = """
    public static int getCheeseMineLocIdxSecond(int bufferVal) {
        switch(bufferVal) {
"""

for val in range(1024):
    first = val & 0b11111
    second = (val >> 5) & 0b11111
    
    if first >= 1 and first <= 25:
        output1 += f"           case {val}: return {first - 1};\n"
    
    if second >= 1 and second <= 25:
        output2 += f"           case {val}: return {second - 1};\n"


output1 += """          default: return -1;
        }
    }
"""

output2 += """          default: return -1;
        }
    }
"""

with open("outputs/getCheeseMineLocIdxFirst.txt", "w+") as f:
    f.write(output1)

with open("outputs/getCheeseMineLocIdxSecond.txt", "w+") as f:
    f.write(output2)
