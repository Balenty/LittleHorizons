package com.littlehorizons.mod.undergarment;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumChatFormatting;

import com.littlehorizons.mod.LHConfig;
import com.littlehorizons.mod.items.ItemDiaper;

/**
 * The boosters that can be tucked into a diaper. Their protection works like vanilla enchantments, but it is derived
 * from the stored booster type: {@code MixinEnchantmentHelper} adds the levels to the enchantments of the diaper when
 * vanilla sums up the worn armor. The diaper itself never gets an enchantment tag, because GregTech compares its NBT.
 */
public enum BoosterType {

    // Declaration order = order in the creative tab. The id is stored in the diaper's NBT.
    CELLULOSE(1, "diaper_booster", "booster", "boosted", 1, 0, 0),
    SAP(2, "sap_booster", "booster_sap", "boosted_sap", 1, 1, 1),
    NIGHT(3, "night_booster", "booster_night", "boosted_night", 2, 2, 1),
    NANO(4, "nano_booster", "booster_nano", "boosted_nano", 3, 3, 1);

    /** Value of the NBT key {@code boosterType}, 0 = no booster. */
    public final int id;
    /** Registry name, texture and language key of the item. */
    public final String itemKey;
    /** HUD badge under textures/gui/hud/badges/. */
    public final String badge;
    /** Suffix of the tooltip line on a boosted diaper. */
    public final String tooltipKey;
    private final int featherFalling;
    private final int projectileProtection;
    private final int protection;

    BoosterType(int id, String itemKey, String badge, String tooltipKey, int featherFalling, int projectileProtection,
        int protection) {
        this.id = id;
        this.itemKey = itemKey;
        this.badge = badge;
        this.tooltipKey = tooltipKey;
        this.featherFalling = featherFalling;
        this.projectileProtection = projectileProtection;
        this.protection = protection;
    }

    /** The booster with that NBT value, or null for 0 and unknown values. */
    public static BoosterType byId(int id) {
        for (BoosterType type : values()) {
            if (type.id == id) return type;
        }
        return null;
    }

    public int wetBonus() {
        switch (this) {
            case SAP:
                return LHConfig.sapBoosterWet;
            case NIGHT:
                return LHConfig.nightBoosterWet;
            case NANO:
                return LHConfig.nanoBoosterWet;
            default:
                return LHConfig.boosterWet;
        }
    }

    public int messBonus() {
        switch (this) {
            case SAP:
                return LHConfig.sapBoosterMess;
            case NIGHT:
                return LHConfig.nightBoosterMess;
            case NANO:
                return LHConfig.nanoBoosterMess;
            default:
                return LHConfig.boosterMess;
        }
    }

    /** Tooltip lines like those of an enchanted item, e.g. "Feather Falling II". */
    public List<String> effectLines() {
        List<String> lines = new ArrayList<String>();
        addLine(lines, Enchantment.featherFalling, featherFalling);
        addLine(lines, Enchantment.projectileProtection, projectileProtection);
        addLine(lines, Enchantment.protection, protection);
        return lines;
    }

    private static void addLine(List<String> lines, Enchantment enchantment, int level) {
        if (level > 0) lines.add(EnumChatFormatting.GRAY + enchantment.getTranslatedName(level));
    }

    /**
     * The enchantments vanilla should use for this stack: its own ones plus those of the tucked-in booster. If the
     * diaper has the same enchantment itself, the higher level counts, not both. May be null like the vanilla list.
     */
    public static NBTTagList effectiveEnchantments(ItemStack stack) {
        NBTTagList own = stack.getEnchantmentTagList();
        if (!(stack.getItem() instanceof ItemDiaper)) return own;
        BoosterType booster = byId(
            Undergarment.of(stack)
                .getBoosterType());
        if (booster == null) return own;
        NBTTagList merged = own == null ? new NBTTagList() : (NBTTagList) own.copy();
        merge(merged, Enchantment.featherFalling, booster.featherFalling);
        merge(merged, Enchantment.projectileProtection, booster.projectileProtection);
        merge(merged, Enchantment.protection, booster.protection);
        return merged;
    }

    private static void merge(NBTTagList list, Enchantment enchantment, int level) {
        if (level <= 0) return;
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound tag = list.getCompoundTagAt(i);
            if (tag.getShort("id") != enchantment.effectId) continue;
            if (tag.getShort("lvl") < level) tag.setShort("lvl", (short) level);
            return;
        }
        NBTTagCompound tag = new NBTTagCompound();
        tag.setShort("id", (short) enchantment.effectId);
        tag.setShort("lvl", (short) level);
        list.appendTag(tag);
    }
}
