package com.alba.albaanim;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.player.AbstractClientPlayerEntity;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.entity.LivingRenderer;
import net.minecraft.client.renderer.entity.PlayerRenderer;
import net.minecraft.client.renderer.entity.layers.BipedArmorLayer;
import net.minecraft.client.renderer.entity.model.BipedModel;
import net.minecraft.client.renderer.entity.model.EntityModel;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Pose;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.block.BlockState;
import net.minecraft.block.LadderBlock;
import net.minecraft.util.Direction;
import net.minecraft.client.entity.player.ClientPlayerEntity;
import net.minecraft.client.settings.PointOfView;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.MovementInput;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.vector.Vector3f;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.client.event.InputUpdateEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import org.lwjgl.glfw.GLFW;

public final class AnimHandler {
    private static final KeyBinding KEY_SIT =
            new KeyBinding("key.albaanim.sit", GLFW.GLFW_KEY_G, "key.categories.albaanim");
    private static final KeyBinding KEY_TOGGLE =
            new KeyBinding("key.albaanim.toggle", GLFW.GLFW_KEY_H, "key.categories.albaanim");
    private static final KeyBinding KEY_JOY =
            new KeyBinding("key.albaanim.joystick", GLFW.GLFW_KEY_Y, "key.categories.albaanim");
    private static boolean joyWasDown;
    private static float faceYaw;
    private static float headOff;
    private static float headPrev;
    private static boolean faceInit;
    private static boolean sitWasDown;
    private static boolean toggleWasDown;
    private static boolean installed;
    private static boolean pushed;

    static void init() {
        ClientRegistry.registerKeyBinding(KEY_SIT);
        ClientRegistry.registerKeyBinding(KEY_TOGGLE);
        ClientRegistry.registerKeyBinding(KEY_JOY);
        MinecraftForge.EVENT_BUS.register(new AnimHandler());
    }

    private AnimHandler() {}

    // ------------------------------------------------------------------ instalacion

    /** Cambia el modelo del jugador, los modelos de armadura y agrega la capa de herramientas. */
    @SuppressWarnings("unchecked")
    private static void install(Minecraft mc) {
        installed = true;
        try {
            for (Map.Entry<String, PlayerRenderer> en : mc.getEntityRenderDispatcher().getSkinMap().entrySet()) {
                PlayerRenderer pr = en.getValue();
                boolean slim = "slim".equals(en.getKey());
                for (Field f : LivingRenderer.class.getDeclaredFields()) {
                    if (Modifier.isStatic(f.getModifiers())) continue;
                    if (EntityModel.class.isAssignableFrom(f.getType())) {
                        f.setAccessible(true);
                        f.set(pr, new AlbaPlayerModel(0.0F, slim));
                    }
                }
                for (Field f : LivingRenderer.class.getDeclaredFields()) {
                    if (Modifier.isStatic(f.getModifiers()) || !List.class.isAssignableFrom(f.getType())) continue;
                    f.setAccessible(true);
                    List<Object> layers = (List<Object>) f.get(pr);
                    for (Object layer : new java.util.ArrayList<Object>(layers)) {
                        if (layer instanceof BipedArmorLayer) {
                            float[] sizes = {0.5F, 1.0F};
                            int idx = 0;
                            for (Field lf : BipedArmorLayer.class.getDeclaredFields()) {
                                if (Modifier.isStatic(lf.getModifiers())) continue;
                                if (BipedModel.class.isAssignableFrom(lf.getType()) && idx < 2) {
                                    lf.setAccessible(true);
                                    lf.set(layer, new AlbaArmorModel(sizes[idx]));
                                    idx++;
                                }
                            }
                        }
                    }
                    layers.add(new BackToolsLayer(pr));
                }
            }
            AlbaAnim.LOGGER.info("Alba Animations: modelos instalados");
        } catch (Throwable t) {
            AlbaAnim.LOGGER.error("Alba Animations: no se pudo instalar; queda la animacion de vanilla", t);
            AnimState.enabledOverride = Boolean.FALSE;
        }
    }

    private static void say(Minecraft mc, String text) {
        if (mc.player != null) {
            mc.player.displayClientMessage(new StringTextComponent(text), true);
        }
    }

    // ------------------------------------------------------------------ ticks

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        ClientWorld w = mc.level;
        if (w == null || mc.player == null) {
            AnimState.clear();
            AnimState.sitting = false;
            AnimState.sit = AnimState.sitO = 0.0F;
            return;
        }
        if (!installed) install(mc);

        boolean inGame = mc.screen == null;
        boolean kt = inGame && KEY_TOGGLE.isDown();
        if (kt && !toggleWasDown) {
            AnimState.enabledOverride = !AnimState.enabled();
            say(mc, "Animaciones: " + (AnimState.enabled() ? "ACTIVADAS" : "DESACTIVADAS"));
        }
        toggleWasDown = kt;

        ClientPlayerHelper.tickSit(mc, inGame && KEY_SIT.isDown(), sitWasDown);
        sitWasDown = inGame && KEY_SIT.isDown();

