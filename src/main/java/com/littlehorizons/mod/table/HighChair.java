package com.littlehorizons.mod.table;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.ForgeEventFactory;

import com.littlehorizons.mod.Chat;
import com.littlehorizons.mod.blocks.BlockHighChair;
import com.littlehorizons.mod.blocks.LHBlocks;
import com.littlehorizons.mod.blocks.TileEntityHighChair;
import com.littlehorizons.mod.entity.EntityHighChairSeat;
import com.littlehorizons.mod.items.BabyMeal;
import com.littlehorizons.mod.progress.LHAchievement;
import com.littlehorizons.mod.progress.Progress;

import cpw.mods.fml.common.FMLLog;
import cpw.mods.fml.relauncher.ReflectionHelper;

/**
 * Sitting, eating and being fed in a High Chair. The effect of a {@link BabyMeal} lasts {@link #SEATED_FACTOR} times as
 * long for a sitting player, and {@link #FED_FACTOR} times as long for both players when somebody else feeds it.
 */
public final class HighChair {

    public static final int SEATED_FACTOR = 4;
    public static final int FED_FACTOR = 5;

    /** As long as drinking a sip, so that a held mouse button does not empty the bottle at once. */
    private static final int COOLDOWN_TICKS = 28;
    private static final Map<EntityPlayer, Long> LAST_MEAL = new WeakHashMap<EntityPlayer, Long>();

    private HighChair() {}

    /** Works on both sides. */
    public static boolean isSeated(EntityPlayer player) {
        return player.ridingEntity instanceof EntityHighChairSeat;
    }

    /**
     * Not meals although their action is eating: tools, implants, Easter eggs, relics and lunch boxes of other mods.
     */
    private static final String[] NO_FOOD = { "li.cil.oc.", "shukaro.warptheory.", "vswe.stevescarts.",
        "vazkii.botania.", "squeek.spiceoflife.", "tconstruct.armor." };

    /**
     * What may lie on the tray and be fed: filled Baby Bottles and Baby Bowls, every {@link ItemFood} and other items
     * that
     * are eaten
     * (e.g. GregTech and Galacticraft food). Potions and other drinks are not food.
     */
    public static boolean isServable(ItemStack stack) {
        if (stack == null || stack.getItem() == null) return false;
        if (stack.getItem() instanceof BabyMeal) return ((BabyMeal) stack.getItem()).effectOf(stack) != null;
        if (stack.getItem() instanceof ItemFood) return true;
        if (stack.getItemUseAction() != EnumAction.eat) return false;
        String name = stack.getItem()
            .getClass()
            .getName();
        for (String prefix : NO_FOOD) {
            if (name.startsWith(prefix)) return false;
        }
        return true;
    }

    private static EntityHighChairSeat seatOf(World world, int x, int y, int z) {
        AxisAlignedBB box = AxisAlignedBB.getBoundingBox(x, y, z, x + 1, y + 1, z + 1);
        for (Object o : world.getEntitiesWithinAABB(EntityHighChairSeat.class, box)) {
            EntityHighChairSeat seat = (EntityHighChairSeat) o;
            if (!seat.isDead && seat.riddenByEntity instanceof EntityPlayer) return seat;
        }
        return null;
    }

