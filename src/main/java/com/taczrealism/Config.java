package com.taczrealism;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.ForgeConfigSpec.*;

import java.util.ArrayList;
import java.util.List;

public class Config {
    public static final ForgeConfigSpec SPEC;
    public static final String[] CATEGORIES = {"Пробитие", "Поломка", "Двери", "Звуки дверей", "Перезарядка", "Оглушение"};
    /** Всё, что показывается в меню настроек */
    public static final List<Entry> ENTRIES = new ArrayList<>();
    public record Entry(int category, String name, ConfigValue<?> value, Object def, double min, double max, double step) {}

    public static final List<String> SOUND_PRESETS = List.of(
            "minecraft:entity.zombie.break_wooden_door", "minecraft:entity.zombie.attack_wooden_door",
            "minecraft:entity.zombie.attack_iron_door", "minecraft:block.wooden_door.open",
            "minecraft:block.wooden_door.close", "minecraft:block.iron_door.open", "minecraft:block.iron_door.close",
            "minecraft:block.fence_gate.open", "minecraft:block.anvil.land", "minecraft:item.shield.block",
            "minecraft:entity.iron_golem.hurt", "minecraft:entity.generic.explode");

    private static int category;
    private static final Builder B = new Builder();

    public static final BooleanValue PENETRATION, BLOCK_DAMAGE, BLOCK_DROPS, BREAK_CONTAINERS,
            DOORS, CLOSE_DOORS, CLOSE_NEEDS_HITS, GATES, TRAPDOORS, DOOR_CRACKS,
            MAG_DISCARD, CREATIVE_DISCARD, DEAFNESS;
    public static final DoubleValue PEN_POWER, PEN_DAMAGE_KEPT, DURABILITY, REACH,
            ENCLOSED_RATIO, DEAF_MIN_SECONDS, DEAF_SECONDS, DEAF_MAX_SECONDS, DEAF_MIN_LOUDNESS, RING_VOLUME;
    public static final IntValue PEN_MAX_BLOCKS, HEAL_DELAY, HEAL_STEP, WOOD_HITS, WOOD_DOUBLE_HITS, IRON_HITS,
            IRON_DOUBLE_HITS, IRON_TRAPDOOR_HITS, SCAN_DISTANCE, DEAF_RADIUS, DEAF_DELAY;
    public static final ConfigValue<String> SOUND_WOOD_OPEN, SOUND_WOOD_CLOSE, SOUND_IRON_OPEN, SOUND_IRON_CLOSE,
            SOUND_IRON_HIT;
    public static final ConfigValue<List<? extends String>> CALIBERS, BLOCK_OVERRIDES, NO_DISCARD_GUNS;

