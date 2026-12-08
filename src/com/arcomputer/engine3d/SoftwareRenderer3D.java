package com.arcomputer.engine3d;

import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * High-speed Z-buffered software 3D rasterizer producing ARGB frames + pixel-accurate pick buffer.
 * Uses primitive float math in the triangle loop to avoid per-frame GC stalls.
 */
public class SoftwareRenderer3D {

    private int width;
    private int height;
    private BufferedImage frameBuffer;
    private int[] pixels;
    private float[] zBuffer;
    private int[] pickBuffer;

    private final Vec3 keyLight = new Vec3(0.45f, 0.85f, 0.55f).normalize();
    private final Vec3 fillLight = new Vec3(-0.65f, 0.35f, -0.45f).normalize();

    public SoftwareRenderer3D(int width, int height) {
        resize(Math.max(64, width), Math.max(64, height));
    }

    public synchronized void resize(int w, int h) {
        if (w <= 0 || h <= 0) return;
        if (w == width && h == height && frameBuffer != null) return;
        this.width = w;
        this.height = h;
        this.frameBuffer = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        this.pixels = ((DataBufferInt) frameBuffer.getRaster().getDataBuffer()).getData();
        this.zBuffer = new float[w * h];
        this.pickBuffer = new int[w * h];
    }

