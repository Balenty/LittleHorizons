package com.littlehorizons.mod.client.model;

/**
 * One box of a Bedrock/GeckoLib model. Coordinates are in Bedrock space (y up, origin at the feet);
 * {@link ModelDiaper} converts them to the 1.7.10 model space (y down).
 */
public final class CubeDef {

    public final String name;
    public final int u, v;
    public final float x, y, z;
    public final float w, h, d;
    public final float inflate;
    public final boolean mirror;
    public final boolean rotated;
    public final float px, py, pz;
    public final float rx, ry, rz;

    public CubeDef(String name, int u, int v, float x, float y, float z, float w, float h, float d, float inflate,
        boolean mirror, boolean rotated, float px, float py, float pz, float rx, float ry, float rz) {
        this.name = name;
        this.u = u;
        this.v = v;
        this.x = x;
        this.y = y;
        this.z = z;
        this.w = w;
        this.h = h;
        this.d = d;
        this.inflate = inflate;
        this.mirror = mirror;
        this.rotated = rotated;
        this.px = px;
        this.py = py;
        this.pz = pz;
        this.rx = rx;
        this.ry = ry;
        this.rz = rz;
    }
}