        Set<Integer> ids = new HashSet<Integer>();
        for (AbstractClientPlayerEntity p : w.players()) {
            ids.add(p.getId());
            AnimState.PA a = AnimState.getOrCreate(p);
            double vx = p.getX() - p.xo;
            double vy = p.getY() - p.yo;
            double vz = p.getZ() - p.zo;
            double hs = Math.sqrt(vx * vx + vz * vz);

            boolean flying;
            if (p == mc.player) {
                flying = p.abilities.flying && !p.isOnGround();
            } else {
                boolean cand = !p.isOnGround() && !p.isInWater() && !p.isPassenger()
                        && p.getPose() == Pose.STANDING && Math.abs(vy) < 0.10D && hs > 0.18D;
                a.flyTicks = cand ? Math.min(a.flyTicks + 1, 20) : Math.max(a.flyTicks - 2, 0);
                flying = a.flyTicks >= 6;
            }
            boolean lie = flying && hs > 0.10D && p.getPose() == Pose.STANDING;

            a.lyingO = a.lying;
            a.lying += ((lie ? 1.0F : 0.0F) - a.lying) * 0.2F;
            float dyaw = AnimEngine.clamp(wrap(p.yBodyRot - p.yBodyRotO) * 1.4F, -28.0F, 28.0F);
            a.bankO = a.bank;
            a.bank += (dyaw - a.bank) * 0.25F;
            a.climbO = a.climb;
            a.climb += (AnimEngine.clamp((float) vy * 55.0F, -30.0F, 30.0F) - a.climb) * 0.2F;

            boolean climbing = AnimConfig.LADDER.get() && p.onClimbable() && !p.isInWater()
                    && p.getPose() == Pose.STANDING && !(p == mc.player && p.abilities.flying);
            a.ladderO = a.ladder;
            a.ladder += ((climbing ? 1.0F : 0.0F) - a.ladder) * 0.4F;
            a.ladderPhaseO = a.ladderPhase;
            if (climbing) {
                a.ladderPhase += (float) (vy * 5.0D);
            }

            boolean carrying = AnimConfig.CARRY.get() && !p.isPassenger() && !p.isUsingItem()
                    && isCarried(p);
            a.carryO = a.carry;
            a.carry += ((carrying ? 1.0F : 0.0F) - a.carry) * 0.3F;
        }
        AnimState.retainOnly(ids);

