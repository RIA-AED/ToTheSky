package com.fst.tothesky.mixin;

import com.fst.tothesky.ToTheSky;
import com.fst.tothesky.dumpling.DumplingCooking;
import com.fst.tothesky.dumpling.DumplingFactory;
import com.fst.tothesky.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.items.wrapper.RecipeWrapper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vectorwing.farmersdelight.common.block.entity.CookingPotBlockEntity;
import vectorwing.farmersdelight.common.crafting.CookingPotRecipe;

import java.util.Optional;

/** 仅给右键入锅的饺子提供动态配方。进度、消耗和出餐仍由农夫乐事的 cookingTick 驱动。 */
@Pseudo
@Mixin(targets = "vectorwing.farmersdelight.common.block.entity.CookingPotBlockEntity", remap = false)
public abstract class DumplingCookingPotMixin implements DumplingCooking.Pot {
    @Shadow private int cookTime;
    @Unique private static final String tothesky$ACTIVE = ToTheSky.MODID + ":cooking_dumpling";
    @Unique private DumplingCooking tothesky$cooking;
    @Unique private boolean tothesky$loaded;

    @Override
    public void tothesky$startCooking(DumplingCooking cooking) {
        CookingPotBlockEntity pot = (CookingPotBlockEntity) (Object) this;
        tothesky$loaded = true;
        tothesky$cooking = cooking;
        cookTime = 0;
        pot.getPersistentData().putBoolean(tothesky$ACTIVE, true);
        pot.setChanged();
    }

    @Unique
    private void tothesky$stop(CookingPotBlockEntity pot) {
        tothesky$cooking = null;
        cookTime = 0;
        pot.getPersistentData().remove(tothesky$ACTIVE);
        pot.setChanged();
    }

    @Inject(method = "cookingTick", at = @At("HEAD"))
    private static void tothesky$beforeTick(Level level, BlockPos pos, BlockState state, CookingPotBlockEntity pot,
                                             CallbackInfo ci) {
        DumplingCookingPotMixin self = (DumplingCookingPotMixin) (Object) pot;
        if (!self.tothesky$loaded) {
            self.tothesky$loaded = true;
            // FD 已保存输入和进度，区块重新加载时只需重建动态配方。
            if (pot.getPersistentData().getBoolean(tothesky$ACTIVE)) {
                ItemStack raw = pot.getInventory().getStackInSlot(0);
                var result = DumplingFactory.prepare(raw);
                if (result == null) {
                    self.tothesky$stop(pot);
                } else {
                    self.tothesky$cooking = new DumplingCooking(raw, result);
                }
            }
        }
        if (self.tothesky$cooking == null) {
            return;
        }
        if (!ItemStack.matches(self.tothesky$cooking.input(), pot.getInventory().getStackInSlot(0)) || !pot.isHeated()) {
            self.tothesky$stop(pot);
            return;
        }
        DumplingCooking.ejectInputs(pot, 1);
    }

    @Inject(method = "getMatchingRecipe", at = @At("HEAD"), cancellable = true)
    private void tothesky$match(RecipeWrapper inventory, CallbackInfoReturnable<Optional<CookingPotRecipe>> cir) {
        if (tothesky$cooking != null) {
            // 盘子不可堆叠，等待上一次的成品移走，防止 FD 在展示槽合并。
            cir.setReturnValue(inventory.getItem(CookingPotBlockEntity.MEAL_DISPLAY_SLOT).isEmpty()
                    ? Optional.of(tothesky$cooking.recipe()) : Optional.empty());
        }
    }

    @Inject(method = "processCooking", at = @At("RETURN"))
    private void tothesky$finish(CookingPotRecipe recipe, CookingPotBlockEntity pot, CallbackInfoReturnable<Boolean> cir) {
        if (tothesky$cooking != null && recipe == tothesky$cooking.recipe() && cir.getReturnValueZ()) {
            tothesky$stop(pot);
            DumplingCooking.finish((ServerLevel) pot.getLevel(), pot.getBlockPos());
        }
    }

    // FD 1.2.4 出餐只比较 Item，必须避免把不同馅料或厨师合并到上一只饺子上。
    @Inject(method = "moveMealToOutput", at = @At("HEAD"), cancellable = true)
    private void tothesky$keepFillingsSeparate(CallbackInfo ci) {
        CookingPotBlockEntity pot = (CookingPotBlockEntity) (Object) this;
        ItemStack meal = pot.getMeal();
        if (meal.is(ModItems.COOKED_DUMPLING.get()) || meal.is(ModItems.COOKED_DUMPLING_PLATE_ITEM.get())) {
            ItemStack output = pot.getInventory().getStackInSlot(CookingPotBlockEntity.OUTPUT_SLOT);
            if (!output.isEmpty() && !ItemStack.isSameItemSameTags(meal, output)) {
                ci.cancel();
            }
        }
    }
}