    public synchronized BufferedImage render(List<SceneNode> nodes, Mat4 viewMatrix,
                                             float fx, float fy, float cx, float cy,
                                             float animTimeSec, boolean wireframeHighlight) {
        Arrays.fill(pixels, 0x00000000);
        Arrays.fill(zBuffer, Float.MAX_VALUE);
        Arrays.fill(pickBuffer, 0);

        float pulse = 0.5f + 0.5f * (float) Math.sin(animTimeSec * 5.0f);
        float klx = keyLight.x, kly = keyLight.y, klz = keyLight.z;
        float flx = fillLight.x, fly = fillLight.y, flz = fillLight.z;

        for (SceneNode node : nodes) {
            if (!node.isVisible() || node.mesh == null) {
                node.setProjectedAnchor(-1, -1, false);
                continue;
            }

            Mat4 modelMat = node.buildModelMatrix();
            Mat4 mv = viewMatrix.multiply(modelMat);

            Map<Integer, Mat4> spinMatrices = null;
            Map<Integer, Mat4> spinWorldMatrices = null;
            Map<Integer, Vec3> pivots = node.mesh.getSpinPivots();
            if (!pivots.isEmpty()) {
                spinMatrices = new HashMap<>(4);
                spinWorldMatrices = new HashMap<>(4);
                for (var entry : pivots.entrySet()) {
                    int gid = entry.getKey();
                    Vec3 piv = entry.getValue();
                    float dir = (gid == 2) ? -1f : 1f;
                    Mat4 localSpin = Mat4.translation(piv.x, piv.y, piv.z)
                        .multiply(Mat4.rotationY(animTimeSec * 8.5f * dir))
                        .multiply(Mat4.translation(-piv.x, -piv.y, -piv.z));
                    spinMatrices.put(gid, mv.multiply(localSpin));
                    spinWorldMatrices.put(gid, modelMat.multiply(localSpin));
                }
            }

            Vec3 centerCam = viewMatrix.transformPoint(node.getWorldCenter());
            if (centerCam.z < -0.10f) {
                float invZ = 1f / (-centerCam.z);
                int sx = Math.round(cx + fx * centerCam.x * invZ);
                int sy = Math.round(cy - fy * centerCam.y * invZ);
                node.setProjectedAnchor(sx, sy, sx >= -80 && sx <= width + 80 && sy >= -80 && sy <= height + 80);
            } else {
                node.setProjectedAnchor(-1, -1, false);
            }

            float highlightBoost = node.isHighlighted() ? (0.35f + 0.25f * pulse) : (node.isHovered() ? 0.22f : 0f);
            boolean ghost = node.isTargetGhost();
            int pickId = node.pickId;

            float[] mvArr = mv.m;
            float[] modArr = modelMat.m;

            for (Triangle tri : node.mesh.getTriangles()) {
                float[] m = (tri.spinGroupId > 0 && spinMatrices != null)
                    ? spinMatrices.getOrDefault(tri.spinGroupId, mv).m
                    : mvArr;
                float[] mm = (tri.spinGroupId > 0 && spinWorldMatrices != null)
                    ? spinWorldMatrices.getOrDefault(tri.spinGroupId, modelMat).m
                    : modArr;

                // Transform 3 vertices inline with zero object allocation
                float v0x = tri.v0.x, v0y = tri.v0.y, v0z = tri.v0.z;
                float p0x = m[0] * v0x + m[1] * v0y + m[2] * v0z + m[3];
                float p0y = m[4] * v0x + m[5] * v0y + m[6] * v0z + m[7];
                float p0z = m[8] * v0x + m[9] * v0y + m[10] * v0z + m[11];
                if (p0z > -0.08f) continue;

                float v1x = tri.v1.x, v1y = tri.v1.y, v1z = tri.v1.z;
                float p1x = m[0] * v1x + m[1] * v1y + m[2] * v1z + m[3];
                float p1y = m[4] * v1x + m[5] * v1y + m[6] * v1z + m[7];
                float p1z = m[8] * v1x + m[9] * v1y + m[10] * v1z + m[11];
                if (p1z > -0.08f) continue;

                float v2x = tri.v2.x, v2y = tri.v2.y, v2z = tri.v2.z;
                float p2x = m[0] * v2x + m[1] * v2y + m[2] * v2z + m[3];
                float p2y = m[4] * v2x + m[5] * v2y + m[6] * v2z + m[7];
                float p2z = m[8] * v2x + m[9] * v2y + m[10] * v2z + m[11];
                if (p2z > -0.08f) continue;

                // Backface culling in view space
                float e1x = p1x - p0x, e1y = p1y - p0y, e1z = p1z - p0z;
                float e2x = p2x - p0x, e2y = p2y - p0y, e2z = p2z - p0z;
                float fnx = e1y * e2z - e1z * e2y;
                float fny = e1z * e2x - e1x * e2z;
                float fnz = e1x * e2y - e1y * e2x;
                if (fnx * p0x + fny * p0y + fnz * p0z >= 0f) continue;

                float iz0 = 1f / (-p0z), iz1 = 1f / (-p1z), iz2 = 1f / (-p2z);
                float x0 = cx + fx * p0x * iz0, y0 = cy - fy * p0y * iz0;
                float x1 = cx + fx * p1x * iz1, y1 = cy - fy * p1y * iz1;
                float x2 = cx + fx * p2x * iz2, y2 = cy - fy * p2y * iz2;

                int minX = Math.max(0, (int) Math.floor(Math.min(x0, Math.min(x1, x2))));
                int maxX = Math.min(width - 1, (int) Math.ceil(Math.max(x0, Math.max(x1, x2))));
                int minY = Math.max(0, (int) Math.floor(Math.min(y0, Math.min(y1, y2))));
                int maxY = Math.min(height - 1, (int) Math.ceil(Math.max(y0, Math.max(y1, y2))));
                if (minX > maxX || minY > maxY) continue;

                float area = (x1 - x0) * (y2 - y0) - (y1 - y0) * (x2 - x0);
                if (Math.abs(area) < 0.25f) continue;

                // Local triangle normal -> world normal
                float le1x = v1x - v0x, le1y = v1y - v0y, le1z = v1z - v0z;
                float le2x = v2x - v0x, le2y = v2y - v0y, le2z = v2z - v0z;
                float lnx = le1y * le2z - le1z * le2y;
                float lny = le1z * le2x - le1x * le2z;
                float lnz = le1x * le2y - le1y * le2x;
                float wnx = mm[0] * lnx + mm[1] * lny + mm[2] * lnz;
                float wny = mm[4] * lnx + mm[5] * lny + mm[6] * lnz;
                float wnz = mm[8] * lnx + mm[9] * lny + mm[10] * lnz;
                float wLen = (float) Math.sqrt(wnx * wnx + wny * wny + wnz * wnz);
                if (wLen > 1e-6f) {
                    wnx /= wLen; wny /= wLen; wnz /= wLen;
                } else {
                    wnx = 0f; wny = 1f; wnz = 0f;
                }

                float vLen = (float) Math.sqrt(p0x * p0x + p0y * p0y + p0z * p0z);
                float vdx = vLen > 1e-6f ? -p0x / vLen : 0f;
                float vdy = vLen > 1e-6f ? -p0y / vLen : 0f;
                float vdz = vLen > 1e-6f ? -p0z / vLen : 1f;

                int argb = shadeColorFast(tri.material, wnx, wny, wnz, vdx, vdy, vdz,
                    klx, kly, klz, flx, fly, flz, highlightBoost, ghost);

                float invArea = 1f / area;
                float z0 = -p0z, z1 = -p1z, z2 = -p2z;
                boolean translucent = tri.material.alpha < 0.99f;
                float matAlpha = tri.material.alpha;

                for (int py = minY; py <= maxY; py++) {
                    float pys = py + 0.5f;
                    int rowOff = py * width;
                    for (int px = minX; px <= maxX; px++) {
                        float pxs = px + 0.5f;
                        float w0 = ((x1 - pxs) * (y2 - pys) - (y1 - pys) * (x2 - pxs)) * invArea;
                        float w1 = ((x2 - pxs) * (y0 - pys) - (y2 - pys) * (x0 - pxs)) * invArea;
                        float w2 = 1f - w0 - w1;
                        if (w0 >= 0f && w1 >= 0f && w2 >= 0f) {
                            float depth = w0 * z0 + w1 * z1 + w2 * z2;
                            int idx = rowOff + px;
                            if (depth < zBuffer[idx]) {
                                if (ghost && ((px + py) & 3) != 0) continue;
                                if (translucent) {
                                    pixels[idx] = blendArgb(pixels[idx], argb, matAlpha);
                                    pickBuffer[idx] = pickId;
                                } else {
                                    zBuffer[idx] = depth;
                                    pixels[idx] = argb;
                                    pickBuffer[idx] = pickId;
                                }
                            }
                        }
                    }
                }

                if (wireframeHighlight && (node.isHighlighted() || node.isHovered())) {
                    int edgeColor = node.isHighlighted() ? 0xFF00E5FF : 0xCC70F5FF;
                    drawLine3D(x0, y0, z0 - 0.004f, x1, y1, z1 - 0.004f, edgeColor);
                    drawLine3D(x1, y1, z1 - 0.004f, x2, y2, z2 - 0.004f, edgeColor);
                    drawLine3D(x2, y2, z2 - 0.004f, x0, y0, z0 - 0.004f, edgeColor);
                }
            }
        }
        return frameBuffer;
    }

