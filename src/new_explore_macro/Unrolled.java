package new_explore_macro;

import battlecode.common.*;

public class Unrolled {
 
    static Robot robot;
    static RobotController rc;


    public static int getCheeseMineLocIdxFirst(int bufferVal) {
        switch(bufferVal) {
            case 1: return 0;
            case 2: return 1;
            case 3: return 2;
            case 4: return 3;
            case 5: return 4;
            case 6: return 5;
            case 7: return 6;
            case 8: return 7;
            case 9: return 8;
            case 10: return 9;
            case 11: return 10;
            case 12: return 11;
            case 13: return 12;
            case 14: return 13;
            case 15: return 14;
            case 16: return 15;
            case 17: return 16;
            case 18: return 17;
            case 19: return 18;
            case 20: return 19;
            case 21: return 20;
            case 22: return 21;
            case 23: return 22;
            case 24: return 23;
            case 25: return 24;
            case 33: return 0;
            case 34: return 1;
            case 35: return 2;
            case 36: return 3;
            case 37: return 4;
            case 38: return 5;
            case 39: return 6;
            case 40: return 7;
            case 41: return 8;
            case 42: return 9;
            case 43: return 10;
            case 44: return 11;
            case 45: return 12;
            case 46: return 13;
            case 47: return 14;
            case 48: return 15;
            case 49: return 16;
            case 50: return 17;
            case 51: return 18;
            case 52: return 19;
            case 53: return 20;
            case 54: return 21;
            case 55: return 22;
            case 56: return 23;
            case 57: return 24;
            case 65: return 0;
            case 66: return 1;
            case 67: return 2;
            case 68: return 3;
            case 69: return 4;
            case 70: return 5;
            case 71: return 6;
            case 72: return 7;
            case 73: return 8;
            case 74: return 9;
            case 75: return 10;
            case 76: return 11;
            case 77: return 12;
            case 78: return 13;
            case 79: return 14;
            case 80: return 15;
            case 81: return 16;
            case 82: return 17;
            case 83: return 18;
            case 84: return 19;
            case 85: return 20;
            case 86: return 21;
            case 87: return 22;
            case 88: return 23;
            case 89: return 24;
            case 97: return 0;
            case 98: return 1;
            case 99: return 2;
            case 100: return 3;
            case 101: return 4;
            case 102: return 5;
            case 103: return 6;
            case 104: return 7;
            case 105: return 8;
            case 106: return 9;
            case 107: return 10;
            case 108: return 11;
            case 109: return 12;
            case 110: return 13;
            case 111: return 14;
            case 112: return 15;
            case 113: return 16;
            case 114: return 17;
            case 115: return 18;
            case 116: return 19;
            case 117: return 20;
            case 118: return 21;
            case 119: return 22;
            case 120: return 23;
            case 121: return 24;
            case 129: return 0;
            case 130: return 1;
            case 131: return 2;
            case 132: return 3;
            case 133: return 4;
            case 134: return 5;
            case 135: return 6;
            case 136: return 7;
            case 137: return 8;
            case 138: return 9;
            case 139: return 10;
            case 140: return 11;
            case 141: return 12;
            case 142: return 13;
            case 143: return 14;
            case 144: return 15;
            case 145: return 16;
            case 146: return 17;
            case 147: return 18;
            case 148: return 19;
            case 149: return 20;
            case 150: return 21;
            case 151: return 22;
            case 152: return 23;
            case 153: return 24;
            case 161: return 0;
            case 162: return 1;
            case 163: return 2;
            case 164: return 3;
            case 165: return 4;
            case 166: return 5;
            case 167: return 6;
            case 168: return 7;
            case 169: return 8;
            case 170: return 9;
            case 171: return 10;
            case 172: return 11;
            case 173: return 12;
            case 174: return 13;
            case 175: return 14;
            case 176: return 15;
            case 177: return 16;
            case 178: return 17;
            case 179: return 18;
            case 180: return 19;
            case 181: return 20;
            case 182: return 21;
            case 183: return 22;
            case 184: return 23;
            case 185: return 24;
            case 193: return 0;
            case 194: return 1;
            case 195: return 2;
            case 196: return 3;
            case 197: return 4;
            case 198: return 5;
            case 199: return 6;
            case 200: return 7;
            case 201: return 8;
            case 202: return 9;
            case 203: return 10;
            case 204: return 11;
            case 205: return 12;
            case 206: return 13;
            case 207: return 14;
            case 208: return 15;
            case 209: return 16;
            case 210: return 17;
            case 211: return 18;
            case 212: return 19;
            case 213: return 20;
            case 214: return 21;
            case 215: return 22;
            case 216: return 23;
            case 217: return 24;
            case 225: return 0;
            case 226: return 1;
            case 227: return 2;
            case 228: return 3;
            case 229: return 4;
            case 230: return 5;
            case 231: return 6;
            case 232: return 7;
            case 233: return 8;
            case 234: return 9;
            case 235: return 10;
            case 236: return 11;
            case 237: return 12;
            case 238: return 13;
            case 239: return 14;
            case 240: return 15;
            case 241: return 16;
            case 242: return 17;
            case 243: return 18;
            case 244: return 19;
            case 245: return 20;
            case 246: return 21;
            case 247: return 22;
            case 248: return 23;
            case 249: return 24;
            case 257: return 0;
            case 258: return 1;
            case 259: return 2;
            case 260: return 3;
            case 261: return 4;
            case 262: return 5;
            case 263: return 6;
            case 264: return 7;
            case 265: return 8;
            case 266: return 9;
            case 267: return 10;
            case 268: return 11;
            case 269: return 12;
            case 270: return 13;
            case 271: return 14;
            case 272: return 15;
            case 273: return 16;
            case 274: return 17;
            case 275: return 18;
            case 276: return 19;
            case 277: return 20;
            case 278: return 21;
            case 279: return 22;
            case 280: return 23;
            case 281: return 24;
            case 289: return 0;
            case 290: return 1;
            case 291: return 2;
            case 292: return 3;
            case 293: return 4;
            case 294: return 5;
            case 295: return 6;
            case 296: return 7;
            case 297: return 8;
            case 298: return 9;
            case 299: return 10;
            case 300: return 11;
            case 301: return 12;
            case 302: return 13;
            case 303: return 14;
            case 304: return 15;
            case 305: return 16;
            case 306: return 17;
            case 307: return 18;
            case 308: return 19;
            case 309: return 20;
            case 310: return 21;
            case 311: return 22;
            case 312: return 23;
            case 313: return 24;
            case 321: return 0;
            case 322: return 1;
            case 323: return 2;
            case 324: return 3;
            case 325: return 4;
            case 326: return 5;
            case 327: return 6;
            case 328: return 7;
            case 329: return 8;
            case 330: return 9;
            case 331: return 10;
            case 332: return 11;
            case 333: return 12;
            case 334: return 13;
            case 335: return 14;
            case 336: return 15;
            case 337: return 16;
            case 338: return 17;
            case 339: return 18;
            case 340: return 19;
            case 341: return 20;
            case 342: return 21;
            case 343: return 22;
            case 344: return 23;
            case 345: return 24;
            case 353: return 0;
            case 354: return 1;
            case 355: return 2;
            case 356: return 3;
            case 357: return 4;
            case 358: return 5;
            case 359: return 6;
            case 360: return 7;
            case 361: return 8;
            case 362: return 9;
            case 363: return 10;
            case 364: return 11;
            case 365: return 12;
            case 366: return 13;
            case 367: return 14;
            case 368: return 15;
            case 369: return 16;
            case 370: return 17;
            case 371: return 18;
            case 372: return 19;
            case 373: return 20;
            case 374: return 21;
            case 375: return 22;
            case 376: return 23;
            case 377: return 24;
            case 385: return 0;
            case 386: return 1;
            case 387: return 2;
            case 388: return 3;
            case 389: return 4;
            case 390: return 5;
            case 391: return 6;
            case 392: return 7;
            case 393: return 8;
            case 394: return 9;
            case 395: return 10;
            case 396: return 11;
            case 397: return 12;
            case 398: return 13;
            case 399: return 14;
            case 400: return 15;
            case 401: return 16;
            case 402: return 17;
            case 403: return 18;
            case 404: return 19;
            case 405: return 20;
            case 406: return 21;
            case 407: return 22;
            case 408: return 23;
            case 409: return 24;
            case 417: return 0;
            case 418: return 1;
            case 419: return 2;
            case 420: return 3;
            case 421: return 4;
            case 422: return 5;
            case 423: return 6;
            case 424: return 7;
            case 425: return 8;
            case 426: return 9;
            case 427: return 10;
            case 428: return 11;
            case 429: return 12;
            case 430: return 13;
            case 431: return 14;
            case 432: return 15;
            case 433: return 16;
            case 434: return 17;
            case 435: return 18;
            case 436: return 19;
            case 437: return 20;
            case 438: return 21;
            case 439: return 22;
            case 440: return 23;
            case 441: return 24;
            case 449: return 0;
            case 450: return 1;
            case 451: return 2;
            case 452: return 3;
            case 453: return 4;
            case 454: return 5;
            case 455: return 6;
            case 456: return 7;
            case 457: return 8;
            case 458: return 9;
            case 459: return 10;
            case 460: return 11;
            case 461: return 12;
            case 462: return 13;
            case 463: return 14;
            case 464: return 15;
            case 465: return 16;
            case 466: return 17;
            case 467: return 18;
            case 468: return 19;
            case 469: return 20;
            case 470: return 21;
            case 471: return 22;
            case 472: return 23;
            case 473: return 24;
            case 481: return 0;
            case 482: return 1;
            case 483: return 2;
            case 484: return 3;
            case 485: return 4;
            case 486: return 5;
            case 487: return 6;
            case 488: return 7;
            case 489: return 8;
            case 490: return 9;
            case 491: return 10;
            case 492: return 11;
            case 493: return 12;
            case 494: return 13;
            case 495: return 14;
            case 496: return 15;
            case 497: return 16;
            case 498: return 17;
            case 499: return 18;
            case 500: return 19;
            case 501: return 20;
            case 502: return 21;
            case 503: return 22;
            case 504: return 23;
            case 505: return 24;
            case 513: return 0;
            case 514: return 1;
            case 515: return 2;
            case 516: return 3;
            case 517: return 4;
            case 518: return 5;
            case 519: return 6;
            case 520: return 7;
            case 521: return 8;
            case 522: return 9;
            case 523: return 10;
            case 524: return 11;
            case 525: return 12;
            case 526: return 13;
            case 527: return 14;
            case 528: return 15;
            case 529: return 16;
            case 530: return 17;
            case 531: return 18;
            case 532: return 19;
            case 533: return 20;
            case 534: return 21;
            case 535: return 22;
            case 536: return 23;
            case 537: return 24;
            case 545: return 0;
            case 546: return 1;
            case 547: return 2;
            case 548: return 3;
            case 549: return 4;
            case 550: return 5;
            case 551: return 6;
            case 552: return 7;
            case 553: return 8;
            case 554: return 9;
            case 555: return 10;
            case 556: return 11;
            case 557: return 12;
            case 558: return 13;
            case 559: return 14;
            case 560: return 15;
            case 561: return 16;
            case 562: return 17;
            case 563: return 18;
            case 564: return 19;
            case 565: return 20;
            case 566: return 21;
            case 567: return 22;
            case 568: return 23;
            case 569: return 24;
            case 577: return 0;
            case 578: return 1;
            case 579: return 2;
            case 580: return 3;
            case 581: return 4;
            case 582: return 5;
            case 583: return 6;
            case 584: return 7;
            case 585: return 8;
            case 586: return 9;
            case 587: return 10;
            case 588: return 11;
            case 589: return 12;
            case 590: return 13;
            case 591: return 14;
            case 592: return 15;
            case 593: return 16;
            case 594: return 17;
            case 595: return 18;
            case 596: return 19;
            case 597: return 20;
            case 598: return 21;
            case 599: return 22;
            case 600: return 23;
            case 601: return 24;
            case 609: return 0;
            case 610: return 1;
            case 611: return 2;
            case 612: return 3;
            case 613: return 4;
            case 614: return 5;
            case 615: return 6;
            case 616: return 7;
            case 617: return 8;
            case 618: return 9;
            case 619: return 10;
            case 620: return 11;
            case 621: return 12;
            case 622: return 13;
            case 623: return 14;
            case 624: return 15;
            case 625: return 16;
            case 626: return 17;
            case 627: return 18;
            case 628: return 19;
            case 629: return 20;
            case 630: return 21;
            case 631: return 22;
            case 632: return 23;
            case 633: return 24;
            case 641: return 0;
            case 642: return 1;
            case 643: return 2;
            case 644: return 3;
            case 645: return 4;
            case 646: return 5;
            case 647: return 6;
            case 648: return 7;
            case 649: return 8;
            case 650: return 9;
            case 651: return 10;
            case 652: return 11;
            case 653: return 12;
            case 654: return 13;
            case 655: return 14;
            case 656: return 15;
            case 657: return 16;
            case 658: return 17;
            case 659: return 18;
            case 660: return 19;
            case 661: return 20;
            case 662: return 21;
            case 663: return 22;
            case 664: return 23;
            case 665: return 24;
            case 673: return 0;
            case 674: return 1;
            case 675: return 2;
            case 676: return 3;
            case 677: return 4;
            case 678: return 5;
            case 679: return 6;
            case 680: return 7;
            case 681: return 8;
            case 682: return 9;
            case 683: return 10;
            case 684: return 11;
            case 685: return 12;
            case 686: return 13;
            case 687: return 14;
            case 688: return 15;
            case 689: return 16;
            case 690: return 17;
            case 691: return 18;
            case 692: return 19;
            case 693: return 20;
            case 694: return 21;
            case 695: return 22;
            case 696: return 23;
            case 697: return 24;
            case 705: return 0;
            case 706: return 1;
            case 707: return 2;
            case 708: return 3;
            case 709: return 4;
            case 710: return 5;
            case 711: return 6;
            case 712: return 7;
            case 713: return 8;
            case 714: return 9;
            case 715: return 10;
            case 716: return 11;
            case 717: return 12;
            case 718: return 13;
            case 719: return 14;
            case 720: return 15;
            case 721: return 16;
            case 722: return 17;
            case 723: return 18;
            case 724: return 19;
            case 725: return 20;
            case 726: return 21;
            case 727: return 22;
            case 728: return 23;
            case 729: return 24;
            case 737: return 0;
            case 738: return 1;
            case 739: return 2;
            case 740: return 3;
            case 741: return 4;
            case 742: return 5;
            case 743: return 6;
            case 744: return 7;
            case 745: return 8;
            case 746: return 9;
            case 747: return 10;
            case 748: return 11;
            case 749: return 12;
            case 750: return 13;
            case 751: return 14;
            case 752: return 15;
            case 753: return 16;
            case 754: return 17;
            case 755: return 18;
            case 756: return 19;
            case 757: return 20;
            case 758: return 21;
            case 759: return 22;
            case 760: return 23;
            case 761: return 24;
            case 769: return 0;
            case 770: return 1;
            case 771: return 2;
            case 772: return 3;
            case 773: return 4;
            case 774: return 5;
            case 775: return 6;
            case 776: return 7;
            case 777: return 8;
            case 778: return 9;
            case 779: return 10;
            case 780: return 11;
            case 781: return 12;
            case 782: return 13;
            case 783: return 14;
            case 784: return 15;
            case 785: return 16;
            case 786: return 17;
            case 787: return 18;
            case 788: return 19;
            case 789: return 20;
            case 790: return 21;
            case 791: return 22;
            case 792: return 23;
            case 793: return 24;
            case 801: return 0;
            case 802: return 1;
            case 803: return 2;
            case 804: return 3;
            case 805: return 4;
            case 806: return 5;
            case 807: return 6;
            case 808: return 7;
            case 809: return 8;
            case 810: return 9;
            case 811: return 10;
            case 812: return 11;
            case 813: return 12;
            case 814: return 13;
            case 815: return 14;
            case 816: return 15;
            case 817: return 16;
            case 818: return 17;
            case 819: return 18;
            case 820: return 19;
            case 821: return 20;
            case 822: return 21;
            case 823: return 22;
            case 824: return 23;
            case 825: return 24;
            case 833: return 0;
            case 834: return 1;
            case 835: return 2;
            case 836: return 3;
            case 837: return 4;
            case 838: return 5;
            case 839: return 6;
            case 840: return 7;
            case 841: return 8;
            case 842: return 9;
            case 843: return 10;
            case 844: return 11;
            case 845: return 12;
            case 846: return 13;
            case 847: return 14;
            case 848: return 15;
            case 849: return 16;
            case 850: return 17;
            case 851: return 18;
            case 852: return 19;
            case 853: return 20;
            case 854: return 21;
            case 855: return 22;
            case 856: return 23;
            case 857: return 24;
            case 865: return 0;
            case 866: return 1;
            case 867: return 2;
            case 868: return 3;
            case 869: return 4;
            case 870: return 5;
            case 871: return 6;
            case 872: return 7;
            case 873: return 8;
            case 874: return 9;
            case 875: return 10;
            case 876: return 11;
            case 877: return 12;
            case 878: return 13;
            case 879: return 14;
            case 880: return 15;
            case 881: return 16;
            case 882: return 17;
            case 883: return 18;
            case 884: return 19;
            case 885: return 20;
            case 886: return 21;
            case 887: return 22;
            case 888: return 23;
            case 889: return 24;
            case 897: return 0;
            case 898: return 1;
            case 899: return 2;
            case 900: return 3;
            case 901: return 4;
            case 902: return 5;
            case 903: return 6;
            case 904: return 7;
            case 905: return 8;
            case 906: return 9;
            case 907: return 10;
            case 908: return 11;
            case 909: return 12;
            case 910: return 13;
            case 911: return 14;
            case 912: return 15;
            case 913: return 16;
            case 914: return 17;
            case 915: return 18;
            case 916: return 19;
            case 917: return 20;
            case 918: return 21;
            case 919: return 22;
            case 920: return 23;
            case 921: return 24;
            case 929: return 0;
            case 930: return 1;
            case 931: return 2;
            case 932: return 3;
            case 933: return 4;
            case 934: return 5;
            case 935: return 6;
            case 936: return 7;
            case 937: return 8;
            case 938: return 9;
            case 939: return 10;
            case 940: return 11;
            case 941: return 12;
            case 942: return 13;
            case 943: return 14;
            case 944: return 15;
            case 945: return 16;
            case 946: return 17;
            case 947: return 18;
            case 948: return 19;
            case 949: return 20;
            case 950: return 21;
            case 951: return 22;
            case 952: return 23;
            case 953: return 24;
            case 961: return 0;
            case 962: return 1;
            case 963: return 2;
            case 964: return 3;
            case 965: return 4;
            case 966: return 5;
            case 967: return 6;
            case 968: return 7;
            case 969: return 8;
            case 970: return 9;
            case 971: return 10;
            case 972: return 11;
            case 973: return 12;
            case 974: return 13;
            case 975: return 14;
            case 976: return 15;
            case 977: return 16;
            case 978: return 17;
            case 979: return 18;
            case 980: return 19;
            case 981: return 20;
            case 982: return 21;
            case 983: return 22;
            case 984: return 23;
            case 985: return 24;
            case 993: return 0;
            case 994: return 1;
            case 995: return 2;
            case 996: return 3;
            case 997: return 4;
            case 998: return 5;
            case 999: return 6;
            case 1000: return 7;
            case 1001: return 8;
            case 1002: return 9;
            case 1003: return 10;
            case 1004: return 11;
            case 1005: return 12;
            case 1006: return 13;
            case 1007: return 14;
            case 1008: return 15;
            case 1009: return 16;
            case 1010: return 17;
            case 1011: return 18;
            case 1012: return 19;
            case 1013: return 20;
            case 1014: return 21;
            case 1015: return 22;
            case 1016: return 23;
            case 1017: return 24;
            default: return -1;
        }
}

