package com.littlehorizons.mod;

public class CommonProxy {

    /** Client only: tile entity renderer and item renderer. */
    public void registerRenderers() {}

    /** Client only, after all mods are loaded: set up NEI. */
    public void loadComplete() {}

    /** Client only: opens the text box for naming a Diaper Shelf. */
    public void openShelfLabelGui(int x, int y, int z, String current) {}
}
