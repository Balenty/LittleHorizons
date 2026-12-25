package com.littlehorizons.mod.mixin.late;

import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.littlehorizons.mod.client.model.ModelOnesie;
import com.littlehorizons.mod.items.ItemOnesie;

/** Draws the onesie on BiblioCraft's Armor Stand, see {@link MixinBlockArmorStand}. */
@Pseudo
@Mixin(targets = "jds.bibliocraft.rendering.TileEntityArmorStandRenderer", remap = false)
public abstract class MixinTileEntityArmorStandRenderer {

    /** The stand draws a diaper on an invisible player of this size, whose neck is at this height. */
    private static final float PLAYER_SCALE = 0.9375F;
    private static final double NECK = 1.5435D;

    @Inject(method = "func_147500_a", at = @At("RETURN"), remap = false)
    private void littlehorizons$drawOnesie(TileEntity te, double x, double y, double z, float partialTicks,
        CallbackInfo ci) {
        if (!(te instanceof IInventory)) return;
        ItemStack chest = ((IInventory) te).getStackInSlot(1);
        if (chest == null || !(chest.getItem() instanceof ItemOnesie)) return;
        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5D, y + NECK, z + 0.5D);
        GL11.glRotatef(270F - 90F * (te.getBlockMetadata() & 3), 0F, 1F, 0F);
        GL11.glRotatef(180F, 1F, 0F, 0F);
        GL11.glScalef(PLAYER_SCALE, PLAYER_SCALE, PLAYER_SCALE);
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        ModelOnesie.renderOnStand(chest.getItemDamage(), ((IInventory) te).getStackInSlot(2), null);
        GL11.glDisable(GL12.GL_RESCALE_NORMAL);
        GL11.glPopMatrix();
    }
}
