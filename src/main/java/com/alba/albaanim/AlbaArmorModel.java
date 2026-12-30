package com.alba.albaanim;

import net.minecraft.client.entity.player.AbstractClientPlayerEntity;
import net.minecraft.client.renderer.entity.model.BipedModel;

/** Modelo de armadura que sigue la misma animacion que el cuerpo. */
public class AlbaArmorModel extends BipedModel<AbstractClientPlayerEntity> {
    public AlbaArmorModel(float scale) {
        super(scale);
    }

    @Override
    public void setupAnim(AbstractClientPlayerEntity e, float ls, float lsa, float age, float netHeadYaw, float headPitch) {
        boolean crouch = this.crouching;
        if (AnimEngine.takesOver(e)) {
            this.crouching = false;
        }
        super.setupAnim(e, ls, lsa, age, netHeadYaw, headPitch);
        this.crouching = crouch;
        AnimEngine.apply(this, null, e, ls, lsa, age, crouch);
    }
}
