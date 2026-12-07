package com.aura.launcher;

final class AppPages {
    static final int MIN_CELL_HEIGHT = 70;
    private int index;
    private int capacity = 24;

    void reset() { index = 0; }
    int index() { return index; }

    void resize(int slots) {
        int first = first();
        capacity = Math.max(1, slots);
        index = first / capacity;
    }

    int first() { return index * capacity; }

    int count(int size) { return Math.max(1, (size + capacity - 1) / capacity); }

    boolean goTo(int requested, int size) {
        int target = Math.max(0, Math.min(count(size) - 1, requested));
        boolean changed = index != target;
        index = target;
        return changed;
    }
}
