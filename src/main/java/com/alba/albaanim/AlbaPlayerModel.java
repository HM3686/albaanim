package com.alba.albaanim;

import net.minecraft.client.entity.player.AbstractClientPlayerEntity;
import net.minecraft.client.renderer.entity.model.PlayerModel;

/** Modelo del jugador con las animaciones de Alba Animations. */
public class AlbaPlayerModel extends PlayerModel<AbstractClientPlayerEntity> {
    public AlbaPlayerModel(float scale, boolean slim) {
        super(scale, slim);
    }

    @Override
    public void setupAnim(AbstractClientPlayerEntity e, float ls, float lsa, float age, float netHeadYaw, float headPitch) {
        boolean crouch = this.crouching;
        if (AnimEngine.takesOver(e)) {
            this.crouching = false; // el torso no se dobla
        }
        super.setupAnim(e, ls, lsa, age, netHeadYaw, headPitch);
        this.crouching = crouch;
        AnimEngine.apply(this, this, e, ls, lsa, age, crouch);
    }
}
