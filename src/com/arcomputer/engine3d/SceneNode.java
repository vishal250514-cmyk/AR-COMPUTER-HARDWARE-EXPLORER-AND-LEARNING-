package com.arcomputer.engine3d;

import com.arcomputer.model.HardwareComponent;

import java.awt.Color;

/**
 * Node in the 3D scene representing one hardware component with mount, explode, and animation states.
 */
public class SceneNode {
    public final int pickId;
    public final HardwareComponent component;
    public final Mesh3D mesh;

    private Vec3 basePosition = Vec3.ZERO;
    private Vec3 baseRotationDeg = Vec3.ZERO;
    private float baseScale = 1f;

    private Vec3 explodeOffset = Vec3.ZERO;
    private float explodeFactor = 0f; // 0 = assembled, 1 = fully exploded
    private float installProgress = 1f; // 0 -> 1 drop-in animation during Virtual Assembly
    private float installDropHeight = 1.6f;

    private boolean visible = true;
    private boolean highlighted = false;
    private boolean hovered = false;
    private boolean targetGhost = false;

    // Last projected screen anchor for HUD callouts & connection lines
    private int screenX = -1;
    private int screenY = -1;
    private boolean anchorVisible = false;

    public SceneNode(int pickId, HardwareComponent component, Mesh3D mesh) {
        this.pickId = pickId;
        this.component = component;
        this.mesh = mesh;
        if (component != null) {
            this.explodeOffset = new Vec3(component.getExplodeX(), component.getExplodeY(), component.getExplodeZ());
        }
    }

    public SceneNode setBaseTransform(Vec3 pos, Vec3 rotDeg, float scale) {
        this.basePosition = pos;
        this.baseRotationDeg = rotDeg;
        this.baseScale = scale;
        return this;
    }

    public Vec3 getBasePosition() { return basePosition; }
    public Vec3 getBaseRotationDeg() { return baseRotationDeg; }
    public float getBaseScale() { return baseScale; }

    public Vec3 getExplodeOffset() { return explodeOffset; }
    public void setExplodeOffset(Vec3 explodeOffset) { this.explodeOffset = explodeOffset; }

    public float getExplodeFactor() { return explodeFactor; }
    public void setExplodeFactor(float explodeFactor) { this.explodeFactor = Math.max(0f, Math.min(1f, explodeFactor)); }

    public float getInstallProgress() { return installProgress; }
    public void setInstallProgress(float installProgress) { this.installProgress = Math.max(0f, Math.min(1f, installProgress)); }

    public float getInstallDropHeight() { return installDropHeight; }
    public void setInstallDropHeight(float installDropHeight) { this.installDropHeight = installDropHeight; }

    public boolean isVisible() { return visible; }
    public void setVisible(boolean visible) { this.visible = visible; }

    public boolean isHighlighted() { return highlighted; }
    public void setHighlighted(boolean highlighted) { this.highlighted = highlighted; }

    public boolean isHovered() { return hovered; }
    public void setHovered(boolean hovered) { this.hovered = hovered; }

    public boolean isTargetGhost() { return targetGhost; }
    public void setTargetGhost(boolean targetGhost) { this.targetGhost = targetGhost; }

    public Vec3 getWorldCenter() {
        float easeDrop = (1f - installProgress) * (1f - installProgress) * installDropHeight;
        return basePosition
            .add(explodeOffset.mul(explodeFactor))
            .add(new Vec3(0f, easeDrop, 0f));
    }

    public Mat4 buildModelMatrix() {
        Vec3 pos = getWorldCenter();
        Mat4 m = Mat4.translation(pos.x, pos.y, pos.z);
        if (Math.abs(baseRotationDeg.y) > 0.001f) m = m.multiply(Mat4.rotationY((float) Math.toRadians(baseRotationDeg.y)));
        if (Math.abs(baseRotationDeg.x) > 0.001f) m = m.multiply(Mat4.rotationX((float) Math.toRadians(baseRotationDeg.x)));
        if (Math.abs(baseRotationDeg.z) > 0.001f) m = m.multiply(Mat4.rotationZ((float) Math.toRadians(baseRotationDeg.z)));
        if (Math.abs(baseScale - 1f) > 0.001f) m = m.multiply(Mat4.scale(baseScale, baseScale, baseScale));
        return m;
    }

    public void setProjectedAnchor(int sx, int sy, boolean visible) {
        this.screenX = sx;
        this.screenY = sy;
        this.anchorVisible = visible;
    }

    public int getScreenX() { return screenX; }
    public int getScreenY() { return screenY; }
    public boolean isAnchorVisible() { return anchorVisible; }

    public Color getAccentColor() {
        return component != null ? component.getAccentColor() : new Color(0, 229, 255);
    }
}
