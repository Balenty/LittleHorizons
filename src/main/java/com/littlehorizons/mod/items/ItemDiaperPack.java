package com.littlehorizons.mod.items;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.littlehorizons.mod.Chat;
import com.littlehorizons.mod.LHSounds;
import com.littlehorizons.mod.LittleHorizonsMod;
import com.littlehorizons.mod.undergarment.DiaperDesign;
import com.littlehorizons.mod.undergarment.DiaperType;
import com.littlehorizons.mod.undergarment.Undergarment;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * 16 identical clean diapers without a booster in one stackable item, so AE2 stores one item type per diaper type and
 * design. The item damage is {@link DiaperType#meta}, the design is in the NBT ({@code littlehorizons.pack}).
 * <p>
 * An opened pack also stores how many diapers are left. That only happens when a crafting grid took single diapers out
 * or the inventory had no room for all of them; a full pack never has that tag, so all full packs stack.
 */
public class ItemDiaperPack extends Item {

    /** Diapers in a full pack. */
    public static final int SIZE = 16;

    private static final String NBT_KEY = "littlehorizons.pack";
    private static final String MOTIVE = "motive";
    private static final String LEFT = "left";
    /** Suffix of the icons of an opened pack. */
    private static final String OPENED = "_opened";

    @SideOnly(Side.CLIENT)
    private Map<String, IIcon> packs;

    public ItemDiaperPack() {
        setUnlocalizedName(LittleHorizonsMod.MODID + ".diaper_pack");
        setHasSubtypes(true);
        setMaxDamage(0);
        setMaxStackSize(64);
        setCreativeTab(ItemDiaper.TAB);
    }

    // ---- Contents --------------------------------------------------------------------------------------------

    public static ItemStack create(DiaperType type, DiaperDesign design) {
        return create(type, design, SIZE);
    }

    private static ItemStack create(DiaperType type, DiaperDesign design, int left) {
        ItemStack stack = new ItemStack(LHItems.DIAPER_PACK, 1, type.meta);
        NBTTagCompound data = new NBTTagCompound();
        data.setString(MOTIVE, design.id);
        if (left < SIZE) data.setByte(LEFT, (byte) left);
        NBTTagCompound root = new NBTTagCompound();
        root.setTag(NBT_KEY, data);
        stack.setTagCompound(root);
        return stack;
    }

    private static NBTTagCompound data(ItemStack stack) {
        return stack.hasTagCompound() ? stack.getTagCompound()
            .getCompoundTag(NBT_KEY) : new NBTTagCompound();
    }

    public static DiaperType getType(ItemStack stack) {
        return DiaperType.byMeta(stack.getItemDamage());
    }

    public static DiaperDesign getDesign(ItemStack stack) {
        return DiaperDesign.byId(data(stack).getString(MOTIVE));
    }

    /** Diapers in one pack of this stack: {@link #SIZE}, or fewer if it was opened. */
    public static int getLeft(ItemStack stack) {
        NBTTagCompound data = data(stack);
        return data.hasKey(LEFT) ? Math.max(1, Math.min(SIZE, data.getByte(LEFT))) : SIZE;
    }

    /** {@code amount} of the diapers in this pack as one stack. */
    public static ItemStack diapers(ItemStack pack, int amount) {
        ItemStack diaper = Undergarment.createClean(getType(pack), getDesign(pack));
        diaper.stackSize = amount;
        return diaper;
    }

    /** What is left of one pack after {@code taken} diapers were taken out: an opened pack, or null if it is empty. */
    private static ItemStack without(ItemStack pack, int taken) {
        int left = getLeft(pack) - taken;
        return left > 0 ? create(getType(pack), getDesign(pack), left) : null;
    }

    // ---- Opening ---------------------------------------------------------------------------------------------

    /** Puts the diapers of one pack into the free inventory slots. What does not fit stays in the opened pack. */
    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (world.isRemote) return stack;
        ItemStack[] inventory = player.inventory.mainInventory;
        int free = 0;
        for (ItemStack s : inventory) {
            if (s == null) free++;
        }
        boolean creative = player.capabilities.isCreativeMode;
        int left = getLeft(stack);
        int take = Math.min(left, free);
        // The opened pack needs a slot of its own if there are more packs in the hand.
        if (take < left && stack.stackSize > 1 && !creative) take--;
        if (take <= 0) {
            Chat.warn(player, "message.littlehorizons.diaper_pack.no_room");
            return stack;
        }
        int placed = 0;
        for (int i = 0; i < inventory.length && placed < take; i++) {
            if (inventory[i] != null) continue;
            inventory[i] = diapers(stack, 1);
            placed++;
        }
        ItemStack result = stack;
        if (!creative) {
            ItemStack rest = without(stack, take);
            if (stack.stackSize > 1) {
                stack.stackSize--;
                if (rest != null) player.inventory.addItemStackToInventory(rest);
            } else if (rest != null) {
                result = rest;
            } else {
                stack.stackSize = 0;
            }
        }
        world.playSoundAtEntity(player, LHSounds.CRINKLE, 0.7F, 1.0F);
        Chat.flavor(player, "message.littlehorizons.diaper_pack.opened", take);
        player.inventoryContainer.detectAndSendChanges();
        return result;
    }

    // The crafting grid takes out one diaper at a time (see LHRecipes.OpenPackRecipe); the opened pack stays there.

    @Override
    public boolean hasContainerItem(ItemStack stack) {
        return getLeft(stack) > 1;
    }

    @Override
    public ItemStack getContainerItem(ItemStack stack) {
        return without(stack, 1);
    }

    @Override
    public boolean doesContainerItemLeaveCraftingGrid(ItemStack stack) {
        return false;
    }

    // ---- Name, tooltip, icons --------------------------------------------------------------------------------

    /** E.g. "Night Diaper Pack (Peekabu Dragon)". */
    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        String diaper = StatCollector
            .translateToLocal("item." + LittleHorizonsMod.MODID + ".diaper_" + getType(stack).key + ".name");
        String name = StatCollector.translateToLocalFormatted("item.littlehorizons.diaper_pack.of", diaper);
        DiaperDesign design = getDesign(stack);
        if (design.id.equals(DiaperDesign.PLAIN_ID)) return name;
        return name + " (" + StatCollector.translateToLocal("design.littlehorizons." + design.id) + ")";
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        for (DiaperType type : DiaperType.values()) {
            for (DiaperDesign design : DiaperDesign.all()) {
                list.add(create(type, design));
            }
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        int left = getLeft(stack);
        tooltip.add(
            StatCollector.translateToLocalFormatted(
                left < SIZE ? "tooltip.littlehorizons.diaper_pack.opened" : "tooltip.littlehorizons.diaper_pack.full",
                left,
                SIZE));
        tooltip.add(StatCollector.translateToLocal("tooltip.littlehorizons.diaper_pack.open"));
        tooltip.add(StatCollector.translateToLocal("tooltip.littlehorizons.diaper_pack.grid"));
        tooltip.add(StatCollector.translateToLocal("tooltip.littlehorizons.diaper_pack.shelf"));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister reg) {
        itemIcon = reg.registerIcon("littlehorizons:diaper_pack/label");
        packs = new HashMap<String, IIcon>();
        for (DiaperDesign d : DiaperDesign.all()) {
            packs.put(d.id, reg.registerIcon("littlehorizons:diaper_pack/" + d.id));
            packs.put(d.id + OPENED, reg.registerIcon("littlehorizons:diaper_pack/" + d.id + OPENED));
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean requiresMultipleRenderPasses() {
        return true;
    }

    /** Pass 0: the label in the color of the diaper type, pass 1: the wrapped diapers. */
    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(ItemStack stack, int pass) {
        if (pass == 0) return itemIcon;
        IIcon pack = packs.get(getDesign(stack).id + (getLeft(stack) < SIZE ? OPENED : ""));
        return pack != null ? pack : itemIcon;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getColorFromItemStack(ItemStack stack, int renderPass) {
        return renderPass == 0 ? getType(stack).packColor() : 0xFFFFFF;
    }
}
