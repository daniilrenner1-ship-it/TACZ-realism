package com.taczrealism;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.ForgeConfigSpec.*;

import java.util.ArrayList;
import java.util.List;

public class Config {
    public static final ForgeConfigSpec SPEC;
    public static final String[] CATEGORIES = {"Общие", "Пробитие", "Поломка", "Рикошет", "Материалы", "Двери",
            "Замки", "Звуки дверей", "Перезарядка", "Магазины", "Перегрев", "Осечки", "Гильзы", "Свет", "Оглушение"};
    public static final List<Entry> ENTRIES = new ArrayList<>();
    public record Entry(int category, String name, ConfigValue<?> value, Object def, double min, double max,
                        double step, List<String> options) {}

    public static final List<String> SOUNDS = List.of(
            "minecraft:entity.zombie.break_wooden_door", "minecraft:entity.zombie.attack_wooden_door",
            "minecraft:entity.zombie.attack_iron_door", "minecraft:block.wooden_door.open",
            "minecraft:block.wooden_door.close", "minecraft:block.iron_door.open", "minecraft:block.iron_door.close",
            "minecraft:block.fence_gate.open", "minecraft:block.anvil.land", "minecraft:item.shield.block",
            "minecraft:entity.iron_golem.hurt", "minecraft:block.chain.hit", "minecraft:block.chain.place",
            "minecraft:block.iron_trapdoor.close", "minecraft:block.lever.click", "minecraft:block.dispenser.fail",
            "minecraft:item.flintandsteel.use", "minecraft:item.crossbow.loading_end",
            "minecraft:entity.arrow.hit", "minecraft:item.trident.hit", "minecraft:block.netherite_block.hit");

    public static final String[] MATERIAL_KEYS = {"metal", "wood", "concrete", "stone", "glass", "dirt", "sand",
            "foliage", "cloth", "other"};
    private static final String[] MATERIAL_NAMES = {"Металл", "Дерево", "Бетон", "Камень", "Стекло", "Земля",
            "Песок", "Растения", "Ткань", "Прочее"};
    private static final double[] RICOCHET_DEFAULTS = {0.7, 0.05, 0.4, 0.45, 0, 0, 0, 0, 0, 0.1};

    private static int category;
    private static final Builder B = new Builder();

    public static final BooleanValue MASTER, DESTRUCTION;
    public static final BooleanValue PENETRATION, BLOCK_DAMAGE, BLOCK_DROPS, BREAK_CONTAINERS;
    public static final BooleanValue DOORS, CLOSE_DOORS, CLOSE_NEEDS_HITS, GATES, TRAPDOORS, DOOR_CRACKS;
    public static final DoubleValue PEN_POWER, PEN_DAMAGE_KEPT, DURABILITY, REACH;
    public static final IntValue PEN_MAX_BLOCKS, HEAL_DELAY, HEAL_STEP, WOOD_HITS, WOOD_DOUBLE_HITS, IRON_HITS,
            IRON_DOUBLE_HITS, IRON_TRAPDOOR_HITS;
    public static final ConfigValue<String> SOUND_WOOD_OPEN, SOUND_WOOD_CLOSE, SOUND_IRON_OPEN, SOUND_IRON_CLOSE,
            SOUND_IRON_HIT;
    public static final ConfigValue<List<? extends String>> CALIBERS, BLOCK_OVERRIDES, NO_DISCARD_GUNS, MAG_SHOTGUNS;

    public static final BooleanValue RICOCHET, RICOCHET_PLAYERS, RICOCHET_SELF, RICOCHET_TRACER, RICOCHET_SHOTGUN;
    public static final DoubleValue RICOCHET_ANGLE, RICOCHET_CHANCE, RICOCHET_DAMAGE, RICOCHET_RANGE,
            RICOCHET_SPREAD, RICOCHET_VOLUME, RICOCHET_PITCH;
    public static final IntValue RICOCHET_BOUNCES;
    public static final ConfigValue<String> RICOCHET_SOUND;

    public static final BooleanValue MATERIALS, EXIT_EFFECTS;
    public static final DoubleValue PARTICLE_SPREAD, MATERIAL_VOLUME;
    public static final BooleanValue[] MAT_ON = new BooleanValue[10];
    public static final IntValue[] MAT_COUNT = new IntValue[10];
    public static final DoubleValue[] MAT_SOUND = new DoubleValue[10], MAT_RICOCHET = new DoubleValue[10];