    /** Right-click on either half of the chair; x, y, z is the lower one. Both sides, returns true if handled. */
    public static boolean onClicked(World world, int x, int y, int z, EntityPlayer player) {
        if (world.getBlock(x, y, z) != LHBlocks.HIGH_CHAIR) return false;
        ItemStack held = player.getHeldItem();
        if (isSeated(player)) {
            // With something in the hand the item itself is used, e.g. drinking from the Baby Bottle.
            if (held != null) return false;
            if (!world.isRemote && seatOf(world, x, y, z) == player.ridingEntity) eatFromTray(world, x, y, z, player);
            return true;
        }
        boolean servable = isServable(held);
        if (held != null && !servable) return false;
        if (world.isRemote) return true;
        TileEntity te = world.getTileEntity(x, y, z);
        if (!(te instanceof TileEntityHighChair)) return true;
        TileEntityHighChair chair = (TileEntityHighChair) te;

        if (servable) {
            EntityHighChairSeat seat = seatOf(world, x, y, z);
            if (seat != null && feed((EntityPlayer) seat.riddenByEntity, player)) return true;
            if (!chair.put(held, sideOf(chair, x, y, z, player))) {
                Chat.warn(player, "message.littlehorizons.high_chair.full");
                return true;
            }
            if (!player.capabilities.isCreativeMode && --held.stackSize <= 0) {
                player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
            }
            player.inventoryContainer.detectAndSendChanges();
            world.playSoundEffect(x + 0.5D, y + 1.2D, z + 0.5D, "step.wood", 0.5F, 1.4F);
            return true;
        }
        if (player.isSneaking()) {
            ItemStack taken = chair.take(sideOf(chair, x, y, z, player));
            if (taken != null) {
                give(player, taken);
                world.playSoundAtEntity(player, "random.pop", 0.3F, 1.4F);
            }
            return true;
        }
        sit(world, x, y, z, player);
        return true;
    }

    private static int sideOf(TileEntityHighChair chair, int x, int y, int z, EntityPlayer player) {
        int facing = BlockHighChair.facingOf(player.worldObj.getBlockMetadata(x, y, z));
        return TraySide.lookedAt(chair, x, y, z, facing, player);
    }

    private static void sit(World world, int x, int y, int z, EntityPlayer player) {
        if (player instanceof FakePlayer || player.isRiding() || TableLying.isLying(player)) return;
        if (seatOf(world, x, y, z) != null) {
            Chat.warn(player, "message.littlehorizons.high_chair.occupied");
            return;
        }
        int facing = BlockHighChair.facingOf(world.getBlockMetadata(x, y, z));
        EntityHighChairSeat seat = new EntityHighChairSeat(world, x, y, z, facing);
        if (!world.spawnEntityInWorld(seat)) return;
        player.rotationYaw = BlockHighChair.yawOf(facing); // sent to the client by mountEntity
        player.rotationPitch = 20.0F;
        player.mountEntity(seat);
        Chat.flavor(player, "message.littlehorizons.high_chair.sit");
    }

    // ---- eating ------------------------------------------------------------------------------------------------

    private static boolean onCooldown(EntityPlayer eater) {
        Long last = LAST_MEAL.get(eater);
        long now = eater.worldObj.getTotalWorldTime();
        return last != null && now >= last && now - last < COOLDOWN_TICKS;
    }

    /** ItemFood.alwaysEdible, e.g. true for Golden Apples; null if the field was not found. */
    private static final Field ALWAYS_EDIBLE = findAlwaysEdible();

    private static Field findAlwaysEdible() {
        try {
            return ReflectionHelper.findField(ItemFood.class, "alwaysEdible", "field_77852_bZ");
        } catch (RuntimeException e) {
            FMLLog.warning("[LittleHorizons] ItemFood.alwaysEdible not found: %s", e);
            return null;
        }
    }

    /** Like eating by hand: some food can be eaten without being hungry. */
    private static boolean canEat(EntityPlayer player, ItemStack food) {
        boolean always = false;
        if (ALWAYS_EDIBLE != null && food.getItem() instanceof ItemFood) {
            try {
                always = ALWAYS_EDIBLE.getBoolean(food.getItem());
            } catch (IllegalAccessException ignored) {
                // then only when hungry
            }
        }
        return player.canEat(always);
    }

