output = """
    public static int shiftByFive(int val) {
        switch(val) {
"""


for val in range(32):
    shifted = val << 5
    output += f"           case {val}: return {shifted};\n"


output += """          default: return -1;
        }
    }
"""

with open("outputs/shiftByFive.txt", "w+") as f:
    f.write(output)