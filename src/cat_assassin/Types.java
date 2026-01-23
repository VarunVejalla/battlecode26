package cat_assassin;

import battlecode.common.*;

enum SymmetryType {
    HORIZONTAL,
    VERTICAL,
    ROTATIONAL
}

class LocalMapInfo {
    MapInfo mapInfo;
    int symInfo;
    int state; // Used in bugnav
    int catTrapPlacedRound = -1;
    int catLoc = -1;

    public LocalMapInfo(MapInfo mapInfo, int symInfo, int state) {
        this.symInfo = symInfo;
        this.state = state;
        this.mapInfo = mapInfo;
    }
}

enum BratAssignmentType {
    EXPLORER(0),
    MINER(1);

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
        Util.logError("Invalid BratAssignmentType code: " + code);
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
            Util.logError("Attempting to pop from an empty list");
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

class IntPair {
    int first;
    int second;

    public IntPair(int first, int second) {
        this.first = first;
        this.second = second;
    }
}

final class IntPairLinkedList {
    private static final class IntPairLinkedListNode {
        IntPair val;
        IntPairLinkedListNode next;
        
        IntPairLinkedListNode(IntPair v, IntPairLinkedListNode n) {
            val = v;
            next = n;
        }
    }
    
    private IntPairLinkedListNode head;
    private IntPairLinkedListNode tail;
    private int sz;

    public IntPairLinkedList() {
        head = null;
        tail = null;
        sz = 0;
    }

    public void add(int v, int v2) {
        IntPairLinkedListNode n = new IntPairLinkedListNode(new IntPair(v, v2), null);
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
    public IntPair pop_front() {
        if (head == null) {
            Util.logError("Attempting to pop from an empty list");
            return null;
        }
        IntPair val = head.val;
        head = head.next;
        if (head == null) {
            tail = null;
        }
        sz--;
        return val;
    }

    // Loops through to find.
    public IntPair getByKey(int first) {
        if (head == null) {
            return null;
        }
        IntPairLinkedListNode curr = head;
        while(curr != null) {
            if (curr.val.first == first) {
                return curr.val;
            }
            curr = curr.next;
        }
        return null;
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
