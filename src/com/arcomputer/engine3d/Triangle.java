package com.arcomputer.engine3d;

/**
 * Single triangle primitive with vertex positions, normals, material, and spin group ID
 * (0 = static, 1 = primary rotor, 2 = left dual-fan rotor, 3 = right dual-fan rotor).
 */
public class Triangle {
    public final Vec3 v0, v1, v2;
    public final Vec3 n0, n1, n2;
    public final MeshMaterial material;
    public final int spinGroupId;

    public Triangle(Vec3 v0, Vec3 v1, Vec3 v2, Vec3 n0, Vec3 n1, Vec3 n2,
                    MeshMaterial material, int spinGroupId) {
        this.v0 = v0;
        this.v1 = v1;
        this.v2 = v2;
        this.n0 = n0;
        this.n1 = n1;
        this.n2 = n2;
        this.material = material;
        this.spinGroupId = spinGroupId;
    }
}
