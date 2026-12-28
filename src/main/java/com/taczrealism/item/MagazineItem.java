package com.taczrealism.item;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IAmmo;
import com.tacz.guns.api.item.IAmmoBox;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.builder.AmmoItemBuilder;
import com.taczrealism.Config;
import com.taczrealism.TaczRealism;
import com.taczrealism.client.MagazineRenderer;
import com.taczrealism.feature.MagazineDiscard;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import java.util.List;
import java.util.function.Consumer;

/** Магазин: маленький ящик патронов, из которого TACZ умеет перезаряжаться */
public class MagazineItem extends Item implements IAmmoBox {
    public MagazineItem() {
        super(new Properties().stacksTo(1));
    }

    public static ItemStack create(ResourceLocation gun, ResourceLocation ammo, int count, int capacity, int level) {
        ItemStack stack = new ItemStack(TaczRealism.MAGAZINE.get());
        CompoundTag tag = stack.getOrCreateTag();
        tag.putString("GunId", gun.toString());
        tag.putString("AmmoId", ammo.toString());
        tag.putInt("Capacity", Math.max(1, capacity));
        tag.putInt("Level", level);
        tag.putInt("Count", Math.max(0, Math.min(count, capacity)));
        return stack;
    }

    private static ResourceLocation id(ItemStack stack, String key) {
        ResourceLocation r = stack.hasTag() ? ResourceLocation.tryParse(stack.getTag().getString(key)) : null;
        return r == null || r.getPath().isEmpty() ? new ResourceLocation("tacz", "empty") : r;
    }

    public static ResourceLocation gunId(ItemStack stack) {
        return id(stack, "GunId");
    }

    private static int capacity(ItemStack stack) {
        return stack.hasTag() ? Math.max(1, stack.getTag().getInt("Capacity")) : 1;
    }

    @Override
    public ResourceLocation getAmmoId(ItemStack stack) {
        return id(stack, "AmmoId");
    }

    @Override
    public int getAmmoCount(ItemStack stack) {
        return stack.hasTag() ? stack.getTag().getInt("Count") : 0;
    }

    @Override
    public void setAmmoId(ItemStack stack, ResourceLocation ammo) {
        // пустой магазин помнит свой калибр
        if (!ammo.getPath().equals("empty")) stack.getOrCreateTag().putString("AmmoId", ammo.toString());
    }

    @Override
    public void setAmmoCount(ItemStack stack, int count) {
        stack.getOrCreateTag().putInt("Count", Math.max(0, Math.min(count, capacity(stack))));
    }

    @Override
    public boolean isAmmoBoxOfGun(ItemStack gunStack, ItemStack box) {
        if (!Config.MAG_FEED.get()) return false;
        IGun gun = IGun.getIGunOrNull(gunStack);
        if (gun == null) return false;
        if (!Config.MAG_ANY_GUN.get()) return gun.getGunId(gunStack).equals(gunId(box));
        return TimelessAPI.getCommonGunIndex(gun.getGunId(gunStack))
                .map(i -> i.getGunData().getAmmoId().equals(getAmmoId(box))).orElse(false);
    }

    @Override public ItemStack setAmmoLevel(ItemStack stack, int level) { return stack; }
    @Override public int getAmmoLevel(ItemStack stack) { return 0; }
    @Override public boolean isCreative(ItemStack stack) { return false; }
    @Override public boolean isAllTypeCreative(ItemStack stack) { return false; }
    @Override public ItemStack setCreative(ItemStack stack, boolean allType) { return stack; }

    // ПКМ по патронам - набить, ПКМ по пустому слоту - вынуть
    @Override
    public boolean overrideStackedOnOther(ItemStack magazine, Slot slot, ClickAction action, Player player) {
        if (!Config.MAG_FILL.get() || action != ClickAction.SECONDARY) return false;
        ItemStack other = slot.getItem();
        if (other.isEmpty()) {
            ItemStack out = takeOut(magazine);
            if (out.isEmpty()) return false;
            ItemStack rest = slot.safeInsert(out);
            setAmmoCount(magazine, getAmmoCount(magazine) + rest.getCount());
            return true;
        }
        return load(magazine, other, player);
    }

    @Override
    public boolean overrideOtherStackedOnMe(ItemStack magazine, ItemStack other, Slot slot, ClickAction action,
                                            Player player, SlotAccess access) {
        if (!Config.MAG_FILL.get() || action != ClickAction.SECONDARY || !slot.allowModification(player)) return false;
        if (other.isEmpty()) {
            ItemStack out = takeOut(magazine);
            if (out.isEmpty()) return false;
            access.set(out);
            return true;
        }
        return load(magazine, other, player);
    }

    private boolean load(ItemStack magazine, ItemStack ammo, Player player) {
        IAmmo iAmmo = IAmmo.getIAmmoOrNull(ammo);
        if (iAmmo == null || !iAmmo.getAmmoId(ammo).equals(getAmmoId(magazine))) return false;
        int moved = Math.min(ammo.getCount(), capacity(magazine) - getAmmoCount(magazine));
        if (moved <= 0) return false;
        ammo.shrink(moved);
        setAmmoCount(magazine, getAmmoCount(magazine) + moved);
        player.playSound(SoundEvents.ARMOR_EQUIP_IRON, 0.6F, 1.6F);
        return true;
    }

    private ItemStack takeOut(ItemStack magazine) {
        int count = getAmmoCount(magazine);
        if (count <= 0) return ItemStack.EMPTY;
        ItemStack out = AmmoItemBuilder.create().setId(getAmmoId(magazine)).setCount(1).build();
        int moved = Math.min(count, out.getMaxStackSize());
        out.setCount(moved);
        setAmmoCount(magazine, count - moved);
        return out;
    }

    @Override
    public Component getName(ItemStack stack) {
        var index = TimelessAPI.getCommonGunIndex(gunId(stack)).orElse(null);
        if (index == null) return super.getName(stack);
        return Component.translatable("item.taczrealism.magazine.of",
                Component.translatable(index.getPojo().getName()));
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal(getAmmoCount(stack) + " / " + capacity(stack)));
        tooltip.add(Component.literal(getAmmoId(stack).toString()));
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return Config.MAG_BAR.get();
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13F * getAmmoCount(stack) / capacity(stack));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0xE0B040;
    }

    public static void fillTab(CreativeModeTab.Output out) {
        if (!Config.MAG_TAB.get()) return;
        TimelessAPI.getAllCommonGunIndex().stream()
                .sorted((a, b) -> a.getKey().toString().compareTo(b.getKey().toString()))
                .forEach(e -> {
                    if (!MagazineDiscard.hasMagazine(e.getKey())) return;
                    var data = e.getValue().getGunData();
                    add(out, e.getKey(), data.getAmmoId(), data.getAmmoAmount(), 0);
                    int[] extended = data.getExtendedMagAmmoAmount();
                    if (extended == null || !Config.MAG_TAB_EXTENDED.get()) return;
                    for (int i = 0; i < extended.length; i++) {
                        add(out, e.getKey(), data.getAmmoId(), extended[i], i + 1);
                    }
                });
    }

    private static void add(CreativeModeTab.Output out, ResourceLocation gun, ResourceLocation ammo,
                            int capacity, int level) {
        out.accept(create(gun, ammo, capacity, capacity, level));
        if (Config.MAG_TAB_EMPTY.get()) out.accept(create(gun, ammo, 0, capacity, level));
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return MagazineRenderer.instance();
            }
        });
    }
}