    public static final BooleanValue LOCKS, LOCKS_DOUBLE, LOCKS_ANYWHERE, LOCKS_SPARKS, LOCKS_WOOD, LOCKS_ALL_GUNS;
    public static final DoubleValue LOCK_CHANCE, LOCK_SIZE, LOCK_HEIGHT, LOCK_RANGE, LOCK_VOLUME;
    public static final IntValue LOCK_PELLETS;
    public static final ConfigValue<String> LOCK_SOUND;

    public static final BooleanValue MAG_DISCARD, CREATIVE_DISCARD;

    public static final BooleanValue MAG_DROP, MAG_DROP_EMPTY, MAG_FILL, MAG_FEED, MAG_ANY_GUN, MAG_TAB,
            MAG_TAB_EXTENDED, MAG_TAB_EMPTY, MAG_AUTO, MAG_BAR, MAG_MODEL;
    public static final IntValue MAG_PICKUP_DELAY, MAG_LIFETIME;
    public static final DoubleValue MAG_THROW, MAG_SCALE, MAG_SOUND;

    public static final BooleanValue HEAT, HEAT_LOCK, HEAT_SMOKE, HEAT_HUD, HEAT_CREATIVE, HEAT_PERCENT;
    public static final DoubleValue HEAT_PER_SHOT, HEAT_CALIBER, HEAT_COOL, HEAT_DELAY, HEAT_SMOKE_FROM,
            HEAT_RESUME, HEAT_SUPPRESSOR;
    public static final IntValue SMOKE_COUNT, SMOKE_INTERVAL, HUD_X, HUD_Y, HUD_WIDTH;

    public static final BooleanValue JAM, JAM_CREATIVE, JAM_MESSAGE, JAM_LOSE_ROUND, JAM_RELOAD_CLEARS, JAM_MOBS;
    public static final DoubleValue JAM_CHANCE, JAM_HOT_BONUS, JAM_VOLUME;
    public static final IntValue JAM_TICKS, JAM_MIN_SHOTS;
    public static final ConfigValue<String> JAM_SOUND, JAM_CLICK, JAM_CLEAR_SOUND, JAM_ANIMATION;

    public static final BooleanValue CASINGS, CASING_SOUND, CASING_OWN, CASING_OTHERS, CASING_BOUNCE;
    public static final IntValue CASING_MAX, CASING_LIFETIME, CASING_BOLT_DELAY;
    public static final DoubleValue CASING_SIZE, CASING_SPEED, CASING_UP, CASING_GRAVITY, CASING_BOUNCINESS,
            CASING_FRICTION, CASING_VOLUME, CASING_RIGHT, CASING_FORWARD, CASING_DOWN;

    public static final BooleanValue LIGHTS, LIGHT_SHOTS, LIGHT_EXPLOSIONS, LIGHT_OTHERS, LIGHT_SUPPRESSED;
    public static final IntValue LIGHT_LEVEL, LIGHT_TICKS, LIGHT_EXPLOSION_LEVEL, LIGHT_EXPLOSION_TICKS,
            LIGHT_SUPPRESSED_LEVEL, LIGHT_DISTANCE, LIGHT_MAX;

    public static final BooleanValue DEAFNESS;
    public static final DoubleValue ENCLOSED_RATIO, DEAF_MIN_SECONDS, DEAF_SECONDS, DEAF_MAX_SECONDS,
            DEAF_MIN_LOUDNESS, RING_VOLUME;
    public static final IntValue SCAN_DISTANCE, DEAF_RADIUS, DEAF_DELAY;

