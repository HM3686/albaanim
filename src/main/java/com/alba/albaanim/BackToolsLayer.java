package com.alba.albaanim;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.player.AbstractClientPlayerEntity;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.entity.IEntityRenderer;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.client.renderer.entity.model.PlayerModel;
import net.minecraft.client.renderer.model.ItemCameraTransforms;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.entity.Pose;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.item.BowItem;
import net.minecraft.item.CrossbowItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolItem;
import net.minecraft.item.TridentItem;
import net.minecraft.util.math.vector.Vector3f;

/** Muestra en la espalda y la cadera las armas y herramientas de tu hotbar que no tienes en la mano. */
public class BackToolsLayer extends LayerRenderer<AbstractClientPlayerEntity, PlayerModel<AbstractClientPlayerEntity>> {
    public BackToolsLayer(IEntityRenderer<AbstractClientPlayerEntity, PlayerModel<AbstractClientPlayerEntity>> parent) {
        super(parent);
    }

    private static boolean isWeapon(Item i) {
        return i instanceof SwordItem || i instanceof BowItem || i instanceof CrossbowItem || i instanceof TridentItem;
    }

    private static boolean isTool(Item i) {
        return i instanceof ToolItem;
    }

    @Override
    public void render(MatrixStack ms, IRenderTypeBuffer buf, int light, AbstractClientPlayerEntity p,
                       float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        if (!AnimState.enabled() || !AnimState.toolsEnabled()) return;
        Minecraft mc = Minecraft.getInstance();
        if (p != mc.player || p.isInvisible() || p.isSleeping()) return;
        Pose pose = p.getPose();
        if (pose != Pose.STANDING && pose != Pose.CROUCHING) return;

        boolean elytra = p.getItemBySlot(EquipmentSlotType.CHEST).getItem() == Items.ELYTRA;
        int sel = p.inventory.selected;
        List<ItemStack> weapons = new ArrayList<ItemStack>();
        List<ItemStack> tools = new ArrayList<ItemStack>();
        for (int i = 0; i < 9; i++) {
            if (i == sel) continue;
            ItemStack st = p.inventory.items.get(i);
            if (st.isEmpty()) continue;
            if (isWeapon(st.getItem())) weapons.add(st);
            else if (isTool(st.getItem())) tools.add(st);
        }
        ItemStack off = p.inventory.offhand.get(0);
        List<ItemStack> all = new ArrayList<ItemStack>();
        all.addAll(weapons);
        all.addAll(tools);

        // 0 y 1: en cruz en la espalda; 2: en la cadera izquierda
        int n = Math.min(all.size(), 3);
        for (int i = 0; i < n; i++) {
            ItemStack st = all.get(i);
            if (off == st) continue;
            if (elytra && i < 2) continue; // las alas ocupan la espalda
            if (i == 0) {
                draw(ms, buf, light, st, 0.02F, 0.36F, 0.17F, 0.0F, 1.5F);
            } else if (i == 1) {
                draw(ms, buf, light, st, -0.02F, 0.36F, 0.19F, 90.0F, 1.4F);
            } else {
                draw(ms, buf, light, st, 0.31F, 0.64F, 0.0F, 25.0F, 1.1F);
            }
        }
    }

    private static void draw(MatrixStack ms, IRenderTypeBuffer buf, int light, ItemStack st,
                             float x, float y, float z, float rot, float scale) {
        ms.pushPose();
        ms.translate(x, y, z);
        ms.mulPose(Vector3f.ZP.rotationDegrees(180.0F + rot));
        ms.mulPose(Vector3f.YP.rotationDegrees(180.0F));
        ms.scale(scale, scale, scale);
        Minecraft.getInstance().getItemRenderer().renderStatic(st, ItemCameraTransforms.TransformType.FIXED,
                light, OverlayTexture.NO_OVERLAY, ms, buf);
        ms.popPose();
    }
}
