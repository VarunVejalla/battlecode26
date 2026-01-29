# scripts/gen_chicken2.py

string = """            case A:
                return (message >> startBit) & 0b"""
full = ""
for i in range(1, 32):
    full += string.replace("A", str(i)) + ("1"*i) + ";\n"

with open("test.txt", "w+") as f:
    f.write(full)