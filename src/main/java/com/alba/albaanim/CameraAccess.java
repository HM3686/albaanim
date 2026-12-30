package com.alba.albaanim;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector3d;

/** Mueve la camara buscando los campos por tipo (funciona igual en desarrollo y en el juego). */
final class CameraAccess {
    private static Field posField;
    private static Field blockField;
    private static boolean ok;
    private static boolean tried;

    private static void init() {
        tried = true;
        try {
            for (Field f : ActiveRenderInfo.class.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers())) continue;
                if (f.getType() == Vector3d.class) {
                    posField = f;
                } else if (BlockPos.class.isAssignableFrom(f.getType())) {
                    blockField = f;
                }
            }
            if (posField != null && blockField != null) {
                posField.setAccessible(true);
                blockField.setAccessible(true);
                ok = true;
            }
        } catch (Throwable t) {
            ok = false;
        }
    }

    /** Baja (o sube) la camara dy bloques. */
    static void shiftY(ActiveRenderInfo cam, double dy) {
        if (!tried) init();
        if (!ok) return;
        try {
            Vector3d p = (Vector3d) posField.get(cam);
            double x = p.x, y = p.y + dy, z = p.z;
            posField.set(cam, new Vector3d(x, y, z));
            blockField.set(cam, new BlockPos.Mutable(MathHelper.floor(x), MathHelper.floor(y), MathHelper.floor(z)));
        } catch (Throwable t) {
            ok = false;
        }
    }

    private CameraAccess() {}
}
