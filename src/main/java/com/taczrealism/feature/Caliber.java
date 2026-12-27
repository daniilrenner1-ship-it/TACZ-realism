package com.taczrealism.feature;

import com.taczrealism.Config;
import net.minecraft.resources.ResourceLocation;

public record Caliber(double penetration, double loudness) {
    /** fallbackDamage нужен для патронов из сторонних ган-паков */
    public static Caliber of(ResourceLocation ammo, double fallbackDamage) {
        String prefix = ammo + "=";
        for (String line : Config.CALIBERS.get()) {
            if (!line.startsWith(prefix)) continue;
            String[] parts = line.substring(prefix.length()).split(",");
            try {
                return new Caliber(Double.parseDouble(parts[0].trim()), Double.parseDouble(parts[1].trim()));
            } catch (RuntimeException ignored) {
                break;
            }
        }
        double v = Math.max(0.5, Math.min(8, fallbackDamage / 3));
        return new Caliber(v, v);
    }
}
