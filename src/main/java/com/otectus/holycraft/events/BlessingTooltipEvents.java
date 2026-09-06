package com.otectus.holycraft.events;

import com.otectus.holycraft.HolyCraft;
import com.otectus.holycraft.faith.sacramental.blessing.BlessingRecord;
import net.minecraft.network.chat.Component;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/**
 * Shows the provenance of a blessed item wherever it appears. Any item may carry a
 * blessing record, so the line is added here rather than in each item class.
 *
 * <p>{@code ItemTooltipEvent} only ever fires on the client, but it is a common-side event
 * type and nothing here touches a client class, so this stays in the common package.</p>
 */
@Mod.EventBusSubscriber(modid = HolyCraft.MOD_ID)
public final class BlessingTooltipEvents {

    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {
        List<Component> lines = BlessingRecord.tooltipLines(event.getItemStack(), event.getFlags().isAdvanced());
        event.getToolTip().addAll(lines);
    }

    private BlessingTooltipEvents() {
    }
}
