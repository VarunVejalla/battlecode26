info1 = """
    public static int firstSectorInfoFromBufferVal(int bufferVal) {
        switch(bufferVal) {
"""

bool1 = """
    public static boolean firstSectorGloballyUpdated(int bufferVal) {
        switch(bufferVal) {
"""

info2 = """
    public static int secondSectorInfoFromBufferVal(int bufferVal) {
        switch(bufferVal) {
"""

bool2 = """
    public static boolean secondSectorGloballyUpdated(int bufferVal) {
        switch(bufferVal) {
"""


for val in range(1024):
    first = val & 0b11111
    second = (val >> 5) & 0b11111
    
    info1 += f"           case {val}: return {first};\n"
    info2 += f"           case {val}: return {second};\n"

    if first == 0:
        bool1 += f"           case {val}: return false;\n"
    
    if second == 0:
        bool2 += f"           case {val}: return false;\n"


info1 += """          default: return -1;
        }
    }
"""

info2 += """          default: return -1;
        }
    }
"""

bool1 += """          default: return true;
        }
    }
"""

bool2 += """          default: return true;
        }
    }
"""

with open("outputs/firstSectorInfoFromBufferVal.txt", "w+") as f:
    f.write(info1)

with open("outputs/secondSectorInfoFromBufferVal.txt", "w+") as f:
    f.write(info2)

with open("outputs/firstSectorGloballyUpdated.txt", "w+") as f:
    f.write(bool1)

with open("outputs/secondSectorGloballyUpdated.txt", "w+") as f:
    f.write(bool2)