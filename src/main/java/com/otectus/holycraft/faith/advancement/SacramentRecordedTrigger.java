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
 * Advancement criterion fired when a sacrament record is written onto a player's profile.
 * Optional condition: {@code sacrament} (a specific sacrament id).
 */
public class SacramentRecordedTrigger extends SimpleCriterionTrigger<SacramentRecordedTrigger.TriggerInstance> {
    public static final ResourceLocation ID = new ResourceLocation(HolyCraft.MOD_ID, "sacrament_recorded");

    @Override
    public ResourceLocation getId() {
        return ID;
    }

    @Override
    protected TriggerInstance createInstance(JsonObject json, ContextAwarePredicate predicate, DeserializationContext context) {
        ResourceLocation sacrament = json.has("sacrament")
                ? new ResourceLocation(GsonHelper.getAsString(json, "sacrament"))
                : null;
        return new TriggerInstance(predicate, sacrament);
    }

    public void trigger(ServerPlayer player, ResourceLocation sacramentId) {
        this.trigger(player, instance -> instance.matches(sacramentId));
    }

    public static class TriggerInstance extends AbstractCriterionTriggerInstance {
        @Nullable
        private final ResourceLocation sacrament;

        public TriggerInstance(ContextAwarePredicate predicate, @Nullable ResourceLocation sacrament) {
            super(ID, predicate);
            this.sacrament = sacrament;
        }

        public boolean matches(ResourceLocation sacramentId) {
            return this.sacrament == null || this.sacrament.equals(sacramentId);
        }
    }
}
