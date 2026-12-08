package com.arcomputer.ui.modules;

import com.arcomputer.ar.ArTracker;
import com.arcomputer.ar.ArTrackingResult;
import com.arcomputer.ar.MobileMirrorServer;
import com.arcomputer.ar.QrCodeHelper;
import com.arcomputer.engine3d.Interactive3DViewport;
import com.arcomputer.engine3d.Interactive3DViewport.TransformTool;
import com.arcomputer.engine3d.PcSceneFactory;
import com.arcomputer.engine3d.SceneNode;
import com.arcomputer.ui.AppContext;
import com.arcomputer.ui.GlassPanel;
import com.arcomputer.ui.NeonButton;
import com.arcomputer.ui.Theme;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.JTextField;
import javax.swing.OverlayLayout;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * AR STUDIO — Pure, lag-free full-canvas AR & 3D Hardware Experience Viewer.
 * Features obsidian canvas, floating center pill toolbar (Scene / Surface AR / Marker AR /
 * Move / Rotate / Scale / Explode / Reassemble), 3D bounding box + XYZ gizmo arrows + floor shadow footprint,
 * glowing surface placement reticle, floating bottom scene dock, and Snapshot capture.
 */
public class DevArStudioPanel extends JPanel implements ModulePanel {

    private static final Color STUDIO_MINT = new Color(0, 209, 160);
    private static final Color STUDIO_BG = new Color(14, 17, 22);
    private static final Color STUDIO_BORDER = new Color(46, 56, 70);

    private final AppContext ctx;
    private final ArTracker tracker = new ArTracker();
    private final MobileMirrorServer mirrorServer = new MobileMirrorServer();
    private final StudioVideoCanvas videoCanvas = new StudioVideoCanvas();
    private final Interactive3DViewport viewport = new Interactive3DViewport();

    // Top-center floating pill buttons
    private final NeonButton viewSceneBtn = new NeonButton("Scene", STUDIO_MINT, true);
    private final NeonButton viewSurfaceArBtn = new NeonButton("Surface AR", STUDIO_MINT, false);
    private final NeonButton viewMarkerArBtn = new NeonButton("Marker AR", STUDIO_MINT, false);

    private final NeonButton toolMoveBtn = new NeonButton("Move", Theme.SKY, false);
    private final NeonButton toolRotateBtn = new NeonButton("Rotate", Theme.SKY, true);
    private final NeonButton toolScaleBtn = new NeonButton("Scale", Theme.SKY, false);

    private final NeonButton explodeBtn = new NeonButton("Explode", Theme.AMBER, false);
    private final NeonButton reassembleBtn = new NeonButton("Reassemble", STUDIO_MINT, false);
    private final NeonButton glassToggleBtn = new NeonButton("Open Glass", Theme.SKY, false);
    private final NeonButton pulseToggleBtn = new NeonButton("Pulses", STUDIO_MINT, true);

    private final NeonButton snapBtn = new NeonButton("Snapshot", Theme.ELECTRIC_BLUE, false);
    private final NeonButton shareQrBtn = new NeonButton("Share / QR", STUDIO_MINT, true);
    private final NeonButton fullscreenBtn = new NeonButton("Fullscreen", Theme.SKY, false);

    // Compact Camera Strip (visible only in Surface AR or Marker AR)
    private final GlassPanel camStrip = new GlassPanel(new FlowLayout(FlowLayout.CENTER, 8, 4));
    private final JComboBox<String> camCombo = new JComboBox<>(new String[]{
        "Webcam 0", "Webcam 1", "Phone IP Cam", "Virtual Space"
    });
    private final JTextField phoneUrlField = new JTextField("http://192.168.43.1:8080/video", 16);
    private final NeonButton connectPhoneBtn = new NeonButton("Connect", STUDIO_MINT, true);

    private final JSlider explodeSlider = new JSlider(0, 100, 0);
    private final JLabel statusChip = new JLabel("AR STUDIO  •  WHOLE SETUP  •  0%");

    private final JPanel stagePanel;
    private final JPanel arLayers;
    private JFrame fullScreenFrame;
    private boolean fullScreen = false;
    private boolean cameraActive = false;
    private boolean glassOpen = false;
    private boolean pulsesActive = true;
    private boolean suppressCamEvents = false;
    private long lastMirrorUpdateMs = 0L;
    private int activeDockIdx = 0;

