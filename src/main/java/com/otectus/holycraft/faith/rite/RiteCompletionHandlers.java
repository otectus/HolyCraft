package com.otectus.holycraft.faith.rite;

import com.otectus.holycraft.HolyCraft;
import com.otectus.holycraft.church.DedicationCompletion;
import com.otectus.holycraft.faith.sacrament.AnointingCompletion;
import com.otectus.holycraft.faith.sacrament.BaptismCompletion;
import com.otectus.holycraft.faith.sacrament.ConfirmationCompletion;
import com.otectus.holycraft.faith.sacrament.HolyOrdersCompletion;
import com.otectus.holycraft.faith.sacrament.MatrimonyCompletion;
import com.otectus.holycraft.faith.sacrament.PenanceCompletion;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * The handlers a rite may end in, keyed by {@code completion.record_type}. The map is
 * hard-coded on purpose: a datapack may describe the shape of a rite, but not what writing
 * one means.
 */
public final class RiteCompletionHandlers {
    private static final Map<ResourceLocation, RiteCompletionHandler> HANDLERS = new HashMap<>();

    static {
        register(new ResourceLocation(HolyCraft.MOD_ID, "baptism"), BaptismCompletion.INSTANCE);
        register(new ResourceLocation(HolyCraft.MOD_ID, "confirmation"), ConfirmationCompletion.INSTANCE);
        register(new ResourceLocation(HolyCraft.MOD_ID, "penance"), PenanceCompletion.INSTANCE);
        register(new ResourceLocation(HolyCraft.MOD_ID, "anointing"), AnointingCompletion.INSTANCE);
        register(new ResourceLocation(HolyCraft.MOD_ID, "dedication"), DedicationCompletion.INSTANCE);
        register(new ResourceLocation(HolyCraft.MOD_ID, "holy_orders/diaconate"), HolyOrdersCompletion.INSTANCE);
        register(new ResourceLocation(HolyCraft.MOD_ID, "holy_orders/presbyterate"), HolyOrdersCompletion.INSTANCE);
        register(new ResourceLocation(HolyCraft.MOD_ID, "holy_orders/episcopate"), HolyOrdersCompletion.INSTANCE);
        register(new ResourceLocation(HolyCraft.MOD_ID, "matrimony"), MatrimonyCompletion.INSTANCE);
    }

    public static void register(ResourceLocation recordType, RiteCompletionHandler handler) {
        HANDLERS.put(recordType, handler);
    }

    public static Optional<RiteCompletionHandler> get(ResourceLocation recordType) {
        return Optional.ofNullable(HANDLERS.get(recordType));
    }

    private RiteCompletionHandlers() {
    }
}
