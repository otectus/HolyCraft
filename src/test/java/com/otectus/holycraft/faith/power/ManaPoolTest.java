package com.otectus.holycraft.faith.power;

import org.junit.Test;
import static org.junit.Assert.*;

public class ManaPoolTest {
    @Test public void malformedPersistenceCannotCreateNegativeOrOverflowedResources() {
        ManaPool pool = new ManaPool();
        pool.restore(-3, Integer.MAX_VALUE, -10, -20);
        assertEquals(0, pool.grace());
        assertEquals(ManaPool.HARD_LIMIT, pool.sin());
        assertEquals(0, pool.nextUse());
        pool.cap(100);
        assertEquals(100, pool.sin());
    }
    @Test public void rewardGateSurvivesSaveAndReconnectAndDifferentRewardAmounts() {
        ManaPool pool = new ManaPool();
        assertTrue(pool.reward(6, 100, 100, 1200));
        ManaPool reloaded = new ManaPool();
        reloaded.restore(pool.grace(), pool.sin(), pool.nextReward(), pool.nextUse());
        assertFalse(reloaded.reward(30, 100, 101, 1200));
        assertEquals(6, reloaded.grace());
        assertTrue(reloaded.reward(24, 100, 1300, 1200));
    }
    @Test public void rejectedSpendingDoesNotChangeBalanceOrCooldown() {
        ManaPool pool = new ManaPool();
        pool.restore(10, 20, 0, 0);
        assertFalse(pool.spend(false, 12, 10, 100));
        assertFalse(pool.spend(true, -1, 10, 100));
        assertEquals(10, pool.grace());
        assertEquals(20, pool.sin());
        assertEquals(0, pool.nextUse());
        assertTrue(pool.spend(true, 20, 10, 100));
        assertFalse(pool.spend(false, 1, 11, 100));
    }
    @Test public void extremeInputsSaturateAndNeverOverflow() {
        ManaPool pool = new ManaPool();
        assertTrue(pool.reward(Integer.MAX_VALUE, 100, 0, 20));
        assertEquals(100, pool.grace());
        assertTrue(pool.kindle(Integer.MAX_VALUE, 100, 0, 20));
        assertEquals(100, pool.sin());
        assertFalse(pool.kindle(1, 100, 100, 20));
        assertEquals(Long.MAX_VALUE, ManaPool.deadline(Long.MAX_VALUE - 1, 200));
    }
}
