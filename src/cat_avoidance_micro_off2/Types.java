package cat_avoidance_micro_off2;

import battlecode.common.*;

enum SymmetryType {
    HORIZONTAL,
    VERTICAL,
    ROTATIONAL
}

enum Mode {
    EXPLORING,
    MINING,
    BUILDING,
    RETURNING,
    RUN_AWAY_FROM_CAT,
    WAITING_FOR_ASSIGNMENT,
    CHASING_CAT
}

enum Carrying {
    NONE,
    FRIENDLY, // if we ever decide to pick up our own rats lol
    ENEMY
}

enum LocationType {
    EXPLORE,
    CHEESE_MINE,
    FRIENDLY_KRAT
}

class LocalMapInfo {
    MapInfo mapInfo;
    int symInfo;
    int state; // Used in bugnav
    int catTrapPlacedRound = -1;
    int catLoc = -1;

    public LocalMapInfo(MapInfo mapInfo, int symInfo, int state) {
        this.mapInfo = mapInfo;
        this.symInfo = symInfo;
        this.state = state;
    }
}

enum BratAssignmentType {
    EXPLORER(0),
    MINER(1),
    BUILDER(2);

    private final int code;

    BratAssignmentType(int code) {
        this.code = code;
    }

    public int getCode() {
        return code;
    }

    public static BratAssignmentType fromCode(int code) {
        for (BratAssignmentType type : BratAssignmentType.values()) {
            if (type.getCode() == code) {
                return type;
            }
        }
        // Util.logError("Invalid BratAssignmentType code: " + code);
        return BratAssignmentType.EXPLORER; // Default to explorer.
    }
}

final class IntLinkedList {
    private static final class Node {
        int val;
        Node next;
        
        Node(int v, Node n) {
            val = v;
            next = n;
        }
    }
    
    private Node head;
    private Node tail;
    private int sz;

    public IntLinkedList() {
        head = null;
        tail = null;
        sz = 0;
    }

    public void add(int v) {
        Node n = new Node(v, null);
        if (tail == null) {
            head = tail = n;
        } else {
            tail.next = n;
            tail = n;
        }
        sz++;
    }

    public int size() {
        return sz;
    }

    // Pops like a queue.
    public int pop_front() {
        if (head == null) {
            // // Util.logError("Attempting to pop from an empty list");
            return -1;
        }
        int val = head.val;
        head = head.next;
        if (head == null) {
            tail = null;
        }
        sz--;
        return val;
    }
}

final class ArrayList {
    int[] data;
    int size;

    public ArrayList(int initialCapacity) {
        data = new int[initialCapacity];
        size = 0;
    }
    
    // Push - O(1)
    public void push(int v) {
        if(size == data.length) {
            // resize
            int[] newData = new int[data.length * 2];
            System.arraycopy(data, 0, newData, 0, data.length);
            data = newData;
        }
        data[size] = v;
        size++;
    }
    
    // Pop - O(1)
    public int pop() {
        size--;
        return data[size];
    }

    public boolean isEmpty() {
        return size == 0;
    }
    
    // Peek - O(1)
    public int peek() {
        return data[size - 1];
    }
    
    // Size - O(1)
    public void clear() {
        size = 0;
    }
}

class Info {
    int sectorId;
    int invalidSymmetryIdx;
    int roundsToIgnoreUntil = -1;
    int lastRoundSqueaked = -1;

    public Info(int sectorId, int invalidSymmetryIdx) {
        this.sectorId = sectorId;
        this.invalidSymmetryIdx = invalidSymmetryIdx;
    }

    public static Info createSectorIdInfo(int sectorId) {
        return new Info(sectorId, -1);
    }

    public static Info createInvalidSymmetryInfo(int invalidSymmetryIdx) {
        return new Info(-1, invalidSymmetryIdx);
    }
}


final class InfoLinkedList {
    private static final class InfoNode {
        Info val;
        InfoNode next;
        
        InfoNode(Info v, InfoNode n) {
            val = v;
            next = n;
        }
    }
    
    private InfoNode head;
    private InfoNode tail;
    private int sz;

    public InfoLinkedList() {
        head = null;
        tail = null;
        sz = 0;
    }

    public void add(Info v) {
        InfoNode n = new InfoNode(v, null);
        if (tail == null) {
            head = tail = n;
        } else {
            tail.next = n;
            tail = n;
        }
        sz++;
    }

    public int size() {
        return sz;
    }

    public boolean isEmpty() {
        return sz == 0;
    }

    // Pops like a queue.
    public Info pop_front() {
        if (head == null) {
            // // Util.logError("Attempting to pop from an empty list");
            return null;
        }
        Info val = head.val;
        head = head.next;
        if (head == null) {
            tail = null;
        }
        sz--;
        return val;
    }

    public Info peek() {
        if (head == null) {
            // // Util.logError("Attempting to peek from an empty list");
            return null;
        }
        return head.val;
    }
}
