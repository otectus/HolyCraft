package com.otectus.holycraft.faith.advancement;

import com.google.gson.JsonObject;
import com.otectus.holycraft.HolyCraft;
import net.minecraft.advancements.critereon.AbstractCriterionTriggerInstance;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.DeserializationContext;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.GsonHelper;

import javax.annotation.Nullable;

/**
 * Advancement criterion fired when a charitable action is recorded. Optional condition:
 * {@code action} (a specific action id).
 */
public class CharitableActionTrigger extends SimpleCriterionTrigger<CharitableActionTrigger.TriggerInstance> {
    public static final ResourceLocation ID = new ResourceLocation(HolyCraft.MOD_ID, "charitable_action");

    @Override
    public ResourceLocation getId() {
        return ID;
    }

    @Override
    protected TriggerInstance createInstance(JsonObject json, ContextAwarePredicate predicate, DeserializationContext context) {
        ResourceLocation action = json.has("action")
                ? new ResourceLocation(GsonHelper.getAsString(json, "action"))
                : null;
        return new TriggerInstance(predicate, action);
    }

    public void trigger(ServerPlayer player, ResourceLocation actionId) {
        this.trigger(player, instance -> instance.matches(actionId));
    }

    public static class TriggerInstance extends AbstractCriterionTriggerInstance {
        @Nullable
        private final ResourceLocation action;

        public TriggerInstance(ContextAwarePredicate predicate, @Nullable ResourceLocation action) {
            super(ID, predicate);
            this.action = action;
        }

        public boolean matches(ResourceLocation actionId) {
            return this.action == null || this.action.equals(actionId);
        }
    }
}
