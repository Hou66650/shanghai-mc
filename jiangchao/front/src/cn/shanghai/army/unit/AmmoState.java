package cn.shanghai.army.unit;

/** Persistent ammunition state shared by soldiers and unmanned vehicles. */
public final class AmmoState {
    private final int capacity;
    private int remaining;

    public AmmoState(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("capacity must be positive");
        }
        this.capacity = capacity;
        this.remaining = capacity;
    }

    public int capacity() {
        return capacity;
    }

    public int remaining() {
        return remaining;
    }

    public boolean depleted() {
        return remaining == 0;
    }

    /** Returns false without going negative when the unit is already empty. */
    public boolean consumeOne() {
        if (remaining == 0) {
            return false;
        }
        remaining--;
        return true;
    }

    public void resupply() {
        remaining = capacity;
    }

    public void remaining(int value) {
        remaining = Math.max(0, Math.min(capacity, value));
    }
}
