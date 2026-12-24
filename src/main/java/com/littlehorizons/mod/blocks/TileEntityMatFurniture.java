package com.littlehorizons.mod.blocks;

/**
 * One half of furniture that can stand on Playmats and Underpads, see {@link MatFurniture}. Each half remembers its own
 * mat.
 */
public abstract class TileEntityMatFurniture extends TileEntityMatDecor {

    /** The other half was blown up and has already dropped the item. Only needed until the next tick, not saved. */
    boolean itemDropped;

    /** Color or style, same as the item damage. */
    public abstract int getVariant();

    public abstract void setVariant(int variant);
}