    /** Uses the place the player looks at; the other one only if there is nothing to eat or drink on it. */
    private static void eatFromTray(World world, int x, int y, int z, EntityPlayer player) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (!(te instanceof TileEntityHighChair) || onCooldown(player)) return;
        TileEntityHighChair chair = (TileEntityHighChair) te;
        int place = sideOf(chair, x, y, z, player);
        if (!isServable(chair.get(place))) place = 1 - place;
        ItemStack stack = chair.get(place);
        if (!isServable(stack)) {
            Chat.warn(player, "message.littlehorizons.high_chair.empty");
        } else if (stack.getItem() instanceof BabyMeal) {
            LAST_MEAL.put(player, world.getTotalWorldTime());
            ItemStack before = stack.copy();
            ItemStack rest = ((BabyMeal) stack.getItem()).serve(stack, player, null);
            chair.set(place, finished(player, before, rest)); // the bottle or bowl stays
        } else if (canEat(player, stack)) {
            chair.set(place, eat(player, stack.copy()));
        } else {
            Chat.warn(player, "message.littlehorizons.high_chair.nothungry");
        }
    }

    /** Server side: {@code feeder} gives one bite or sip of the held item to the sitting player. False = refused. */
    public static boolean feed(EntityPlayer eater, EntityPlayer feeder) {
        ItemStack held = feeder.getHeldItem();
        if (!isServable(held) || !isSeated(eater) || feeder == eater || feeder instanceof FakePlayer) return false;
        if (onCooldown(eater)) return true; // still chewing
        String eaterName = eater.getCommandSenderName();
        if (held.getItem() instanceof BabyMeal) {
            LAST_MEAL.put(eater, eater.worldObj.getTotalWorldTime());
            ItemStack before = held.copy();
            ItemStack rest = ((BabyMeal) held.getItem()).serve(held, eater, feeder);
            feeder.inventory.setInventorySlotContents(feeder.inventory.currentItem, finished(eater, before, rest));
        } else {
            if (!canEat(eater, held)) {
                Chat.warn(feeder, "message.littlehorizons.high_chair.feed.nothungry", eaterName);
                return false;
            }
            ItemStack one = held.copy();
            one.stackSize = 1;
            ItemStack rest = eat(eater, one);
            if (!feeder.capabilities.isCreativeMode) {
                if (--held.stackSize <= 0) {
                    feeder.inventory.setInventorySlotContents(feeder.inventory.currentItem, rest);
                } else if (rest != null) {
                    give(feeder, rest);
                }
            }
        }
        feeder.inventoryContainer.detectAndSendChanges();
        Chat.flavor(eater, "message.littlehorizons.high_chair.fed", feeder.getCommandSenderName());
        Chat.flavor(feeder, "message.littlehorizons.high_chair.feeding", eaterName);
        Progress.grant(eater, LHAchievement.HERE_COMES_THE_AIRPLANE);
        Progress.grant(feeder, LHAchievement.HERE_COMES_THE_AIRPLANE);
        return true;
    }

    /** Eats a single item like vanilla does; returns what is left (a bowl, for example) or null. */
    private static ItemStack eat(EntityPlayer eater, ItemStack one) {
        LAST_MEAL.put(eater, eater.worldObj.getTotalWorldTime());
        ItemStack before = one.copy();
        int slot = eater.inventory.currentItem;
        ItemStack held = eater.inventory.getStackInSlot(slot);
        ItemStack rest = finished(eater, before, one.onFoodEaten(eater.worldObj, eater));
        // Some mods (Witchery) clear the held slot after the last bite; here the meal is not in the hand.
        if (held != null && held != one && eater.inventory.getStackInSlot(slot) == null) {
            eater.inventory.setInventorySlotContents(slot, held);
        }
        eater.worldObj.playSoundAtEntity(eater, "random.eat", 0.6F, 1.1F);
        return rest != null && rest.stackSize > 0 ? rest : null;
    }

    /** Tells our metabolism and other mods about the meal, as if the player had eaten from the hand. */
    private static ItemStack finished(EntityPlayer eater, ItemStack eaten, ItemStack result) {
        return ForgeEventFactory.onItemUseFinish(eater, eaten, 0, result);
    }

    private static void give(EntityPlayer player, ItemStack stack) {
        if (!player.inventory.addItemStackToInventory(stack) && stack.stackSize > 0) {
            player.worldObj
                .spawnEntityInWorld(new EntityItem(player.worldObj, player.posX, player.posY, player.posZ, stack));
        }
        player.inventoryContainer.detectAndSendChanges();
    }
}
