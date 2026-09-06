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
 * Advancement criterion fired when an object receives a blessing. Optional condition:
 * {@code rite} (a specific blessing rite id).
 */
public class ObjectBlessedTrigger extends SimpleCriterionTrigger<ObjectBlessedTrigger.TriggerInstance> {
    public static final ResourceLocation ID = new ResourceLocation(HolyCraft.MOD_ID, "object_blessed");

    @Override
    public ResourceLocation getId() {
        return ID;
    }

    @Override
    protected TriggerInstance createInstance(JsonObject json, ContextAwarePredicate predicate, DeserializationContext context) {
        ResourceLocation rite = json.has("rite")
                ? new ResourceLocation(GsonHelper.getAsString(json, "rite"))
                : null;
        return new TriggerInstance(predicate, rite);
    }

    public void trigger(ServerPlayer player, ResourceLocation riteId) {
        this.trigger(player, instance -> instance.matches(riteId));
    }

    public static class TriggerInstance extends AbstractCriterionTriggerInstance {
        @Nullable
        private final ResourceLocation rite;

        public TriggerInstance(ContextAwarePredicate predicate, @Nullable ResourceLocation rite) {
            super(ID, predicate);
            this.rite = rite;
        }

        public boolean matches(ResourceLocation riteId) {
            return this.rite == null || this.rite.equals(riteId);
        }
    }
}