    static {
        category = 0;
        B.push("penetration");
        PENETRATION = bool("Пробитие блоков", "enabled", true);
        PEN_POWER = num("Сила пробития", "power", 1.0, 0, 10, 0.1);
        PEN_DAMAGE_KEPT = num("Урон после преграды", "damageKept", 0.85, 0, 1, 0.05);
        PEN_MAX_BLOCKS = integer("Макс. преград", "maxBlocks", 8, 0, 32);
        CALIBERS = B.comment("патрон=пробитие,громкость").defineList("calibers", List.of(
                "tacz:22wmr=0.6,0.6", "tacz:9mm=1.2,1.2", "tacz:45acp=1.3,1.3", "tacz:762x25=1.5,1.3",
                "tacz:46x30=1.5,1.1", "tacz:57x28=1.6,1.2", "tacz:357mag=2.0,2.0", "tacz:50ae=2.3,2.6",
                "tacz:500mag=2.8,3.2", "tacz:12g=0.9,3.0", "tacz:300blk=2.4,2.0", "tacz:545x39=2.6,2.4",
                "tacz:556x45=2.8,2.6", "tacz:58x42=2.8,2.6", "tacz:762x39=3.2,2.8", "tacz:45_70=3.4,3.2",
                "tacz:68x51fury=4.0,3.4", "tacz:308=4.0,3.5", "tacz:30_06=4.2,3.6", "tacz:762x54=4.2,3.6",
                "tacz:792x57=4.3,3.7", "tacz:338=5.5,4.5", "tacz:50bmg=9.0,6.0", "tacz:40mm=0,2.0",
                "tacz:rpg_rocket=0,5.0"), o -> o instanceof String);
        BLOCK_OVERRIDES = B.comment("блок или #тег=пробитие,прочность. -1 в пробитии: насквозь нельзя; -1 в прочности: не ломается")
                .defineList("blocks", List.of(
                        "minecraft:iron_block=-1,90", "minecraft:redstone_block=1.2,8", "minecraft:gold_block=3.5,30",
                        "minecraft:diamond_block=-1,75", "minecraft:emerald_block=-1,55", "minecraft:lapis_block=2.2,28",
                        "minecraft:netherite_block=-1,130", "minecraft:obsidian=-1,160",
                        "minecraft:crying_obsidian=-1,160", "minecraft:ancient_debris=-1,110",
                        "#minecraft:anvil=-1,80", "minecraft:enchanting_table=-1,80", "minecraft:ender_chest=-1,90",
                        "minecraft:respawn_anchor=-1,120", "minecraft:iron_door=2.6,40",
                        "minecraft:iron_trapdoor=2.6,35", "minecraft:iron_bars=0.2,35"), o -> o instanceof String);
        B.pop();

        category = 1;
        B.push("blockDamage");
        BLOCK_DAMAGE = bool("Пули ломают блоки", "enabled", true);
        DURABILITY = num("Прочность блоков (x)", "durability", 1.0, 0.1, 10, 0.1);
        HEAL_DELAY = integer("Заживление через, сек", "healDelaySeconds", 10, 1, 120);
        HEAL_STEP = integer("Шаг заживления, тиков", "healStepTicks", 4, 1, 40);
        BLOCK_DROPS = bool("Дроп из блоков", "drops", true);
        BREAK_CONTAINERS = bool("Ломать сундуки и т.п.", "breakBlockEntities", false);
        B.pop();

        category = 2;
        B.push("doors");
        DOORS = bool("Удар прикладом", "enabled", true);
        CLOSE_DOORS = bool("Закрывать ударом", "close", true);
        CLOSE_NEEDS_HITS = bool("Железо: закрывать за N уд.", "closeNeedsHits", false);
        DOOR_CRACKS = bool("Трещины", "cracks", true);
        GATES = bool("Калитки", "fenceGates", true);
        TRAPDOORS = bool("Люки", "trapdoors", true);
        WOOD_HITS = integer("Дерево: ударов", "woodHits", 1, 1, 20);
        WOOD_DOUBLE_HITS = integer("Дерево двойная: ударов", "woodDoubleHits", 1, 1, 20);
        IRON_HITS = integer("Железная: ударов", "ironHits", 4, 1, 20);
        IRON_DOUBLE_HITS = integer("Железная двойная: ударов", "ironDoubleHits", 6, 1, 30);
        IRON_TRAPDOOR_HITS = integer("Железный люк: ударов", "ironTrapdoorHits", 3, 1, 20);
        REACH = num("Дальность приклада", "reach", 3.0, 1, 6, 0.25);
        B.pop();

        category = 3;
        B.push("doorSounds");
        SOUND_WOOD_OPEN = sound("Дерево: открытие", "woodOpen", "minecraft:entity.zombie.break_wooden_door");
        SOUND_WOOD_CLOSE = sound("Дерево: закрытие", "woodClose", "minecraft:block.wooden_door.close");
        SOUND_IRON_OPEN = sound("Железо: открытие", "ironOpen", "minecraft:entity.zombie.break_wooden_door");
        SOUND_IRON_CLOSE = sound("Железо: закрытие", "ironClose", "minecraft:block.iron_door.close");
        SOUND_IRON_HIT = sound("Железо: удар", "ironHit", "minecraft:entity.zombie.attack_iron_door");
        B.pop();

        category = 4;
        B.push("reload");
        MAG_DISCARD = bool("Выбрасывать с магазином", "discardMagazine", true);
        CREATIVE_DISCARD = bool("Работает и в креативе", "inCreative", false);
        NO_DISCARD_GUNS = B.comment("Оружие без съёмного магазина (дробовики исключены всегда)")
                .defineList("noDiscardGuns", List.of("tacz:kar98", "tacz:springfield1873", "tacz:rhino357",
                        "tacz:taurus500", "tacz:taurus943", "tacz:m1866", "tacz:m700", "tacz:m320",
                        "tacz:rpg7", "tacz:timeless50"), o -> o instanceof String);
        B.pop();

        category = 5;
        B.push("deafness");
        DEAFNESS = bool("Оглушение", "enabled", true);
        DEAF_MIN_SECONDS = num("Минимум, сек", "minSeconds", 6, 1, 30, 0.5);
        DEAF_SECONDS = num("Сек за ед. громкости", "secondsPerLoudness", 2.0, 0, 10, 0.25);
        DEAF_MAX_SECONDS = num("Максимум, сек", "maxSeconds", 15, 1, 60, 1);
        DEAF_MIN_LOUDNESS = num("Мин. громкость оружия", "minLoudness", 1.0, 0, 10, 0.1);
        DEAF_RADIUS = integer("Радиус", "radius", 12, 1, 48);
        DEAF_DELAY = integer("Наступает через, тиков", "delayTicks", 6, 1, 40);
        RING_VOLUME = num("Громкость звона", "ringVolume", 0.7, 0, 1, 0.05);
        SCAN_DISTANCE = integer("Размер помещения", "scanDistance", 14, 3, 32);
        ENCLOSED_RATIO = num("Замкнутость (0-1)", "enclosedRatio", 0.8, 0.1, 1, 0.05);
        B.pop();
        SPEC = B.build();
    }

    private static <T extends ConfigValue<?>> T add(String name, T v, Object def, double min, double max, double step) {
        ENTRIES.add(new Entry(category, name, v, def, min, max, step));
        return v;
    }

    private static BooleanValue bool(String name, String key, boolean def) {
        return add(name, B.comment(name).define(key, def), def, 0, 0, 0);
    }

    private static DoubleValue num(String name, String key, double def, double min, double max, double step) {
        return add(name, B.comment(name).defineInRange(key, def, min, max), def, min, max, step);
    }

    private static IntValue integer(String name, String key, int def, int min, int max) {
        return add(name, B.comment(name).defineInRange(key, def, min, max), def, min, max, 1);
    }

    private static ConfigValue<String> sound(String name, String key, String def) {
        ConfigValue<String> v = B.comment(name + " (id любого звука)").define(key, def);
        return add(name, v, def, 0, 0, 0);
    }
}
