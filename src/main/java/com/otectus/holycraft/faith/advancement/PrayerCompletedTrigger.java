package com.otectus.holycraft.faith.advancement;

import com.google.gson.JsonObject;
import com.otectus.holycraft.HolyCraft;
import net.minecraft.advancements.critereon.AbstractCriterionTriggerInstance;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.DeserializationContext;
import net.minecraft.advancements.critereon.MinMaxBounds;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.GsonHelper;

import javax.annotation.Nullable;

/**
 * Advancement criterion fired when a prayer is completed. Conditions:
 * optional {@code prayer} (a specific prayer id) and optional {@code total_count}
 * (bounds on the player's lifetime prayer completions).
 */
public class PrayerCompletedTrigger extends SimpleCriterionTrigger<PrayerCompletedTrigger.TriggerInstance> {
    public static final ResourceLocation ID = new ResourceLocation(HolyCraft.MOD_ID, "prayer_completed");

    @Override
    public ResourceLocation getId() {
        return ID;
    }

    @Override
    protected TriggerInstance createInstance(JsonObject json, ContextAwarePredicate predicate, DeserializationContext context) {
        ResourceLocation prayer = json.has("prayer")
                ? new ResourceLocation(GsonHelper.getAsString(json, "prayer"))
                : null;
        MinMaxBounds.Ints totalCount = MinMaxBounds.Ints.fromJson(json.get("total_count"));
        return new TriggerInstance(predicate, prayer, totalCount);
    }

    public void trigger(ServerPlayer player, ResourceLocation prayerId, int totalCompleted) {
        this.trigger(player, instance -> instance.matches(prayerId, totalCompleted));
    }

    public static class TriggerInstance extends AbstractCriterionTriggerInstance {
        @Nullable
        private final ResourceLocation prayer;
        private final MinMaxBounds.Ints totalCount;

        public TriggerInstance(ContextAwarePredicate predicate, @Nullable ResourceLocation prayer, MinMaxBounds.Ints totalCount) {
            super(ID, predicate);
            this.prayer = prayer;
            this.totalCount = totalCount;
        }

        public boolean matches(ResourceLocation prayerId, int totalCompleted) {
            if (this.prayer != null && !this.prayer.equals(prayerId)) {
                return false;
            }
            return this.totalCount.matches(totalCompleted);
        }
    }
}
