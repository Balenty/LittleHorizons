package com.littlehorizons.mod.events;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.block.Block;
import net.minecraft.block.BlockBed;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;
import net.minecraftforge.event.entity.player.EntityInteractEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerUseItemEvent;
import net.minecraftforge.event.entity.player.PlayerWakeUpEvent;

import com.littlehorizons.mod.Chat;
import com.littlehorizons.mod.LHConfig;
import com.littlehorizons.mod.LHSounds;
import com.littlehorizons.mod.blocks.BlockCrib;
import com.littlehorizons.mod.blocks.BlockDiaperShelf;
import com.littlehorizons.mod.blocks.BlockPotty;
import com.littlehorizons.mod.blocks.LHBlocks;
import com.littlehorizons.mod.blocks.MatDecor;
import com.littlehorizons.mod.effects.BathWater;
import com.littlehorizons.mod.effects.DiaperEffects;
import com.littlehorizons.mod.effects.PlushieBonus;
import com.littlehorizons.mod.effects.SizeEffect;
import com.littlehorizons.mod.integration.QuestIntegration;
import com.littlehorizons.mod.items.BabyMeal;
import com.littlehorizons.mod.items.ItemCleaningTool;
import com.littlehorizons.mod.items.ItemDiaper;
import com.littlehorizons.mod.items.ItemFootwear;
import com.littlehorizons.mod.items.ItemLockablePants;
import com.littlehorizons.mod.items.ItemToddlerLeash;
import com.littlehorizons.mod.items.LHItems;
import com.littlehorizons.mod.metabolism.FoodUtil;
import com.littlehorizons.mod.metabolism.ForcedPreset;
import com.littlehorizons.mod.metabolism.Metabolism;
import com.littlehorizons.mod.metabolism.SettingsNotice;
import com.littlehorizons.mod.network.LeashClient;
import com.littlehorizons.mod.network.NetworkHandler;
import com.littlehorizons.mod.progress.LHAchievement;
import com.littlehorizons.mod.progress.Progress;
import com.littlehorizons.mod.table.HighChair;
import com.littlehorizons.mod.table.TableChange;
import com.littlehorizons.mod.table.TableLying;
import com.littlehorizons.mod.undergarment.CauldronWashing;
import com.littlehorizons.mod.undergarment.LockedPants;
import com.littlehorizons.mod.undergarment.ToddlerLeash;
import com.littlehorizons.mod.undergarment.Undergarment;

import cpw.mods.fml.common.eventhandler.Event;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;

public class LHEvents {

