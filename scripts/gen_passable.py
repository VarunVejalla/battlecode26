string = """package avoiding_standoff;

public class Passable {
"""

for i in range(3600):
    string += "    public static boolean passable{idx};\n".format(idx=i)
    
string += """
    public static boolean isPassable(int idx) {
        switch(idx) {
"""

for i in range(3600):
    string += "            case {idx}: return passable{idx};\n".format(idx=i)

string += """            default: return false;
        }
    }
"""

string += """
    public static void setPassable(int idx, boolean value) {
        switch(idx) {
"""

for i in range(3600):
    string += "            case {idx}: passable{idx} = value; break;\n".format(idx=i)

string += """        }
    }
"""

string += """    
}
"""

with open("outputs/passable.txt", "w+") as f:
    f.write(string)