    public static int getCheeseMineLocIdxSecond(int bufferVal) {
        switch(bufferVal) {
            case 32: return 0;
            case 33: return 0;
            case 34: return 0;
            case 35: return 0;
            case 36: return 0;
            case 37: return 0;
            case 38: return 0;
            case 39: return 0;
            case 40: return 0;
            case 41: return 0;
            case 42: return 0;
            case 43: return 0;
            case 44: return 0;
            case 45: return 0;
            case 46: return 0;
            case 47: return 0;
            case 48: return 0;
            case 49: return 0;
            case 50: return 0;
            case 51: return 0;
            case 52: return 0;
            case 53: return 0;
            case 54: return 0;
            case 55: return 0;
            case 56: return 0;
            case 57: return 0;
            case 58: return 0;
            case 59: return 0;
            case 60: return 0;
            case 61: return 0;
            case 62: return 0;
            case 63: return 0;
            case 64: return 1;
            case 65: return 1;
            case 66: return 1;
            case 67: return 1;
            case 68: return 1;
            case 69: return 1;
            case 70: return 1;
            case 71: return 1;
            case 72: return 1;
            case 73: return 1;
            case 74: return 1;
            case 75: return 1;
            case 76: return 1;
            case 77: return 1;
            case 78: return 1;
            case 79: return 1;
            case 80: return 1;
            case 81: return 1;
            case 82: return 1;
            case 83: return 1;
            case 84: return 1;
            case 85: return 1;
            case 86: return 1;
            case 87: return 1;
            case 88: return 1;
            case 89: return 1;
            case 90: return 1;
            case 91: return 1;
            case 92: return 1;
            case 93: return 1;
            case 94: return 1;
            case 95: return 1;
            case 96: return 2;
            case 97: return 2;
            case 98: return 2;
            case 99: return 2;
            case 100: return 2;
            case 101: return 2;
            case 102: return 2;
            case 103: return 2;
            case 104: return 2;
            case 105: return 2;
            case 106: return 2;
            case 107: return 2;
            case 108: return 2;
            case 109: return 2;
            case 110: return 2;
            case 111: return 2;
            case 112: return 2;
            case 113: return 2;
            case 114: return 2;
            case 115: return 2;
            case 116: return 2;
            case 117: return 2;
            case 118: return 2;
            case 119: return 2;
            case 120: return 2;
            case 121: return 2;
            case 122: return 2;
            case 123: return 2;
            case 124: return 2;
            case 125: return 2;
            case 126: return 2;
            case 127: return 2;
            case 128: return 3;
            case 129: return 3;
            case 130: return 3;
            case 131: return 3;
            case 132: return 3;
            case 133: return 3;
            case 134: return 3;
            case 135: return 3;
            case 136: return 3;
            case 137: return 3;
            case 138: return 3;
            case 139: return 3;
            case 140: return 3;
            case 141: return 3;
            case 142: return 3;
            case 143: return 3;
            case 144: return 3;
            case 145: return 3;
            case 146: return 3;
            case 147: return 3;
            case 148: return 3;
            case 149: return 3;
            case 150: return 3;
            case 151: return 3;
            case 152: return 3;
            case 153: return 3;
            case 154: return 3;
            case 155: return 3;
            case 156: return 3;
            case 157: return 3;
            case 158: return 3;
            case 159: return 3;
            case 160: return 4;
            case 161: return 4;
            case 162: return 4;
            case 163: return 4;
            case 164: return 4;
            case 165: return 4;
            case 166: return 4;
            case 167: return 4;
            case 168: return 4;
            case 169: return 4;
            case 170: return 4;
            case 171: return 4;
            case 172: return 4;
            case 173: return 4;
            case 174: return 4;
            case 175: return 4;
            case 176: return 4;
            case 177: return 4;
            case 178: return 4;
            case 179: return 4;
            case 180: return 4;
            case 181: return 4;
            case 182: return 4;
            case 183: return 4;
            case 184: return 4;
            case 185: return 4;
            case 186: return 4;
            case 187: return 4;
            case 188: return 4;
            case 189: return 4;
            case 190: return 4;
            case 191: return 4;
            case 192: return 5;
            case 193: return 5;
            case 194: return 5;
            case 195: return 5;
            case 196: return 5;
            case 197: return 5;
            case 198: return 5;
            case 199: return 5;
            case 200: return 5;
            case 201: return 5;
            case 202: return 5;
            case 203: return 5;
            case 204: return 5;
            case 205: return 5;
            case 206: return 5;
            case 207: return 5;
            case 208: return 5;
            case 209: return 5;
            case 210: return 5;
            case 211: return 5;
            case 212: return 5;
            case 213: return 5;
            case 214: return 5;
            case 215: return 5;
            case 216: return 5;
            case 217: return 5;
            case 218: return 5;
            case 219: return 5;
            case 220: return 5;
            case 221: return 5;
            case 222: return 5;
            case 223: return 5;
            case 224: return 6;
            case 225: return 6;
            case 226: return 6;
            case 227: return 6;
            case 228: return 6;
            case 229: return 6;
            case 230: return 6;
            case 231: return 6;
            case 232: return 6;
            case 233: return 6;
            case 234: return 6;
            case 235: return 6;
            case 236: return 6;
            case 237: return 6;
            case 238: return 6;
            case 239: return 6;
            case 240: return 6;
            case 241: return 6;
            case 242: return 6;
            case 243: return 6;
            case 244: return 6;
            case 245: return 6;
            case 246: return 6;
            case 247: return 6;
            case 248: return 6;
            case 249: return 6;
            case 250: return 6;
            case 251: return 6;
            case 252: return 6;
            case 253: return 6;
            case 254: return 6;
            case 255: return 6;
            case 256: return 7;
            case 257: return 7;
            case 258: return 7;
            case 259: return 7;
            case 260: return 7;
            case 261: return 7;
            case 262: return 7;
            case 263: return 7;
            case 264: return 7;
            case 265: return 7;
            case 266: return 7;
            case 267: return 7;
            case 268: return 7;
            case 269: return 7;
            case 270: return 7;
            case 271: return 7;
            case 272: return 7;
            case 273: return 7;
            case 274: return 7;
            case 275: return 7;
            case 276: return 7;
            case 277: return 7;
            case 278: return 7;
            case 279: return 7;
            case 280: return 7;
            case 281: return 7;
            case 282: return 7;
            case 283: return 7;
            case 284: return 7;
            case 285: return 7;
            case 286: return 7;
            case 287: return 7;
            case 288: return 8;
            case 289: return 8;
            case 290: return 8;
            case 291: return 8;
            case 292: return 8;
            case 293: return 8;
            case 294: return 8;
            case 295: return 8;
            case 296: return 8;
            case 297: return 8;
            case 298: return 8;
            case 299: return 8;
            case 300: return 8;
            case 301: return 8;
            case 302: return 8;
            case 303: return 8;
            case 304: return 8;
            case 305: return 8;
            case 306: return 8;
            case 307: return 8;
            case 308: return 8;
            case 309: return 8;
            case 310: return 8;
            case 311: return 8;
            case 312: return 8;
            case 313: return 8;
            case 314: return 8;
            case 315: return 8;
            case 316: return 8;
            case 317: return 8;
            case 318: return 8;
            case 319: return 8;
            case 320: return 9;
            case 321: return 9;
            case 322: return 9;
            case 323: return 9;
            case 324: return 9;
            case 325: return 9;
            case 326: return 9;
            case 327: return 9;
            case 328: return 9;
            case 329: return 9;
            case 330: return 9;
            case 331: return 9;
            case 332: return 9;
            case 333: return 9;
            case 334: return 9;
            case 335: return 9;
            case 336: return 9;
            case 337: return 9;
            case 338: return 9;
            case 339: return 9;
            case 340: return 9;
            case 341: return 9;
            case 342: return 9;
            case 343: return 9;
            case 344: return 9;
            case 345: return 9;
            case 346: return 9;
            case 347: return 9;
            case 348: return 9;
            case 349: return 9;
            case 350: return 9;
            case 351: return 9;
            case 352: return 10;
            case 353: return 10;
            case 354: return 10;
            case 355: return 10;
            case 356: return 10;
            case 357: return 10;
            case 358: return 10;
            case 359: return 10;
            case 360: return 10;
            case 361: return 10;
            case 362: return 10;
            case 363: return 10;
            case 364: return 10;
            case 365: return 10;
            case 366: return 10;
            case 367: return 10;
            case 368: return 10;
            case 369: return 10;
            case 370: return 10;
            case 371: return 10;
            case 372: return 10;
            case 373: return 10;
            case 374: return 10;
            case 375: return 10;
            case 376: return 10;
            case 377: return 10;
            case 378: return 10;
            case 379: return 10;
            case 380: return 10;
            case 381: return 10;
            case 382: return 10;
            case 383: return 10;
            case 384: return 11;
            case 385: return 11;
            case 386: return 11;
            case 387: return 11;
            case 388: return 11;
            case 389: return 11;
            case 390: return 11;
            case 391: return 11;
            case 392: return 11;
            case 393: return 11;
            case 394: return 11;
            case 395: return 11;
            case 396: return 11;
            case 397: return 11;
            case 398: return 11;
            case 399: return 11;
            case 400: return 11;
            case 401: return 11;
            case 402: return 11;
            case 403: return 11;
            case 404: return 11;
            case 405: return 11;
            case 406: return 11;
            case 407: return 11;
            case 408: return 11;
            case 409: return 11;
            case 410: return 11;
            case 411: return 11;
            case 412: return 11;
            case 413: return 11;
            case 414: return 11;
            case 415: return 11;
            case 416: return 12;
            case 417: return 12;
            case 418: return 12;
            case 419: return 12;
            case 420: return 12;
            case 421: return 12;
            case 422: return 12;
            case 423: return 12;
            case 424: return 12;
            case 425: return 12;
            case 426: return 12;
            case 427: return 12;
            case 428: return 12;
            case 429: return 12;
            case 430: return 12;
            case 431: return 12;
            case 432: return 12;
            case 433: return 12;
            case 434: return 12;
            case 435: return 12;
            case 436: return 12;
            case 437: return 12;
            case 438: return 12;
            case 439: return 12;
            case 440: return 12;
            case 441: return 12;
            case 442: return 12;
            case 443: return 12;
            case 444: return 12;
            case 445: return 12;
            case 446: return 12;
            case 447: return 12;
            case 448: return 13;
            case 449: return 13;
            case 450: return 13;
            case 451: return 13;
            case 452: return 13;
            case 453: return 13;
            case 454: return 13;
            case 455: return 13;
            case 456: return 13;
            case 457: return 13;
            case 458: return 13;
            case 459: return 13;
            case 460: return 13;
            case 461: return 13;
            case 462: return 13;
            case 463: return 13;
            case 464: return 13;
            case 465: return 13;
            case 466: return 13;
            case 467: return 13;
            case 468: return 13;
            case 469: return 13;
            case 470: return 13;
            case 471: return 13;
            case 472: return 13;
            case 473: return 13;
            case 474: return 13;
            case 475: return 13;
            case 476: return 13;
            case 477: return 13;
            case 478: return 13;
            case 479: return 13;
            case 480: return 14;
            case 481: return 14;
            case 482: return 14;
            case 483: return 14;
            case 484: return 14;
            case 485: return 14;
            case 486: return 14;
            case 487: return 14;
            case 488: return 14;
            case 489: return 14;
            case 490: return 14;
            case 491: return 14;
            case 492: return 14;
            case 493: return 14;
            case 494: return 14;
            case 495: return 14;
            case 496: return 14;
            case 497: return 14;
            case 498: return 14;
            case 499: return 14;
            case 500: return 14;
            case 501: return 14;
            case 502: return 14;
            case 503: return 14;
            case 504: return 14;
            case 505: return 14;
            case 506: return 14;
            case 507: return 14;
            case 508: return 14;
            case 509: return 14;
            case 510: return 14;
            case 511: return 14;
            case 512: return 15;
            case 513: return 15;
            case 514: return 15;
            case 515: return 15;
            case 516: return 15;
            case 517: return 15;
            case 518: return 15;
            case 519: return 15;
            case 520: return 15;
            case 521: return 15;
            case 522: return 15;
            case 523: return 15;
            case 524: return 15;
            case 525: return 15;
            case 526: return 15;
            case 527: return 15;
            case 528: return 15;
            case 529: return 15;
            case 530: return 15;
            case 531: return 15;
            case 532: return 15;
            case 533: return 15;
            case 534: return 15;
            case 535: return 15;
            case 536: return 15;
            case 537: return 15;
            case 538: return 15;
            case 539: return 15;
            case 540: return 15;
            case 541: return 15;
            case 542: return 15;
            case 543: return 15;
            case 544: return 16;
            case 545: return 16;
            case 546: return 16;
            case 547: return 16;
            case 548: return 16;
            case 549: return 16;
            case 550: return 16;
            case 551: return 16;
            case 552: return 16;
            case 553: return 16;
            case 554: return 16;
            case 555: return 16;
            case 556: return 16;
            case 557: return 16;
            case 558: return 16;
            case 559: return 16;
            case 560: return 16;
            case 561: return 16;
            case 562: return 16;
            case 563: return 16;
            case 564: return 16;
            case 565: return 16;
            case 566: return 16;
            case 567: return 16;
            case 568: return 16;
            case 569: return 16;
            case 570: return 16;
            case 571: return 16;
            case 572: return 16;
            case 573: return 16;
            case 574: return 16;
            case 575: return 16;
            case 576: return 17;
            case 577: return 17;
            case 578: return 17;
            case 579: return 17;
            case 580: return 17;
            case 581: return 17;
            case 582: return 17;
            case 583: return 17;
            case 584: return 17;
            case 585: return 17;
            case 586: return 17;
            case 587: return 17;
            case 588: return 17;
            case 589: return 17;
            case 590: return 17;
            case 591: return 17;
            case 592: return 17;
            case 593: return 17;
            case 594: return 17;
            case 595: return 17;
            case 596: return 17;
            case 597: return 17;
            case 598: return 17;
            case 599: return 17;
            case 600: return 17;
            case 601: return 17;
            case 602: return 17;
            case 603: return 17;
            case 604: return 17;
            case 605: return 17;
            case 606: return 17;
            case 607: return 17;
            case 608: return 18;
            case 609: return 18;
            case 610: return 18;
            case 611: return 18;
            case 612: return 18;
            case 613: return 18;
            case 614: return 18;
            case 615: return 18;
            case 616: return 18;
            case 617: return 18;
            case 618: return 18;
            case 619: return 18;
            case 620: return 18;
            case 621: return 18;
            case 622: return 18;
            case 623: return 18;
            case 624: return 18;
            case 625: return 18;
            case 626: return 18;
            case 627: return 18;
            case 628: return 18;
            case 629: return 18;
            case 630: return 18;
            case 631: return 18;
            case 632: return 18;
            case 633: return 18;
            case 634: return 18;
            case 635: return 18;
            case 636: return 18;
            case 637: return 18;
            case 638: return 18;
            case 639: return 18;
            case 640: return 19;
            case 641: return 19;
            case 642: return 19;
            case 643: return 19;
            case 644: return 19;
            case 645: return 19;
            case 646: return 19;
            case 647: return 19;
            case 648: return 19;
            case 649: return 19;
            case 650: return 19;
            case 651: return 19;
            case 652: return 19;
            case 653: return 19;
            case 654: return 19;
            case 655: return 19;
            case 656: return 19;
            case 657: return 19;
            case 658: return 19;
            case 659: return 19;
            case 660: return 19;
            case 661: return 19;
            case 662: return 19;
            case 663: return 19;
            case 664: return 19;
            case 665: return 19;
            case 666: return 19;
            case 667: return 19;
            case 668: return 19;
            case 669: return 19;
            case 670: return 19;
            case 671: return 19;
            case 672: return 20;
            case 673: return 20;
            case 674: return 20;
            case 675: return 20;
            case 676: return 20;
            case 677: return 20;
            case 678: return 20;
            case 679: return 20;
            case 680: return 20;
            case 681: return 20;
            case 682: return 20;
            case 683: return 20;
            case 684: return 20;
            case 685: return 20;
            case 686: return 20;
            case 687: return 20;
            case 688: return 20;
            case 689: return 20;
            case 690: return 20;
            case 691: return 20;
            case 692: return 20;
            case 693: return 20;
            case 694: return 20;
            case 695: return 20;
            case 696: return 20;
            case 697: return 20;
            case 698: return 20;
            case 699: return 20;
            case 700: return 20;
            case 701: return 20;
            case 702: return 20;
            case 703: return 20;
            case 704: return 21;
            case 705: return 21;
            case 706: return 21;
            case 707: return 21;
            case 708: return 21;
            case 709: return 21;
            case 710: return 21;
            case 711: return 21;
            case 712: return 21;
            case 713: return 21;
            case 714: return 21;
            case 715: return 21;
            case 716: return 21;
            case 717: return 21;
            case 718: return 21;
            case 719: return 21;
            case 720: return 21;
            case 721: return 21;
            case 722: return 21;
            case 723: return 21;
            case 724: return 21;
            case 725: return 21;
            case 726: return 21;
            case 727: return 21;
            case 728: return 21;
            case 729: return 21;
            case 730: return 21;
            case 731: return 21;
            case 732: return 21;
            case 733: return 21;
            case 734: return 21;
            case 735: return 21;
            case 736: return 22;
            case 737: return 22;
            case 738: return 22;
            case 739: return 22;
            case 740: return 22;
            case 741: return 22;
            case 742: return 22;
            case 743: return 22;
            case 744: return 22;
            case 745: return 22;
            case 746: return 22;
            case 747: return 22;
            case 748: return 22;
            case 749: return 22;
            case 750: return 22;
            case 751: return 22;
            case 752: return 22;
            case 753: return 22;
            case 754: return 22;
            case 755: return 22;
            case 756: return 22;
            case 757: return 22;
            case 758: return 22;
            case 759: return 22;
            case 760: return 22;
            case 761: return 22;
            case 762: return 22;
            case 763: return 22;
            case 764: return 22;
            case 765: return 22;
            case 766: return 22;
            case 767: return 22;
            case 768: return 23;
            case 769: return 23;
            case 770: return 23;
            case 771: return 23;
            case 772: return 23;
            case 773: return 23;
            case 774: return 23;
            case 775: return 23;
            case 776: return 23;
            case 777: return 23;
            case 778: return 23;
            case 779: return 23;
            case 780: return 23;
            case 781: return 23;
            case 782: return 23;
            case 783: return 23;
            case 784: return 23;
            case 785: return 23;
            case 786: return 23;
            case 787: return 23;
            case 788: return 23;
            case 789: return 23;
            case 790: return 23;
            case 791: return 23;
            case 792: return 23;
            case 793: return 23;
            case 794: return 23;
            case 795: return 23;
            case 796: return 23;
            case 797: return 23;
            case 798: return 23;
            case 799: return 23;
            case 800: return 24;
            case 801: return 24;
            case 802: return 24;
            case 803: return 24;
            case 804: return 24;
            case 805: return 24;
            case 806: return 24;
            case 807: return 24;
            case 808: return 24;
            case 809: return 24;
            case 810: return 24;
            case 811: return 24;
            case 812: return 24;
            case 813: return 24;
            case 814: return 24;
            case 815: return 24;
            case 816: return 24;
            case 817: return 24;
            case 818: return 24;
            case 819: return 24;
            case 820: return 24;
            case 821: return 24;
            case 822: return 24;
            case 823: return 24;
            case 824: return 24;
            case 825: return 24;
            case 826: return 24;
            case 827: return 24;
            case 828: return 24;
            case 829: return 24;
            case 830: return 24;
            case 831: return 24;
            default: return -1;
        }
    }