    /** Tracks consecutive airborne ticks per player so landing in a Urine Puddle splashes in Survival and Creative. */
    private static final Map<EntityPlayer, Integer> AIR_TICKS = new WeakHashMap<EntityPlayer, Integer>();
    /** Position {x, z} of players on a Urine Puddle in the last tick. */
    private static final Map<EntityPlayer, double[]> PUDDLE_POS = new WeakHashMap<EntityPlayer, double[]>();
    /** Prevents double-firing the multiplayer diaper check on a single right-click. */
    private static final Map<EntityPlayer, Long> LAST_CHECK = new WeakHashMap<EntityPlayer, Long>();
    private static int serverTicks;

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        EntityPlayer player = event.player;
        applyPuddleSlip(player);
        if (event.side != Side.SERVER) return;
        checkPuddleLanding(player);
        DiaperEffects.tickRoot(player);
        DiaperEffects.updateBooties(player);
        TableLying.tick(player);
        LockedPants.tick(player);
        ToddlerLeash.tick(player);
        DiaperEffects.footsteps(player);
    }

    /**
     * Once per second for every player. Driven by the server tick: the player tick runs once per movement packet of the
     * client, so there a check like ticksExisted % 20 skips or repeats seconds when packets are late or bundled.
     */
    private static void everySecond() {
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null || server.getConfigurationManager() == null) return;
        serverTicks++;
        for (Object o : new ArrayList<Object>(server.getConfigurationManager().playerEntityList)) {
            EntityPlayer player = (EntityPlayer) o;
            if ((serverTicks + player.getEntityId()) % 20 != 0) continue; // not all players in the same tick
            Metabolism.tick(player);
            BathWater.update(player);
            SizeEffect.update(player);
            ForcedPreset.sync(player);
            DiaperEffects.updateFullPenalty(player);
            DiaperEffects.updateRash(player);
            Progress.checkOutfit(player);
            QuestIntegration.checkPlayer(player);
        }
    }

    /** Mobs also slip on urine puddles. */
    @SubscribeEvent
    public void onLivingUpdate(LivingEvent.LivingUpdateEvent event) {
        EntityLivingBase entity = event.entityLiving;
        if (entity.worldObj.isRemote || entity instanceof EntityPlayer) return;
        applyPuddleSlip(entity);
    }

    /**
     * Vanilla reads slipperiness from the block below minY - 1, which misses 1-pixel carpet-like blocks. Counteracting
     * part of the ground friction at tick end makes urine puddles feel slippery like ice on any surface.
     */
    private static void checkPuddleLanding(EntityPlayer player) {
        checkPuddleWalk(player);
        if (player.isInWater() || player.capabilities.isFlying || player.isRiding()) {
            AIR_TICKS.remove(player);
            return;
        }
        if (!player.onGround) {
            Integer prev = AIR_TICKS.get(player);
            AIR_TICKS.put(player, prev == null ? 1 : prev + 1);
            return;
        }
        Integer air = AIR_TICKS.remove(player);
        if (air != null && air >= 2 && isInPuddle(player)) {
            float volume = Math.min(0.85F, 0.5F + air * 0.02F);
            player.worldObj.playSoundAtEntity(
                player,
                "game.player.swim.splash",
                volume,
                0.95F + player.getRNG()
                    .nextFloat() * 0.25F);
        }
    }

    /** The server does not know how fast a player moves, so it compares the positions of two ticks. */
    private static void checkPuddleWalk(EntityPlayer player) {
        if (!player.onGround || player.isInWater()
            || player.isSneaking()
            || player.isRiding()
            || player.capabilities.isFlying
            || DiaperEffects.isRooted(player)
            || ItemFootwear.isWearing(player, LHItems.GRIPPY_SOCKS)
            || !isInPuddle(player)) {
            PUDDLE_POS.remove(player);
            return;
        }
        double[] last = PUDDLE_POS.put(player, new double[] { player.posX, player.posZ });
        if (last != null && Math.hypot(player.posX - last[0], player.posZ - last[1]) > 0.05D) {
            Progress.grant(player, LHAchievement.SLIPPERY_WHEN_WET);
        }
    }

    private static boolean isInPuddle(EntityLivingBase entity) {
        int x = MathHelper.floor_double(entity.posX);
        int y = MathHelper.floor_double(entity.boundingBox.minY + 0.05D);
        int z = MathHelper.floor_double(entity.posZ);
        return entity.worldObj.getBlock(x, y, z) == LHBlocks.URINE_PUDDLE;
    }

    private static void applyPuddleSlip(EntityLivingBase entity) {
        if (!entity.onGround || entity.isInWater() || entity.isSneaking() || DiaperEffects.isRooted(entity)) return;
        if (entity instanceof EntityPlayer && ((EntityPlayer) entity).capabilities.isFlying) return;
        double speed = Math.hypot(entity.motionX, entity.motionZ);
        if (speed <= 0.005D || !isInPuddle(entity)) return;
        if (ItemFootwear.isWearing(entity, LHItems.GRIPPY_SOCKS)) return;
        double maxSpeed = entity.isSprinting() ? 0.36D : 0.25D;
        double target = Math.min(Math.max(speed, maxSpeed), speed * 1.52D);
        double factor = target / speed;
        entity.motionX *= factor;
        entity.motionZ *= factor;
    }

    /** Eating and drinking raise the urge to wet / mess, see Metabolism#onConsumed. Fires on the server only. */
    @SubscribeEvent
    public void onItemUseFinish(PlayerUseItemEvent.Finish event) {
        EntityPlayer player = event.entityPlayer;
        if (player.worldObj.isRemote || event.item == null) return;
        if (event.item.getItem() == Items.milk_bucket) SizeEffect.end(player, true);
        EnumAction action = event.item.getItemUseAction();
        int hunger = FoodUtil.hungerOf(event.item);
        if (event.item.getItem() instanceof BabyMeal) {
            return; // BabyMeal.nourish already applied metabolism pressure
        } else if (action == EnumAction.eat) {
            Metabolism.onConsumed(player, false, hunger);
        } else if (action == EnumAction.drink) {
            Metabolism.onConsumed(player, true, hunger);
        }
    }

    /** Sleeping through the night can cause nighttime accidents (bedwetting) and grant the Crib Baby Mobile buff. */
    @SubscribeEvent
    public void onWakeUp(PlayerWakeUpEvent event) {
        EntityPlayer player = event.entityPlayer;
        if (player.worldObj.isRemote) return;
        if (!event.wakeImmediatly && !event.updateWorld) {
            Metabolism.onSleptThroughNight(player);
            int[][] crib = findCrib(player);
            if (crib != null) {
                Progress.grant(player, LHAchievement.SLEEP_LIKE_A_BABY);
                applyCribMobileBonus(player, crib[0]);
                PlushieBonus.apply(player, crib);
            }
        }
    }

    /** Positions {x, y, z} of the Crib half the player slept in and of its other half, or null without a Crib. */
    private static int[][] findCrib(EntityPlayer player) {
        World world = player.worldObj;
        ChunkCoordinates loc = player.playerLocation;
        if (loc != null && world.getBlock(loc.posX, loc.posY, loc.posZ) instanceof BlockCrib) {
            return cribHalves(world, loc.posX, loc.posY, loc.posZ);
        }
        int px = MathHelper.floor_double(player.posX);
        int py = MathHelper.floor_double(player.posY);
        int pz = MathHelper.floor_double(player.posZ);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (world.getBlock(px + dx, py + dy, pz + dz) instanceof BlockCrib) {
                        return cribHalves(world, px + dx, py + dy, pz + dz);
                    }
                }
            }
        }
        return null;
    }

    /** Positions {x, y, z} of the head half and foot half of the Crib, so Mobile checks always use the head end. */
    private static int[][] cribHalves(World world, int x, int y, int z) {
        int meta = world.getBlockMetadata(x, y, z);
        int[] toHead = BlockBed.field_149981_a[BlockBed.getDirection(meta)];
        if (BlockBed.isBlockHeadOfBed(meta)) {
            return new int[][] { { x, y, z }, { x - toHead[0], y, z - toHead[1] } };
        }
        return new int[][] { { x + toHead[0], y, z + toHead[1] }, { x, y, z } };
    }

    /** A Baby Mobile hanging above the Crib grants Absorption II for 10 minutes. */
    private static void applyCribMobileBonus(EntityPlayer player, int[] crib) {
        int bx = crib[0];
        int by = crib[1];
        int bz = crib[2];

        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = 1; dy <= 4; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (player.worldObj.getBlock(bx + dx, by + dy, bz + dz) == LHBlocks.BABY_MOBILE) {
                        player.addPotionEffect(new PotionEffect(Potion.field_76444_x.id, 10 * 60 * 20, 1));
                        player.worldObj.playSoundAtEntity(player, "note.harp", 0.7F, 1.25F);
                        Chat.flavor(player, "message.littlehorizons.mobile.crib_buff");
                        Progress.grant(player, LHAchievement.LULLABY);
                        return;
                    }
                }
            }
        }
    }

    /**
     * Handles the player-on-player interactions:
     * 1) Sneak-right-clicking a player on your Toddler Leash lets go.
     * 2) Lockable Plastic Pants in the hand: put them on the other player.
     * 3) Clicking a player lying on a changing table performs the diaper change.
     * 4) Food, Baby Food or a Baby Bottle in the hand: feed the player sitting in a High Chair.
     * 5) Toddler Leash in the hand: clip it on the other player.
     * 6) Sneak-right-clicking another player with an empty hand performs a diaper check.
     */
    @SubscribeEvent
    public void onEntityInteract(EntityInteractEvent event) {
        if (!(event.target instanceof EntityPlayer)) return;
        EntityPlayer target = (EntityPlayer) event.target;
        EntityPlayer actor = event.entityPlayer;

        if (target != actor && actor.isSneaking() && !TableLying.isLying(target)) {
            boolean handled = actor.worldObj.isRemote ? LeashClient.isHeldBy(target.getEntityId(), actor.getEntityId())
                : ToddlerLeash.trySneakRelease(target, actor);
            if (handled) {
                event.setCanceled(true);
                return;
            }
        }

        // Lockable Plastic Pants: only ever put on by another player.
        ItemStack inHand = actor.getHeldItem();
        if (target != actor && inHand != null && inHand.getItem() instanceof ItemLockablePants) {
            event.setCanceled(true);
            if (!actor.worldObj.isRemote) LockedPants.tryPutOn(target, actor);
            return;
        }

        if (TableLying.isLying(target)) {
            event.setCanceled(true);
            if (!actor.worldObj.isRemote && target != actor) TableChange.tryChange(target, actor);
            return;
        }

        // A player sitting in a High Chair is fed.
        if (target != actor && HighChair.isSeated(target) && HighChair.isServable(inHand)) {
            event.setCanceled(true);
            if (actor.worldObj.isRemote) {
                clientFeedTick = actor.ticksExisted;
            } else {
                HighChair.feed(target, actor);
            }
            return;
        }

        if (target != actor && inHand != null && inHand.getItem() instanceof ItemToddlerLeash) {
            event.setCanceled(true);
            if (!actor.worldObj.isRemote) ToddlerLeash.tryAttach(target, actor);
            return;
        }

        if (target == actor || !actor.isSneaking() || actor.getHeldItem() != null) return;
        event.setCanceled(true);
        if (actor.worldObj.isRemote) return;

        long now = actor.worldObj.getTotalWorldTime();
        Long last = LAST_CHECK.get(actor);
        if (last != null && now - last < 20L) return;
        LAST_CHECK.put(actor, now);

        performDiaperCheck(actor, target);
    }

    /** Client: tick of the last click that fed somebody. The same click must not start eating the held item. */
    private static int clientFeedTick = -1;

    @SubscribeEvent
    public void onUseItemAfterFeeding(PlayerInteractEvent event) {
        if (event.action == PlayerInteractEvent.Action.RIGHT_CLICK_AIR && event.entityPlayer.worldObj.isRemote
            && event.entityPlayer.ticksExisted == clientFeedTick) event.setCanceled(true);
    }

    /** No hostile mobs spawn on Playmats. */
    @SubscribeEvent
    public void onCheckSpawn(LivingSpawnEvent.CheckSpawn event) {
        if (!(event.entityLiving instanceof IMob)) return;
        int x = MathHelper.floor_float(event.x);
        int y = MathHelper.floor_float(event.y);
        int z = MathHelper.floor_float(event.z);
        if (MatDecor.isMat(event.world, x, y, z)) event.setResult(Event.Result.DENY);
    }

    private static void performDiaperCheck(EntityPlayer checker, EntityPlayer target) {
        String targetName = target.getCommandSenderName();
        Undergarment u = Undergarment.worn(target);
        if (u == null) {
            Chat.warn(checker, "message.littlehorizons.check.nodiaper", targetName);
            return;
        }
        Progress.grant(checker, LHAchievement.JUST_CHECKING);
        target.worldObj.playSoundAtEntity(target, LHSounds.CRINKLE, 0.35F, 1.0F);
        Chat.flavor(target, "message.littlehorizons.check.checked", checker.getCommandSenderName());

        if (u.isUnlimited()) {
            Chat.flavor(checker, "message.littlehorizons.check.void", targetName, u.getLiquids(), u.getSolids());
            return;
        }
        int w = u.getLiquids();
        int mw = u.getMaxLiquids();
        int m = u.getSolids();
        int mm = u.getMaxSolids();
        if (w == 0 && m == 0) {
            Chat.flavor(checker, "message.littlehorizons.check.clean", targetName, w, mw, m, mm);
        } else if (w >= mw || m >= mm) {
            Chat.warn(checker, "message.littlehorizons.check.full", targetName, w, mw, m, mm);
        } else if (u.getLiquidsPercent() >= 0.5D || u.getSolidsPercent() >= 0.5D) {
            Chat.warn(checker, "message.littlehorizons.check.heavy", targetName, w, mw, m, mm);
        } else {
            Chat.warn(checker, "message.littlehorizons.check.damp", targetName, w, mw, m, mm);
        }
    }

    /** LOWEST: whatever cancels a death has had its say by then, but the drops are not collected yet. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onDeath(LivingDeathEvent event) {
        if (event.entityLiving instanceof EntityPlayerMP && !event.entityLiving.worldObj.isRemote) {
            ToddlerLeash.releaseAll((EntityPlayer) event.entityLiving);
            LockedPants.onDeath((EntityPlayer) event.entityLiving);
            SizeEffect.end((EntityPlayer) event.entityLiving, false);
        }
    }

    /** Somebody comes into view: tells the watcher how big to draw them. */
    @SubscribeEvent
    public void onStartTracking(net.minecraftforge.event.entity.player.PlayerEvent.StartTracking event) {
        if (event.target instanceof EntityPlayer && event.entityPlayer instanceof EntityPlayerMP) {
            SizeEffect.sendTo((EntityPlayer) event.target, (EntityPlayerMP) event.entityPlayer);
        }
    }

    @SubscribeEvent
    public void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        ToddlerLeash.onLogin(event.player);
        ForcedPreset.sync(event.player);
    }

    @SubscribeEvent
    public void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        ToddlerLeash.releaseAll(event.player);
        TableLying.forget(event.player);
        LockedPants.forget(event.player);
        SettingsNotice.forget(event.player);
    }

    @SubscribeEvent
    public void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        TableLying.forget(event.player);
    }

    @SubscribeEvent
    public void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        TableLying.forget(event.player);
    }

    /** Network packets are handled here, on the server thread. */
    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        NetworkHandler.drain();
        everySecond();
        ToddlerLeash.syncAll();
        SettingsNotice.tick();
        QuestIntegration.serverTick();
    }

    /** A rooted player (accident) cannot jump out of it either. Fires on the client as well as the server. */
    @SubscribeEvent
    public void onJump(LivingEvent.LivingJumpEvent event) {
        if (DiaperEffects.isRooted(event.entityLiving)) {
            event.entityLiving.motionX = 0;
            event.entityLiving.motionY = 0;
            event.entityLiving.motionZ = 0;
        }
    }

    /** Landing on a Urine Puddle plays a water splash sound for mobs (players are handled by checkPuddleLanding). */
    @SubscribeEvent
    public void onFall(LivingFallEvent event) {
        EntityLivingBase entity = event.entityLiving;
        if (entity.worldObj.isRemote || entity instanceof EntityPlayer || event.distance < 0.2F || !isInPuddle(entity))
            return;
        float volume = Math.min(0.85F, 0.45F + event.distance * 0.08F);
        entity.worldObj.playSoundAtEntity(
            entity,
            "game.player.swim.splash",
            volume,
            0.95F + entity.getRNG()
                .nextFloat() * 0.25F);
    }

    /**
     * Creative players break blocks with the first click, and the block never hears of it. On the front of a Diaper
     * Shelf the click takes an item like in Survival and never breaks the shelf; the other faces break it as usual.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onCreativeShelfClick(PlayerInteractEvent event) {
        if (event.action != PlayerInteractEvent.Action.LEFT_CLICK_BLOCK || event.world.isRemote) return;
        if (!event.entityPlayer.capabilities.isCreativeMode) return;
        if (!BlockDiaperShelf.isShelfFront(event.world, event.x, event.y, event.z, event.face)) return;
        event.setCanceled(true);
        LHBlocks.DIAPER_SHELF.onBlockClicked(event.world, event.x, event.y, event.z, event.entityPlayer);
    }

    /**
     * Original: right-clicking a water cauldron with a diaper (or Rag/Mop) washes it. Also allows left-clicking a
     * Urine Puddle with a Rag/Mop to wipe it up. LOWEST priority, so a click that a claim protection has forbidden
     * never gets here. Server side only: a click canceled on the client would never be sent to the server.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onInteract(PlayerInteractEvent event) {
        World world = event.world;
        // Clicks into the air have the coordinates 0, 0, 0 and must not load that chunk.
        if (world.isRemote || event.action == PlayerInteractEvent.Action.RIGHT_CLICK_AIR) return;
        Block block = world.getBlock(event.x, event.y, event.z);
        ItemStack held = event.entityPlayer.getHeldItem();
        if (held == null) return;

        if (event.action == PlayerInteractEvent.Action.LEFT_CLICK_BLOCK && block == LHBlocks.URINE_PUDDLE
            && held.getItem() instanceof ItemCleaningTool) {
            event.setCanceled(true);
            ItemCleaningTool.tryWipe(held, event.entityPlayer, world, event.x, event.y, event.z);
            return;
        }

        if (event.action != PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK) return;
        if (block != Blocks.cauldron) return;
        if (BlockPotty.isFilled(held)) {
            event.setCanceled(true);
            int level = world.getBlockMetadata(event.x, event.y, event.z);
            if (level <= 0) {
                Chat.warn(event.entityPlayer, "message.littlehorizons.potty.nowater");
                return;
            }
            world.setBlockMetadataWithNotify(event.x, event.y, event.z, level - 1, 2);
            BlockPotty.emptyHeld(event.entityPlayer);
            return;
        }
        boolean isDiaper = held.getItem() instanceof ItemDiaper;
        boolean isTool = held.getItem() instanceof ItemCleaningTool;
        boolean isUnderpad = held.getItem() == net.minecraft.item.Item.getItemFromBlock(LHBlocks.UNDERPAD);
        if (!isDiaper && !isTool && !isUnderpad) return;

        event.setCanceled(true);
        int level = world.getBlockMetadata(event.x, event.y, event.z); // 0..3 water level
        if (level <= 0) {
            Chat.warn(
                event.entityPlayer,
                "event.littlehorizons.undergarment.use.cauldron.no_water.text",
                held.getDisplayName());
            return;
        }
        if (isTool) {
            if (!ItemCleaningTool.clean(held)) {
                Chat.warn(
                    event.entityPlayer,
                    "event.littlehorizons.undergarment.use.cauldron.nothing.text",
                    held.getDisplayName());
                return;
            }
            world.setBlockMetadataWithNotify(event.x, event.y, event.z, level - 1, 2);
            Chat.flavor(
                event.entityPlayer,
                "event.littlehorizons.undergarment.use.cauldron.text",
                held.getDisplayName());
            return;
        }
        if (isUnderpad) {
            if (held.getItemDamage() <= 0) {
                Chat.warn(
                    event.entityPlayer,
                    "event.littlehorizons.undergarment.use.cauldron.nothing.text",
                    held.getDisplayName());
                return;
            }
            if (held.stackSize == 1) {
                held.setItemDamage(0);
            } else {
                held.stackSize--;
                ItemStack cleaned = new ItemStack(LHBlocks.UNDERPAD, 1, 0);
                if (!event.entityPlayer.inventory.addItemStackToInventory(cleaned)) {
                    event.entityPlayer.entityDropItem(cleaned, 0.5F);
                }
            }
            world.setBlockMetadataWithNotify(event.x, event.y, event.z, level - 1, 2);
            Chat.flavor(
                event.entityPlayer,
                "event.littlehorizons.undergarment.use.cauldron.text",
                held.getDisplayName());
            return;
        }
        int feces = CauldronWashing.wash(held);
        if (feces < 0) {
            Chat.warn(
                event.entityPlayer,
                "event.littlehorizons.undergarment.use.cauldron.nothing.text",
                held.getDisplayName());
            return;
        }
        if (LHConfig.cauldronFeces && feces > 0) {
            event.entityPlayer.entityDropItem(new ItemStack(LHItems.FECES, feces), 0.5F);
        }
        world.setBlockMetadataWithNotify(event.x, event.y, event.z, level - 1, 2);
        Progress.grant(event.entityPlayer, LHAchievement.GOOD_AS_NEW);
        Chat.flavor(event.entityPlayer, "event.littlehorizons.undergarment.use.cauldron.text", held.getDisplayName());
    }

    /**
     * Throwing a wet diaper into a water cauldron washes it as well. Checked twice per second for item entities
     * near players.
     */
    @SubscribeEvent
    @SuppressWarnings("rawtypes")
    public void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.side != Side.SERVER || event.phase != TickEvent.Phase.END) return;
        World world = event.world;
        if (world.getTotalWorldTime() % 10 != 0) return;
        for (Object o : world.playerEntities) {
            EntityPlayer player = (EntityPlayer) o;
            List items = world.getEntitiesWithinAABB(EntityItem.class, player.boundingBox.expand(16.0, 8.0, 16.0));
            for (Object e : items) {
                washDropped(world, (EntityItem) e);
            }
        }
    }

    private static void washDropped(World world, EntityItem entity) {
        ItemStack stack = entity.getEntityItem();
        if (stack == null) return;
        boolean isDiaper = stack.getItem() instanceof ItemDiaper;
        boolean isTool = stack.getItem() instanceof ItemCleaningTool;
        boolean isUnderpad = stack.getItem() == net.minecraft.item.Item.getItemFromBlock(LHBlocks.UNDERPAD);
        if (!isDiaper && !isTool && !isUnderpad) return;
        int bx = MathHelper.floor_double(entity.posX);
        int by = MathHelper.floor_double(entity.posY);
        int bz = MathHelper.floor_double(entity.posZ);
        if (world.getBlock(bx, by, bz) != Blocks.cauldron) return;
        int level = world.getBlockMetadata(bx, by, bz);
        if (level <= 0) return;
        if (isTool) {
            if (!ItemCleaningTool.clean(stack)) return; // clean already, stay quiet
            entity.setEntityItemStack(stack);
            world.setBlockMetadataWithNotify(bx, by, bz, level - 1, 2);
            EntityPlayer nearest = world.getClosestPlayerToEntity(entity, 16.0D);
            if (nearest != null) {
                Chat.flavor(nearest, "event.littlehorizons.undergarment.use.cauldron.text", stack.getDisplayName());
            }
            return;
        }
        if (isUnderpad) {
            if (stack.getItemDamage() <= 0) return; // clean already, stay quiet
            if (stack.stackSize == 1) {
                stack.setItemDamage(0);
                entity.setEntityItemStack(stack);
            } else {
                stack.stackSize--;
                entity.setEntityItemStack(stack);
                world.spawnEntityInWorld(
                    new EntityItem(
                        world,
                        entity.posX,
                        entity.posY + 0.3D,
                        entity.posZ,
                        new ItemStack(LHBlocks.UNDERPAD, 1, 0)));
            }
            world.setBlockMetadataWithNotify(bx, by, bz, level - 1, 2);
            EntityPlayer nearest = world.getClosestPlayerToEntity(entity, 16.0D);
            if (nearest != null) {
                Chat.flavor(nearest, "event.littlehorizons.undergarment.use.cauldron.text", stack.getDisplayName());
            }
            return;
        }
        int feces = CauldronWashing.wash(stack);
        if (feces < 0) return; // clean already, stay quiet
        entity.setEntityItemStack(stack); // mark the changed NBT for syncing
        if (LHConfig.cauldronFeces && feces > 0) {
            world.spawnEntityInWorld(
                new EntityItem(
                    world,
                    entity.posX,
                    entity.posY + 0.3D,
                    entity.posZ,
                    new ItemStack(LHItems.FECES, feces)));
        }
        world.setBlockMetadataWithNotify(bx, by, bz, level - 1, 2);
        EntityPlayer nearest = world.getClosestPlayerToEntity(entity, 16.0D);
        if (nearest != null) {
            Chat.flavor(nearest, "event.littlehorizons.undergarment.use.cauldron.text", stack.getDisplayName());
            Progress.grant(nearest, LHAchievement.GOOD_AS_NEW);
        }
    }
}
