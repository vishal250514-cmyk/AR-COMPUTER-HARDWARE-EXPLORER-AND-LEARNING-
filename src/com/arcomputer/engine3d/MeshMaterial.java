package com.arcomputer.engine3d;

import java.awt.Color;

/**
 * Surface material properties parsed from .mtl or assigned procedurally.
 */
public class MeshMaterial {
    public final String name;
    public final float r, g, b;
    public final float specular;
    public final float shininess;
    public final float emissive;
    public final float alpha;

    public MeshMaterial(String name, float r, float g, float b, float specular, float shininess, float emissive, float alpha) {
        this.name = name;
        this.r = clamp01(r);
        this.g = clamp01(g);
        this.b = clamp01(b);
        this.specular = clamp01(specular);
        this.shininess = Math.max(2f, shininess);
        this.emissive = clamp01(emissive);
        this.alpha = clamp01(alpha);
    }

    public static MeshMaterial ofHex(String name, String hex, float specular, float shininess, float emissive) {
        Color c = Color.decode(hex);
        return new MeshMaterial(name, c.getRed() / 255f, c.getGreen() / 255f, c.getBlue() / 255f,
            specular, shininess, emissive, 1f);
    }

    private static float clamp01(float v) {
        return Math.max(0f, Math.min(1f, v));
    }
}
