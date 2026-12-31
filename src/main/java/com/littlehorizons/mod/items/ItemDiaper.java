package com.littlehorizons.mod.items;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.block.BlockDispenser;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.dispenser.BehaviorDefaultDispenseItem;
import net.minecraft.dispenser.IBehaviorDispenseItem;
import net.minecraft.dispenser.IBlockSource;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.ISpecialArmor;

import com.littlehorizons.mod.Chat;
import com.littlehorizons.mod.LittleHorizonsMod;
import com.littlehorizons.mod.client.model.ModelDiaper;
import com.littlehorizons.mod.undergarment.BoosterType;
import com.littlehorizons.mod.undergarment.DiaperDesign;
import com.littlehorizons.mod.undergarment.DiaperType;
import com.littlehorizons.mod.undergarment.LockedPants;
import com.littlehorizons.mod.undergarment.Undergarment;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Single unified Diaper item ({@code littlehorizons:diaper}) whose base type ({@code pull_up}, {@code cloth},
 * {@code plastic}, {@code sap}, {@code night}, {@code nano}, {@code void}), {@code doubled} flag, {@code motive},
 * {@code boosted} flag, and fill
 * counters live in canonical
 * NBT ({@link Undergarment}). Implements Forge's {@link ISpecialArmor} so leggings armor points scale dynamically
 * per NBT diaper type without losing durability.
 */
public class ItemDiaper extends ItemArmor implements ISpecialArmor {

    public static final CreativeTabs TAB = new CreativeTabs("littlehorizons") {

        @Override
        @SideOnly(Side.CLIENT)
        public Item getTabIconItem() {
            return LHItems.DIAPER;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public ItemStack getIconItemStack() {
            return Undergarment.createClean(DiaperType.CLOTH, DiaperDesign.byIndex(0));
        }
    };

    @SideOnly(Side.CLIENT)
    private Map<String, IIcon> icons;

    public ItemDiaper(ArmorMaterial material) {
        super(material, 0, 2); // armorType 2 = leggings
        setUnlocalizedName(LittleHorizonsMod.MODID + ".diaper");
        setMaxDamage(0);
        setHasSubtypes(true);
        setMaxStackSize(1);
        setCreativeTab(TAB);
        // ItemArmor lets a Dispenser put it on without asking isValidArmor.
        final IBehaviorDispenseItem putOn = (IBehaviorDispenseItem) BlockDispenser.dispenseBehaviorRegistry
            .getObject(this);
        final IBehaviorDispenseItem drop = new BehaviorDefaultDispenseItem();
        BlockDispenser.dispenseBehaviorRegistry.putObject(this, new IBehaviorDispenseItem() {

            @Override
            public ItemStack dispense(IBlockSource source, ItemStack stack) {
                return (Undergarment.isSoaked(stack) ? drop : putOn).dispense(source, stack);
            }
        });
    }

    // ---- NBT-driven design & type helpers --------------------------------------------------------------------

    public static DiaperDesign getDesign(ItemStack stack) {
        return Undergarment.designOf(stack);
    }

    public static void setDesign(ItemStack stack, DiaperDesign design) {
        Undergarment u = Undergarment.of(stack);
        if (u != null) u.setDesign(design);
    }

    public static DiaperType getType(ItemStack stack) {
        return Undergarment.typeOf(stack);
    }

    /**
     * Dynamic display name from NBT: e.g. "Pull-Up", "Soaked Cloth Diaper", "Double Plastic Diaper (Peekabu Dragon)".
     */
    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        DiaperType type = getType(stack);
        String base = StatCollector
            .translateToLocal("item." + LittleHorizonsMod.MODID + ".diaper_" + type.key + ".name");
        if (Undergarment.isSoaked(stack)) {
            base = StatCollector.translateToLocal("tooltip.littlehorizons.diaper.soaked_prefix") + " " + base;
        }
        DiaperDesign design = getDesign(stack);
        if (design.id.equals(DiaperDesign.PLAIN_ID)) return base;
        return base + " (" + StatCollector.translateToLocal("design.littlehorizons." + design.id) + ")";
    }

