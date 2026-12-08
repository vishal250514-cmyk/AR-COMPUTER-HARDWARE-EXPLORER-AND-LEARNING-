package com.arcomputer.engine3d;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Complete 3D mesh asset loaded from Wavefront OBJ, with precomputed bounds and per-group spin pivots.
 */
public class Mesh3D {
    private final String name;
    private final List<Triangle> triangles;
    private final Vec3 minBound;
    private final Vec3 maxBound;
    private final Map<Integer, Vec3> spinPivots = new HashMap<>();

    public Mesh3D(String name, List<Triangle> triangles) {
        this.name = name;
        this.triangles = new ArrayList<>(triangles);
        float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, minZ = Float.MAX_VALUE;
        float maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE, maxZ = -Float.MAX_VALUE;

        // Track min/max bounds per spin group so multi-fan meshes (like dual-fan GPUs)
        // spin each rotor strictly around its own hub center instead of the whole card center.
        Map<Integer, float[]> groupBounds = new HashMap<>();

        for (Triangle t : triangles) {
            for (Vec3 v : new Vec3[]{t.v0, t.v1, t.v2}) {
                minX = Math.min(minX, v.x); minY = Math.min(minY, v.y); minZ = Math.min(minZ, v.z);
                maxX = Math.max(maxX, v.x); maxY = Math.max(maxY, v.y); maxZ = Math.max(maxZ, v.z);
                if (t.spinGroupId > 0) {
                    float[] b = groupBounds.computeIfAbsent(t.spinGroupId, k -> new float[]{
                        Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE,
                        -Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE
                    });
                    b[0] = Math.min(b[0], v.x); b[1] = Math.min(b[1], v.y); b[2] = Math.min(b[2], v.z);
                    b[3] = Math.max(b[3], v.x); b[4] = Math.max(b[4], v.y); b[5] = Math.max(b[5], v.z);
                }
            }
        }
        if (triangles.isEmpty()) {
            minBound = maxBound = Vec3.ZERO;
        } else {
            minBound = new Vec3(minX, minY, minZ);
            maxBound = new Vec3(maxX, maxY, maxZ);
        }

        for (var e : groupBounds.entrySet()) {
            float[] b = e.getValue();
            spinPivots.put(e.getKey(), new Vec3((b[0] + b[3]) * 0.5f, (b[1] + b[4]) * 0.5f, (b[2] + b[5]) * 0.5f));
        }
    }

    public String getName() { return name; }
    public List<Triangle> getTriangles() { return Collections.unmodifiableList(triangles); }
    public Vec3 getMinBound() { return minBound; }
    public Vec3 getMaxBound() { return maxBound; }
    public Vec3 getCenter() { return minBound.add(maxBound).mul(0.5f); }

    public float getBoundingRadius() {
        return maxBound.sub(minBound).length() * 0.5f;
    }

    public Vec3 getSpinPivot(int spinGroupId) {
        return spinPivots.getOrDefault(spinGroupId, Vec3.ZERO);
    }

    public Map<Integer, Vec3> getSpinPivots() {
        return Collections.unmodifiableMap(spinPivots);
    }
}
