tab = "    "
casetabs = 3
updatetabs = 4

output = ""
for val in range(1024):
    binary = bin(val)[2:].zfill(10)
    output += tab*casetabs + f"case {val}:\n"
    for sectorIdx in range(5):
        sectorBits = binary[sectorIdx*2:sectorIdx*2+2]
        if sectorBits == "01":
            output += tab*updatetabs + f"robot.sectorStatuses[sectorId + {sectorIdx}] = Constants.SECTOR_FULLY_EXPLORED;\n"
            output += tab*updatetabs + f"robot.sectorStatusesGloballyUpdated[sectorId + {sectorIdx}] = true;\n"
        elif sectorBits == "10":
            output += tab*updatetabs + f"robot.sectorStatuses[sectorId + {sectorIdx}] = Constants.SECTOR_HAS_CHEESE_MINE;\n"
            output += tab*updatetabs + f"robot.sectorStatusesGloballyUpdated[sectorId + {sectorIdx}] = true;\n"
    output += tab*updatetabs + "break;\n"

file = open("unrolled_txts/unroll_sector_status_update.txt", "w+")
file.write(output)
file.close()