package com.fst.tothesky.client;

import com.fst.tothesky.ToTheSky;
import com.fst.tothesky.item.DumplingWrapperItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.equipment.sandPaper.SandPaperItemRenderer;
import com.simibubi.create.foundation.item.render.CustomRenderedItemModel;
import com.simibubi.create.foundation.item.render.PartialItemModelRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ToTheSky.MODID, value = Dist.CLIENT)
public final class DumplingWrapperItemRenderer extends SandPaperItemRenderer {
    @SubscribeEvent
    public static void hideFillingHand(RenderHandEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && player.getUseItem().getItem() instanceof DumplingWrapperItem
                && event.getHand() != player.getUsedItemHand()) {
            event.setCanceled(true);
        }
    }

    @Override
    protected void render(ItemStack stack, CustomRenderedItemModel model, PartialItemModelRenderer renderer,
                          ItemDisplayContext context, PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (context.firstPerson() && player != null && player.getUseItem().is(stack.getItem())) {
            ItemStack filling = DumplingWrapperItem.fillingInOtherHand(player, player.getUsedItemHand());
            if (!filling.isEmpty()) {
                // 只给渲染副本填充 Create 砂纸读取的 Polishing，真实物品始终可以正常堆叠。
                ItemStack preview = stack.copyWithCount(1);
                preview.getOrCreateTag().put("Polishing", filling.save(new CompoundTag()));
                super.render(preview, model, renderer, context, pose, buffer, light, overlay);
                return;
            }
        }
        minecraft.getItemRenderer().render(stack, ItemDisplayContext.NONE, false, pose, buffer, light, overlay,
                model.getOriginalModel());
    }
}
