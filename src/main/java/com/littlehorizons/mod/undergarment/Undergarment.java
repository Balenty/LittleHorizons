package com.littlehorizons.mod.undergarment;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import com.littlehorizons.mod.items.ItemDiaper;
import com.littlehorizons.mod.items.LHItems;

/**
 * Typed view of a diaper's canonical item NBT ({@code littlehorizons.undergarment}):
 * <ul>
 * <li>{@code type}: {@code "pull_up" | "cloth" | "plastic" | "sap" | "night" | "nano" | "void"}</li>
 * <li>{@code doubled}: {@code false | true}</li>
 * <li>{@code motive}: {@code "diaper_white" .. "diaper_tryagainstuffy"}</li>
 * <li>{@code liquids}: {@code 0..maxLiquids}</li>
 * <li>{@code solids}: {@code 0..maxSolids}</li>
 * <li>{@code boosted}: {@code true} (present only when a booster is tucked in)</li>
 * <li>{@code boosterType}: {@link BoosterType#id} (absent for the Cellulose Booster)</li>
 * <li>{@code water}: how much of {@code liquids} is only water (present only when greater than 0)</li>
 * </ul>
 * Every canonical key is always written in the same shape so GregTech's exact NBT recipe matching works uniformly for
 * freshly crafted, washed, printed, and used diapers.
 */
public final class Undergarment {

    public static final String NBT_KEY = "littlehorizons.undergarment";
    public static final int BOOSTER_NONE = 0;
    public static final int BOOSTER_CELLULOSE = BoosterType.CELLULOSE.id;
    public static final int BOOSTER_SAP = BoosterType.SAP.id;
    public static final int BOOSTER_NIGHT = BoosterType.NIGHT.id;
    public static final int BOOSTER_NANO = BoosterType.NANO.id;

    private static final String TYPE = "type";
    private static final String DOUBLED = "doubled";
    private static final String MOTIVE = "motive";
    private static final String LIQUIDS = "liquids";
    private static final String SOLIDS = "solids";
    private static final String BOOSTED = "boosted";
    private static final String BOOSTER_TYPE = "boosterType";
    private static final String SOAKED = "soaked";
    private static final String WATER = "water";

    private final ItemStack stack;

    private Undergarment(ItemStack stack) {
        this.stack = stack;
    }

    /** The diaper in the player's leggings slot, or null. */
    public static Undergarment worn(EntityPlayer player) {
        return of(player.getCurrentArmor(1)); // 0 boots, 1 leggings, 2 chest, 3 helmet
    }

    public static Undergarment of(ItemStack stack) {
        if (stack == null || !(stack.getItem() instanceof ItemDiaper)) return null;
        return new Undergarment(stack);
    }

    public static DiaperType typeOf(ItemStack stack) {
        if (stack == null) return DiaperType.CLOTH;
        NBTTagCompound data = dataTag(stack);
        if (data != null && data.hasKey(TYPE, 8)) {
            return DiaperType.fromFlags(data.getString(TYPE), data.getBoolean(DOUBLED));
        }
        return DiaperType.byMeta(stack.getItemDamage());
    }

    public static DiaperDesign designOf(ItemStack stack) {
        if (stack == null) return DiaperDesign.byIndex(0);
        NBTTagCompound data = dataTag(stack);
        if (data != null && data.hasKey(MOTIVE, 8)) {
            return DiaperDesign.byId(data.getString(MOTIVE));
        }
        return DiaperDesign.byIndex(0);
    }

    private static NBTTagCompound dataTag(ItemStack stack) {
        if (!stack.hasTagCompound()) return null;
        NBTTagCompound root = stack.getTagCompound();
        return root.hasKey(NBT_KEY, 10) ? root.getCompoundTag(NBT_KEY) : null;
    }

    public ItemStack stack() {
        return stack;
    }

    public DiaperType type() {
        return typeOf(stack);
    }

    public DiaperDesign design() {
        return designOf(stack);
    }

    public void setType(DiaperType newType) {
        if (newType == null) return;
        writeCanonical(newType, design(), getLiquids(), getSolids(), getBoosterType(), isSoaked());
    }

    public void setDesign(DiaperDesign newDesign) {
        if (newDesign == null) return;
        writeCanonical(type(), newDesign, getLiquids(), getSolids(), getBoosterType(), isSoaked());
    }

