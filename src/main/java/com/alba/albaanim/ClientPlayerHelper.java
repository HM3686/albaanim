package com.alba.albaanim;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.player.ClientPlayerEntity;
import net.minecraft.util.text.StringTextComponent;

/** Logica de sentarse del jugador local. */
final class ClientPlayerHelper {
    static void tickSit(Minecraft mc, boolean keyDown, boolean wasDown) {
        ClientPlayerEntity p = mc.player;
        if (p == null) return;
        if (keyDown && !wasDown) {
            if (AnimState.sitting) {
                AnimState.sitting = false;
            } else if (AnimState.enabled() && p.isOnGround() && !p.isInWater() && !p.isPassenger()
                    && !p.abilities.flying && !p.isSleeping() && p.isAlive()) {
                AnimState.sitting = true;
                p.displayClientMessage(new StringTextComponent("Sentado (muevete o agachate para levantarte)"), true);
            }
        }
        if (AnimState.sitting && (!p.isOnGround() || p.isInWater() || p.isPassenger() || !p.isAlive())) {
            AnimState.sitting = false;
        }
        AnimState.sitO = AnimState.sit;
        AnimState.sit += ((AnimState.sitting ? 1.0F : 0.0F) - AnimState.sit) * 0.25F;
    }

    private ClientPlayerHelper() {}
}