    private final Timer animTimer;
    private float targetExplode = 0f;
    private float currentExplode = 0f;

    public DevArStudioPanel(AppContext ctx) {
        this.ctx = ctx;
        setLayout(new BorderLayout(0, 0));
        setBackground(STUDIO_BG);

        // Top AR Studio Header Bar
        JPanel headerBar = new JPanel(new BorderLayout(10, 4));
        headerBar.setBackground(new Color(18, 22, 29));
        headerBar.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, STUDIO_BORDER),
            BorderFactory.createEmptyBorder(8, 14, 8, 14)
        ));

        JPanel brandLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        brandLeft.setOpaque(false);
        JLabel brand = new JLabel("AR STUDIO");
        brand.setFont(new Font("Segoe UI", Font.BOLD, 16));
        brand.setForeground(STUDIO_MINT);
        statusChip.setFont(Theme.FONT_MONO);
        statusChip.setForeground(Theme.TEXT_MUTED);
        brandLeft.add(brand);
        brandLeft.add(statusChip);

        GlassPanel centerPill = new GlassPanel(new FlowLayout(FlowLayout.CENTER, 6, 4));
        centerPill.setCornerRadius(16);
        centerPill.setBorderColor(STUDIO_BORDER);
        centerPill.setFillAlpha(235);

        sizePill(viewSceneBtn, 70);
        sizePill(viewSurfaceArBtn, 92);
        sizePill(viewMarkerArBtn, 88);
        sizePill(toolMoveBtn, 60);
        sizePill(toolRotateBtn, 64);
        sizePill(toolScaleBtn, 60);
        sizePill(explodeBtn, 74);
        sizePill(reassembleBtn, 94);
        sizePill(glassToggleBtn, 92);
        sizePill(pulseToggleBtn, 66);

        viewSceneBtn.addActionListener(e -> switchExperienceMode(0));
        viewSurfaceArBtn.addActionListener(e -> switchExperienceMode(1));
        viewMarkerArBtn.addActionListener(e -> switchExperienceMode(2));

        toolMoveBtn.addActionListener(e -> setTool(TransformTool.MOVE));
        toolRotateBtn.addActionListener(e -> setTool(TransformTool.ROTATE));
        toolScaleBtn.addActionListener(e -> setTool(TransformTool.SCALE));

        explodeBtn.addActionListener(e -> animateExplodeTo(1f));
        reassembleBtn.addActionListener(e -> animateExplodeTo(0f));
        glassToggleBtn.addActionListener(e -> {
            glassOpen = !glassOpen;
            glassToggleBtn.setFilled(glassOpen);
            applyGlassVisibility();
        });
        pulseToggleBtn.addActionListener(e -> {
            pulsesActive = !pulsesActive;
            pulseToggleBtn.setFilled(pulsesActive);
            viewport.setShowDataPulses(pulsesActive);
        });

        centerPill.add(viewSceneBtn);
        centerPill.add(viewSurfaceArBtn);
        centerPill.add(viewMarkerArBtn);
        centerPill.add(sep());
        centerPill.add(toolMoveBtn);
        centerPill.add(toolRotateBtn);
        centerPill.add(toolScaleBtn);
        centerPill.add(sep());
        centerPill.add(explodeBtn);
        centerPill.add(reassembleBtn);
        centerPill.add(glassToggleBtn);
        centerPill.add(pulseToggleBtn);

        JPanel rightActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 2));
        rightActions.setOpaque(false);
        sizePill(snapBtn, 84);
        sizePill(shareQrBtn, 92);
        sizePill(fullscreenBtn, 88);
        snapBtn.addActionListener(e -> takeSnapshot());
        shareQrBtn.addActionListener(e -> togglePhoneMirror());
        fullscreenBtn.addActionListener(e -> toggleFullScreen());
        rightActions.add(snapBtn);
        rightActions.add(shareQrBtn);
        rightActions.add(fullscreenBtn);

        headerBar.add(brandLeft, BorderLayout.WEST);
        headerBar.add(centerPill, BorderLayout.CENTER);
        headerBar.add(rightActions, BorderLayout.EAST);
        add(headerBar, BorderLayout.NORTH);

        // Stage Panel: 100% Pure 3D/AR Canvas
        stagePanel = new JPanel(new BorderLayout());
        stagePanel.setBackground(STUDIO_BG);

        camStrip.setBorderColor(STUDIO_BORDER);
        camStrip.setCornerRadius(0);
        camStrip.setVisible(false);
        camCombo.setBackground(Theme.BG_CARD_SOLID);
        camCombo.setForeground(Theme.TEXT_PRIMARY);
        camCombo.setFont(Theme.FONT_SMALL);
        camCombo.addActionListener(e -> onCamSourceChanged());
        phoneUrlField.setBackground(STUDIO_BG);
        phoneUrlField.setForeground(STUDIO_MINT);
        phoneUrlField.setCaretColor(STUDIO_MINT);
        phoneUrlField.setFont(Theme.FONT_MONO);
        phoneUrlField.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(STUDIO_BORDER),
            BorderFactory.createEmptyBorder(3, 6, 3, 6)
        ));
        sizePill(connectPhoneBtn, 82);
        connectPhoneBtn.addActionListener(e -> {
            suppressCamEvents = true;
            camCombo.setSelectedIndex(2);
            suppressCamEvents = false;
            tracker.usePhoneIpStream(phoneUrlField.getText().trim());
            if (!tracker.isRunning()) tracker.start();
        });
        camStrip.add(lbl("Camera:"));
        camStrip.add(camCombo);
        camStrip.add(lbl("Phone URL:"));
        camStrip.add(phoneUrlField);
        camStrip.add(connectPhoneBtn);
        stagePanel.add(camStrip, BorderLayout.NORTH);

        JPanel canvasContainer = new JPanel(new BorderLayout());
        canvasContainer.setOpaque(false);

        arLayers = new JPanel();
        arLayers.setLayout(new OverlayLayout(arLayers));
        arLayers.setOpaque(false);

        viewport.setShowDevarGizmo(true);
        viewport.setShowGridFloor(true);
        viewport.setShowLabels(true);
        viewport.setHoverOnlyLabels(true);
        viewport.setShowConnections(false);
        viewport.setShowDataPulses(true);
        viewport.setAutoRotate(false);
        viewport.setAlignmentX(0.5f);
        viewport.setAlignmentY(0.5f);
        videoCanvas.setAlignmentX(0.5f);
        videoCanvas.setAlignmentY(0.5f);
        videoCanvas.setVisible(false);

        viewport.setOnNodeClicked(node -> {
            if (node != null && node.component != null) {
                statusChip.setText("SELECTED: " + node.component.getShortLabel()
                    + "  •  EXPLODE: " + explodeSlider.getValue() + "%");
            }
        });

        MouseAdapter arGestures = new MouseAdapter() {
            private Point last;

            @Override
            public void mousePressed(MouseEvent e) {
                last = e.getPoint();
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (cameraActive && tracker.getTrackingMode() == ArTracker.TrackingMode.SURFACE_MARKERLESS
                    && e.getClickCount() == 2) {
                    int vw = Math.max(1, viewport.getWidth());
                    int vh = Math.max(1, viewport.getHeight());
                    tracker.setSurfaceAnchorNormalized(e.getX() / (float) vw, e.getY() / (float) vh);
                }
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (!cameraActive || tracker.getTrackingMode() != ArTracker.TrackingMode.SURFACE_MARKERLESS || last == null) {
                    return;
                }
                int dx = e.getX() - last.x;
                int dy = e.getY() - last.y;
                last = e.getPoint();
                TransformTool t = viewport.getTransformTool();
                if (t == TransformTool.MOVE || SwingUtilities.isRightMouseButton(e)) {
                    int vw = Math.max(1, viewport.getWidth());
                    int vh = Math.max(1, viewport.getHeight());
                    tracker.adjustSurfaceOffsetNormalized(dx / (float) vw, dy / (float) vh);
                } else if (t == TransformTool.SCALE) {
                    tracker.adjustSurfaceScale(-dy * 0.008f);
                } else {
                    tracker.adjustSurfaceYaw(dx * 0.6f);
                }
            }

            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                if (cameraActive && tracker.getTrackingMode() == ArTracker.TrackingMode.SURFACE_MARKERLESS) {
                    tracker.adjustSurfaceScale(-e.getWheelRotation() * 0.08f);
                }
            }
        };
        viewport.addMouseListener(arGestures);
        viewport.addMouseMotionListener(arGestures);
        viewport.addMouseWheelListener(arGestures);

        arLayers.add(viewport);
        arLayers.add(videoCanvas);
        canvasContainer.add(arLayers, BorderLayout.CENTER);

        // Floating Bottom Scene Dock + Smooth Explode Scrubber
        JPanel bottomFloat = new JPanel(new BorderLayout(10, 6));
        bottomFloat.setBackground(new Color(14, 17, 22));
        bottomFloat.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, STUDIO_BORDER),
            BorderFactory.createEmptyBorder(8, 16, 10, 16)
        ));

        GlassPanel dockPill = new GlassPanel(new FlowLayout(FlowLayout.CENTER, 8, 5));
        dockPill.setCornerRadius(14);
        dockPill.setBorderColor(STUDIO_BORDER);
        dockPill.setFillAlpha(235);

        String[] dockLabels = {
            "1 • Whole Setup", "2 • Tower", "3 • Motherboard", "4 • CPU",
            "5 • GPU", "6 • RAM", "7 • SSD", "8 • Cooling Fan"
        };
        NeonButton[] dockBtns = new NeonButton[dockLabels.length];
        for (int i = 0; i < dockLabels.length; i++) {
            final int idx = i;
            NeonButton b = new NeonButton(dockLabels[i], STUDIO_MINT, i == 0);
            b.setPreferredSize(new Dimension(112, 32));
            b.setFont(Theme.FONT_SMALL);
            b.addActionListener(e -> {
                activeDockIdx = idx;
                for (int j = 0; j < dockBtns.length; j++) {
                    dockBtns[j].setFilled(j == idx);
                }
                loadDockScene(idx);
            });
            dockBtns[i] = b;
            dockPill.add(b);
        }

        JPanel scrubberWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 6));
        scrubberWrap.setOpaque(false);
        explodeSlider.setOpaque(false);
        explodeSlider.setPreferredSize(new Dimension(180, 22));
        explodeSlider.addChangeListener(e -> {
            currentExplode = explodeSlider.getValue() / 100f;
            viewport.setExplodeFactor(currentExplode);
            updateStatus();
        });
        scrubberWrap.add(lbl("Explode:"));
        scrubberWrap.add(explodeSlider);

        bottomFloat.add(dockPill, BorderLayout.CENTER);
        bottomFloat.add(scrubberWrap, BorderLayout.EAST);

        stagePanel.add(canvasContainer, BorderLayout.CENTER);
        stagePanel.add(bottomFloat, BorderLayout.SOUTH);
        add(stagePanel, BorderLayout.CENTER);

        animTimer = new Timer(20, e -> {
            float diff = targetExplode - currentExplode;
            if (Math.abs(diff) < 0.015f) {
                currentExplode = targetExplode;
                ((Timer) e.getSource()).stop();
            } else {
                currentExplode += diff * 0.14f;
            }
            explodeSlider.setValue(Math.round(currentExplode * 100f));
            viewport.setExplodeFactor(currentExplode);
            updateStatus();
        });

        tracker.setListener(res -> SwingUtilities.invokeLater(() -> onTrackingFrame(res)));
        loadDockScene(0);
    }

    private void sizePill(NeonButton b, int w) {
        b.setPreferredSize(new Dimension(w, 30));
        b.setFont(Theme.FONT_SMALL);
    }

    private JLabel sep() {
        JLabel s = new JLabel("|");
        s.setForeground(STUDIO_BORDER);
        return s;
    }

    private JLabel lbl(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(Theme.TEXT_MUTED);
        l.setFont(Theme.FONT_SMALL);
        return l;
    }

    private void setTool(TransformTool tool) {
        viewport.setTransformTool(tool);
        toolMoveBtn.setFilled(tool == TransformTool.MOVE);
        toolRotateBtn.setFilled(tool == TransformTool.ROTATE);
        toolScaleBtn.setFilled(tool == TransformTool.SCALE);
        viewport.setCursor(Cursor.getPredefinedCursor(
            tool == TransformTool.MOVE ? Cursor.MOVE_CURSOR : Cursor.HAND_CURSOR));
    }

    private void switchExperienceMode(int idx) {
        viewSceneBtn.setFilled(idx == 0);
        viewSurfaceArBtn.setFilled(idx == 1);
        viewMarkerArBtn.setFilled(idx == 2);

        if (idx == 0) {
            cameraActive = false;
            tracker.stop();
            camStrip.setVisible(false);
            videoCanvas.setVisible(false);
            viewport.setVisible(true);
            viewport.setTransparentOverlay(false);
            viewport.setShowGridFloor(true);
            viewport.setShowDevarGizmo(true);
            resetCameraForDock(activeDockIdx);
        } else {
            cameraActive = true;
            camStrip.setVisible(true);
            videoCanvas.setVisible(true);
            viewport.setTransparentOverlay(true);
            viewport.setShowGridFloor(false);
            viewport.setShowDevarGizmo(false);
            tracker.setTrackingMode(idx == 1
                ? ArTracker.TrackingMode.SURFACE_MARKERLESS
                : ArTracker.TrackingMode.ARUCO_MARKER);
            onCamSourceChanged();
            if (!tracker.isRunning()) tracker.start();
        }
        revalidate();
        updateStatus();
    }

    private void loadDockScene(int idx) {
        List<SceneNode> nodes = switch (idx) {
            case 0 -> PcSceneFactory.createWholeSetupScene(ctx.getComponentMap(), true);
            case 1 -> PcSceneFactory.createWholeSetupScene(ctx.getComponentMap(), false);
            case 2 -> PcSceneFactory.createFullMotherboardScene(ctx.getComponentMap(), true);
            case 3 -> PcSceneFactory.createSingleComponentScene(ctx.getComponent("cpu"));
            case 4 -> PcSceneFactory.createSingleComponentScene(ctx.getComponent("gpu"));
            case 5 -> PcSceneFactory.createSingleComponentScene(ctx.getComponent("ram"));
            case 6 -> PcSceneFactory.createSingleComponentScene(ctx.getComponent("ssd"));
            default -> PcSceneFactory.createSingleComponentScene(ctx.getComponent("cooling_fan"));
        };
        viewport.setSceneNodes(nodes);
        applyGlassVisibility();
        viewport.setExplodeFactor(currentExplode);
        if (!cameraActive) {
            resetCameraForDock(idx);
        }
        updateStatus();
    }

    private void resetCameraForDock(int idx) {
        if (idx == 0) viewport.setCameraView(-22f, 20f, 6.8f);
        else if (idx == 1) viewport.setCameraView(-28f, 18f, 5.2f);
        else if (idx == 2) viewport.setCameraView(-32f, 30f, 5.6f);
        else viewport.setCameraView(-32f, 24f, 3.4f);
    }

    private void applyGlassVisibility() {
        SceneNode glass = viewport.findNodeByKey("case_glass");
        if (glass != null) {
            glass.setVisible(!glassOpen);
            viewport.repaint();
        }
    }

    private void animateExplodeTo(float target) {
        this.targetExplode = Math.max(0f, Math.min(1f, target));
        if (!animTimer.isRunning()) animTimer.start();
    }

    private void updateStatus() {
        int pct = Math.round(currentExplode * 100f);
        String mode = cameraActive
            ? (tracker.getTrackingMode() == ArTracker.TrackingMode.SURFACE_MARKERLESS ? "SURFACE AR" : "MARKER AR")
            : "3D SCENE";
        statusChip.setText("  " + mode + "  •  EXPLODE " + pct + "%");
    }

    private void onCamSourceChanged() {
        if (suppressCamEvents) return;
        int idx = camCombo.getSelectedIndex();
        if (idx <= 1) tracker.useWebcam(idx);
        else if (idx == 2) tracker.usePhoneIpStream(phoneUrlField.getText().trim());
        else tracker.setVirtualDemoMode(true);
    }

    private void onTrackingFrame(ArTrackingResult res) {
        if (!cameraActive) return;
        videoCanvas.updateFrame(res);
        if (res.virtualDemoActive && camCombo.getSelectedIndex() != 3) {
            suppressCamEvents = true;
            camCombo.setSelectedIndex(3);
            suppressCamEvents = false;
        }

        boolean show3D = (res.markerDetected || res.surfaceDetected) && res.viewMatrix != null && res.frameImage != null;
        if (show3D) {
            int vw = Math.max(1, viewport.getWidth());
            int vh = Math.max(1, viewport.getHeight());
            float sx = vw / (float) res.frameImage.getWidth();
            float sy = vh / (float) res.frameImage.getHeight();
            float scale = Math.min(sx, sy);
            float drawW = res.frameImage.getWidth() * scale;
            float drawH = res.frameImage.getHeight() * scale;
            float offX = (vw - drawW) * 0.5f;
            float offY = (vh - drawH) * 0.5f;

            viewport.setVisible(true);
            viewport.setArPose(
                true, res.viewMatrix,
                res.fx * scale, res.fy * scale,
                offX + res.cx * scale, offY + res.cy * scale
            );
        } else {
            viewport.setVisible(false);
        }

        long nowMs = System.currentTimeMillis();
        if (mirrorServer.isRunning() && nowMs - lastMirrorUpdateMs >= 100 && arLayers.getWidth() > 0 && arLayers.getHeight() > 0) {
            lastMirrorUpdateMs = nowMs;
            BufferedImage snap = new BufferedImage(arLayers.getWidth(), arLayers.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D g2 = snap.createGraphics();
            arLayers.paint(g2);
            g2.dispose();
            CompletableFuture.runAsync(() -> mirrorServer.updateFrame(snap));
        }
    }

    private void takeSnapshot() {
        try {
            if (arLayers.getWidth() <= 0 || arLayers.getHeight() <= 0) return;
            File dir = new File("assets/snapshots");
            if (!dir.exists()) dir.mkdirs();
            BufferedImage snap = new BufferedImage(arLayers.getWidth(), arLayers.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D g2 = snap.createGraphics();
            arLayers.paint(g2);
            g2.dispose();
            String ts = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
            File out = new File(dir, "AR_Studio_" + ts + ".png");
            ImageIO.write(snap, "png", out);
            statusChip.setText("  SNAPSHOT SAVED: " + out.getPath());
        } catch (Exception ex) {
            statusChip.setText("  Snapshot error: " + ex.getMessage());
        }
    }

    private void togglePhoneMirror() {
        try {
            if (!mirrorServer.isRunning()) {
                mirrorServer.start();
                shareQrBtn.setText("Stop Share");
                String url = mirrorServer.getUrl();
                BufferedImage qrImg = QrCodeHelper.generateQrImage(url, 260);
                QrCodeHelper.saveQrPng(url, "assets/markers/Phone_View_QR.png", 320);
                JPanel p = new JPanel(new BorderLayout(8, 8));
                p.setBackground(Theme.BG_CARD_SOLID);
                p.add(new JLabel(new javax.swing.ImageIcon(qrImg)), BorderLayout.CENTER);
                JLabel lbl = new JLabel("Scan QR on phone (same Wi-Fi): " + url, JLabel.CENTER);
                lbl.setForeground(STUDIO_MINT);
                p.add(lbl, BorderLayout.SOUTH);
                JOptionPane.showMessageDialog(this, p, "AR Studio — Share & Phone QR", JOptionPane.PLAIN_MESSAGE);
            } else {
                mirrorServer.stop();
                shareQrBtn.setText("Share / QR");
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Share Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void toggleFullScreen() {
        if (!fullScreen) {
            remove(stagePanel);
            revalidate();
            repaint();
            fullScreenFrame = new JFrame("AR STUDIO");
            fullScreenFrame.setUndecorated(true);
            fullScreenFrame.setExtendedState(JFrame.MAXIMIZED_BOTH);
            fullScreenFrame.getContentPane().setBackground(STUDIO_BG);
            fullScreenFrame.setLayout(new BorderLayout());

            JPanel fsTop = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 6));
            fsTop.setBackground(new Color(18, 22, 29));
            NeonButton exp = new NeonButton("Explode", Theme.AMBER, true);
            sizePill(exp, 90);
            exp.addActionListener(e -> animateExplodeTo(1f));
            NeonButton re = new NeonButton("Reassemble", STUDIO_MINT, true);
            sizePill(re, 105);
            re.addActionListener(e -> animateExplodeTo(0f));
            NeonButton exit = new NeonButton("Exit Fullscreen", Theme.CORAL, true);
            sizePill(exit, 125);
            exit.addActionListener(e -> toggleFullScreen());
            fsTop.add(exp);
            fsTop.add(re);
            fsTop.add(exit);

            fullScreenFrame.add(fsTop, BorderLayout.NORTH);
            fullScreenFrame.add(stagePanel, BorderLayout.CENTER);
            fullScreenFrame.setVisible(true);
            fullScreen = true;
        } else {
            if (fullScreenFrame != null) {
                fullScreenFrame.remove(stagePanel);
                fullScreenFrame.dispose();
                fullScreenFrame = null;
            }
            add(stagePanel, BorderLayout.CENTER);
            revalidate();
            repaint();
            fullScreen = false;
        }
    }

    @Override
    public void onShow() {
        if (cameraActive && !tracker.isRunning()) {
            tracker.start();
        }
    }

    @Override
    public void onHide() {
        animTimer.stop();
        if (fullScreen) toggleFullScreen();
        if (mirrorServer.isRunning()) {
            mirrorServer.stop();
            shareQrBtn.setText("Share / QR");
        }
        tracker.stop();
    }

    private static class StudioVideoCanvas extends JPanel {
        private BufferedImage frame;
        private Point[] corners;
        private List<Point> features;
        private Point surfaceAnchor;
        private boolean markerDetected;
        private boolean surfaceDetected;

        void updateFrame(ArTrackingResult res) {
            this.frame = res.frameImage;
            this.corners = res.markerCorners;
            this.features = res.surfaceFeatures;
            this.surfaceAnchor = res.surfaceAnchor;
            this.markerDetected = res.markerDetected;
            this.surfaceDetected = res.surfaceDetected;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            g2.setColor(STUDIO_BG);
            g2.fillRect(0, 0, w, h);
            if (frame == null) {
                g2.dispose();
                return;
            }
            float scale = Math.min(w / (float) frame.getWidth(), h / (float) frame.getHeight());
            int dw = Math.round(frame.getWidth() * scale);
            int dh = Math.round(frame.getHeight() * scale);
            int ox = (w - dw) / 2;
            int oy = (h - dh) / 2;
            g2.drawImage(frame, ox, oy, dw, dh, null);

            if (surfaceDetected) {
                if (features != null) {
                    g2.setColor(new Color(0, 209, 160, 120));
                    int step = Math.max(1, features.size() / 36);
                    for (int i = 0; i < features.size(); i += step) {
                        Point p = features.get(i);
                        g2.fillOval(ox + Math.round(p.x * scale) - 2, oy + Math.round(p.y * scale) - 2, 4, 4);
                    }
                }
                if (surfaceAnchor != null) {
                    int ax = ox + Math.round(surfaceAnchor.x * scale);
                    int ay = oy + Math.round(surfaceAnchor.y * scale);
                    g2.setColor(new Color(0, 209, 160, 175));
                    g2.setStroke(new BasicStroke(2.2f));
                    g2.drawOval(ax - 95, ay - 34, 190, 68);
                    g2.setColor(new Color(56, 239, 200, 210));
                    g2.drawOval(ax - 55, ay - 20, 110, 40);

                    int rx = 125, ry = 46, bl = 18;
                    g2.drawLine(ax - rx, ay - ry, ax - rx + bl, ay - ry);
                    g2.drawLine(ax - rx, ay - ry, ax - rx, ay - ry + 10);
                    g2.drawLine(ax + rx, ay - ry, ax + rx - bl, ay - ry);
                    g2.drawLine(ax + rx, ay - ry, ax + rx, ay - ry + 10);
                    g2.drawLine(ax - rx, ay + ry, ax - rx + bl, ay + ry);
                    g2.drawLine(ax - rx, ay + ry, ax - rx, ay + ry - 10);
                    g2.drawLine(ax + rx, ay + ry, ax + rx - bl, ay + ry);
                    g2.drawLine(ax + rx, ay + ry, ax + rx, ay + ry - 10);
                }
            }
            if (markerDetected && corners != null && corners.length == 4) {
                g2.setColor(STUDIO_MINT);
                g2.setStroke(new BasicStroke(2.4f));
                for (int i = 0; i < 4; i++) {
                    Point a = corners[i];
                    Point b = corners[(i + 1) % 4];
                    g2.drawLine(ox + Math.round(a.x * scale), oy + Math.round(a.y * scale),
                        ox + Math.round(b.x * scale), oy + Math.round(b.y * scale));
                }
            }
            g2.dispose();
        }
    }
}
