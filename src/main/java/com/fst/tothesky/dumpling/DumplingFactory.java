package com.fst.tothesky.dumpling;

import com.fst.tothesky.blockentity.DumplingPlateBlockEntity;
import com.fst.tothesky.registry.ModItems;
import com.fst.tothesky.registry.ModNbt;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;
import java.util.Random;

/** 手持包制、厨锅出品和从熟饺子盘取食共用的物品生成逻辑。 */
public final class DumplingFactory {
    private DumplingFactory() {
    }

    public static ItemStack wrap(ItemStack filling, String author) {
        ItemStack raw = new ItemStack(ModItems.RAW_DUMPLING.get());
        ModNbt.setFilling(raw, filling);
        ModNbt.setAuthor(raw, author);
        ModNbt.setLore(raw, List.of(
                Component.literal("馅料: ").append(filling.getHoverName())
                        .withStyle(Style.EMPTY.withColor(ChatFormatting.GRAY).withItalic(false)),
                chef(author)));
        return raw;
    }

    private static Component chef(String author) {
        return Component.literal("厨师: " + author).withStyle(Style.EMPTY.withColor(ChatFormatting.GRAY).withItalic(false));
    }

    @Nullable
    public static ItemStack prepare(ItemStack raw) {
        if (raw.is(ModItems.RAW_DUMPLING_PLATE.get())) {
            return preparePlate(ModNbt.plateContents(raw.getTag()));
        }
        if (!raw.is(ModItems.RAW_DUMPLING.get())) {
            return null;
        }
        ItemStack filling = ModNbt.getFilling(raw);
        DumplingNamer.Profile profile = DumplingNamer.profileFor(filling);
        if (profile == null) {
            return null;
        }
        String author = Objects.requireNonNullElse(ModNbt.getAuthor(raw), DumplingPlateBlockEntity.UNKNOWN_AUTHOR);
        return cookedDumpling(filling, author, profile);
    }

    @Nullable
    private static ItemStack preparePlate(@Nullable CompoundTag contents) {
        if (contents == null) {
            return null;
        }
        ListTag fillings = contents.getList(ModNbt.DUMPLING_FILLING, Tag.TAG_COMPOUND);
        if (fillings.size() != DumplingPlateBlockEntity.SLOTS) {
            return null;
        }
        // 用整盘馅料的 SNBT 选出负责命名的那一只。
        Random random = new Random(fillings.getAsString().hashCode());
        DumplingNamer.Profile profile = null;
        for (int attempt = 0; attempt < 80 && profile == null; attempt++) {
            CompoundTag filling = fillings.getCompound(random.nextInt(fillings.size()));
            profile = DumplingNamer.profileFor(ModNbt.readFilling(filling));
        }
        if (profile == null) {
            return null;
        }
        ItemStack plate = new ItemStack(ModItems.COOKED_DUMPLING_PLATE_ITEM.get());
        plate.getOrCreateTag().put(ModNbt.DUMPLING_FILLING, fillings.copy());
        if (contents.get(ModNbt.DUMPLING_AUTHOR) instanceof ListTag authors) {
            plate.getOrCreateTag().put(ModNbt.DUMPLING_AUTHOR, authors.copy());
        }
        decorate(plate, profile, "一盘熟饺子", null);
        return plate;
    }

    public static ItemStack cookedDumpling(ItemStack filling, String author) {
        return cookedDumpling(filling, author, DumplingNamer.profileFor(filling));
    }

    private static ItemStack cookedDumpling(ItemStack filling, String author, @Nullable DumplingNamer.Profile profile) {
        ItemStack stack = new ItemStack(ModItems.COOKED_DUMPLING.get());
        if (!filling.isEmpty()) {
            ModNbt.setFilling(stack, filling);
        }
        ModNbt.setAuthor(stack, author);

        if (profile != null) {
            decorate(stack, profile, "饺子", author);
        }
        return stack;
    }

    private static void decorate(ItemStack stack, DumplingNamer.Profile profile, String name, @Nullable String author) {
        ModNbt.setCustomName(stack, Component.literal(profile.prefix() + " " + name)
                .setStyle(Style.EMPTY.withColor(profile.color()).withItalic(false)));
        Component trait = Component.literal(profile.trait()).withStyle(Style.EMPTY.withColor(ChatFormatting.GOLD).withItalic(false));
        ModNbt.setLore(stack, author == null ? List.of(trait) : List.of(trait, chef(author)));
    }
}
