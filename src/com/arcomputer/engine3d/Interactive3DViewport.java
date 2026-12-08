package com.arcomputer.engine3d;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Reusable interactive 3D Swing viewport supporting orbit/zoom/pan, pixel picking,
 * DEVAR-style 3D selection bounding box + XYZ gizmo arrows + floor shadow footprint,
 * Move/Rotate/Scale tools, data pulse animation, and AR camera overlay mode.
 */
public class Interactive3DViewport extends JPanel {

    public enum TransformTool {
        ROTATE,
        MOVE,
        SCALE
    }

    private final SoftwareRenderer3D renderer = new SoftwareRenderer3D(800, 560);
    private List<SceneNode> nodes = new ArrayList<>();
    private final Map<Integer, SceneNode> pickMap = new HashMap<>();

    private float yawDeg = -34f;
    private float pitchDeg = 32f;
    private float distance = 5.6f;
    private float panX = 0f;
    private float panY = 0f;
    private float sceneScale = 1.0f;
    private boolean autoRotate = false;
    private float autoRotateSpeed = 14f;
    private TransformTool activeTool = TransformTool.ROTATE;

    private boolean showLabels = true;
    private boolean hoverOnlyLabels = false;
    private boolean showConnections = false;
    private boolean showDataPulses = false;
    private boolean showGridFloor = true;
    private boolean showDevarGizmo = false;
    private boolean wireframeHighlight = true;
    private boolean transparentOverlay = false;

    private SceneNode selectedNode;
    private SceneNode hoveredNode;
    private Consumer<SceneNode> onNodeClicked;

    private Point lastDrag;
    private boolean rightDrag;
    private float animTimeSec = 0f;
    private long lastTickNs = System.nanoTime();
    private final Timer animTimer;

    // Optional AR pose override
    private boolean useArPose = false;
    private Mat4 arViewMatrix = Mat4.identity();
    private float arFx = 640f, arFy = 640f, arCx = 320f, arCy = 240f;

    // Cached camera params from latest frame for projecting 3D gizmos & footprints
    private Mat4 lastViewMatrix = Mat4.identity();
    private float lastFx = 600f, lastFy = 600f, lastCx = 400f, lastCy = 300f;
    private float renderScale = 1.0f;

    private static final String[][] BUS_LINKS = {
        {"cpu", "ram", "DDR5 Memory Bus"},
        {"cpu", "gpu", "PCIe 5.0 x16"},
        {"cpu", "heatsink", "Thermal Transfer"},
        {"heatsink", "cooling_fan", "PWM Airflow"},
        {"motherboard", "ssd", "M.2 NVMe Lanes"},
        {"smps", "motherboard", "24-Pin ATX +12V"},
        {"smps", "gpu", "PCIe Power Rail"},
        {"motherboard", "hdd", "SATA III 6Gbps"},
        {"gpu", "monitor", "DisplayPort 2.1"},
        {"keyboard", "motherboard", "USB HID"},
        {"mouse", "motherboard", "USB HID"}
    };

    public Interactive3DViewport() {
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                lastDrag = e.getPoint();
                rightDrag = SwingUtilities.isRightMouseButton(e);
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (lastDrag == null) return;
                int dx = e.getX() - lastDrag.x;
                int dy = e.getY() - lastDrag.y;
                lastDrag = e.getPoint();

                if (rightDrag || activeTool == TransformTool.MOVE) {
                    panX -= dx * 0.010f;
                    panY += dy * 0.010f;
                } else if (activeTool == TransformTool.SCALE) {
                    sceneScale = Math.max(0.45f, Math.min(2.2f, sceneScale - dy * 0.008f));
                } else {
                    yawDeg += dx * 0.55f;
                    pitchDeg = Math.max(-80f, Math.min(85f, pitchDeg + dy * 0.45f));
                }
                repaint();
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                updateHover(e.getX(), e.getY());
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                int rx = Math.round(e.getX() * renderScale);
                int ry = Math.round(e.getY() * renderScale);
                int id = renderer.getPickIdAt(rx, ry);
                SceneNode hit = pickMap.get(id);
                if (hit != null) {
                    selectNode(hit);
                    if (onNodeClicked != null) {
                        onNodeClicked.accept(hit);
                    }
                } else {
                    selectNode(null);
                }
            }

            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                if (activeTool == TransformTool.SCALE) {
                    sceneScale = Math.max(0.45f, Math.min(2.2f, sceneScale - e.getWheelRotation() * 0.08f));
                } else {
                    distance = Math.max(1.8f, Math.min(13.5f, distance + e.getWheelRotation() * 0.35f));
                }
                repaint();
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        addMouseWheelListener(mouse);