    public static int getNumUnexplored(int val) {
        switch(val) {
            case 0:
                return 5;
            case 1:
                return 4;
            case 2:
                return 4;
            case 3:
                return 4;
            case 4:
                return 4;
            case 5:
                return 3;
            case 6:
                return 3;
            case 7:
                return 3;
            case 8:
                return 4;
            case 9:
                return 3;
            case 10:
                return 3;
            case 11:
                return 3;
            case 12:
                return 4;
            case 13:
                return 3;
            case 14:
                return 3;
            case 15:
                return 3;
            case 16:
                return 4;
            case 17:
                return 3;
            case 18:
                return 3;
            case 19:
                return 3;
            case 20:
                return 3;
            case 21:
                return 2;
            case 22:
                return 2;
            case 23:
                return 2;
            case 24:
                return 3;
            case 25:
                return 2;
            case 26:
                return 2;
            case 27:
                return 2;
            case 28:
                return 3;
            case 29:
                return 2;
            case 30:
                return 2;
            case 31:
                return 2;
            case 32:
                return 4;
            case 33:
                return 3;
            case 34:
                return 3;
            case 35:
                return 3;
            case 36:
                return 3;
            case 37:
                return 2;
            case 38:
                return 2;
            case 39:
                return 2;
            case 40:
                return 3;
            case 41:
                return 2;
            case 42:
                return 2;
            case 43:
                return 2;
            case 44:
                return 3;
            case 45:
                return 2;
            case 46:
                return 2;
            case 47:
                return 2;
            case 48:
                return 4;
            case 49:
                return 3;
            case 50:
                return 3;
            case 51:
                return 3;
            case 52:
                return 3;
            case 53:
                return 2;
            case 54:
                return 2;
            case 55:
                return 2;
            case 56:
                return 3;
            case 57:
                return 2;
            case 58:
                return 2;
            case 59:
                return 2;
            case 60:
                return 3;
            case 61:
                return 2;
            case 62:
                return 2;
            case 63:
                return 2;
            case 64:
                return 4;
            case 65:
                return 3;
            case 66:
                return 3;
            case 67:
                return 3;
            case 68:
                return 3;
            case 69:
                return 2;
            case 70:
                return 2;
            case 71:
                return 2;
            case 72:
                return 3;
            case 73:
                return 2;
            case 74:
                return 2;
            case 75:
                return 2;
            case 76:
                return 3;
            case 77:
                return 2;
            case 78:
                return 2;
            case 79:
                return 2;
            case 80:
                return 3;
            case 81:
                return 2;
            case 82:
                return 2;
            case 83:
                return 2;
            case 84:
                return 2;
            case 85:
                return 1;
            case 86:
                return 1;
            case 87:
                return 1;
            case 88:
                return 2;
            case 89:
                return 1;
            case 90:
                return 1;
            case 91:
                return 1;
            case 92:
                return 2;
            case 93:
                return 1;
            case 94:
                return 1;
            case 95:
                return 1;
            case 96:
                return 3;
            case 97:
                return 2;
            case 98:
                return 2;
            case 99:
                return 2;
            case 100:
                return 2;
            case 101:
                return 1;
            case 102:
                return 1;
            case 103:
                return 1;
            case 104:
                return 2;
            case 105:
                return 1;
            case 106:
                return 1;
            case 107:
                return 1;
            case 108:
                return 2;
            case 109:
                return 1;
            case 110:
                return 1;
            case 111:
                return 1;
            case 112:
                return 3;
            case 113:
                return 2;
            case 114:
                return 2;
            case 115:
                return 2;
            case 116:
                return 2;
            case 117:
                return 1;
            case 118:
                return 1;
            case 119:
                return 1;
            case 120:
                return 2;
            case 121:
                return 1;
            case 122:
                return 1;
            case 123:
                return 1;
            case 124:
                return 2;
            case 125:
                return 1;
            case 126:
                return 1;
            case 127:
                return 1;
            case 128:
                return 4;
            case 129:
                return 3;
            case 130:
                return 3;
            case 131:
                return 3;
            case 132:
                return 3;
            case 133:
                return 2;
            case 134:
                return 2;
            case 135:
                return 2;
            case 136:
                return 3;
            case 137:
                return 2;
            case 138:
                return 2;
            case 139:
                return 2;
            case 140:
                return 3;
            case 141:
                return 2;
            case 142:
                return 2;
            case 143:
                return 2;
            case 144:
                return 3;
            case 145:
                return 2;
            case 146:
                return 2;
            case 147:
                return 2;
            case 148:
                return 2;
            case 149:
                return 1;
            case 150:
                return 1;
            case 151:
                return 1;
            case 152:
                return 2;
            case 153:
                return 1;
            case 154:
                return 1;
            case 155:
                return 1;
            case 156:
                return 2;
            case 157:
                return 1;
            case 158:
                return 1;
            case 159:
                return 1;
            case 160:
                return 3;
            case 161:
                return 2;
            case 162:
                return 2;
            case 163:
                return 2;
            case 164:
                return 2;
            case 165:
                return 1;
            case 166:
                return 1;
            case 167:
                return 1;
            case 168:
                return 2;
            case 169:
                return 1;
            case 170:
                return 1;
            case 171:
                return 1;
            case 172:
                return 2;
            case 173:
                return 1;
            case 174:
                return 1;
            case 175:
                return 1;
            case 176:
                return 3;
            case 177:
                return 2;
            case 178:
                return 2;
            case 179:
                return 2;
            case 180:
                return 2;
            case 181:
                return 1;
            case 182:
                return 1;
            case 183:
                return 1;
            case 184:
                return 2;
            case 185:
                return 1;
            case 186:
                return 1;
            case 187:
                return 1;
            case 188:
                return 2;
            case 189:
                return 1;
            case 190:
                return 1;
            case 191:
                return 1;
            case 192:
                return 4;
            case 193:
                return 3;
            case 194:
                return 3;
            case 195:
                return 3;
            case 196:
                return 3;
            case 197:
                return 2;
            case 198:
                return 2;
            case 199:
                return 2;
            case 200:
                return 3;
            case 201:
                return 2;
            case 202:
                return 2;
            case 203:
                return 2;
            case 204:
                return 3;
            case 205:
                return 2;
            case 206:
                return 2;
            case 207:
                return 2;
            case 208:
                return 3;
            case 209:
                return 2;
            case 210:
                return 2;
            case 211:
                return 2;
            case 212:
                return 2;
            case 213:
                return 1;
            case 214:
                return 1;
            case 215:
                return 1;
            case 216:
                return 2;
            case 217:
                return 1;
            case 218:
                return 1;
            case 219:
                return 1;
            case 220:
                return 2;
            case 221:
                return 1;
            case 222:
                return 1;
            case 223:
                return 1;
            case 224:
                return 3;
            case 225:
                return 2;
            case 226:
                return 2;
            case 227:
                return 2;
            case 228:
                return 2;
            case 229:
                return 1;
            case 230:
                return 1;
            case 231:
                return 1;
            case 232:
                return 2;
            case 233:
                return 1;
            case 234:
                return 1;
            case 235:
                return 1;
            case 236:
                return 2;
            case 237:
                return 1;
            case 238:
                return 1;
            case 239:
                return 1;
            case 240:
                return 3;
            case 241:
                return 2;
            case 242:
                return 2;
            case 243:
                return 2;
            case 244:
                return 2;
            case 245:
                return 1;
            case 246:
                return 1;
            case 247:
                return 1;
            case 248:
                return 2;
            case 249:
                return 1;
            case 250:
                return 1;
            case 251:
                return 1;
            case 252:
                return 2;
            case 253:
                return 1;
            case 254:
                return 1;
            case 255:
                return 1;
            case 256:
                return 4;
            case 257:
                return 3;
            case 258:
                return 3;
            case 259:
                return 3;
            case 260:
                return 3;
            case 261:
                return 2;
            case 262:
                return 2;
            case 263:
                return 2;
            case 264:
                return 3;
            case 265:
                return 2;
            case 266:
                return 2;
            case 267:
                return 2;
            case 268:
                return 3;
            case 269:
                return 2;
            case 270:
                return 2;
            case 271:
                return 2;
            case 272:
                return 3;
            case 273:
                return 2;
            case 274:
                return 2;
            case 275:
                return 2;
            case 276:
                return 2;
            case 277:
                return 1;
            case 278:
                return 1;
            case 279:
                return 1;
            case 280:
                return 2;
            case 281:
                return 1;
            case 282:
                return 1;
            case 283:
                return 1;
            case 284:
                return 2;
            case 285:
                return 1;
            case 286:
                return 1;
            case 287:
                return 1;
            case 288:
                return 3;
            case 289:
                return 2;
            case 290:
                return 2;
            case 291:
                return 2;
            case 292:
                return 2;
            case 293:
                return 1;
            case 294:
                return 1;
            case 295:
                return 1;
            case 296:
                return 2;
            case 297:
                return 1;
            case 298:
                return 1;
            case 299:
                return 1;
            case 300:
                return 2;
            case 301:
                return 1;
            case 302:
                return 1;
            case 303:
                return 1;
            case 304:
                return 3;
            case 305:
                return 2;
            case 306:
                return 2;
            case 307:
                return 2;
            case 308:
                return 2;
            case 309:
                return 1;
            case 310:
                return 1;
            case 311:
                return 1;
            case 312:
                return 2;
            case 313:
                return 1;
            case 314:
                return 1;
            case 315:
                return 1;
            case 316:
                return 2;
            case 317:
                return 1;
            case 318:
                return 1;
            case 319:
                return 1;
            case 320:
                return 3;
            case 321:
                return 2;
            case 322:
                return 2;
            case 323:
                return 2;
            case 324:
                return 2;
            case 325:
                return 1;
            case 326:
                return 1;
            case 327:
                return 1;
            case 328:
                return 2;
            case 329:
                return 1;
            case 330:
                return 1;
            case 331:
                return 1;
            case 332:
                return 2;
            case 333:
                return 1;
            case 334:
                return 1;
            case 335:
                return 1;
            case 336:
                return 2;
            case 337:
                return 1;
            case 338:
                return 1;
            case 339:
                return 1;
            case 340:
                return 1;
            case 341:
                return 0;
            case 342:
                return 0;
            case 343:
                return 0;
            case 344:
                return 1;
            case 345:
                return 0;
            case 346:
                return 0;
            case 347:
                return 0;
            case 348:
                return 1;
            case 349:
                return 0;
            case 350:
                return 0;
            case 351:
                return 0;
            case 352:
                return 2;
            case 353:
                return 1;
            case 354:
                return 1;
            case 355:
                return 1;
            case 356:
                return 1;
            case 357:
                return 0;
            case 358:
                return 0;
            case 359:
                return 0;
            case 360:
                return 1;
            case 361:
                return 0;
            case 362:
                return 0;
            case 363:
                return 0;
            case 364:
                return 1;
            case 365:
                return 0;
            case 366:
                return 0;
            case 367:
                return 0;
            case 368:
                return 2;
            case 369:
                return 1;
            case 370:
                return 1;
            case 371:
                return 1;
            case 372:
                return 1;
            case 373:
                return 0;
            case 374:
                return 0;
            case 375:
                return 0;
            case 376:
                return 1;
            case 377:
                return 0;
            case 378:
                return 0;
            case 379:
                return 0;
            case 380:
                return 1;
            case 381:
                return 0;
            case 382:
                return 0;
            case 383:
                return 0;
            case 384:
                return 3;
            case 385:
                return 2;
            case 386:
                return 2;
            case 387:
                return 2;
            case 388:
                return 2;
            case 389:
                return 1;
            case 390:
                return 1;
            case 391:
                return 1;
            case 392:
                return 2;
            case 393:
                return 1;
            case 394:
                return 1;
            case 395:
                return 1;
            case 396:
                return 2;
            case 397:
                return 1;
            case 398:
                return 1;
            case 399:
                return 1;
            case 400:
                return 2;
            case 401:
                return 1;
            case 402:
                return 1;
            case 403:
                return 1;
            case 404:
                return 1;
            case 405:
                return 0;
            case 406:
                return 0;
            case 407:
                return 0;
            case 408:
                return 1;
            case 409:
                return 0;
            case 410:
                return 0;
            case 411:
                return 0;
            case 412:
                return 1;
            case 413:
                return 0;
            case 414:
                return 0;
            case 415:
                return 0;
            case 416:
                return 2;
            case 417:
                return 1;
            case 418:
                return 1;
            case 419:
                return 1;
            case 420:
                return 1;
            case 421:
                return 0;
            case 422:
                return 0;
            case 423:
                return 0;
            case 424:
                return 1;
            case 425:
                return 0;
            case 426:
                return 0;
            case 427:
                return 0;
            case 428:
                return 1;
            case 429:
                return 0;
            case 430:
                return 0;
            case 431:
                return 0;
            case 432:
                return 2;
            case 433:
                return 1;
            case 434:
                return 1;
            case 435:
                return 1;
            case 436:
                return 1;
            case 437:
                return 0;
            case 438:
                return 0;
            case 439:
                return 0;
            case 440:
                return 1;
            case 441:
                return 0;
            case 442:
                return 0;
            case 443:
                return 0;
            case 444:
                return 1;
            case 445:
                return 0;
            case 446:
                return 0;
            case 447:
                return 0;
            case 448:
                return 3;
            case 449:
                return 2;
            case 450:
                return 2;
            case 451:
                return 2;
            case 452:
                return 2;
            case 453:
                return 1;
            case 454:
                return 1;
            case 455:
                return 1;
            case 456:
                return 2;
            case 457:
                return 1;
            case 458:
                return 1;
            case 459:
                return 1;
            case 460:
                return 2;
            case 461:
                return 1;
            case 462:
                return 1;
            case 463:
                return 1;
            case 464:
                return 2;
            case 465:
                return 1;
            case 466:
                return 1;
            case 467:
                return 1;
            case 468:
                return 1;
            case 469:
                return 0;
            case 470:
                return 0;
            case 471:
                return 0;
            case 472:
                return 1;
            case 473:
                return 0;
            case 474:
                return 0;
            case 475:
                return 0;
            case 476:
                return 1;
            case 477:
                return 0;
            case 478:
                return 0;
            case 479:
                return 0;
            case 480:
                return 2;
            case 481:
                return 1;
            case 482:
                return 1;
            case 483:
                return 1;
            case 484:
                return 1;
            case 485:
                return 0;
            case 486:
                return 0;
            case 487:
                return 0;
            case 488:
                return 1;
            case 489:
                return 0;
            case 490:
                return 0;
            case 491:
                return 0;
            case 492:
                return 1;
            case 493:
                return 0;
            case 494:
                return 0;
            case 495:
                return 0;
            case 496:
                return 2;
            case 497:
                return 1;
            case 498:
                return 1;
            case 499:
                return 1;
            case 500:
                return 1;
            case 501:
                return 0;
            case 502:
                return 0;
            case 503:
                return 0;
            case 504:
                return 1;
            case 505:
                return 0;
            case 506:
                return 0;
            case 507:
                return 0;
            case 508:
                return 1;
            case 509:
                return 0;
            case 510:
                return 0;
            case 511:
                return 0;
            case 512:
                return 4;
            case 513:
                return 3;
            case 514:
                return 3;
            case 515:
                return 3;
            case 516:
                return 3;
            case 517:
                return 2;
            case 518:
                return 2;
            case 519:
                return 2;
            case 520:
                return 3;
            case 521:
                return 2;
            case 522:
                return 2;
            case 523:
                return 2;
            case 524:
                return 3;
            case 525:
                return 2;
            case 526:
                return 2;
            case 527:
                return 2;
            case 528:
                return 3;
            case 529:
                return 2;
            case 530:
                return 2;
            case 531:
                return 2;
            case 532:
                return 2;
            case 533:
                return 1;
            case 534:
                return 1;
            case 535:
                return 1;
            case 536:
                return 2;
            case 537:
                return 1;
            case 538:
                return 1;
            case 539:
                return 1;
            case 540:
                return 2;
            case 541:
                return 1;
            case 542:
                return 1;
            case 543:
                return 1;
            case 544:
                return 3;
            case 545:
                return 2;
            case 546:
                return 2;
            case 547:
                return 2;
            case 548:
                return 2;
            case 549:
                return 1;
            case 550:
                return 1;
            case 551:
                return 1;
            case 552:
                return 2;
            case 553:
                return 1;
            case 554:
                return 1;
            case 555:
                return 1;
            case 556:
                return 2;
            case 557:
                return 1;
            case 558:
                return 1;
            case 559:
                return 1;
            case 560:
                return 3;
            case 561:
                return 2;
            case 562:
                return 2;
            case 563:
                return 2;
            case 564:
                return 2;
            case 565:
                return 1;
            case 566:
                return 1;
            case 567:
                return 1;
            case 568:
                return 2;
            case 569:
                return 1;
            case 570:
                return 1;
            case 571:
                return 1;
            case 572:
                return 2;
            case 573:
                return 1;
            case 574:
                return 1;
            case 575:
                return 1;
            case 576:
                return 3;
            case 577:
                return 2;
            case 578:
                return 2;
            case 579:
                return 2;
            case 580:
                return 2;
            case 581:
                return 1;
            case 582:
                return 1;
            case 583:
                return 1;
            case 584:
                return 2;
            case 585:
                return 1;
            case 586:
                return 1;
            case 587:
                return 1;
            case 588:
                return 2;
            case 589:
                return 1;
            case 590:
                return 1;
            case 591:
                return 1;
            case 592:
                return 2;
            case 593:
                return 1;
            case 594:
                return 1;
            case 595:
                return 1;
            case 596:
                return 1;
            case 597:
                return 0;
            case 598:
                return 0;
            case 599:
                return 0;
            case 600:
                return 1;
            case 601:
                return 0;
            case 602:
                return 0;
            case 603:
                return 0;
            case 604:
                return 1;
            case 605:
                return 0;
            case 606:
                return 0;
            case 607:
                return 0;
            case 608:
                return 2;
            case 609:
                return 1;
            case 610:
                return 1;
            case 611:
                return 1;
            case 612:
                return 1;
            case 613:
                return 0;
            case 614:
                return 0;
            case 615:
                return 0;
            case 616:
                return 1;
            case 617:
                return 0;
            case 618:
                return 0;
            case 619:
                return 0;
            case 620:
                return 1;
            case 621:
                return 0;
            case 622:
                return 0;
            case 623:
                return 0;
            case 624:
                return 2;
            case 625:
                return 1;
            case 626:
                return 1;
            case 627:
                return 1;
            case 628:
                return 1;
            case 629:
                return 0;
            case 630:
                return 0;
            case 631:
                return 0;
            case 632:
                return 1;
            case 633:
                return 0;
            case 634:
                return 0;
            case 635:
                return 0;
            case 636:
                return 1;
            case 637:
                return 0;
            case 638:
                return 0;
            case 639:
                return 0;
            case 640:
                return 3;
            case 641:
                return 2;
            case 642:
                return 2;
            case 643:
                return 2;
            case 644:
                return 2;
            case 645:
                return 1;
            case 646:
                return 1;
            case 647:
                return 1;
            case 648:
                return 2;
            case 649:
                return 1;
            case 650:
                return 1;
            case 651:
                return 1;
            case 652:
                return 2;
            case 653:
                return 1;
            case 654:
                return 1;
            case 655:
                return 1;
            case 656:
                return 2;
            case 657:
                return 1;
            case 658:
                return 1;
            case 659:
                return 1;
            case 660:
                return 1;
            case 661:
                return 0;
            case 662:
                return 0;
            case 663:
                return 0;
            case 664:
                return 1;
            case 665:
                return 0;
            case 666:
                return 0;
            case 667:
                return 0;
            case 668:
                return 1;
            case 669:
                return 0;
            case 670:
                return 0;
            case 671:
                return 0;
            case 672:
                return 2;
            case 673:
                return 1;
            case 674:
                return 1;
            case 675:
                return 1;
            case 676:
                return 1;
            case 677:
                return 0;
            case 678:
                return 0;
            case 679:
                return 0;
            case 680:
                return 1;
            case 681:
                return 0;
            case 682:
                return 0;
            case 683:
                return 0;
            case 684:
                return 1;
            case 685:
                return 0;
            case 686:
                return 0;
            case 687:
                return 0;
            case 688:
                return 2;
            case 689:
                return 1;
            case 690:
                return 1;
            case 691:
                return 1;
            case 692:
                return 1;
            case 693:
                return 0;
            case 694:
                return 0;
            case 695:
                return 0;
            case 696:
                return 1;
            case 697:
                return 0;
            case 698:
                return 0;
            case 699:
                return 0;
            case 700:
                return 1;
            case 701:
                return 0;
            case 702:
                return 0;
            case 703:
                return 0;
            case 704:
                return 3;
            case 705:
                return 2;
            case 706:
                return 2;
            case 707:
                return 2;
            case 708:
                return 2;
            case 709:
                return 1;
            case 710:
                return 1;
            case 711:
                return 1;
            case 712:
                return 2;
            case 713:
                return 1;
            case 714:
                return 1;
            case 715:
                return 1;
            case 716:
                return 2;
            case 717:
                return 1;
            case 718:
                return 1;
            case 719:
                return 1;
            case 720:
                return 2;
            case 721:
                return 1;
            case 722:
                return 1;
            case 723:
                return 1;
            case 724:
                return 1;
            case 725:
                return 0;
            case 726:
                return 0;
            case 727:
                return 0;
            case 728:
                return 1;
            case 729:
                return 0;
            case 730:
                return 0;
            case 731:
                return 0;
            case 732:
                return 1;
            case 733:
                return 0;
            case 734:
                return 0;
            case 735:
                return 0;
            case 736:
                return 2;
            case 737:
                return 1;
            case 738:
                return 1;
            case 739:
                return 1;
            case 740:
                return 1;
            case 741:
                return 0;
            case 742:
                return 0;
            case 743:
                return 0;
            case 744:
                return 1;
            case 745:
                return 0;
            case 746:
                return 0;
            case 747:
                return 0;
            case 748:
                return 1;
            case 749:
                return 0;
            case 750:
                return 0;
            case 751:
                return 0;
            case 752:
                return 2;
            case 753:
                return 1;
            case 754:
                return 1;
            case 755:
                return 1;
            case 756:
                return 1;
            case 757:
                return 0;
            case 758:
                return 0;
            case 759:
                return 0;
            case 760:
                return 1;
            case 761:
                return 0;
            case 762:
                return 0;
            case 763:
                return 0;
            case 764:
                return 1;
            case 765:
                return 0;
            case 766:
                return 0;
            case 767:
                return 0;
            case 768:
                return 4;
            case 769:
                return 3;
            case 770:
                return 3;
            case 771:
                return 3;
            case 772:
                return 3;
            case 773:
                return 2;
            case 774:
                return 2;
            case 775:
                return 2;
            case 776:
                return 3;
            case 777:
                return 2;
            case 778:
                return 2;
            case 779:
                return 2;
            case 780:
                return 3;
            case 781:
                return 2;
            case 782:
                return 2;
            case 783:
                return 2;
            case 784:
                return 3;
            case 785:
                return 2;
            case 786:
                return 2;
            case 787:
                return 2;
            case 788:
                return 2;
            case 789:
                return 1;
            case 790:
                return 1;
            case 791:
                return 1;
            case 792:
                return 2;
            case 793:
                return 1;
            case 794:
                return 1;
            case 795:
                return 1;
            case 796:
                return 2;
            case 797:
                return 1;
            case 798:
                return 1;
            case 799:
                return 1;
            case 800:
                return 3;
            case 801:
                return 2;
            case 802:
                return 2;
            case 803:
                return 2;
            case 804:
                return 2;
            case 805:
                return 1;
            case 806:
                return 1;
            case 807:
                return 1;
            case 808:
                return 2;
            case 809:
                return 1;
            case 810:
                return 1;
            case 811:
                return 1;
            case 812:
                return 2;
            case 813:
                return 1;
            case 814:
                return 1;
            case 815:
                return 1;
            case 816:
                return 3;
            case 817:
                return 2;
            case 818:
                return 2;
            case 819:
                return 2;
            case 820:
                return 2;
            case 821:
                return 1;
            case 822:
                return 1;
            case 823:
                return 1;
            case 824:
                return 2;
            case 825:
                return 1;
            case 826:
                return 1;
            case 827:
                return 1;
            case 828:
                return 2;
            case 829:
                return 1;
            case 830:
                return 1;
            case 831:
                return 1;
            case 832:
                return 3;
            case 833:
                return 2;
            case 834:
                return 2;
            case 835:
                return 2;
            case 836:
                return 2;
            case 837:
                return 1;
            case 838:
                return 1;
            case 839:
                return 1;
            case 840:
                return 2;
            case 841:
                return 1;
            case 842:
                return 1;
            case 843:
                return 1;
            case 844:
                return 2;
            case 845:
                return 1;
            case 846:
                return 1;
            case 847:
                return 1;
            case 848:
                return 2;
            case 849:
                return 1;
            case 850:
                return 1;
            case 851:
                return 1;
            case 852:
                return 1;
            case 853:
                return 0;
            case 854:
                return 0;
            case 855:
                return 0;
            case 856:
                return 1;
            case 857:
                return 0;
            case 858:
                return 0;
            case 859:
                return 0;
            case 860:
                return 1;
            case 861:
                return 0;
            case 862:
                return 0;
            case 863:
                return 0;
            case 864:
                return 2;
            case 865:
                return 1;
            case 866:
                return 1;
            case 867:
                return 1;
            case 868:
                return 1;
            case 869:
                return 0;
            case 870:
                return 0;
            case 871:
                return 0;
            case 872:
                return 1;
            case 873:
                return 0;
            case 874:
                return 0;
            case 875:
                return 0;
            case 876:
                return 1;
            case 877:
                return 0;
            case 878:
                return 0;
            case 879:
                return 0;
            case 880:
                return 2;
            case 881:
                return 1;
            case 882:
                return 1;
            case 883:
                return 1;
            case 884:
                return 1;
            case 885:
                return 0;
            case 886:
                return 0;
            case 887:
                return 0;
            case 888:
                return 1;
            case 889:
                return 0;
            case 890:
                return 0;
            case 891:
                return 0;
            case 892:
                return 1;
            case 893:
                return 0;
            case 894:
                return 0;
            case 895:
                return 0;
            case 896:
                return 3;
            case 897:
                return 2;
            case 898:
                return 2;
            case 899:
                return 2;
            case 900:
                return 2;
            case 901:
                return 1;
            case 902:
                return 1;
            case 903:
                return 1;
            case 904:
                return 2;
            case 905:
                return 1;
            case 906:
                return 1;
            case 907:
                return 1;
            case 908:
                return 2;
            case 909:
                return 1;
            case 910:
                return 1;
            case 911:
                return 1;
            case 912:
                return 2;
            case 913:
                return 1;
            case 914:
                return 1;
            case 915:
                return 1;
            case 916:
                return 1;
            case 917:
                return 0;
            case 918:
                return 0;
            case 919:
                return 0;
            case 920:
                return 1;
            case 921:
                return 0;
            case 922:
                return 0;
            case 923:
                return 0;
            case 924:
                return 1;
            case 925:
                return 0;
            case 926:
                return 0;
            case 927:
                return 0;
            case 928:
                return 2;
            case 929:
                return 1;
            case 930:
                return 1;
            case 931:
                return 1;
            case 932:
                return 1;
            case 933:
                return 0;
            case 934:
                return 0;
            case 935:
                return 0;
            case 936:
                return 1;
            case 937:
                return 0;
            case 938:
                return 0;
            case 939:
                return 0;
            case 940:
                return 1;
            case 941:
                return 0;
            case 942:
                return 0;
            case 943:
                return 0;
            case 944:
                return 2;
            case 945:
                return 1;
            case 946:
                return 1;
            case 947:
                return 1;
            case 948:
                return 1;
            case 949:
                return 0;
            case 950:
                return 0;
            case 951:
                return 0;
            case 952:
                return 1;
            case 953:
                return 0;
            case 954:
                return 0;
            case 955:
                return 0;
            case 956:
                return 1;
            case 957:
                return 0;
            case 958:
                return 0;
            case 959:
                return 0;
            case 960:
                return 3;
            case 961:
                return 2;
            case 962:
                return 2;
            case 963:
                return 2;
            case 964:
                return 2;
            case 965:
                return 1;
            case 966:
                return 1;
            case 967:
                return 1;
            case 968:
                return 2;
            case 969:
                return 1;
            case 970:
                return 1;
            case 971:
                return 1;
            case 972:
                return 2;
            case 973:
                return 1;
            case 974:
                return 1;
            case 975:
                return 1;
            case 976:
                return 2;
            case 977:
                return 1;
            case 978:
                return 1;
            case 979:
                return 1;
            case 980:
                return 1;
            case 981:
                return 0;
            case 982:
                return 0;
            case 983:
                return 0;
            case 984:
                return 1;
            case 985:
                return 0;
            case 986:
                return 0;
            case 987:
                return 0;
            case 988:
                return 1;
            case 989:
                return 0;
            case 990:
                return 0;
            case 991:
                return 0;
            case 992:
                return 2;
            case 993:
                return 1;
            case 994:
                return 1;
            case 995:
                return 1;
            case 996:
                return 1;
            case 997:
                return 0;
            case 998:
                return 0;
            case 999:
                return 0;
            case 1000:
                return 1;
            case 1001:
                return 0;
            case 1002:
                return 0;
            case 1003:
                return 0;
            case 1004:
                return 1;
            case 1005:
                return 0;
            case 1006:
                return 0;
            case 1007:
                return 0;
            case 1008:
                return 2;
            case 1009:
                return 1;
            case 1010:
                return 1;
            case 1011:
                return 1;
            case 1012:
                return 1;
            case 1013:
                return 0;
            case 1014:
                return 0;
            case 1015:
                return 0;
            case 1016:
                return 1;
            case 1017:
                return 0;
            case 1018:
                return 0;
            case 1019:
                return 0;
            case 1020:
                return 1;
            case 1021:
                return 0;
            case 1022:
                return 0;
            case 1023:
                return 0;
        }
        return 0;
    }
}
