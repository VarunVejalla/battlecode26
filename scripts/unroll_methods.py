lines = ""

for i in range(64):
    lines += """
        if(sharedArrayBuffer[{i}] != sharedArrayBufferPrev[{i}]){{
            rc.writeSharedArray({i}, sharedArrayBuffer[{i}]);
        }}
    """.format(i=i)

with open("outputs/unroll_methods.txt", "w+") as f:
    f.write(lines)