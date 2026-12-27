package com.taczrealism;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.ForgeConfigSpec.*;

import java.util.ArrayList;
import java.util.List;

public class Config {
    public static final ForgeConfigSpec SPEC;
    /** Всё, что показывается в меню настроек: название + значение */
    public static final List<Entry> ENTRIES = new ArrayList<>();
    public record Entry(String name, ConfigValue<?> value, double max) {}

    public static final BooleanValue PENETRATION, BLOCK_DAMAGE, BLOCK_DROPS, BREAK_CONTAINERS,
            DOORS, DOOR_CRACKS, MAG_DISCARD, ECHO, DEAFNESS;
    public static final DoubleValue PEN_POWER, PEN_DAMAGE_KEPT, DURABILITY, ECHO_VOLUME, SUPPRESSED_ECHO,
            ENCLOSED_RATIO, DEAF_SECONDS, DEAF_MAX_SECONDS, DEAF_MIN_LOUDNESS, RING_VOLUME;
    public static final IntValue PEN_MAX_BLOCKS, BLOCK_RESET_SECONDS, IRON_HITS, SCAN_DISTANCE, DEAF_RADIUS;
    public static final ConfigValue<List<? extends String>> CALIBERS, BLOCK_RESISTANCE, NO_DISCARD_GUNS;

    static {
        Builder b = new Builder();
        b.push("penetration");
        PENETRATION = bool(b, "Пробитие блоков", "enabled", true);
        PEN_POWER = num(b, "Сила пробития (множитель)", "power", 1.0, 10);
        PEN_DAMAGE_KEPT = num(b, "Урон после каждой преграды", "damageKept", 0.7, 1);
        PEN_MAX_BLOCKS = integer(b, "Макс. преград на пулю", "maxBlocks", 6, 0, 32);
        CALIBERS = b.comment("патрон=пробитие,громкость").defineList("calibers", List.of(
                "tacz:22wmr=0.6,0.6", "tacz:9mm=1.0,1.2", "tacz:45acp=1.1,1.3", "tacz:762x25=1.3,1.3",
                "tacz:46x30=1.3,1.1", "tacz:57x28=1.4,1.2", "tacz:357mag=1.7,2.0", "tacz:50ae=2.0,2.6",
                "tacz:500mag=2.4,3.2", "tacz:12g=0.7,3.0", "tacz:300blk=2.0,2.0", "tacz:545x39=2.2,2.4",
                "tacz:556x45=2.4,2.6", "tacz:58x42=2.4,2.6", "tacz:762x39=2.7,2.8", "tacz:45_70=3.0,3.2",
                "tacz:68x51fury=3.5,3.4", "tacz:308=3.5,3.5", "tacz:30_06=3.7,3.6", "tacz:762x54=3.7,3.6",
                "tacz:792x57=3.8,3.7", "tacz:338=5.0,4.5", "tacz:50bmg=8.0,6.0", "tacz:40mm=0,2.0",
                "tacz:rpg_rocket=0,5.0"), o -> o instanceof String);
        BLOCK_RESISTANCE = b.comment("Своя прочность блока: minecraft:glass=0.2 (-1 = непробиваемый)")
                .defineList("blockResistance", List.of("minecraft:obsidian=-1"), o -> o instanceof String);
        b.pop().push("blockDamage");
        BLOCK_DAMAGE = bool(b, "Пули ломают блоки", "enabled", true);
        DURABILITY = num(b, "Прочность блоков от пуль", "durability", 6.0, 100);
        BLOCK_RESET_SECONDS = integer(b, "Трещины пропадают (сек)", "resetSeconds", 20, 1, 600);
        BLOCK_DROPS = bool(b, "Дроп из сломанных блоков", "drops", true);
        BREAK_CONTAINERS = bool(b, "Ломать сундуки и т.п.", "breakBlockEntities", false);
        b.pop().push("doors");
        DOORS = bool(b, "Двери открываются прикладом", "enabled", true);
        IRON_HITS = integer(b, "Ударов по железной двери", "ironHits", 5, 1, 20);
        DOOR_CRACKS = bool(b, "Трещины на железной двери", "cracks", true);
        b.pop().push("reload");
        MAG_DISCARD = bool(b, "Выбрасывать патроны с магазином", "discardMagazine", true);
        NO_DISCARD_GUNS = b.comment("Оружие без съёмного магазина (дробовики исключены всегда)")
                .defineList("noDiscardGuns", List.of("tacz:kar98", "tacz:springfield1873", "tacz:rhino357",
                        "tacz:taurus500", "tacz:taurus943", "tacz:m1866", "tacz:m700", "tacz:m320",
                        "tacz:rpg7", "tacz:timeless50"), o -> o instanceof String);
        b.pop().push("sound");
        ECHO = bool(b, "Эхо в закрытых помещениях", "echo", true);
        ECHO_VOLUME = num(b, "Громкость эха", "echoVolume", 1.5, 4);
        SUPPRESSED_ECHO = num(b, "Эхо с глушителем (доля)", "suppressedEcho", 0.15, 1);
        SCAN_DISTANCE = integer(b, "Размер помещения (блоков)", "scanDistance", 14, 3, 32);
        ENCLOSED_RATIO = num(b, "Замкнутость для эха (0-1)", "enclosedRatio", 0.8, 1);
        DEAFNESS = bool(b, "Оглушение", "deafness", true);
        DEAF_SECONDS = num(b, "Секунд за единицу громкости", "secondsPerLoudness", 1.2, 10);
        DEAF_MAX_SECONDS = num(b, "Макс. оглушение (сек)", "maxSeconds", 15, 60);
        DEAF_MIN_LOUDNESS = num(b, "Мин. громкость для оглушения", "minLoudness", 1.0, 10);
        DEAF_RADIUS = integer(b, "Радиус оглушения", "radius", 12, 1, 48);
        RING_VOLUME = num(b, "Громкость звона", "ringVolume", 0.7, 1);
        b.pop();
        SPEC = b.build();
    }

    private static BooleanValue bool(Builder b, String name, String key, boolean def) {
        BooleanValue v = b.comment(name).define(key, def);
        ENTRIES.add(new Entry(name, v, 0));
        return v;
    }

    private static DoubleValue num(Builder b, String name, String key, double def, double max) {
        DoubleValue v = b.comment(name).defineInRange(key, def, 0, max);
        ENTRIES.add(new Entry(name, v, max));
        return v;
    }

    private static IntValue integer(Builder b, String name, String key, int def, int min, int max) {
        IntValue v = b.comment(name).defineInRange(key, def, min, max);
        ENTRIES.add(new Entry(name, v, max));
        return v;
    }
}
