string = ""
for i in range(3600):
    string += """    public static int catTrapRoundPlaced{i};
    public static boolean catTrapPlaced{i};
""".format(i=i)

method_string = "    public static void catTrapDetected(int roundNum, int idx) {\n"
method_string += "        switch(idx) {\n"
for i in range(3600):
    method_string += "        case {i}:\n".format(i=i)
    method_string += "            catTrapRoundPlaced{i} = catTrapPlaced{i} ? catTrapRoundPlaced{i} : roundNum;\n".format(i=i)
    method_string += "            catTrapPlaced{i} = true;\n".format(i=i)
    method_string += "            break;\n"
    
method_string += "        }\n"
method_string += "    }\n"

with open("outputs/cat_trap_vars.txt", "w") as f:
    f.write(string)