        boolean kj = inGame && KEY_JOY.isDown();
        if (kj && !joyWasDown) {
            AnimState.joystickOverride = !AnimState.joystickEnabled();
            say(mc, "Tercera persona joystick: " + (AnimState.joystickEnabled() ? "ACTIVADA" : "DESACTIVADA"));
        }
        joyWasDown = kj;
        tickFacing(mc);
    }

    /**
     * Orientacion del cuerpo del jugador local (solo visual):
     * - en una escalera de pared el cuerpo mira la pared;
     * - en tercera persona con joystick el cuerpo gira hacia donde lo mueves (WASD respecto a la camara).
     * La cabeza sigue la camara solo mientras queda dentro de un angulo comodo; si la camara queda
     * a la espalda del cuerpo, la cabeza mira al frente (asi no tiembla).
     */
    private static void tickFacing(Minecraft mc) {
        ClientPlayerEntity p = mc.player;
        Pose pose = p.getPose();
        boolean okPose = (pose == Pose.STANDING || pose == Pose.CROUCHING)
                && !p.isPassenger() && !p.isSleeping() && !AnimState.sitting;
        if (!AnimState.enabled() || !okPose) {
            faceInit = false;
            return;
        }

        float cam = p.yRot;
        Float wall = null;
        AnimState.PA pa = AnimState.get(p);
        if (AnimConfig.LADDER.get() && pa != null && pa.ladder > 0.5F) {
            BlockState bs = mc.level.getBlockState(p.blockPosition());
            if (bs.getBlock() instanceof LadderBlock) {
                Direction d = bs.getValue(LadderBlock.FACING).getOpposite(); // hacia la pared
                wall = d.toYRot();
            }
        }
        boolean joy = AnimState.joystickEnabled()
                && mc.options.getCameraType() == PointOfView.THIRD_PERSON_BACK;
        if (wall == null && !joy) {
            faceInit = false;
            return;
        }

        if (!faceInit) {
            faceYaw = p.yBodyRot;
            headPrev = p.yHeadRot;
            headOff = AnimEngine.clamp(wrap(p.yHeadRot - faceYaw), -75.0F, 75.0F);
            faceInit = true;
        }

        float target = faceYaw;
        if (wall != null) {
            target = wall;
        } else {
            boolean aim = mc.options.keyAttack.isDown() || mc.options.keyUse.isDown()
                    || p.isUsingItem() || p.swinging;
            float f = p.input.forwardImpulse;
            float l = p.input.leftImpulse;
            if (aim) {
                target = cam;
            } else if (f != 0.0F || l != 0.0F) {
                double rad = Math.toRadians(cam);
                double dx = f * -Math.sin(rad) + l * Math.cos(rad);
                double dz = f * Math.cos(rad) + l * Math.sin(rad);
                target = (float) Math.toDegrees(Math.atan2(-dx, dz));
            }
        }

        float prevBody = faceYaw;
        faceYaw += AnimEngine.clamp(wrap(target - faceYaw), -35.0F, 35.0F);

        // cabeza: sigue la camara dentro de +-70 grados; si la camara queda detras, mira al frente
        float diff = wrap(cam - faceYaw);
        float ad = Math.abs(diff);
        float fade = ad <= 70.0F ? 1.0F : (ad >= 110.0F ? 0.0F : (110.0F - ad) / 40.0F);
        float desired = AnimEngine.clamp(diff * fade, -75.0F, 75.0F);
        headOff += (desired - headOff) * 0.35F;
        float head = faceYaw + headOff;

        p.yBodyRotO = prevBody;
        p.yBodyRot = faceYaw;
        p.yHeadRotO = headPrev;
        p.yHeadRot = head;
        headPrev = head;
    }

    /** Bloque cargado con el mod Alba Carry (cofre, barril, etc.). */
    private static boolean isCarried(AbstractClientPlayerEntity p) {
        ResourceLocation n = p.getMainHandItem().getItem().getRegistryName();
        return n != null && "albacarry".equals(n.getNamespace());
    }

    private static float wrap(float d) {
        d = d % 360.0F;
        if (d >= 180.0F) d -= 360.0F;
        if (d < -180.0F) d += 360.0F;
        return d;
    }

    /** Sentarse: movimiento = levantarse. */
    @SubscribeEvent
    public void onInput(InputUpdateEvent e) {
        if (!AnimState.sitting) return;
        MovementInput in = e.getMovementInput();
        if (in.forwardImpulse != 0.0F || in.leftImpulse != 0.0F || in.jumping || in.shiftKeyDown) {
            AnimState.sitting = false;
        }
    }

    // ------------------------------------------------------------------ dibujo del jugador

    @SubscribeEvent
    public void onPlayerPre(RenderPlayerEvent.Pre e) {
        pushed = false;
        if (!AnimState.enabled()) return;
        PlayerEntity pl = e.getPlayer();
        if (!(pl instanceof AbstractClientPlayerEntity)) return;
        AbstractClientPlayerEntity p = (AbstractClientPlayerEntity) pl;
        float pt = e.getPartialRenderTick();
        AnimState.PA a = AnimState.get(p);
        float lying = (a != null && AnimConfig.FLY_LYING.get()) ? AnimEngine.lerp(pt, a.lyingO, a.lying) : 0.0F;
        boolean crouchFix = AnimConfig.WIDE_CROUCH.get() && p.isCrouching();
        if (!crouchFix && lying < 0.01F) return;

        MatrixStack ms = e.getMatrixStack();
        ms.pushPose();
        pushed = true;
        if (crouchFix) {
            ms.translate(0.0D, 0.125D, 0.0D); // vanilla baja al jugador al agacharse; aqui lo hace la pose
        }
        if (lying > 0.01F) {
            float yawBody = p.yBodyRotO + pt * wrap(p.yBodyRot - p.yBodyRotO);
            float phi = 180.0F - yawBody;
            float bank = AnimEngine.lerp(pt, a.bankO, a.bank);
            float climb = AnimEngine.lerp(pt, a.climbO, a.climb);
            float theta = -(90.0F - climb) * lying;
            float beta = bank * lying;
            boolean firstPersonBody = p == Minecraft.getInstance().player && AlbaBodyCompat.forced();
            // en tercera persona gira sobre la cadera; en primera persona la cabeza queda en la camara
            double py = firstPersonBody ? 1.63D : 0.95D;
            double pz = firstPersonBody ? 0.01D : 0.0D;
            ms.mulPose(Vector3f.YP.rotationDegrees(phi));
            ms.translate(0.0D, py, pz);
            ms.mulPose(Vector3f.XP.rotationDegrees(theta));
            ms.mulPose(Vector3f.YP.rotationDegrees(beta));
            ms.translate(0.0D, -py, -pz);
            ms.mulPose(Vector3f.YP.rotationDegrees(-phi));
        }
    }

    @SubscribeEvent
    public void onPlayerPost(RenderPlayerEvent.Post e) {
        if (pushed) {
            e.getMatrixStack().popPose();
            pushed = false;
        }
    }

    // ------------------------------------------------------------------ camara al sentarse

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onCamera(EntityViewRenderEvent.CameraSetup e) {
        float s = AnimEngine.lerp((float) e.getRenderPartialTicks(), AnimState.sitO, AnimState.sit);
        if (s < 0.01F || !AnimState.enabled()) return;
        ActiveRenderInfo info = e.getInfo();
        if (info.isDetached() && !AlbaBodyCompat.forced()) return; // tercera persona real: no tocar
        CameraAccess.shiftY(info, -0.55D * s);
    }
}
