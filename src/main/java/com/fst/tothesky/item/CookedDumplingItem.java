package com.fst.tothesky.item;

import com.fst.tothesky.ToTheSky;
import com.fst.tothesky.registry.ModNbt;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 饺子：吃下后按馅料生效。
 *
 * <p>两条分支（移植自 {@code dumpling_making.js} 的 {@code ItemEvents.foodEaten}）：
 * <ul>
 *   <li><b>可食用馅料</b>：委托馅料自己的 {@link Item#finishUsingItem}，让玩家真的吃下该物品——
 *       数值、含概率的药水效果、进食进度、打嗝音效、容器返还乃至紫颂果传送等自定义逻辑
 *       全部按原版执行（不是简单复制 foodProperties）；产生的容器（如碗）回收到背包。</li>
 *   <li><b>不可食用馅料</b>：TNT 点燃后不破坏方块，其他物品原样给玩家一份。</li>
 * </ul>
 *
 * <p>没有馅料（裸饺子）时什么都不做。
 */
@Mod.EventBusSubscriber(modid = ToTheSky.MODID)
public class CookedDumplingItem extends Item {
    private static final String DUMPLING_TNT = ToTheSky.MODID + ":dumpling_tnt";

    public CookedDumplingItem(Properties properties) {
        super(properties);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        // 先读馅料：super 会把饺子栈消耗掉
        ItemStack filling = ModNbt.getFilling(stack);
        ItemStack result = super.finishUsingItem(stack, level, entity);
        if (filling.isEmpty() || !(level instanceof ServerLevel) || !(entity instanceof ServerPlayer player)) {
            return result;
        }
        if (filling.isEdible() || filling.getFoodProperties(player) != null) {
            ItemStack leftover = filling.getItem().finishUsingItem(filling.copyWithCount(1), level, player);
            if (!leftover.isEmpty()) {
                player.getInventory().placeItemBackInInventory(leftover);
            }
        } else if (filling.is(Items.TNT)) {
            PrimedTnt tnt = new PrimedTnt(level, player.getX(), player.getY() + 0.5, player.getZ(), null);
            tnt.setFuse(78);
            tnt.getPersistentData().putBoolean(DUMPLING_TNT, true);
            player.displayClientMessage(Component.literal("你听到了滋滋滋的声响………").withStyle(ChatFormatting.DARK_RED), true);
            level.playSound(null, tnt.blockPosition(), SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1, 1);
            level.addFreshEntity(tnt);
        } else {
            player.getInventory().placeItemBackInInventory(filling.copyWithCount(1));
        }
        return result;
    }

    /** 标记随实体存档，卸载区块不会让假 TNT 恢复成破坏方块的普通 TNT。 */
    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Start event) {
        var explosion = event.getExplosion();
        if (explosion.interactsWithBlocks() && explosion.getDirectSourceEntity() instanceof PrimedTnt tnt
                && tnt.getPersistentData().getBoolean(DUMPLING_TNT)) {
            event.setCanceled(true);
            var pos = explosion.getPosition();
            tnt.level().explode(tnt, pos.x, pos.y, pos.z, 4.0F, Level.ExplosionInteraction.NONE);
        }
    }
}
