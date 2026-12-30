package com.alba.albaanim;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.player.AbstractClientPlayerEntity;
import net.minecraft.client.renderer.entity.model.BipedModel;
import net.minecraft.client.renderer.entity.model.PlayerModel;
import net.minecraft.entity.Pose;

/**
 * Pose final del cuerpo. Se aplica DESPUES de la animacion de vanilla, asi que se conservan
 * los gestos de vanilla (arco, escudo, ataque...) y solo se reemplaza el caminar, el agacharse,
 * y se agregan cargar, sentarse y volar acostado.
 */
final class AnimEngine {
    static float lerp(float t, float a, float b) {
        return a + t * (b - a);
    }

    static float mix(float a, float b, float t) {
        return a + (b - a) * t;
    }

    static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    static boolean takesOver(AbstractClientPlayerEntity p) {
        if (!AnimState.enabled()) return false;
        if (AnimConfig.WIDE_CROUCH.get() && p.isCrouching()) return true;
        AnimState.PA a = AnimState.get(p);
        return a != null && AnimConfig.LADDER.get() && a.ladder > 0.5F;
    }

    static void apply(BipedModel<?> m, PlayerModel<?> pm, AbstractClientPlayerEntity p,
                      float ls, float lsa, float age, boolean crouchFlag) {
        if (!AnimState.enabled()) return;
        Pose pose = p.getPose();
        if (pose != Pose.STANDING && pose != Pose.CROUCHING) return;
        if (m.riding || p.isSleeping()) return;

        Minecraft mc = Minecraft.getInstance();
        float pt = age - (float) p.tickCount;
        AnimState.PA a = AnimState.get(p);
        float lying = (a != null && AnimConfig.FLY_LYING.get()) ? lerp(pt, a.lyingO, a.lying) : 0.0F;
        float carry = (a != null && AnimConfig.CARRY.get()) ? lerp(pt, a.carryO, a.carry) : 0.0F;
        float sit = (p == mc.player) ? lerp(pt, AnimState.sitO, AnimState.sit) : 0.0F;
        float climb = a != null ? lerp(pt, a.climbO, a.climb) : 0.0F;
        float ladder = (a != null && AnimConfig.LADDER.get()) ? lerp(pt, a.ladderO, a.ladder) : 0.0F;
        float lph = a != null ? lerp(pt, a.ladderPhaseO, a.ladderPhase) : 0.0F;
        if (ladder > 0.5F) crouchFlag = false; // en la escalera no hay reverencia

        // agacharse normal (con reverencia): se deja la animacion de vanilla tal cual
        if (crouchFlag && !AnimConfig.WIDE_CROUCH.get()) return;
        boolean crouch = crouchFlag;
        boolean walk = AnimConfig.WALK.get();
        float amount = clamp(lsa, 0.0F, 1.0F);
        boolean busy = m.attackTime > 0.0F || p.isUsingItem();
        boolean armR = !busy && (m.rightArmPose == BipedModel.ArmPose.EMPTY || m.rightArmPose == BipedModel.ArmPose.ITEM);
        boolean armL = !busy && (m.leftArmPose == BipedModel.ArmPose.EMPTY || m.leftArmPose == BipedModel.ArmPose.ITEM);
        boolean holdR = m.rightArmPose == BipedModel.ArmPose.ITEM;
        boolean holdL = m.leftArmPose == BipedModel.ArmPose.ITEM;

        // valores de partida: lo que dejo vanilla
        float hx = m.head.xRot;
        float by = 0.0F;
        float rax = m.rightArm.xRot, ray = m.rightArm.yRot, raz = m.rightArm.zRot;
        float lax = m.leftArm.xRot, lay = m.leftArm.yRot, laz = m.leftArm.zRot;
        float rlx = m.rightLeg.xRot, rly = m.rightLeg.yRot, rlz = m.rightLeg.zRot;
        float llx = m.leftLeg.xRot, lly = m.leftLeg.yRot, llz = m.leftLeg.zRot;
        float liftR = 0.0F, liftL = 0.0F;

        float phase = ls * 0.6662F;
        float s = (float) Math.sin(phase);
        float c = (float) Math.cos(phase);
        float intensity = (float) (double) AnimConfig.INTENSITY.get();

        if (crouch) {
            // agachado sin doblar el torso: postura amplia, una pierna adelante y otra atras
            float st = s * amount;
            rlx = -0.72F + 0.30F * st;
            llx = 0.72F + 0.30F * st;
            rlz = 0.14F;
            llz = -0.14F;
            rly = 0.0F;
            lly = 0.0F;
            if (armR) {
                rax = -0.30F - 0.18F * st;
                raz = 0.12F;
                ray = 0.0F;
            }
            if (armL) {
                lax = -0.30F + 0.18F * st;
                laz = -0.12F;
                lay = 0.0F;
            }
        } else if (walk && amount > 0.01F) {
            // caminata estilo trailer
            float sm = amount * (2.0F - amount);
            boolean sprint = p.isSprinting();
            float legAmp = (sprint ? 0.85F : 0.60F) * sm * intensity;
            float armAmp = (sprint ? 0.85F : 0.58F) * sm * intensity;
            rlx = legAmp * s;
            llx = -legAmp * s;
            rlz = 0.02F + 0.03F * sm;
            llz = -rlz;
            rly = 0.11F * sm * s;
            lly = rly;
            by = -0.16F * sm * s;
            liftR = Math.max(0.0F, -c) * 1.7F * sm;
            liftL = Math.max(0.0F, c) * 1.7F * sm;
            if (armR) {
                rax = -armAmp * s + (holdR ? -0.10F : 0.0F);
                raz = 0.06F + 0.04F * sm;
                ray = 0.0F;
            }
            if (armL) {
                lax = armAmp * s + (holdL ? -0.10F : 0.0F);
                laz = -(0.06F + 0.04F * sm);
                lay = 0.0F;
            }
        }

        // escalar una escalera de pared: manos y pies suben alternados
        if (ladder > 0.01F && !busy) {
            float sn = (float) Math.sin(lph);
            float footL = Math.max(0.0F, sn);
            float footR = Math.max(0.0F, -sn);
            rax = mix(rax, -2.35F - 0.55F * sn, ladder);
            lax = mix(lax, -2.35F + 0.55F * sn, ladder);
            ray = mix(ray, 0.0F, ladder);
            lay = mix(lay, 0.0F, ladder);
            raz = mix(raz, 0.12F, ladder);
            laz = mix(laz, -0.12F, ladder);
            rlx = mix(rlx, -0.20F - 0.85F * footR, ladder);
            llx = mix(llx, -0.20F - 0.85F * footL, ladder);
            rlz = mix(rlz, 0.06F, ladder);
            llz = mix(llz, -0.06F, ladder);
            rly = mix(rly, 0.0F, ladder);
            lly = mix(lly, 0.0F, ladder);
            by = mix(by, 0.0F, ladder);
            liftR = mix(liftR, 2.2F * footR, ladder);
            liftL = mix(liftL, 2.2F * footL, ladder);
        }

        // cargar un bloque con ambas manos
        if (carry > 0.01F) {
            float k = carry;
            if (!busy) {
                rax = mix(rax, -1.05F, k);
                lax = mix(lax, -1.05F, k);
                ray = mix(ray, -0.50F, k);
                lay = mix(lay, 0.50F, k);
                raz = mix(raz, 0.0F, k);
                laz = mix(laz, 0.0F, k);
            }
        }

        // volar acostado (vuelo creativo)
        if (lying > 0.01F) {
            float fl = (float) Math.sin(age * 0.28F);
            float climbRad = (float) Math.toRadians(climb);
            rax = mix(rax, -3.0F, lying);
            lax = mix(lax, -3.0F, lying);
            raz = mix(raz, 0.14F, lying);
            laz = mix(laz, -0.14F, lying);
            ray = mix(ray, 0.0F, lying);
            lay = mix(lay, 0.0F, lying);
            rlx = mix(rlx, 0.12F + 0.06F * fl, lying);
            llx = mix(llx, 0.12F - 0.06F * fl, lying);
            rlz = mix(rlz, 0.07F, lying);
            llz = mix(llz, -0.07F, lying);
            rly = mix(rly, 0.0F, lying);
            lly = mix(lly, 0.0F, lying);
            by = mix(by, 0.0F, lying);
            liftR = mix(liftR, 0.0F, lying);
            liftL = mix(liftL, 0.0F, lying);
            hx = hx - ((float) (Math.PI / 2.0D) - climbRad) * lying;
        }

        // sentado en el suelo
        if (sit > 0.01F) {
            rlx = mix(rlx, -1.45F, sit);
            llx = mix(llx, -1.45F, sit);
            rlz = mix(rlz, 0.15F, sit);
            llz = mix(llz, -0.15F, sit);
            rly = mix(rly, 0.05F, sit);
            lly = mix(lly, -0.05F, sit);
            rax = mix(rax, -0.85F, sit);
            lax = mix(lax, -0.85F, sit);
            ray = mix(ray, -0.22F, sit);
            lay = mix(lay, 0.22F, sit);
            raz = mix(raz, 0.05F, sit);
            laz = mix(laz, -0.05F, sit);
            by = mix(by, 0.0F, sit);
            liftR = mix(liftR, 0.0F, sit);
            liftL = mix(liftL, 0.0F, sit);
        }

        // el cuerpo baja lo justo para que el pie mas bajo toque el suelo (sin patinar)
        float extR = 12.0F * (float) (Math.cos(rlx) * Math.cos(rlz));
        float extL = 12.0F * (float) (Math.cos(llx) * Math.cos(llz));
        float drop = 12.0F - Math.max(extR, extL);
        drop = clamp(drop, 0.0F, 12.0F);
        if (!crouch) drop *= mix(0.7F, 1.0F, sit); // al caminar el cuerpo sube y baja suave
        drop = mix(drop, 10.0F, sit);
        drop *= (1.0F - lying);

        // escribir la pose
        m.head.xRot = hx;
        m.body.yRot = by;
        m.head.y += drop;
        m.body.y += drop;

        float rbx = m.rightArm.x, lbx = m.leftArm.x;
        float cb = (float) Math.cos(by), sb = (float) Math.sin(by);
        m.rightArm.x = rbx * cb;
        m.rightArm.z = -rbx * sb;
        m.leftArm.x = lbx * cb;
        m.leftArm.z = -lbx * sb;
        m.rightArm.y += drop;
        m.leftArm.y += drop;
        m.rightArm.xRot = rax;
        m.rightArm.yRot = ray + by;
        m.rightArm.zRot = raz;
        m.leftArm.xRot = lax;
        m.leftArm.yRot = lay + by;
        m.leftArm.zRot = laz;

        m.rightLeg.xRot = rlx;
        m.rightLeg.yRot = rly;
        m.rightLeg.zRot = rlz;
        m.leftLeg.xRot = llx;
        m.leftLeg.yRot = lly;
        m.leftLeg.zRot = llz;
        m.rightLeg.y += drop - liftR;
        m.leftLeg.y += drop - liftL;

        m.hat.copyFrom(m.head);
        if (pm != null) {
            pm.leftSleeve.copyFrom(pm.leftArm);
            pm.rightSleeve.copyFrom(pm.rightArm);
            pm.leftPants.copyFrom(pm.leftLeg);
            pm.rightPants.copyFrom(pm.rightLeg);
            pm.jacket.copyFrom(pm.body);
        }
    }

    private AnimEngine() {}
}
