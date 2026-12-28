package com.otectus.holycraft.faith.advancement;

import net.minecraft.advancements.CriteriaTriggers;

public final class PrayerCriteria {
    public static final PrayerCompletedTrigger PRAYER_COMPLETED = new PrayerCompletedTrigger();
    public static final RosaryCompletedTrigger ROSARY_COMPLETED = new RosaryCompletedTrigger();
    public static final ObjectBlessedTrigger OBJECT_BLESSED = new ObjectBlessedTrigger();
    public static final CharitableActionTrigger CHARITABLE_ACTION = new CharitableActionTrigger();
    public static final SacramentRecordedTrigger SACRAMENT_RECORDED = new SacramentRecordedTrigger();
    public static final ScriptureReadTrigger SCRIPTURE_READ = new ScriptureReadTrigger();

    public static void register() {
        CriteriaTriggers.register(PRAYER_COMPLETED);
        CriteriaTriggers.register(ROSARY_COMPLETED);
        CriteriaTriggers.register(OBJECT_BLESSED);
        CriteriaTriggers.register(CHARITABLE_ACTION);
        CriteriaTriggers.register(SACRAMENT_RECORDED);
        CriteriaTriggers.register(SCRIPTURE_READ);
    }

    private PrayerCriteria() {
    }
}
