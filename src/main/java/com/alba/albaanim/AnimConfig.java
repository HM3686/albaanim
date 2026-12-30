package com.alba.albaanim;

import net.minecraftforge.common.ForgeConfigSpec;

public final class AnimConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue ENABLED;
    public static final ForgeConfigSpec.BooleanValue WALK;
    public static final ForgeConfigSpec.BooleanValue WIDE_CROUCH;
    public static final ForgeConfigSpec.BooleanValue LADDER;
    public static final ForgeConfigSpec.BooleanValue JOYSTICK;
    public static final ForgeConfigSpec.BooleanValue CARRY;
    public static final ForgeConfigSpec.BooleanValue FLY_LYING;
    public static final ForgeConfigSpec.BooleanValue BACK_TOOLS;
    public static final ForgeConfigSpec.DoubleValue INTENSITY;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.comment("Alba Animations").push("general");
        ENABLED = b.comment("Activa todas las animaciones al iniciar el juego").define("enabled", true);
        WALK = b.comment("Caminata estilo trailer (torso recto, piernas y brazos con cadencia natural)")
                .define("trailerWalk", true);
        WIDE_CROUCH = b.comment("Agacharse con las piernas abiertas y el torso recto (false = agacharse normal con reverencia)")
                .define("wideCrouch", false);
        LADDER = b.comment("Animacion de escalar escaleras de pared (de mano): el cuerpo mira la pared y manos y pies suben alternados")
                .define("ladderClimb", true);
        JOYSTICK = b.comment("Tercera persona estilo joystick: el personaje gira hacia donde lo mueves con WASD")
                .define("thirdPersonJoystick", true);
        CARRY = b.comment("Cargar con ambas manos solo los bloques levantados con Alba Carry (cofres, barriles...)")
                .define("carryBlocks", true);
        FLY_LYING = b.comment("En vuelo creativo el jugador vuela acostado, como Superman")
                .define("lyingFlight", true);
        BACK_TOOLS = b.comment("Muestra las herramientas y armas de tu hotbar en la espalda y la cadera")
                .define("backTools", true);
        INTENSITY = b.comment("Intensidad del balanceo de brazos y piernas (1.0 = normal)")
                .defineInRange("walkIntensity", 1.0D, 0.4D, 1.6D);
        b.pop();
        SPEC = b.build();
    }

    private AnimConfig() {}
}