        animTimer = new Timer(40, e -> {
            long now = System.nanoTime();
            float dt = Math.min(0.1f, (now - lastTickNs) / 1_000_000_000f);
            lastTickNs = now;
            animTimeSec += dt;
            if (autoRotate && !useArPose) {
                yawDeg = (yawDeg + autoRotateSpeed * dt) % 360f;
            }
            // In live AR pose mode, repaint is driven by incoming camera frames to eliminate double-render lag
            if (!useArPose) {
                repaint();
            }
        });
        animTimer.start();
    }

    public void setSceneNodes(List<SceneNode> newNodes) {
        this.nodes = new ArrayList<>(newNodes);
        pickMap.clear();
        for (SceneNode n : this.nodes) {
            pickMap.put(n.pickId, n);
        }
        selectedNode = null;
        hoveredNode = null;
        repaint();
    }

    public List<SceneNode> getSceneNodes() {
        return Collections.unmodifiableList(nodes);
    }

    public SceneNode findNodeByKey(String key) {
        for (SceneNode n : nodes) {
            if (n.component != null && n.component.getKey().equals(key)) {
                return n;
            }
        }
        return null;
    }

    public void selectNode(SceneNode node) {
        for (SceneNode n : nodes) {
            n.setHighlighted(n == node);
        }
        this.selectedNode = node;
        repaint();
    }

    public void selectByKey(String key) {
        selectNode(findNodeByKey(key));
    }

    public SceneNode getSelectedNode() { return selectedNode; }
    public void setOnNodeClicked(Consumer<SceneNode> onNodeClicked) { this.onNodeClicked = onNodeClicked; }

    public void setTransformTool(TransformTool tool) {
        this.activeTool = tool;
    }

    public TransformTool getTransformTool() { return activeTool; }

    public void setCameraView(float yawDeg, float pitchDeg, float distance) {
        this.yawDeg = yawDeg;
        this.pitchDeg = pitchDeg;
        this.distance = distance;
        this.panX = 0f;
        this.panY = 0f;
        this.sceneScale = 1.0f;
        this.useArPose = false;
        repaint();
    }

    public void setAutoRotate(boolean autoRotate) { this.autoRotate = autoRotate; }
    public void setAutoRotateSpeed(float speedDegPerSec) { this.autoRotateSpeed = speedDegPerSec; }
    public void setShowLabels(boolean showLabels) { this.showLabels = showLabels; repaint(); }
    public void setHoverOnlyLabels(boolean hoverOnlyLabels) { this.hoverOnlyLabels = hoverOnlyLabels; repaint(); }
    public void setShowConnections(boolean showConnections) { this.showConnections = showConnections; repaint(); }
    public void setShowDataPulses(boolean showDataPulses) { this.showDataPulses = showDataPulses; repaint(); }
    public void setShowGridFloor(boolean showGridFloor) { this.showGridFloor = showGridFloor; repaint(); }
    public void setShowDevarGizmo(boolean showDevarGizmo) { this.showDevarGizmo = showDevarGizmo; repaint(); }
    public void setWireframeHighlight(boolean wireframeHighlight) { this.wireframeHighlight = wireframeHighlight; repaint(); }
    public void setTransparentOverlay(boolean transparentOverlay) { this.transparentOverlay = transparentOverlay; repaint(); }

    public void setArPose(boolean active, Mat4 viewMatrix, float fx, float fy, float cx, float cy) {
        this.useArPose = active;
        if (active && viewMatrix != null) {
            this.arViewMatrix = viewMatrix;
            this.arFx = fx;
            this.arFy = fy;
            this.arCx = cx;
            this.arCy = cy;
        }
        repaint();
    }

    public void setExplodeFactor(float factor) {
        for (SceneNode n : nodes) {
            n.setExplodeFactor(factor);
        }
        repaint();
    }

    private void updateHover(int x, int y) {
        int id = renderer.getPickIdAt(Math.round(x * renderScale), Math.round(y * renderScale));
        SceneNode hit = pickMap.get(id);
        if (hit != hoveredNode) {
            if (hoveredNode != null) hoveredNode.setHovered(false);
            hoveredNode = hit;
            if (hoveredNode != null) hoveredNode.setHovered(true);
            setToolTipText(hoveredNode != null && hoveredNode.component != null
                ? hoveredNode.component.getName()
                : null);
            repaint();
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        int w = Math.max(64, getWidth());
        int h = Math.max(64, getHeight());
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        if (!transparentOverlay) {
            GradientPaint gp = new GradientPaint(0, 0, new Color(13, 17, 23), 0, h, new Color(9, 12, 17));
            g2.setPaint(gp);
            g2.fillRect(0, 0, w, h);
        }

        // Adaptive internal render scale caps rasterizer work at ~640px max dimension for silky 60 FPS AR
        int maxDim = Math.max(w, h);
        renderScale = maxDim > 640 ? (640f / maxDim) : 1.0f;
        int rw = Math.max(64, Math.round(w * renderScale));
        int rh = Math.max(64, Math.round(h * renderScale));
        renderer.resize(rw, rh);

        Mat4 viewMat;
        float fx, fy, cx, cy;
        if (useArPose) {
            viewMat = arViewMatrix.multiply(Mat4.scale(sceneScale, sceneScale, sceneScale));
            fx = arFx;
            fy = arFy;
            cx = arCx;
            cy = arCy;
        } else {
            double yr = Math.toRadians(yawDeg);
            double pr = Math.toRadians(pitchDeg);
            float camX = (float) (distance * Math.cos(pr) * Math.sin(yr));
            float camY = (float) (distance * Math.sin(pr));
            float camZ = (float) (distance * Math.cos(pr) * Math.cos(yr));
            Vec3 target = new Vec3(panX, panY, 0f);
            viewMat = Mat4.lookAt(new Vec3(camX + panX, camY + panY, camZ), target, Vec3.UP)
                .multiply(Mat4.scale(sceneScale, sceneScale, sceneScale));
            float focal = Math.min(w, h) * 1.15f;
            fx = focal;
            fy = focal;
            cx = w * 0.5f;
            cy = h * 0.5f;
        }

        this.lastViewMatrix = viewMat;
        this.lastFx = fx;
        this.lastFy = fy;
        this.lastCx = cx;
        this.lastCy = cy;

        if (!transparentOverlay && showGridFloor) {
            draw3DPerspectiveFloorGrid(g2, w, h);
        }

        if (showDevarGizmo) {
            drawDevarFloorFootprint(g2);
        }

        BufferedImage rendered = renderer.render(
            nodes, viewMat, fx * renderScale, fy * renderScale, cx * renderScale, cy * renderScale,
            animTimeSec, wireframeHighlight
        );
        // Map node projected anchors back to screen panel coordinates
        for (SceneNode n : nodes) {
            if (n.isAnchorVisible() && renderScale < 0.999f) {
                n.setProjectedAnchor(Math.round(n.getScreenX() / renderScale), Math.round(n.getScreenY() / renderScale), true);
            }
        }
        if (renderScale < 0.999f) {
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2.drawImage(rendered, 0, 0, w, h, null);
        } else {
            g2.drawImage(rendered, 0, 0, null);
        }

        if (showConnections || showDataPulses) {
            drawBusConnections(g2);
        }
        if (showDevarGizmo) {
            drawDevarSelectionGizmo(g2);
        }
        if (showLabels) {
            drawFloatingLabels(g2);
        }
        g2.dispose();
    }

    private Point projectWorld(Vec3 worldPos) {
        Vec3 cam = lastViewMatrix.transformPoint(worldPos);
        if (cam.z >= -0.10f) return null;
        float invZ = 1f / (-cam.z);
        return new Point(Math.round(lastCx + lastFx * cam.x * invZ), Math.round(lastCy - lastFy * cam.y * invZ));
    }

    /**
     * Draws a true 3D projected DEVAR Studio perspective floor grid at y = -1.55.
     */
    private void draw3DPerspectiveFloorGrid(Graphics2D g2, int w, int h) {
        float floorY = -1.55f;
        g2.setColor(new Color(45, 58, 78, 95));
        g2.setStroke(new BasicStroke(1f));
        float span = 6.0f;
        for (float i = -span; i <= span; i += 0.75f) {
            Point a = projectWorld(new Vec3(i, floorY, -span));
            Point b = projectWorld(new Vec3(i, floorY, span));
            if (a != null && b != null) g2.drawLine(a.x, a.y, b.x, b.y);
            Point c = projectWorld(new Vec3(-span, floorY, i));
            Point d = projectWorld(new Vec3(span, floorY, i));
            if (c != null && d != null) g2.drawLine(c.x, c.y, d.x, d.y);
        }
    }

    /**
     * Draws DEVAR Studio's signature soft floor shadow & teal rounded footprint outline under the active scene/node.
     */
    private void drawDevarFloorFootprint(Graphics2D g2) {
        SceneNode target = selectedNode;
        float minX = -2.2f, maxX = 2.2f, minZ = -1.5f, maxZ = 1.5f, floorY = -1.52f;
        if (target != null && target.mesh != null) {
            Mat4 mm = target.buildModelMatrix();
            Vec3 bMin = target.mesh.getMinBound();
            Vec3 bMax = target.mesh.getMaxBound();
            minX = Float.MAX_VALUE; maxX = -Float.MAX_VALUE;
            minZ = Float.MAX_VALUE; maxZ = -Float.MAX_VALUE;
            for (float x : new float[]{bMin.x, bMax.x}) {
                for (float y : new float[]{bMin.y, bMax.y}) {
                    for (float z : new float[]{bMin.z, bMax.z}) {
                        Vec3 wp = mm.transformPoint(new Vec3(x, y, z));
                        minX = Math.min(minX, wp.x); maxX = Math.max(maxX, wp.x);
                        minZ = Math.min(minZ, wp.z); maxZ = Math.max(maxZ, wp.z);
                    }
                }
            }
            minX -= 0.18f; maxX += 0.18f; minZ -= 0.18f; maxZ += 0.18f;
        }

        Point p0 = projectWorld(new Vec3(minX, floorY, minZ));
        Point p1 = projectWorld(new Vec3(maxX, floorY, minZ));
        Point p2 = projectWorld(new Vec3(maxX, floorY, maxZ));
        Point p3 = projectWorld(new Vec3(minX, floorY, maxZ));
        if (p0 == null || p1 == null || p2 == null || p3 == null) return;

        Polygon poly = new Polygon(
            new int[]{p0.x, p1.x, p2.x, p3.x},
            new int[]{p0.y, p1.y, p2.y, p3.y}, 4
        );
        g2.setColor(new Color(0, 0, 0, 88));
        g2.fillPolygon(poly);
        g2.setColor(target != null ? new Color(0, 209, 160, 210) : new Color(0, 209, 160, 95));
        g2.setStroke(new BasicStroke(target != null ? 1.8f : 1.1f));
        g2.drawPolygon(poly);
    }

    /**
     * Draws DEVAR Studio's 3D wireframe bounding box & cyan XYZ transform gizmo arrows around the selected node.
     */
    private void drawDevarSelectionGizmo(Graphics2D g2) {
        if (selectedNode == null || selectedNode.mesh == null || !selectedNode.isVisible()) return;

        Mat4 mm = selectedNode.buildModelMatrix();
        Vec3 mn = selectedNode.mesh.getMinBound();
        Vec3 mx = selectedNode.mesh.getMaxBound();

        Vec3[] cornersWorld = {
            mm.transformPoint(new Vec3(mn.x, mn.y, mn.z)),
            mm.transformPoint(new Vec3(mx.x, mn.y, mn.z)),
            mm.transformPoint(new Vec3(mx.x, mx.y, mn.z)),
            mm.transformPoint(new Vec3(mn.x, mx.y, mn.z)),
            mm.transformPoint(new Vec3(mn.x, mn.y, mx.z)),
            mm.transformPoint(new Vec3(mx.x, mn.y, mx.z)),
            mm.transformPoint(new Vec3(mx.x, mx.y, mx.z)),
            mm.transformPoint(new Vec3(mn.x, mx.y, mx.z))
        };
        Point[] pts = new Point[8];
        for (int i = 0; i < 8; i++) pts[i] = projectWorld(cornersWorld[i]);

        int[][] edges = {
            {0, 1}, {1, 2}, {2, 3}, {3, 0},
            {4, 5}, {5, 6}, {6, 7}, {7, 4},
            {0, 4}, {1, 5}, {2, 6}, {3, 7}
        };
        g2.setColor(new Color(0, 209, 160, 125));
        g2.setStroke(new BasicStroke(1.1f));
        for (int[] e : edges) {
            if (pts[e[0]] != null && pts[e[1]] != null) {
                g2.drawLine(pts[e[0]].x, pts[e[0]].y, pts[e[1]].x, pts[e[1]].y);
            }
        }

        // XYZ Gizmo Arrows radiating from selected object's center
        Vec3 center = selectedNode.getWorldCenter();
        Point pc = projectWorld(center);
        if (pc == null) return;

        float axisLen = 1.05f;
        drawGizmoAxis(g2, pc, projectWorld(center.add(new Vec3(axisLen, 0, 0))), new Color(0, 229, 255));
        drawGizmoAxis(g2, pc, projectWorld(center.add(new Vec3(0, axisLen, 0))), new Color(0, 229, 255));
        drawGizmoAxis(g2, pc, projectWorld(center.add(new Vec3(0, 0, axisLen))), new Color(0, 229, 255));
        drawGizmoAxis(g2, pc, projectWorld(center.add(new Vec3(-axisLen * 0.7f, 0, 0))), new Color(0, 209, 160, 140));
        drawGizmoAxis(g2, pc, projectWorld(center.add(new Vec3(0, 0, -axisLen * 0.7f))), new Color(0, 209, 160, 140));

        g2.setColor(new Color(0, 229, 255));
        g2.fillOval(pc.x - 5, pc.y - 5, 10, 10);
    }

    private void drawGizmoAxis(Graphics2D g2, Point origin, Point tip, Color c) {
        if (origin == null || tip == null) return;
        g2.setColor(c);
        g2.setStroke(new BasicStroke(2.2f));
        g2.drawLine(origin.x, origin.y, tip.x, tip.y);
        double ang = Math.atan2(tip.y - origin.y, tip.x - origin.x);
        int head = 9;
        int x1 = tip.x - (int) (head * Math.cos(ang - 0.45));
        int y1 = tip.y - (int) (head * Math.sin(ang - 0.45));
        int x2 = tip.x - (int) (head * Math.cos(ang + 0.45));
        int y2 = tip.y - (int) (head * Math.sin(ang + 0.45));
        g2.fillPolygon(new int[]{tip.x, x1, x2}, new int[]{tip.y, y1, y2}, 3);
    }

    private void drawBusConnections(Graphics2D g2) {
        Map<String, SceneNode> byKey = new HashMap<>();
        for (SceneNode n : nodes) {
            if (n.component != null && n.isVisible() && n.isAnchorVisible()) {
                byKey.put(n.component.getKey(), n);
            }
        }
        float dashPhase = (animTimeSec * 28f) % 16f;
        g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10f,
            new float[]{8f, 8f}, dashPhase));
        g2.setFont(new Font("Segoe UI", Font.BOLD, 10));

        int linkIdx = 0;
        for (String[] link : BUS_LINKS) {
            SceneNode a = byKey.get(link[0]);
            SceneNode b = byKey.get(link[1]);
            if (a == null || b == null) continue;
            if (showConnections) {
                g2.setColor(new Color(0, 209, 160, 165));
                g2.drawLine(a.getScreenX(), a.getScreenY(), b.getScreenX(), b.getScreenY());
                int mx = (a.getScreenX() + b.getScreenX()) / 2;
                int my = (a.getScreenY() + b.getScreenY()) / 2;
                g2.setColor(new Color(18, 24, 34, 210));
                g2.fillRoundRect(mx - 42, my - 9, 84, 18, 8, 8);
                g2.setColor(new Color(110, 245, 220));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(link[2], mx - fm.stringWidth(link[2]) / 2, my + 4);
            }
            if (showDataPulses) {
                float t = (animTimeSec * 0.75f + linkIdx * 0.21f) % 1.0f;
                int px = Math.round(a.getScreenX() + (b.getScreenX() - a.getScreenX()) * t);
                int py = Math.round(a.getScreenY() + (b.getScreenY() - a.getScreenY()) * t);
                g2.setColor(new Color(0, 209, 160, 145));
                g2.fillOval(px - 8, py - 8, 16, 16);
                g2.setColor(new Color(248, 250, 252));
                g2.fillOval(px - 4, py - 4, 8, 8);
            }
            linkIdx++;
        }
        g2.setStroke(new BasicStroke(1f));
    }

    private void drawFloatingLabels(Graphics2D g2) {
        g2.setFont(new Font("Segoe UI", Font.BOLD, 11));
        FontMetrics fm = g2.getFontMetrics();
        int idx = 0;
        for (SceneNode n : nodes) {
            if (!n.isVisible() || !n.isAnchorVisible() || n.component == null) continue;
            if (hoverOnlyLabels && !n.isHighlighted() && !n.isHovered()) continue;
            if (!hoverOnlyLabels && nodes.size() > 2
                && ("motherboard".equals(n.component.getKey()) || "pc_case".equals(n.component.getKey()) || "case_glass".equals(n.component.getKey()))
                && !n.isHighlighted() && !n.isHovered()) {
                continue;
            }
            int ax = n.getScreenX();
            int ay = n.getScreenY();
            int offY = (idx % 2 == 0) ? -28 : -44;
            int lx = ax + ((idx % 3) - 1) * 18;
            int ly = ay + offY;

            String text = (nodes.size() > 2 && !hoverOnlyLabels ? (idx + 1) + " • " : "") + n.component.getShortLabel();
            int tw = fm.stringWidth(text) + 18;
            int bx = lx - tw / 2;
            int by = ly - 18;

            Color accent = n.getAccentColor();
            g2.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 200));
            g2.drawLine(ax, ay, lx, by + 18);
            g2.fillOval(ax - 4, ay - 4, 8, 8);
            g2.setColor(Color.WHITE);
            g2.drawOval(ax - 5, ay - 5, 10, 10);

            g2.setColor(n.isHighlighted() ? new Color(15, 52, 76, 240) : new Color(18, 24, 34, 225));
            g2.fillRoundRect(bx, by, tw, 22, 11, 11);
            g2.setColor(n.isHighlighted() ? new Color(0, 209, 160) : accent);
            g2.setStroke(new BasicStroke(n.isHighlighted() ? 1.8f : 1.2f));
            g2.drawRoundRect(bx, by, tw, 22, 11, 11);

            g2.setColor(Color.WHITE);
            g2.drawString(text, bx + 9, by + 15);
            idx++;
        }
    }

    public void dispose() {
        animTimer.stop();
    }
}
