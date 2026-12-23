package com.fst.tothesky.dumpling;

import com.fst.tothesky.ToTheSky;
import com.fst.tothesky.registry.ModItems;
import com.simibubi.create.AllSoundEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import vectorwing.farmersdelight.common.block.entity.CookingPotBlockEntity;

@Mod.EventBusSubscriber(modid = ToTheSky.MODID)
public final class DumplingInteractions {
    private DumplingInteractions() {}

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onUse(PlayerInteractEvent.RightClickBlock event) {
        ItemStack held = event.getItemStack();
        if ((!held.is(ModItems.RAW_DUMPLING.get()) && !held.is(ModItems.RAW_DUMPLING_PLATE.get()))
                || event.getEntity().isSpectator()
                || event.getUseBlock() == Event.Result.DENY || event.getUseItem() == Event.Result.DENY
                || !ModList.get().isLoaded("farmersdelight")) {
            return;
        }
        if (FarmersDelight.use(event.getLevel().getBlockEntity(event.getPos()), event.getEntity(), held)) {
            event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
            event.setCanceled(true);
        }
    }

    public static void particles(ServerLevel level, BlockPos pos) {
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.7, pos.getZ() + 0.5,
                3, 0.2, 0.2, 0.2, 0);
    }

    // 隔离可选依赖，未安装农夫乐事时事件订阅类仍然可以加载。
    private static final class FarmersDelight {
        static boolean use(BlockEntity entity, Player player, ItemStack held) {
            if (entity instanceof CookingPotBlockEntity pot) {
                if (pot.getLevel() instanceof ServerLevel level) {
                    cook(level, pot, player, held);
                }
                return true;
            }
            return false;
        }

        private static void cook(ServerLevel level, CookingPotBlockEntity pot, Player player, ItemStack held) {
            boolean plate = held.is(ModItems.RAW_DUMPLING_PLATE.get());
            ItemStack result = DumplingFactory.prepare(held);
            if (result == null) {
                player.displayClientMessage(Component.literal(plate ? "这盘生饺子好像没有馅呢……" : "这个生饺子好像没有馅呢……"), true);
                return;
            }
            DumplingCooking.ejectInputs(pot, 0);
            ItemStack input = held.split(1);
            pot.getInventory().setStackInSlot(0, input);
            ((DumplingCooking.Pot) pot).tothesky$startCooking(new DumplingCooking(input, result));
            AllSoundEvents.MIXING.playOnServer(level, pot.getBlockPos(), 0.5F, 0.9F + level.random.nextFloat() * 0.1F);
            String message = (plate ? "一盘饺子" : "饺子") + "已入锅，预计需要 " + DumplingCooking.COOK_SECONDS + " 秒来煮熟！";
            player.displayClientMessage(Component.literal(message), true);
        }
    }
}