    public int getBoosterType() {
        NBTTagCompound data = dataTag(stack);
        if (data == null) return BOOSTER_NONE;
        if (data.hasKey(BOOSTER_TYPE)) {
            return knownBooster(data.getInteger(BOOSTER_TYPE));
        }
        return data.getBoolean(BOOSTED) ? BOOSTER_CELLULOSE : BOOSTER_NONE;
    }

    private static int knownBooster(int boosterType) {
        return BoosterType.byId(boosterType) != null ? boosterType : BOOSTER_NONE;
    }

    public boolean isBoosted() {
        return getBoosterType() != BOOSTER_NONE;
    }

    public void setBoosterType(int boosterType) {
        writeCanonical(type(), design(), getLiquids(), getSolids(), boosterType, isSoaked());
    }

    public void setBoosted(boolean boosted) {
        setBoosterType(boosted ? BOOSTER_CELLULOSE : BOOSTER_NONE);
    }

    public static int boosterWetBonus(int boosterType) {
        BoosterType booster = BoosterType.byId(boosterType);
        return booster != null ? booster.wetBonus() : 0;
    }

    public static int boosterMessBonus(int boosterType) {
        BoosterType booster = BoosterType.byId(boosterType);
        return booster != null ? booster.messBonus() : 0;
    }

    public boolean isSoaked() {
        NBTTagCompound data = dataTag(stack);
        return data != null && data.getBoolean(SOAKED);
    }

    public static boolean isSoaked(ItemStack stack) {
        Undergarment u = of(stack);
        return u != null && u.isSoaked();
    }

    public void setSoaked(boolean soaked) {
        writeCanonical(type(), design(), getLiquids(), getSolids(), getBoosterType(), soaked);
    }

    /** True for the Void Diaper: it takes everything and is never full. */
    public boolean isUnlimited() {
        return type().isVoid();
    }

    /** True if no more wetness fits (never for the Void Diaper). */
    public boolean isWetFull() {
        return !isUnlimited() && getLiquids() >= getMaxLiquids();
    }

    /** True if no more messiness fits (never for the Void Diaper). */
    public boolean isMessyFull() {
        return !isUnlimited() && getSolids() >= getMaxSolids();
    }

    public int getMaxLiquids() {
        return maxLiquids(type(), getBoosterType());
    }

    public int getMaxSolids() {
        return maxSolids(type(), getBoosterType());
    }

    private static int maxLiquids(DiaperType t, int boosterType) {
        return t.isVoid() ? DiaperType.UNLIMITED : t.maxLiquids() + boosterWetBonus(boosterType);
    }

    private static int maxSolids(DiaperType t, int boosterType) {
        return t.isVoid() ? DiaperType.UNLIMITED : t.maxSolids() + boosterMessBonus(boosterType);
    }

    /** {@code value + units} capped at {@code max}, without integer overflow. */
    public static int addCapped(int value, int units, int max) {
        return (int) Math.min(max, (long) value + units);
    }

    public int getLiquids() {
        return clamp(read(LIQUIDS), getMaxLiquids());
    }

    public int getSolids() {
        return clamp(read(SOLIDS), getMaxSolids());
    }

    /** The part of {@link #getLiquids} that is only water from outside. It never becomes Ammonia. */
    public int getWater() {
        return clamp(read(WATER), getLiquids());
    }

    /** Soaks up water, as much of it as still fits. */
    public void addWater(int units) {
        int before = getLiquids();
        int water = getWater();
        setLiquids(addCapped(before, units, getMaxLiquids()));
        int added = getLiquids() - before;
        if (added > 0) dataTag(stack).setInteger(WATER, water + added);
    }

    public void setLiquids(int v) {
        writeCanonical(type(), design(), v, getSolids(), getBoosterType(), isSoaked());
    }

    public void setSolids(int v) {
        writeCanonical(type(), design(), getLiquids(), v, getBoosterType(), isSoaked());
    }

    /** True if the stack carries nothing but the diaper data: no custom name, no enchantments. */
    public boolean hasOnlyDiaperData() {
        return dataTag(stack) != null && stack.getTagCompound()
            .func_150296_c()
            .size() == 1;
    }

