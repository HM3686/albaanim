package com.alba.albaanim;

import java.lang.reflect.Field;

/** Compatibilidad opcional con el mod Alba Body (cuerpo en primera persona). */
final class AlbaBodyCompat {
    private static Field forcedField;
    private static boolean looked;

    /** true mientras Alba Body esta dibujando el cuerpo del jugador local en primera persona. */
    static boolean forced() {
        if (!looked) {
            looked = true;
            try {
                Class<?> c = Class.forName("com.alba.albabody.BodyState");
                forcedField = c.getDeclaredField("forced");
                forcedField.setAccessible(true);
            } catch (Throwable t) {
                forcedField = null;
            }
        }
        if (forcedField == null) return false;
        try {
            return forcedField.getBoolean(null);
        } catch (Throwable t) {
            return false;
        }
    }

    private AlbaBodyCompat() {}
}