    @Override
    public boolean isValidArmor(ItemStack stack, int armorType, Entity entity) {
        if (Undergarment.isSoaked(stack)) return false;
        return super.isValidArmor(stack, armorType, entity);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (Undergarment.isSoaked(stack)) {
            if (!world.isRemote) {
                Chat.warn(player, "message.littlehorizons.diaper.soaked");
            }
            return stack;
        }
        if (player.inventory.armorInventory[1] == null && stack.stackSize > 0) {
            ItemStack one = stack.copy();
            one.stackSize = 1;
            player.inventory.armorInventory[1] = one;
            stack.stackSize--;
        }
        return stack;
    }

    @Override
    public EnumRarity getRarity(ItemStack stack) {
        return EnumRarity.epic;
    }

    @Override
    public void onUpdate(ItemStack stack, World world, Entity entity, int slot, boolean held) {
        // A diaper that got away from under Lockable Pants loses their mark.
        LockedPants.unmarkCarried(stack, world, entity);
        if (!world.isRemote && stack != null) {
            Undergarment u = Undergarment.of(stack);
            if (u != null) u.ensureCanonical();
            if (stack.stackSize > 1 && entity instanceof EntityPlayer) spread(stack, (EntityPlayer) entity);
        }
    }

    /**
     * The Unpackager puts all diapers of a pack into its output slot as one stack, which a player can take out. Such a
     * stack is spread over the free inventory slots, because diapers are not made to be used from a stack.
     */
    private static void spread(ItemStack stack, EntityPlayer player) {
        ItemStack[] inventory = player.inventory.mainInventory;
        for (int i = 0; i < inventory.length && stack.stackSize > 1; i++) {
            if (inventory[i] == null) inventory[i] = stack.splitStack(1);
        }
    }

    @Override
    public void onArmorTick(World world, EntityPlayer player, ItemStack stack) {
        if (!world.isRemote && stack != null) {
            Undergarment u = Undergarment.of(stack);
            if (u != null) u.ensureCanonical();
            if (stack.stackSize > 1) {
                ItemStack extra = stack.splitStack(stack.stackSize - 1);
                spread(extra, player);
                if (extra.stackSize > 0 && (player.inventory.getFirstEmptyStack() < 0
                    || !player.inventory.addItemStackToInventory(extra))) {
                    player.entityDropItem(extra, 0.5F);
                }
                player.inventoryContainer.detectAndSendChanges();
            }
        }
    }

    // ---- ISpecialArmor (dynamic NBT-driven armor points, zero durability wear) -------------------------------

    @Override
    public ArmorProperties getProperties(EntityLivingBase player, ItemStack armor, DamageSource source, double damage,
        int slot) {
        if (source.isUnblockable()) return new ArmorProperties(0, 0.0D, 0);
        int pts = getType(armor).armorPoints();
        return new ArmorProperties(0, pts / 25.0D, Integer.MAX_VALUE);
    }

    @Override
    public int getArmorDisplay(EntityPlayer player, ItemStack armor, int slot) {
        return getType(armor).armorPoints();
    }

    @Override
    public void damageArmor(EntityLivingBase entity, ItemStack stack, DamageSource source, int damage, int slot) {
        // Diapers have no durability and never break from combat damage.
    }