    private int blendArgb(int dst, int src, float alpha) {
        int dstA = (dst >>> 24) & 0xFF;
        int sr = (src >>> 16) & 0xFF, sg = (src >>> 8) & 0xFF, sb = src & 0xFF;
        if (dstA == 0) {
            return (Math.round(alpha * 255f) << 24) | (sr << 16) | (sg << 8) | sb;
        }
        int dr = (dst >>> 16) & 0xFF, dg = (dst >>> 8) & 0xFF, db = dst & 0xFF;
        float inv = 1f - alpha;
        int r = Math.min(255, Math.round(sr * alpha + dr * inv));
        int g = Math.min(255, Math.round(sg * alpha + dg * inv));
        int b = Math.min(255, Math.round(sb * alpha + db * inv));
        return (0xFF << 24) | (r << 16) | (g << 8) | b;
    }

    private int shadeColorFast(MeshMaterial mat,
                               float nx, float ny, float nz,
                               float vdx, float vdy, float vdz,
                               float klx, float kly, float klz,
                               float flx, float fly, float flz,
                               float highlightBoost, boolean ghost) {
        if (ghost) {
            return 0xAA00E5FF;
        }
        float diff1 = Math.max(0f, nx * klx + ny * kly + nz * klz);
        float diff2 = Math.max(0f, nx * flx + ny * fly + nz * flz) * 0.45f;
        float ambient = 0.28f;

        float hx = klx + vdx, hy = kly + vdy, hz = klz + vdz;
        float hLen = (float) Math.sqrt(hx * hx + hy * hy + hz * hz);
        float ndh = hLen > 1e-6f ? Math.max(0f, (nx * hx + ny * hy + nz * hz) / hLen) : 0f;
        float spec = (float) Math.pow(ndh, mat.shininess) * mat.specular * 0.75f;
        float rim = (1f - Math.max(0f, Math.abs(nx * vdx + ny * vdy + nz * vdz))) * 0.18f;

        float lit = ambient + diff1 * 0.78f + diff2 + mat.emissive * 0.65f;
        float r = Math.min(1f, mat.r * lit + spec + highlightBoost * 0.15f + rim * 0.1f);
        float g = Math.min(1f, mat.g * lit + spec + highlightBoost * 0.85f + rim * 0.55f);
        float b = Math.min(1f, mat.b * lit + spec + highlightBoost * 1.00f + rim * 0.85f);

        int a = Math.round(mat.alpha * 255f);
        int ri = Math.round(r * 255f);
        int gi = Math.round(g * 255f);
        int bi = Math.round(b * 255f);
        return (a << 24) | (ri << 16) | (gi << 8) | bi;
    }

    private void drawLine3D(float x0, float y0, float z0, float x1, float y1, float z1, int color) {
        int steps = (int) Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
        if (steps <= 0 || steps > 2000) return;
        for (int i = 0; i <= steps; i += 2) {
            float t = i / (float) steps;
            int px = Math.round(x0 + (x1 - x0) * t);
            int py = Math.round(y0 + (y1 - y0) * t);
            if (px >= 0 && px < width && py >= 0 && py < height) {
                float d = z0 + (z1 - z0) * t;
                int idx = py * width + px;
                if (d <= zBuffer[idx] + 0.02f) {
                    pixels[idx] = color;
                }
            }
        }
    }

    public synchronized int getPickIdAt(int x, int y) {
        if (pickBuffer == null || x < 0 || y < 0 || x >= width || y >= height) {
            return 0;
        }
        return pickBuffer[y * width + x];
    }

    public int getWidth() { return width; }
    public int getHeight() { return height; }
}