    static {
        section(0, "general");
        MASTER = bool("Мод включён", "enabled", true);
        DESTRUCTION = bool("Пробитие и поломка блоков", "destruction", true);
        B.pop();

        section(1, "penetration");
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
        BLOCK_OVERRIDES = B.comment("блок или #тег=пробитие,прочность. -1 = нельзя")
                .defineList("blocks", List.of(
                        "minecraft:iron_block=-1,90", "minecraft:redstone_block=1.2,8", "minecraft:gold_block=3.5,30",
                        "minecraft:diamond_block=-1,75", "minecraft:emerald_block=-1,55", "minecraft:lapis_block=2.2,28",
                        "minecraft:netherite_block=-1,130", "minecraft:obsidian=-1,160",
                        "minecraft:crying_obsidian=-1,160", "minecraft:ancient_debris=-1,110",
                        "#minecraft:anvil=-1,80", "minecraft:enchanting_table=-1,80", "minecraft:ender_chest=-1,90",
                        "minecraft:respawn_anchor=-1,120", "minecraft:iron_door=2.6,40",
                        "minecraft:iron_trapdoor=2.6,35", "minecraft:iron_bars=0.2,35"), o -> o instanceof String);
        B.pop();

        section(2, "blockDamage");
        BLOCK_DAMAGE = bool("Пули ломают блоки", "enabled", true);
        DURABILITY = num("Прочность блоков (x)", "durability", 1.0, 0.1, 10, 0.1);
        HEAL_DELAY = integer("Заживление через, сек", "healDelaySeconds", 10, 1, 120);
        HEAL_STEP = integer("Шаг заживления, тиков", "healStepTicks", 4, 1, 40);
        BLOCK_DROPS = bool("Дроп из блоков", "drops", true);
        BREAK_CONTAINERS = bool("Ломать сундуки и т.п.", "breakBlockEntities", false);
        B.pop();

        section(3, "ricochet");
        RICOCHET = bool("Рикошет", "enabled", true);
        RICOCHET_ANGLE = num("Макс. угол к поверхности", "maxAngle", 30, 1, 90, 1);
        RICOCHET_CHANCE = num("Шанс (x материала)", "chance", 1.0, 0, 3, 0.05);
        RICOCHET_BOUNCES = integer("Макс. отскоков", "bounces", 2, 1, 8);
        RICOCHET_DAMAGE = num("Урон после отскока", "damage", 0.5, 0, 1, 0.05);
        RICOCHET_RANGE = num("Дальность отскока", "range", 24, 4, 64, 1);
        RICOCHET_SPREAD = num("Разброс", "spread", 0.08, 0, 0.5, 0.01);
        RICOCHET_PLAYERS = bool("Ранит игроков", "hitPlayers", true);
        RICOCHET_SELF = bool("Может ранить стрелка", "hitSelf", false);
        RICOCHET_SHOTGUN = bool("Дробь рикошетит", "shotguns", true);
        RICOCHET_TRACER = bool("След пули", "tracer", true);
        RICOCHET_SOUND = choice("Звук", "sound", "minecraft:block.chain.hit", SOUNDS);
        RICOCHET_VOLUME = num("Громкость", "volume", 1.0, 0, 3, 0.1);
        RICOCHET_PITCH = num("Высота звука", "pitch", 1.8, 0.5, 2, 0.05);
        B.pop();

        section(4, "materials");
        MATERIALS = bool("Эффекты материалов", "enabled", true);
        EXIT_EFFECTS = bool("Эффект на выходе", "exit", true);
        PARTICLE_SPREAD = num("Разлёт частиц", "spread", 1.0, 0, 4, 0.1);
        MATERIAL_VOLUME = num("Общая громкость", "volume", 1.0, 0, 2, 0.05);
        for (int i = 0; i < MATERIAL_KEYS.length; i++) {
            B.push(MATERIAL_KEYS[i]);
            String n = MATERIAL_NAMES[i];
            MAT_ON[i] = bool(n + ": эффект", "enabled", true);
            MAT_COUNT[i] = integer(n + ": частиц", "particles", 8, 0, 40);
            MAT_SOUND[i] = num(n + ": звук", "volume", 1.0, 0, 2, 0.05);
            MAT_RICOCHET[i] = num(n + ": шанс рикошета", "ricochet", RICOCHET_DEFAULTS[i], 0, 1, 0.05);
            B.pop();
        }
        B.pop();

        section(5, "doors");
        DOORS = bool("Удар прикладом", "enabled", true);
        CLOSE_DOORS = bool("Закрывать ударом", "close", true);
        CLOSE_NEEDS_HITS = bool("Железо: закрывать за N уд.", "closeNeedsHits", false);
        DOOR_CRACKS = bool("Трещины", "cracks", true);
        GATES = bool("Калитки", "fenceGates", true);
        TRAPDOORS = bool("Люки", "trapdoors", true);
        WOOD_HITS = integer("Дерево: ударов", "woodHits", 1, 1, 20);
        WOOD_DOUBLE_HITS = integer("Дерево двойная", "woodDoubleHits", 1, 1, 20);
        IRON_HITS = integer("Железная: ударов", "ironHits", 4, 1, 20);
        IRON_DOUBLE_HITS = integer("Железная двойная", "ironDoubleHits", 6, 1, 30);
        IRON_TRAPDOOR_HITS = integer("Железный люк", "ironTrapdoorHits", 3, 1, 20);
        REACH = num("Дальность приклада", "reach", 3.0, 1, 6, 0.25);
        B.pop();

        section(6, "locks");
        LOCKS = bool("Выстрел по замку", "enabled", true);
        LOCK_CHANCE = num("Шанс выбить замок", "chance", 1.0, 0, 1, 0.05);
        LOCK_PELLETS = integer("Нужно дробин", "pellets", 1, 1, 12);
        LOCK_SIZE = num("Размер зоны замка", "size", 0.3, 0.05, 0.5, 0.01);
        LOCK_HEIGHT = num("Высота замка", "height", 1.0, 0.2, 1.8, 0.05);
        LOCK_RANGE = num("Макс. дистанция", "range", 8, 1, 64, 1);
        LOCKS_ANYWHERE = bool("Любое место двери", "anywhere", false);
        LOCKS_DOUBLE = bool("Открывать обе створки", "double", true);
        LOCKS_WOOD = bool("Деревянные двери тоже", "wood", true);
        LOCKS_ALL_GUNS = bool("Любое оружие, не только дробовик", "allGuns", false);
        LOCKS_SPARKS = bool("Искры", "sparks", true);
        LOCK_SOUND = choice("Звук замка", "sound", "minecraft:block.anvil.land", SOUNDS);
        LOCK_VOLUME = num("Громкость", "volume", 0.8, 0, 2, 0.05);
        B.pop();

        section(7, "doorSounds");
        SOUND_WOOD_OPEN = choice("Дерево: открытие", "woodOpen", "minecraft:entity.zombie.break_wooden_door", SOUNDS);
        SOUND_WOOD_CLOSE = choice("Дерево: закрытие", "woodClose", "minecraft:block.wooden_door.close", SOUNDS);
        SOUND_IRON_OPEN = choice("Железо: открытие", "ironOpen", "minecraft:entity.zombie.break_wooden_door", SOUNDS);
        SOUND_IRON_CLOSE = choice("Железо: закрытие", "ironClose", "minecraft:block.iron_door.close", SOUNDS);
        SOUND_IRON_HIT = choice("Железо: удар", "ironHit", "minecraft:entity.zombie.attack_iron_door", SOUNDS);
        B.pop();

        section(8, "reload");
        MAG_DISCARD = bool("Снимать магазин с патронами", "discardMagazine", true);
        CREATIVE_DISCARD = bool("Работает и в креативе", "inCreative", false);
        NO_DISCARD_GUNS = B.comment("Оружие без съёмного магазина")
                .defineList("noDiscardGuns", List.of("tacz:kar98", "tacz:springfield1873", "tacz:rhino357",
                        "tacz:taurus500", "tacz:taurus943", "tacz:m1866", "tacz:m700", "tacz:m320",
                        "tacz:rpg7", "tacz:timeless50"), o -> o instanceof String);
        MAG_SHOTGUNS = B.comment("Дробовики со съёмным магазином")
                .defineList("shotgunsWithMagazine", List.of("tacz:aa12"), o -> o instanceof String);
        B.pop();

        section(9, "magazines");
        MAG_DROP = bool("Магазин падает предметом", "drop", true);
        MAG_DROP_EMPTY = bool("Выбрасывать пустые", "dropEmpty", true);
        MAG_FEED = bool("Перезарядка из магазинов", "feed", true);
        MAG_ANY_GUN = bool("Подходят к любому оружию калибра", "anyGun", true);
        MAG_FILL = bool("Набивать в инвентаре", "fill", true);
        MAG_PICKUP_DELAY = integer("Задержка подбора, тиков", "pickupDelay", 40, 0, 200);
        MAG_LIFETIME = integer("Лежит на земле, сек", "lifetime", 300, 10, 1200);
        MAG_THROW = num("Сила выброса", "throw", 0.12, 0, 0.6, 0.01);
        MAG_SOUND = num("Звук падения", "sound", 0.6, 0, 2, 0.05);
        MAG_AUTO = bool("Автоопределение для аддонов", "autoDetect", true);
        MAG_TAB = bool("Во вкладке творчества", "creativeTab", true);
        MAG_TAB_EXTENDED = bool("Расширенные во вкладке", "tabExtended", true);
        MAG_TAB_EMPTY = bool("Пустые во вкладке", "tabEmpty", true);
        MAG_MODEL = bool("3D-модель из TACZ", "model", true);
        MAG_SCALE = num("Размер модели", "scale", 1.0, 0.3, 2, 0.05);
        MAG_BAR = bool("Полоска заполнения", "bar", true);
        B.pop();

        section(10, "heat");
        HEAT = bool("Перегрев", "enabled", true);
        HEAT_PER_SHOT = num("Нагрев за выстрел", "perShot", 1.2, 0, 20, 0.1);
        HEAT_CALIBER = num("Влияние калибра", "caliber", 0.5, 0, 2, 0.05);
        HEAT_COOL = num("Остывание в сек", "cooling", 12, 1, 100, 1);
        HEAT_DELAY = num("Пауза перед остыванием", "delay", 1.0, 0, 10, 0.25);
        HEAT_SUPPRESSOR = num("Нагрев с глушителем (x)", "suppressor", 1.3, 0.5, 3, 0.05);
        HEAT_LOCK = bool("Блокировать при 100%", "lock", true);
        HEAT_RESUME = num("Разблокировка при %", "resume", 60, 0, 99, 1);
        HEAT_CREATIVE = bool("Греется в креативе", "creative", true);
        HEAT_SMOKE = bool("Дым из ствола", "smoke", true);
        HEAT_SMOKE_FROM = num("Дым начиная с %", "smokeFrom", 40, 0, 100, 1);
        SMOKE_COUNT = integer("Количество дыма", "smokeCount", 2, 1, 20);
        SMOKE_INTERVAL = integer("Интервал дыма, тиков", "smokeInterval", 3, 1, 20);
        HEAT_HUD = bool("Шкала на экране", "hud", true);
        HEAT_PERCENT = bool("Проценты", "percent", true);
        HUD_X = integer("Шкала: сдвиг X", "hudX", 0, -400, 400);
        HUD_Y = integer("Шкала: сдвиг Y", "hudY", 20, -300, 300);
        HUD_WIDTH = integer("Шкала: ширина", "hudWidth", 60, 20, 200);
        B.pop();

        section(11, "jam");
        JAM = bool("Осечки", "enabled", true);
        JAM_CHANCE = num("Шанс на выстрел, %", "chance", 0.3, 0, 20, 0.1);
        JAM_HOT_BONUS = num("Доп. шанс при 100% нагреве", "hotBonus", 2.0, 0, 30, 0.5);
        JAM_MIN_SHOTS = integer("Выстрелов без осечек", "minShots", 10, 0, 100);
        JAM_TICKS = integer("Время устранения, тиков", "clearTicks", 20, 1, 100);
        JAM_LOSE_ROUND = bool("Теряется патрон", "loseRound", true);
        JAM_RELOAD_CLEARS = bool("R тоже устраняет", "reloadClears", true);
        JAM_CREATIVE = bool("Осечки в креативе", "creative", false);
        JAM_MOBS = bool("Осечки у мобов", "mobs", false);
        JAM_MESSAGE = bool("Подсказка на экране", "message", true);
        JAM_ANIMATION = choice("Анимация", "animation", "bolt", List.of("bolt", "inspect", "none"));
        JAM_SOUND = choice("Звук осечки", "sound", "minecraft:block.dispenser.fail", SOUNDS);
        JAM_CLICK = choice("Звук щелчка", "click", "minecraft:block.lever.click", SOUNDS);
        JAM_CLEAR_SOUND = choice("Звук затвора", "clearSound", "minecraft:block.iron_trapdoor.close", SOUNDS);
        JAM_VOLUME = num("Громкость", "volume", 1.0, 0, 2, 0.05);
        B.pop();

        section(12, "casings");
        CASINGS = bool("Физические гильзы", "enabled", true);
        CASING_OWN = bool("Свои", "own", true);
        CASING_OTHERS = bool("Чужие", "others", true);
        CASING_MAX = integer("Максимум гильз", "max", 200, 10, 1000);
        CASING_LIFETIME = integer("Лежат, сек", "lifetime", 30, 1, 600);
        CASING_SIZE = num("Размер", "size", 1.0, 0.3, 4, 0.1);
        CASING_SPEED = num("Скорость вбок", "speed", 0.16, 0, 0.6, 0.01);
        CASING_UP = num("Скорость вверх", "up", 0.12, 0, 0.6, 0.01);
        CASING_GRAVITY = num("Гравитация", "gravity", 0.04, 0.005, 0.15, 0.005);
        CASING_BOUNCE = bool("Отскоки", "bounce", true);
        CASING_BOUNCINESS = num("Упругость", "bounciness", 0.4, 0, 0.9, 0.05);
        CASING_FRICTION = num("Трение", "friction", 0.7, 0, 1, 0.05);
        CASING_SOUND = bool("Звон", "sound", true);
        CASING_VOLUME = num("Громкость звона", "volume", 0.25, 0, 1, 0.05);
        CASING_BOLT_DELAY = integer("Задержка у болтовок", "boltDelay", 12, 0, 60);
        CASING_RIGHT = num("Вылет: вправо", "right", 0.2, -0.5, 0.5, 0.01);
        CASING_FORWARD = num("Вылет: вперёд", "forward", 0.45, 0, 1.5, 0.05);
        CASING_DOWN = num("Вылет: вниз", "down", 0.15, -0.3, 0.6, 0.01);
        B.pop();

        section(13, "lights");
        LIGHTS = bool("Динамический свет", "enabled", true);
        LIGHT_SHOTS = bool("Вспышки выстрелов", "shots", true);
        LIGHT_LEVEL = integer("Яркость выстрела", "level", 12, 1, 15);
        LIGHT_TICKS = integer("Длительность, тиков", "ticks", 2, 1, 10);
        LIGHT_OTHERS = bool("Чужие выстрелы", "others", true);
        LIGHT_SUPPRESSED = bool("Свет с глушителем", "suppressed", true);
        LIGHT_SUPPRESSED_LEVEL = integer("Яркость с глушителем", "suppressedLevel", 4, 1, 15);
        LIGHT_EXPLOSIONS = bool("Свет взрывов", "explosions", true);
        LIGHT_EXPLOSION_LEVEL = integer("Яркость взрыва", "explosionLevel", 15, 1, 15);
        LIGHT_EXPLOSION_TICKS = integer("Длительность взрыва", "explosionTicks", 8, 1, 40);
        LIGHT_DISTANCE = integer("Дальность прорисовки", "distance", 48, 8, 128);
        LIGHT_MAX = integer("Макс. источников", "max", 16, 1, 64);
        B.pop();

        section(14, "deafness");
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

    private static void section(int index, String key) {
        category = index;
        B.push(key);
    }

    private static <T extends ConfigValue<?>> T add(String name, T v, Object def, double min, double max,
                                                    double step, List<String> options) {
        ENTRIES.add(new Entry(category, name, v, def, min, max, step, options));
        return v;
    }

    private static BooleanValue bool(String name, String key, boolean def) {
        return add(name, B.comment(name).define(key, def), def, 0, 0, 0, null);
    }

    private static DoubleValue num(String name, String key, double def, double min, double max, double step) {
        return add(name, B.comment(name).defineInRange(key, def, min, max), def, min, max, step, null);
    }

    private static IntValue integer(String name, String key, int def, int min, int max) {
        return add(name, B.comment(name).defineInRange(key, def, min, max), def, min, max, 1, null);
    }

    private static ConfigValue<String> choice(String name, String key, String def, List<String> options) {
        ConfigValue<String> v = B.comment(name).define(key, def);
        return add(name, v, def, 0, 0, 0, options);
    }
}