    // ---- Creative Tab & NEI sub-items (all types x 16 motives, collapsed into one NEI group per type)
    // ------------------

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        for (DiaperType type : DiaperType.values()) {
            for (DiaperDesign design : DiaperDesign.all()) {
                list.add(Undergarment.createClean(type, design));
            }
        }
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    private static void addWaterLine(List tooltip, Undergarment u) {
        if (u.getWater() <= 0) return;
        tooltip.add(
            EnumChatFormatting.AQUA
                + StatCollector.translateToLocalFormatted("tooltip.littlehorizons.undergarment.water", u.getWater()));
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        Undergarment u = Undergarment.of(stack);
        if (u == null) return;
        DiaperType type = u.type();
        if (type.isVoid()) {
            tooltip.add(StatCollector.translateToLocal("tooltip.littlehorizons.diaper.void.capacity"));
            tooltip.add(
                StatCollector.translateToLocalFormatted(
                    "tooltip.littlehorizons.diaper.void.stored",
                    u.getLiquids(),
                    u.getSolids()));
            addWaterLine(tooltip, u);
        } else {
            tooltip.add(
                StatCollector.translateToLocalFormatted(
                    "tooltip.littlehorizons.undergarment.liquids",
                    u.getLiquids(),
                    u.getMaxLiquids()));
            addWaterLine(tooltip, u);
            tooltip.add(
                StatCollector.translateToLocalFormatted(
                    "tooltip.littlehorizons.undergarment.solids",
                    u.getSolids(),
                    u.getMaxSolids()));
        }
        if (!Loader.isModLoaded("chromatictooltips")) {
            tooltip.add(
                StatCollector.translateToLocalFormatted("tooltip.littlehorizons.diaper.armor", type.armorPoints()));
        }
        BoosterType booster = BoosterType.byId(u.getBoosterType());
        if (booster != null) {
            tooltip.add(
                StatCollector.translateToLocalFormatted(
                    "tooltip.littlehorizons.diaper." + booster.tooltipKey,
                    booster.wetBonus(),
                    booster.messBonus()));
            tooltip.addAll(booster.effectLines());
        }
        if (u.isSoaked()) {
            tooltip
                .add(EnumChatFormatting.AQUA + StatCollector.translateToLocal("tooltip.littlehorizons.diaper.soaked"));
        }
        if (type.isVoid()) {
            tooltip.add(StatCollector.translateToLocal("tooltip.littlehorizons.diaper.void"));
        } else if (type.isPullUp()) {
            tooltip.add(StatCollector.translateToLocal("tooltip.littlehorizons.diaper.pull_up"));
        } else if (type.doubled) {
            tooltip.add(StatCollector.translateToLocal("tooltip.littlehorizons.diaper.double"));
        }
        if (!type.plastic) {
            tooltip.add(StatCollector.translateToLocal("tooltip.littlehorizons.undergarment.cauldron"));
        }
    }

    // ---- NBT-driven icons ------------------------------------------------------------------------------------

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister reg) {
        icons = new HashMap<String, IIcon>();
        for (DiaperDesign d : DiaperDesign.all()) {
            icons.put(d.id, reg.registerIcon(d.iconName()));
        }
        itemIcon = icons.get(DiaperDesign.PLAIN_ID);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconIndex(ItemStack stack) {
        if (icons == null) return itemIcon;
        IIcon icon = icons.get(getDesign(stack).id);
        return icon != null ? icon : itemIcon;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(ItemStack stack, int pass) {
        return getIconIndex(stack);
    }

    /** Strong blue while soaked, otherwise the soft tint of the diaper type. */
    @Override
    @SideOnly(Side.CLIENT)
    public int getColorFromItemStack(ItemStack stack, int renderPass) {
        return Undergarment.isSoaked(stack) ? 0x7EC8FF : getType(stack).tint();
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int damage) {
        return itemIcon;
    }

    // ---- NBT-driven 3D worn armor rendering ------------------------------------------------------------------

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, int slot, String type) {
        return getDesign(stack).armorTexture();
    }

    @Override
    @SideOnly(Side.CLIENT)
    public ModelBiped getArmorModel(EntityLivingBase entity, ItemStack stack, int armorSlot) {
        return ModelDiaper.prepare(stack, entity);
    }
}
