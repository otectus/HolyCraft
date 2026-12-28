package com.otectus.holycraft.faith.power;

/** Bounded fictional resources. No moral judgements, actors, places, or activity log. */
public final class ManaPool {
    public static final int HARD_LIMIT = 10000;
    private int grace;
    private int sin;
    private long nextReward;
    private long nextUse;

    public int grace() { return grace; }
    public int sin() { return sin; }
    public long nextReward() { return nextReward; }
    public long nextUse() { return nextUse; }

    public void restore(int grace, int sin, long nextReward, long nextUse) {
        this.grace = clamp(grace, HARD_LIMIT);
        this.sin = clamp(sin, HARD_LIMIT);
        this.nextReward = Math.max(0, nextReward);
        this.nextUse = Math.max(0, nextUse);
    }

    public void cap(int capacity) {
        grace = clamp(grace, capacity);
        sin = clamp(sin, capacity);
    }

    public boolean reward(int amount, int capacity, long now, int interval) {
        if (amount <= 0 || now < nextReward) return false;
        cap(capacity);
        int before = grace;
        grace = (int) Math.min(Math.max(0, Math.min(capacity, HARD_LIMIT)), (long) grace + amount);
        if (before == grace) return false;
        nextReward = deadline(now, interval);
        return true;
    }

    public boolean spend(boolean useSin, int cost, long now, int cooldown) {
        if (cost <= 0 || now < nextUse || (useSin ? sin : grace) < cost) return false;
        if (useSin) sin -= cost; else grace -= cost;
        nextUse = deadline(now, cooldown);
        return true;
    }

    public boolean kindle(int amount, int capacity, long now, int cooldown) {
        cap(capacity);
        int boundedCapacity = Math.max(0, Math.min(capacity, HARD_LIMIT));
        if (amount <= 0 || now < nextUse || sin >= boundedCapacity) return false;
        sin = (int) Math.min(boundedCapacity, (long) sin + amount);
        nextUse = deadline(now, cooldown);
        return true;
    }

    public static long deadline(long now, int interval) {
        long safeNow = Math.max(0, now);
        return safeNow > Long.MAX_VALUE - Math.max(0, interval)
                ? Long.MAX_VALUE : safeNow + Math.max(0, interval);
    }

    private static int clamp(int value, int capacity) {
        return Math.max(0, Math.min(value, Math.max(0, Math.min(capacity, HARD_LIMIT))));
    }
}
