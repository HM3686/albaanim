package com.alba.albaanim;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.client.entity.player.AbstractClientPlayerEntity;

/** Estado de animacion por jugador (solo cliente). */
final class AnimState {
    /** Valores suavizados por jugador; los "O" son los del tick anterior (para interpolar). */
    static final class PA {
        float lying, lyingO;
        float bank, bankO;
        float climb, climbO;
        float carry, carryO;
        float ladder, ladderO;
        float ladderPhase, ladderPhaseO;
        int flyTicks;
    }

    private static final Map<Integer, PA> MAP = new HashMap<Integer, PA>();

    static Boolean enabledOverride;
    static Boolean toolsOverride;
    static Boolean joystickOverride;

    // sentarse (solo para el jugador local)
    static boolean sitting;
    static float sit, sitO;

    static boolean enabled() {
        return enabledOverride != null ? enabledOverride : AnimConfig.ENABLED.get();
    }

    static boolean joystickEnabled() {
        return joystickOverride != null ? joystickOverride : AnimConfig.JOYSTICK.get();
    }

    static boolean toolsEnabled() {
        return toolsOverride != null ? toolsOverride : AnimConfig.BACK_TOOLS.get();
    }

    static PA get(AbstractClientPlayerEntity p) {
        return MAP.get(p.getId());
    }

    static PA getOrCreate(AbstractClientPlayerEntity p) {
        PA a = MAP.get(p.getId());
        if (a == null) {
            a = new PA();
            MAP.put(p.getId(), a);
        }
        return a;
    }

    static void retainOnly(java.util.Set<Integer> ids) {
        MAP.keySet().retainAll(ids);
    }

    static void clear() {
        MAP.clear();
    }

    private AnimState() {}
}
