package com.fst.tothesky.item;

import com.fst.tothesky.client.DumplingWrapperItemRenderer;
import com.fst.tothesky.dumpling.DumplingFactory;
import com.fst.tothesky.registry.ModItems;
import com.simibubi.create.foundation.item.CustomUseEffectsItem;
import com.simibubi.create.foundation.item.render.SimpleCustomRenderer;
import net.createmod.catnip.data.TriState;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import java.util.function.Consumer;

public final class DumplingWrapperItem extends TooltipItem implements CustomUseEffectsItem {
    public DumplingWrapperItem(Properties properties) {
        super(properties, "dumpling_wrapper", 1);
    }

    public static ItemStack fillingInOtherHand(Player player, InteractionHand wrapperHand) {
        return wrapperHand == InteractionHand.MAIN_HAND ? player.getOffhandItem() : player.getMainHandItem();
    }

    private static boolean isDumpling(ItemStack stack) {
        return stack.is(ModItems.RAW_DUMPLING.get()) || stack.is(ModItems.COOKED_DUMPLING.get())
                || stack.is(ModItems.RAW_DUMPLING_PLATE.get()) || stack.is(ModItems.COOKED_DUMPLING_PLATE_ITEM.get());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack wrapper = player.getItemInHand(hand);
        ItemStack filling = fillingInOtherHand(player, hand);
        if (filling.isEmpty()) {
            return InteractionResultHolder.pass(wrapper);
        }
        if (isDumpling(filling)) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.literal("饺子皮已经足够厚了！"), true);
            }
            return InteractionResultHolder.fail(wrapper);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(wrapper);
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 16;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.EAT;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack wrapper, Level level, LivingEntity entity) {
        if (level.isClientSide || !(entity instanceof Player player)) {
            return wrapper;
        }
        // 完成时才从另一只手取一份，提前松手、切换物品或掉线都无需退料。
        ItemStack filling = fillingInOtherHand(player, player.getUsedItemHand());
        if (filling.isEmpty() || isDumpling(filling)) {
            return wrapper;
        }
        ItemStack raw = DumplingFactory.wrap(filling.copyWithCount(1), player.getName().getString());
        if (!player.getAbilities().instabuild) {
            filling.shrink(1);
            if (wrapper.getCount() == 1) {
                return raw;
            }
            wrapper.shrink(1);
        }
        player.getInventory().placeItemBackInInventory(raw);
        return wrapper;
    }

    // 砂纸借用进食的手部动作，包制时抑制进食音效和碎屑。
    @Override
    public TriState shouldTriggerUseEffects(ItemStack stack, LivingEntity entity) {
        return TriState.FALSE;
    }

    @Override
    public boolean triggerUseEffects(ItemStack stack, LivingEntity entity, int count, RandomSource random) {
        return true;
    }

    // 专用服加载物品类时必须剥离此方法，避免解析 Create 的客户端渲染器。
    @OnlyIn(Dist.CLIENT)
    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(SimpleCustomRenderer.create(this, new DumplingWrapperItemRenderer()));
    }
}