    /** Ensures raw {@code /give} or legacy stacks carry the full canonical NBT layout. */
    public void ensureCanonical() {
        NBTTagCompound data = dataTag(stack);
        if (data == null || !data.hasKey(TYPE, 8)
            || !data.hasKey(DOUBLED)
            || !data.hasKey(MOTIVE, 8)
            || !data.hasKey(LIQUIDS)
            || !data.hasKey(SOLIDS)) {
            writeCanonical(type(), design(), getLiquids(), getSolids(), getBoosterType(), isSoaked());
        } else if (stack.getItemDamage() != type().meta) {
            stack.setItemDamage(type().meta);
        }
    }

    public double getLiquidsPercent() {
        int max = getMaxLiquids();
        return max <= 0 ? 0 : (double) getLiquids() / max;
    }

    public double getSolidsPercent() {
        int max = getMaxSolids();
        return max <= 0 ? 0 : (double) getSolids() / max;
    }

    private static int clamp(int v, int max) {
        return Math.max(0, Math.min(v, max));
    }

    private int read(String key) {
        NBTTagCompound data = dataTag(stack);
        return data == null ? 0 : data.getInteger(key);
    }

    private void writeCanonical(DiaperType t, DiaperDesign d, int liquids, int solids, int boosterType,
        boolean soaked) {
        int bt = knownBooster(boosterType);
        if (t.isVoid()) {
            // Never boosted and never washed.
            bt = BOOSTER_NONE;
            soaked = false;
        }
        int water = read(WATER);
        int maxL = maxLiquids(t, bt);
        int maxS = maxSolids(t, bt);
        stack.setItemDamage(t.meta);
        NBTTagCompound data = new NBTTagCompound();
        data.setString(TYPE, t.baseType);
        data.setBoolean(DOUBLED, t.doubled);
        data.setString(MOTIVE, d.id);
        data.setInteger(LIQUIDS, clamp(liquids, maxL));
        data.setInteger(SOLIDS, clamp(solids, maxS));
        if (bt != BOOSTER_NONE) data.setBoolean(BOOSTED, true);
        if (bt > BOOSTER_CELLULOSE) data.setInteger(BOOSTER_TYPE, bt);
        if (soaked) data.setBoolean(SOAKED, true);
        // The water share stays when something is added and can never be more than what is inside.
        water = clamp(water, clamp(liquids, maxL));
        if (water > 0) data.setInteger(WATER, water);

        NBTTagCompound root = stack.hasTagCompound() ? stack.getTagCompound() : new NBTTagCompound();
        root.removeTag("littlehorizons.design");
        root.setTag(NBT_KEY, data);
        stack.setTagCompound(root);
    }

    /** Creates a clean unboosted, dry diaper stack with full canonical NBT. */
    public static ItemStack createClean(DiaperType type, DiaperDesign design) {
        return create(type, design, 0, 0, BOOSTER_NONE, false);
    }

    /** Creates a freshly washed, water-soaked cloth/pull-up diaper that must be dried before use. */
    public static ItemStack createSoaked(DiaperType type, DiaperDesign design) {
        return create(type, design, 0, 0, BOOSTER_NONE, true);
    }

    /** Creates a diaper stack with exact canonical NBT for the given type, motive, fill level, and booster state. */
    public static ItemStack create(DiaperType type, DiaperDesign design, int liquids, int solids, boolean boosted) {
        return create(type, design, liquids, solids, boosted ? BOOSTER_CELLULOSE : BOOSTER_NONE, false);
    }

    /**
     * Creates a diaper stack with exact canonical NBT for the given booster type ({@link BoosterType#id}, 0 = none).
     */
    public static ItemStack create(DiaperType type, DiaperDesign design, int liquids, int solids, int boosterType) {
        return create(type, design, liquids, solids, boosterType, false);
    }

    /** Creates a diaper stack with exact canonical NBT including the optional {@code soaked} flag. */
    public static ItemStack create(DiaperType type, DiaperDesign design, int liquids, int solids, int boosterType,
        boolean soaked) {
        ItemStack result = new ItemStack(LHItems.DIAPER, 1, type.meta);
        Undergarment u = new Undergarment(result);
        u.writeCanonical(type, design != null ? design : DiaperDesign.byIndex(0), liquids, solids, boosterType, soaked);
        return result;
    }
}
