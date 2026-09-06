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
 * Advancement criterion fired when a full mystery set is completed. Conditions:
 * optional {@code mystery_set} (a specific set id) and optional {@code count}
 * (bounds on how many times that set has been completed).
 */
public class RosaryCompletedTrigger extends SimpleCriterionTrigger<RosaryCompletedTrigger.TriggerInstance> {
    public static final ResourceLocation ID = new ResourceLocation(HolyCraft.MOD_ID, "rosary_completed");

    @Override
    public ResourceLocation getId() {
        return ID;
    }

    @Override
    protected TriggerInstance createInstance(JsonObject json, ContextAwarePredicate predicate, DeserializationContext context) {
        ResourceLocation mysterySet = json.has("mystery_set")
                ? new ResourceLocation(GsonHelper.getAsString(json, "mystery_set"))
                : null;
        MinMaxBounds.Ints count = MinMaxBounds.Ints.fromJson(json.get("count"));
        return new TriggerInstance(predicate, mysterySet, count);
    }

    public void trigger(ServerPlayer player, ResourceLocation mysterySetId, int completions) {
        this.trigger(player, instance -> instance.matches(mysterySetId, completions));
    }

    public static class TriggerInstance extends AbstractCriterionTriggerInstance {
        @Nullable
        private final ResourceLocation mysterySet;
        private final MinMaxBounds.Ints count;

        public TriggerInstance(ContextAwarePredicate predicate, @Nullable ResourceLocation mysterySet, MinMaxBounds.Ints count) {
            super(ID, predicate);
            this.mysterySet = mysterySet;
            this.count = count;
        }

        public boolean matches(ResourceLocation mysterySetId, int completions) {
            if (this.mysterySet != null && !this.mysterySet.equals(mysterySetId)) {
                return false;
            }
            return this.count.matches(completions);
        }
    }
}
