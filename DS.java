package p2;

class RuleNode {
    String rule;
    RuleNode next;

    RuleNode(String rule) {
        this.rule = rule;
        this.next = null;
    }
}

class RuleLinkedList {
    RuleNode head;

    void addRule(String rule) {
        RuleNode newNode = new RuleNode(rule);
        if (head == null) {
            head = newNode;
        } else {
            RuleNode current = head;
            while (current.next != null) {
                current = current.next;
            }
            current.next = newNode;
        }
    }

    void displayRules() {
        System.out.println("=== Admission Rules ===");
        RuleNode current = head;
        int i = 1;
        while (current != null) {
            System.out.println(i + ". " + current.rule);
            current = current.next;
            i++;
        }
        System.out.println();
    }
}

class ActionNode {
    String action;
    ActionNode next;

    ActionNode(String action) {
        this.action = action;
        this.next = null;
    }
}

class ActionStack {
    private ActionNode top;

    public void push(String action) {
        ActionNode newNode = new ActionNode(action);
        newNode.next = top;
        top = newNode;
    }

    public String pop() {
        if (isEmpty()) return null;
        String action = top.action;
        top = top.next;
        return action;
    }

    public boolean isEmpty() {
        return top == null;
    }

    public void displayAll() {
        System.out.println("Last Admin Actions:");
        ActionNode current = top;
        while (current != null) {
            System.out.println("- " + current.action);
            current = current.next;
        }
    }
}

class StudentNode {
    String[] studentData;
    StudentNode next;

    StudentNode(String[] studentData) {
        this.studentData = studentData;
        this.next = null;
    }
}

class StudentQueue {
    private StudentNode front, rear;

    public void enqueue(String[] data) {
        StudentNode newNode = new StudentNode(data);
        if (rear == null) {
            front = rear = newNode;
        } else {
            rear.next = newNode;
            rear = newNode;
        }
    }

    public String[] dequeue() {
        if (isEmpty()) return null;
        String[] data = front.studentData;
        front = front.next;
        if (front == null) rear = null;
        return data;
    }

    public boolean isEmpty() {
        return front == null;
    }
}

