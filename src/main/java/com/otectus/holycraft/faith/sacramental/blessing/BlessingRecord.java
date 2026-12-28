package com.otectus.holycraft.faith.sacramental.blessing;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * The provenance a completed rite leaves on an item stack: which rite, on whose authority,
 * by whom, when, and where. It is deliberately a record of an event and not a property of
 * the item — nothing reads it back as a bonus, and the only consumer besides the tooltip is
 * the "is this water blessed" check on a vessel.
 */
public record BlessingRecord(
        int schemaVersion,
        ResourceLocation rite,
        String authority,
        @Nullable UUID ministerUuid,
        @Nullable String ministerName,
        long gameTime,
        String dimension) {

    /** Tag element on the stack that holds everything below. */
    public static final String TAG = "HolyCraftBlessing";
    public static final int CURRENT_SCHEMA_VERSION = 1;

    private static final String KEY_SCHEMA_VERSION = "SchemaVersion";
    private static final String KEY_RITE = "Rite";
    private static final String KEY_AUTHORITY = "Authority";
    private static final String KEY_MINISTER_UUID = "MinisterUuid";
    private static final String KEY_MINISTER_NAME = "MinisterName";
    private static final String KEY_GAME_TIME = "GameTime";
    private static final String KEY_DIMENSION = "Dimension";

    public static boolean isBlessed(ItemStack stack) {
        return read(stack).isPresent();
    }

    public static Optional<BlessingRecord> read(ItemStack stack) {
        CompoundTag tag = stack.getTagElement(TAG);
        if (tag == null || !tag.contains(KEY_RITE)) {
            return Optional.empty();
        }
        ResourceLocation rite = ResourceLocation.tryParse(tag.getString(KEY_RITE));
        if (rite == null || tag.getInt(KEY_SCHEMA_VERSION) != CURRENT_SCHEMA_VERSION
                || tag.getString(KEY_AUTHORITY).isBlank()
                || ResourceLocation.tryParse(tag.getString(KEY_DIMENSION)) == null) {
            return Optional.empty();
        }
        return Optional.of(new BlessingRecord(
                tag.getInt(KEY_SCHEMA_VERSION),
                rite,
                tag.getString(KEY_AUTHORITY),
                tag.hasUUID(KEY_MINISTER_UUID) ? tag.getUUID(KEY_MINISTER_UUID) : null,
                tag.contains(KEY_MINISTER_NAME) ? tag.getString(KEY_MINISTER_NAME) : null,
                tag.getLong(KEY_GAME_TIME),
                tag.getString(KEY_DIMENSION)));
    }

    public static void write(ItemStack stack, BlessingRecord record) {
        CompoundTag tag = stack.getOrCreateTagElement(TAG);
        tag.putInt(KEY_SCHEMA_VERSION, record.schemaVersion());
        tag.putString(KEY_RITE, record.rite().toString());
        tag.putString(KEY_AUTHORITY, record.authority());
        if (record.ministerUuid() != null) {
            tag.putUUID(KEY_MINISTER_UUID, record.ministerUuid());
        }
        if (record.ministerName() != null) {
            tag.putString(KEY_MINISTER_NAME, record.ministerName());
        }
        tag.putLong(KEY_GAME_TIME, record.gameTime());
        tag.putString(KEY_DIMENSION, record.dimension());
    }

    /**
     * The provenance lines for a tooltip: always who blessed it under which rite, and the
     * dimension as well when the player has advanced tooltips on. Rite titles come from the
     * datapack, so the id is shown when the rite is no longer loaded.
     */
    public static List<Component> tooltipLines(ItemStack stack, boolean advanced) {
        Optional<BlessingRecord> record = read(stack);
        if (record.isEmpty()) {
            return List.of();
        }
        BlessingRecord blessing = record.get();
        List<Component> lines = new ArrayList<>(2);
        Component riteTitle = Component.translatable(riteTitleKey(blessing.rite()));
        String minister = blessing.ministerName() == null ? "" : blessing.ministerName();
        lines.add(Component.translatable("holycraft.blessing.tooltip", riteTitle, minister)
                .withStyle(ChatFormatting.GOLD));
        if (advanced) {
            lines.add(Component.translatable("holycraft.blessing.tooltip.dimension", blessing.dimension())
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
        return lines;
    }

    /** Lang key convention for a rite title, mirroring the datapack's own title_key. */
    public static String riteTitleKey(ResourceLocation riteId) {
        return "blessing_rite." + riteId.getNamespace() + "." + riteId.getPath() + ".title";
    }
}
