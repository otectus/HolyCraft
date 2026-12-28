package com.otectus.holycraft.faith.sacramental;

import com.otectus.holycraft.config.ClientConfigAccess;
import com.otectus.holycraft.faith.power.PowerManager;
import com.otectus.holycraft.faith.sacramental.blessing.BlessingRecord;
import com.otectus.holycraft.faith.scripture.ScriptureCanon;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;

/**
 * The Holy Bible: the World English Bible, opened to read. Using it opens the reading screen
 * at its ribbon, or the table of contents when it has none. Sneak-used while blessed, it
 * focuses Ward like a medal.
 *
 * <p>The item carries only its ribbon. What the player has read is kept on their faith profile,
 * so a ribbon belongs to a book and progress belongs to its reader.</p>
 */
public class HolyBibleItem extends Item {
    public static final String RIBBON_TAG = "Ribbon";
    private static final ResourceLocation WARD = new ResourceLocation("holycraft", "ward");

    /** Where the ribbon lies: a book id, a 1-based chapter and a 1-based verse. */
    public record Ribbon(ResourceLocation book, int chapter, int verse) {
    }

    public HolyBibleItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown() && BlessingRecord.isBlessed(stack)) {
            if (player instanceof ServerPlayer serverPlayer) PowerManager.use(serverPlayer, WARD);
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        if (level.isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> com.otectus.holycraft.client.ClientHooks.openScriptureScreen(hand));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** A blessed Bible shows the glint; the blessing itself is the existing provenance record. */
    @Override
    public boolean isFoil(ItemStack stack) {
        return BlessingRecord.isBlessed(stack) || super.isFoil(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.holycraft.holy_bible.tooltip").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        tooltip.add(Component.translatable("item.holycraft.holy_bible.translation").withStyle(ChatFormatting.GRAY));
        Optional<Ribbon> ribbon = ribbon(stack);
        if (ribbon.isPresent()) {
            tooltip.add(Component.translatable("item.holycraft.holy_bible.ribbon",
                    Component.translatable(headerKey(level, ribbon.get().book())), ribbon.get().chapter())
                    .withStyle(ChatFormatting.DARK_RED));
        } else {
            tooltip.add(Component.translatable("item.holycraft.holy_bible.ribbon_none").withStyle(ChatFormatting.DARK_GRAY));
        }
        if (!ClientConfigAccess.hideEffectDescriptions()) {
            tooltip.add(Component.translatable("item.holycraft.holy_bible.effects_notice").withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    /** "Psalm" for Psalms, the title otherwise; the conventional key when the registry is absent. */
    private static String headerKey(@Nullable Level level, ResourceLocation book) {
        if (level != null) {
            Optional<ScriptureCanon.Book> found = ScriptureCanon.of(level.registryAccess()).book(book);
            if (found.isPresent()) return found.get().definition().chapterHeaderKey();
        }
        return "scripture." + book.getNamespace() + ".book." + book.getPath();
    }

    public static Optional<Ribbon> ribbon(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(RIBBON_TAG, Tag.TAG_COMPOUND)) return Optional.empty();
        CompoundTag ribbon = tag.getCompound(RIBBON_TAG);
        ResourceLocation book = ResourceLocation.tryParse(ribbon.getString("Book"));
        int chapter = ribbon.getInt("Chapter");
        int verse = ribbon.getInt("Verse");
        if (book == null || chapter < 1 || verse < 0) return Optional.empty();
        return Optional.of(new Ribbon(book, chapter, verse));
    }

    public static void setRibbon(ItemStack stack, Ribbon ribbon) {
        CompoundTag tag = new CompoundTag();
        tag.putString("Book", ribbon.book().toString());
        tag.putInt("Chapter", ribbon.chapter());
        tag.putInt("Verse", ribbon.verse());
        stack.getOrCreateTag().put(RIBBON_TAG, tag);
    }
}
