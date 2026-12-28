package com.otectus.holycraft.faith.sacramental;

import com.otectus.holycraft.faith.player.FaithCapabilities;
import com.otectus.holycraft.faith.player.FaithProfile;
import com.otectus.holycraft.faith.player.RosaryBookmark;
import com.otectus.holycraft.faith.prayer.PrayerSessionManager;
import com.otectus.holycraft.faith.rosary.RosarySessionManager;
import com.otectus.holycraft.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * What a lit devotional candle is being burned for. The intention is one of the
 * predefined ids of {@code ModDataRegistries.INTENTIONS} — never free text, and never
 * anybody else's business. It is a record and nothing else: a candle grants no bonus, no
 * pacing, no effect and no count to anyone praying beside it.
 *
 * <p>Candles placed before this block entity existed have none at all, so every read
 * must tolerate null.</p>
 */
public class DevotionalCandleBlockEntity extends BlockEntity {
    private static final String KEY_INTENTION = "Intention";

    /** How far from a praying player a lit candle is looked for. Deliberately arm's reach. */
    private static final int SEARCH_RADIUS = 4;

    /** The predefined intention this candle was lit for, or null when it was lit for none. */
    @Nullable
    private ResourceLocation intentionId;

    public DevotionalCandleBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DEVOTIONAL_CANDLE.get(), pos, state);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (intentionId != null) {
            tag.putString(KEY_INTENTION, intentionId.toString());
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        intentionId = tag.contains(KEY_INTENTION, Tag.TAG_STRING)
                ? ResourceLocation.tryParse(tag.getString(KEY_INTENTION))
                : null;
    }

    public Optional<ResourceLocation> intentionId() {
        return Optional.ofNullable(intentionId);
    }

    /** Sets what this candle is burning for; null is a candle lit for no stated intention. */
    public void setIntention(@Nullable ResourceLocation intentionId) {
        this.intentionId = com.otectus.holycraft.config.HolyCraftServerConfig.STORE_INTENTIONS.get() ? intentionId : null;
        setChanged();
    }

    /**
     * The intention the player most recently chose in the prayer book, read from the
     * devotion they are in or, failing that, from the place they set their rosary down
     * at. There is no prompt at the candle: the closed set of intentions is chosen in the
     * book, and the candle only remembers the last choice made there.
     */
    public static Optional<ResourceLocation> recentIntention(Player player) {
        Optional<ResourceLocation> praying = RosarySessionManager.session(player.getUUID())
                .flatMap(session -> session.intentionId());
        if (praying.isPresent()) {
            return praying;
        }
        Optional<ResourceLocation> prayer = PrayerSessionManager.session(player.getUUID())
                .flatMap(session -> session.intentionId());
        if (prayer.isPresent()) {
            return prayer;
        }
        return player.getCapability(FaithCapabilities.FAITH_PROFILE).resolve()
                .map(FaithProfile::rosaryBookmark)
                .flatMap(RosaryBookmark::intentionId);
    }

    /**
     * The intention of the nearest lit candle within {@link #SEARCH_RADIUS} of {@code center},
     * if one is burning there for a stated intention.
     */
    public static Optional<ResourceLocation> nearbyIntention(Level level, BlockPos center) {
        ResourceLocation found = null;
        double nearest = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-SEARCH_RADIUS, -SEARCH_RADIUS, -SEARCH_RADIUS),
                center.offset(SEARCH_RADIUS, SEARCH_RADIUS, SEARCH_RADIUS))) {
            if (!level.hasChunkAt(pos)) continue;
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof DevotionalCandleBlock) || !state.getValue(DevotionalCandleBlock.LIT)) {
                continue;
            }
            double distance = pos.distSqr(center);
            if (distance >= nearest) {
                continue;
            }
            ResourceLocation intention = of(level, pos).flatMap(DevotionalCandleBlockEntity::intentionId).orElse(null);
            if (intention != null) {
                found = intention;
                nearest = distance;
            }
        }
        return Optional.ofNullable(found);
    }

    /** The candle entity at {@code pos}, absent for a candle placed before they existed. */
    public static Optional<DevotionalCandleBlockEntity> of(BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof DevotionalCandleBlockEntity candle
                ? Optional.of(candle)
                : Optional.empty();
    }
}
