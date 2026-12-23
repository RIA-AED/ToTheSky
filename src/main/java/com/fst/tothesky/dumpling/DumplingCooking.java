package com.fst.tothesky.dumpling;

import com.fst.tothesky.ToTheSky;
import com.fst.tothesky.registry.ModItems;
import com.fst.tothesky.util.DelayedTasks;
import com.simibubi.create.AllSoundEvents;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.items.ItemStackHandler;
import vectorwing.farmersdelight.common.block.entity.CookingPotBlockEntity;
import vectorwing.farmersdelight.common.crafting.CookingPotRecipe;
import vectorwing.farmersdelight.common.utility.ItemUtils;

/** 一次右键只煮一只或一盘。快照独立于厨锅内会被消耗的栈。 */
public record DumplingCooking(ItemStack input, CookingPotRecipe recipe) {
    public static final int COOK_SECONDS = 20;

    public interface Pot {
        void tothesky$startCooking(DumplingCooking cooking);
    }

    public DumplingCooking(ItemStack raw, ItemStack result) {
        this(raw.copy(), new CookingPotRecipe(ResourceLocation.fromNamespaceAndPath(ToTheSky.MODID,
                        raw.is(ModItems.RAW_DUMPLING_PLATE.get()) ? "cooking_dumpling_plate" : "cooking_dumpling"),
                "", null, NonNullList.of(Ingredient.EMPTY, Ingredient.of(raw.getItem())),
                result, ItemStack.EMPTY, 0, COOK_SECONDS * SharedConstants.TICKS_PER_SECOND));
    }

    /** 只退回原料槽，不动成品、容器或输出槽。 */
    public static void ejectInputs(CookingPotBlockEntity pot, int first) {
        ItemStackHandler inventory = pot.getInventory();
        for (int slot = first; slot < CookingPotBlockEntity.MEAL_DISPLAY_SLOT; slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                inventory.setStackInSlot(slot, ItemStack.EMPTY);
                BlockPos pos = pot.getBlockPos();
                ItemUtils.spawnItemEntity(pot.getLevel(), stack, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5,
                        0, 0.1, 0);
            }
        }
    }

    public static void finish(ServerLevel level, BlockPos pos) {
        AllSoundEvents.SCHEMATICANNON_FINISH.playOnServer(level, pos, 1, 1.2F);
        DelayedTasks.schedule(level.getServer(), 6,
                () -> AllSoundEvents.SCHEMATICANNON_FINISH.playOnServer(level, pos, 1, 0.9F));
        DumplingInteractions.particles(level, pos);
    }
}
