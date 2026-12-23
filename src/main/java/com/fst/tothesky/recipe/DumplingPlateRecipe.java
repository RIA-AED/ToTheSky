package com.fst.tothesky.recipe;

import com.fst.tothesky.blockentity.DumplingPlateBlockEntity;
import com.fst.tothesky.registry.ModItems;
import com.fst.tothesky.registry.ModNbt;
import com.fst.tothesky.registry.ModRecipes;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;

/** 无序配方按槽匹配，按工作台的扫描顺序保存每份馅料和厨师。 */
public final class DumplingPlateRecipe extends ShapelessRecipe {
    public DumplingPlateRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, "", category, new ItemStack(ModItems.RAW_DUMPLING_PLATE.get()), ingredients());
    }

    private static NonNullList<Ingredient> ingredients() {
        NonNullList<Ingredient> inputs = NonNullList.create();
        for (int i = 0; i < DumplingPlateBlockEntity.SLOTS; i++) {
            inputs.add(Ingredient.of(ModItems.RAW_DUMPLING.get()));
        }
        inputs.add(Ingredient.of(Items.BOWL));
        return inputs;
    }

    @Override
    public ItemStack assemble(CraftingContainer grid, RegistryAccess access) {
        ItemStack plate = super.assemble(grid, access);
        ListTag fillings = new ListTag();
        ListTag authors = new ListTag();
        for (int i = 0; i < grid.getContainerSize(); i++) {
            ItemStack raw = grid.getItem(i);
            if (!raw.is(ModItems.RAW_DUMPLING.get())) {
                continue;
            }
            CompoundTag filling = ModNbt.fillingTag(raw);
            fillings.add(filling == null ? new CompoundTag() : filling.copy());
            CompoundTag author = new CompoundTag();
            String name = ModNbt.getAuthor(raw);
            if (name != null) {
                author.putString("name", name);
            }
            authors.add(author);
        }
        plate.getOrCreateTag().put(ModNbt.DUMPLING_FILLING, fillings);
        plate.getOrCreateTag().put(ModNbt.DUMPLING_AUTHOR, authors);
        return plate;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.DUMPLING_PLATE.get();
    }
}
