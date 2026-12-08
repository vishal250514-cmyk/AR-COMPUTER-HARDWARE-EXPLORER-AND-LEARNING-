package com.arcomputer.ui.modules;

import com.arcomputer.ar.ArTracker;
import com.arcomputer.ar.ArTrackingResult;
import com.arcomputer.ar.MarkerGenerator;
import com.arcomputer.ar.MobileMirrorServer;
import com.arcomputer.ar.QrCodeHelper;
import com.arcomputer.engine3d.Interactive3DViewport;
import com.arcomputer.engine3d.PcSceneFactory;
import com.arcomputer.model.AppMode;
import com.arcomputer.model.HardwareComponent;
import com.arcomputer.ui.AppContext;
import com.arcomputer.ui.GlassPanel;
import com.arcomputer.ui.NeonButton;
import com.arcomputer.ui.SpeechHelper;
import com.arcomputer.ui.Theme;

import javax.swing.BorderFactory;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.OverlayLayout;
import javax.swing.SwingUtilities;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.List;

/**
 * Modules 1 & 3: Complete AR / VR Hardware Experience.
 * Supports:
 * - Markerless Surface AR (detects desk/table surface & click-to-place 3D hardware)
 * - Marker-Based ArUco 6-DoF AR
 * - Immersive VR 360° Hardware Lab Mode
 * - Live Phone IP Camera Stream + Scannable QR Phone Viewer + Layman Audio Narration
 */
public class ArExperiencePanel extends JPanel implements ModulePanel {

    private final AppContext ctx;
    private final ArTracker tracker = new ArTracker();
    private final MobileMirrorServer mirrorServer = new MobileMirrorServer();
    private final VideoFeedCanvas videoCanvas = new VideoFeedCanvas();
    private final Interactive3DViewport arOverlay3D = new Interactive3DViewport();

    private final JLabel statusBadge = new JLabel("AR/VR Ready — Detecting Surface...");
    private final JLabel fpsBadge = new JLabel("0.0 FPS");
    private final NeonButton startStopBtn = new NeonButton("Start AR", Theme.EMERALD, true);
    private final NeonButton pauseResumeBtn = new NeonButton("Pause", Theme.AMBER, false);
    private final NeonButton phoneMirrorBtn = new NeonButton("Phone QR View", Theme.VIOLET, false);

    private final JComboBox<String> experienceModeSelect = new JComboBox<>(new String[]{
        "Surface AR (Markerless)", "Marker AR (ArUco 6-DoF)", "VR 360° Lab Mode"
    });
    private final JComboBox<String> placeModelSelect = new JComboBox<>(new String[]{
        "Full Motherboard Rig", "Motherboard", "CPU", "RAM", "GPU", "SSD", "HDD", "SMPS", "Cooling Fan", "Heat Sink", "CMOS Battery"
    });
    private final JComboBox<String> sourceSelect = new JComboBox<>(new String[]{
        "Webcam 0", "Webcam 1", "Webcam 2", "Phone IP Cam (Wi-Fi)", "Virtual Desk Sim"
    });
    private final JTextField phoneUrlField = new JTextField("http://192.168.43.1:8080/video", 16);
    private final NeonButton connectPhoneBtn = new NeonButton("Connect", Theme.NEON_CYAN, false);

    private final JCheckBox connectionsBox = new JCheckBox("Connections", true);
    private final JCheckBox labelsBox = new JCheckBox("Labels", true);
    private final JCheckBox pureArBox = new JCheckBox("Pure AR (Hide Details)", false);
    private final JSlider explodeSlider = new JSlider(0, 100, 0);

    private final GlassPanel inspector = new GlassPanel(new BorderLayout(8, 10));
    private final JLabel inspTitle = new JLabel("Motherboard Overview");
    private final JLabel inspCategory = new JLabel("Click any 3D part or surface");
    private final JTextArea inspBody = Theme.createReadOnlyText("");
    private HardwareComponent currentInspected;

    private int activeSceneMarkerId = -1;
    private boolean vrModeActive = false;
    private boolean fullScreenAr = false;
    private boolean suppressComboEvents = false;
    private long lastMirrorUpdateMs = 0L;
    private final java.util.Set<String> markedArSession = new java.util.HashSet<>();
    private JFrame fullScreenFrame;
    private final JPanel stagePanel;
    private final JPanel arLayers;

    public ArExperiencePanel(AppContext ctx) {
        this.ctx = ctx;
        setLayout(new BorderLayout(12, 12));
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(8, 14, 12, 14));

        // Clean two-row toolbar
        GlassPanel toolbarWrap = new GlassPanel(new GridLayout(2, 1, 0, 2));
        toolbarWrap.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));

        JPanel row1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        row1.setOpaque(false);
        startStopBtn.setPreferredSize(new Dimension(112, 32));
        pauseResumeBtn.setPreferredSize(new Dimension(88, 32));
        pauseResumeBtn.setEnabled(false);

        styleCombo(experienceModeSelect);
        styleCombo(placeModelSelect);
        styleCombo(sourceSelect);

        experienceModeSelect.addActionListener(e -> onExperienceModeChanged());
        placeModelSelect.addActionListener(e -> loadSelectedPlacementModel());
        sourceSelect.addActionListener(e -> onSourceSelectionChanged());

        phoneUrlField.setBackground(Theme.BG_BLACK);
        phoneUrlField.setForeground(Theme.NEON_CYAN);
        phoneUrlField.setCaretColor(Theme.NEON_CYAN);
        phoneUrlField.setFont(Theme.FONT_MONO);
        phoneUrlField.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.GLASS_BORDER),
            BorderFactory.createEmptyBorder(4, 6, 4, 6)
        ));

        connectPhoneBtn.setPreferredSize(new Dimension(92, 32));
        connectPhoneBtn.setFont(Theme.FONT_SMALL);
        connectPhoneBtn.addActionListener(e -> {
            if (vrModeActive) {
                experienceModeSelect.setSelectedIndex(0);
            }
            sourceSelect.setSelectedIndex(3);
            String url = phoneUrlField.getText().trim();
            statusBadge.setText("Connecting to Phone Camera: " + url + " ...");
            tracker.usePhoneIpStream(url);
            if (!tracker.isRunning()) startCamera();
        });

        row1.add(startStopBtn);
        row1.add(pauseResumeBtn);
        row1.add(label("Mode:"));
        row1.add(experienceModeSelect);
        row1.add(label("3D Model:"));
        row1.add(placeModelSelect);
        row1.add(label("Cam:"));
        row1.add(sourceSelect);
        row1.add(phoneUrlField);
        row1.add(connectPhoneBtn);

        JPanel row2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        row2.setOpaque(false);

        NeonButton phoneGuideBtn = new NeonButton("Phone Cam Guide", Theme.ELECTRIC_BLUE, false);
        phoneGuideBtn.setPreferredSize(new Dimension(140, 30));
        phoneGuideBtn.setFont(Theme.FONT_SMALL);
        phoneGuideBtn.addActionListener(e -> showPhoneGuideDialog());

        NeonButton markerSheetBtn = new NeonButton("AR Marker Sheet", Theme.ELECTRIC_BLUE, false);
        markerSheetBtn.setPreferredSize(new Dimension(135, 30));
        markerSheetBtn.setFont(Theme.FONT_SMALL);
        markerSheetBtn.addActionListener(e -> openPrintableMarkerSheet());

        phoneMirrorBtn.setPreferredSize(new Dimension(138, 30));
        phoneMirrorBtn.setFont(Theme.FONT_SMALL);
        phoneMirrorBtn.addActionListener(e -> togglePhoneMirror());

        NeonButton resetSurfaceBtn = new NeonButton("Re-center Surface", Theme.AMBER, false);
        resetSurfaceBtn.setPreferredSize(new Dimension(142, 30));
        resetSurfaceBtn.setFont(Theme.FONT_SMALL);
        resetSurfaceBtn.addActionListener(e -> {
            tracker.resetSurfaceTransform();
            arOverlay3D.setCameraView(-30f, 32f, 5.2f);
        });

        NeonButton fullscreenBtn = new NeonButton("Full-Screen", Theme.NEON_CYAN, false);
        fullscreenBtn.setPreferredSize(new Dimension(112, 30));
        fullscreenBtn.setFont(Theme.FONT_SMALL);
        fullscreenBtn.addActionListener(e -> toggleFullScreen());

        styleCheck(connectionsBox);
        styleCheck(labelsBox);
        styleCheck(pureArBox);
        connectionsBox.addActionListener(e -> arOverlay3D.setShowConnections(connectionsBox.isSelected()));
        labelsBox.addActionListener(e -> arOverlay3D.setShowLabels(labelsBox.isSelected()));
        pureArBox.addActionListener(e -> {
            inspector.setVisible(!pureArBox.isSelected());
            revalidate();
        });

        explodeSlider.setOpaque(false);
        explodeSlider.setPreferredSize(new Dimension(105, 22));
        explodeSlider.addChangeListener(e -> arOverlay3D.setExplodeFactor(explodeSlider.getValue() / 100f));

        row2.add(phoneGuideBtn);
        row2.add(markerSheetBtn);
        row2.add(phoneMirrorBtn);
        row2.add(resetSurfaceBtn);
        row2.add(fullscreenBtn);
        row2.add(pureArBox);
        row2.add(connectionsBox);
        row2.add(labelsBox);
        row2.add(label("Explode:"));
        row2.add(explodeSlider);

        toolbarWrap.add(row1);
        toolbarWrap.add(row2);
        add(toolbarWrap, BorderLayout.NORTH);

        // Center AR/VR Stage
        stagePanel = new JPanel(new BorderLayout());
        stagePanel.setOpaque(false);

        arLayers = new JPanel();
        arLayers.setLayout(new OverlayLayout(arLayers));
        arLayers.setOpaque(false);

        arOverlay3D.setTransparentOverlay(true);
        arOverlay3D.setShowGridFloor(false);
        arOverlay3D.setShowConnections(true);
        arOverlay3D.setShowLabels(true);
        arOverlay3D.setAlignmentX(0.5f);
        arOverlay3D.setAlignmentY(0.5f);
        videoCanvas.setAlignmentX(0.5f);
        videoCanvas.setAlignmentY(0.5f);
        loadSelectedPlacementModel();

        // Click on 3D part -> inspect; in Surface AR, right/empty click or Shift-click repositions onto surface!
        arOverlay3D.setOnNodeClicked(node -> {
            if (node.component != null) {
                showInspector(node.component);
                ctx.progressDao.markViewedAR(node.component.getKey());
            }
        });

        MouseAdapter surfaceInteraction = new MouseAdapter() {
            private Point last;

            @Override
            public void mousePressed(MouseEvent e) {
                last = e.getPoint();
                if (!vrModeActive && tracker.getTrackingMode() == ArTracker.TrackingMode.SURFACE_MARKERLESS) {
                    if (SwingUtilities.isRightMouseButton(e) || e.isShiftDown()) {
                        anchorSurfaceAt(e.getX(), e.getY());
                    }
                }
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (!vrModeActive && tracker.getTrackingMode() == ArTracker.TrackingMode.SURFACE_MARKERLESS
                    && e.getClickCount() == 2) {
                    anchorSurfaceAt(e.getX(), e.getY());
                }
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (!vrModeActive && tracker.getTrackingMode() == ArTracker.TrackingMode.SURFACE_MARKERLESS && last != null) {
                    int dx = e.getX() - last.x;
                    last = e.getPoint();
                    tracker.adjustSurfaceYaw(dx * 0.6f);
                }
            }

            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                if (!vrModeActive && tracker.getTrackingMode() == ArTracker.TrackingMode.SURFACE_MARKERLESS) {
                    tracker.adjustSurfaceScale(-e.getWheelRotation() * 0.08f);
                }
            }
        };
        arOverlay3D.addMouseListener(surfaceInteraction);
        arOverlay3D.addMouseMotionListener(surfaceInteraction);
        arOverlay3D.addMouseWheelListener(surfaceInteraction);

        arLayers.add(arOverlay3D);
        arLayers.add(videoCanvas);
        stagePanel.add(arLayers, BorderLayout.CENTER);

        GlassPanel hudStatus = new GlassPanel(new BorderLayout(10, 4));
        hudStatus.setFillAlpha(210);
        hudStatus.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
        statusBadge.setFont(Theme.FONT_SUBTITLE);
        statusBadge.setForeground(Theme.NEON_CYAN);
        fpsBadge.setFont(Theme.FONT_MONO);
        fpsBadge.setForeground(Theme.EMERALD);
        hudStatus.add(statusBadge, BorderLayout.CENTER);
        hudStatus.add(fpsBadge, BorderLayout.EAST);
        stagePanel.add(hudStatus, BorderLayout.SOUTH);

        add(stagePanel, BorderLayout.CENTER);

        // Right Glassmorphism Component Inspector Drawer with Audio Guide
        inspector.setPreferredSize(new Dimension(320, 0));
        inspector.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        JPanel inspHead = new JPanel(new BorderLayout(4, 4));
        inspHead.setOpaque(false);
        inspTitle.setFont(Theme.FONT_TITLE);
        inspTitle.setForeground(Theme.NEON_CYAN);
        inspCategory.setFont(Theme.FONT_SMALL);
        inspCategory.setForeground(Theme.AMBER);
        inspHead.add(inspTitle, BorderLayout.NORTH);
        inspHead.add(inspCategory, BorderLayout.SOUTH);

        inspBody.setFont(Theme.FONT_BODY);
        JScrollPane sp = new JScrollPane(inspBody);
        Theme.styleScrollPane(sp);

        JPanel inspFoot = new JPanel(new GridLayout(2, 2, 6, 6));
        inspFoot.setOpaque(false);
        NeonButton prevBtn = new NeonButton("◀ Prev Part", Theme.SKY, false);
        prevBtn.setPreferredSize(new Dimension(0, 34));
        prevBtn.setFont(Theme.FONT_SMALL);
        prevBtn.addActionListener(e -> cycleInspectedComponent(-1));

        NeonButton nextBtn = new NeonButton("Next Part ▶", Theme.SKY, false);
        nextBtn.setPreferredSize(new Dimension(0, 34));
        nextBtn.setFont(Theme.FONT_SMALL);
        nextBtn.addActionListener(e -> cycleInspectedComponent(1));

        NeonButton audioBtn = new NeonButton("🔊 Listen", Theme.AMBER, false);
        audioBtn.setPreferredSize(new Dimension(0, 36));
        audioBtn.addActionListener(e -> speakCurrentComponent());

        NeonButton openLearnBtn = new NeonButton("Full Lesson", Theme.ELECTRIC_BLUE, true);
        openLearnBtn.setPreferredSize(new Dimension(0, 36));
        openLearnBtn.addActionListener(e -> {
            if (currentInspected != null) {
                ctx.openInLearningCentre(currentInspected.getKey());
            }
        });
        inspFoot.add(prevBtn);
        inspFoot.add(nextBtn);
        inspFoot.add(audioBtn);
        inspFoot.add(openLearnBtn);

        inspector.add(inspHead, BorderLayout.NORTH);
        inspector.add(sp, BorderLayout.CENTER);
        inspector.add(inspFoot, BorderLayout.SOUTH);
        add(inspector, BorderLayout.EAST);

        showInspector(ctx.getComponent("motherboard"));

        startStopBtn.addActionListener(e -> {
            if (tracker.isRunning()) stopCamera();
            else startCamera();
        });

        pauseResumeBtn.addActionListener(e -> {
            boolean nextPaused = !tracker.isPaused();
            tracker.setPaused(nextPaused);
            pauseResumeBtn.setText(nextPaused ? "Resume" : "Pause");
            statusBadge.setText(nextPaused ? "AR Camera Paused" : "AR Camera Running...");
        });

        tracker.setListener(res -> SwingUtilities.invokeLater(() -> onTrackingFrame(res)));
        ctx.addModeListener(mode -> {
            if (currentInspected != null) showInspector(currentInspected);
        });
    }

    private void anchorSurfaceAt(int x, int y) {
        int vw = Math.max(1, arOverlay3D.getWidth());
        int vh = Math.max(1, arOverlay3D.getHeight());
        tracker.setSurfaceAnchorNormalized(x / (float) vw, y / (float) vh);
    }

    private void onExperienceModeChanged() {
        int modeIdx = experienceModeSelect.getSelectedIndex();
        if (modeIdx == 2) {
            // VR 360 Lab Mode
            vrModeActive = true;
            stopCamera();
            videoCanvas.setVisible(false);
            arOverlay3D.setVisible(true);
            arOverlay3D.setTransparentOverlay(false);
            arOverlay3D.setShowGridFloor(true);
            arOverlay3D.setArPose(false, null, 600, 600, 400, 300);
            arOverlay3D.setCameraView(-30f, 30f, 5.1f);
            arOverlay3D.setAutoRotate(true);
            statusBadge.setText("VR 360° LAB MODE  •  Drag to look around, scroll to zoom, click any component to inspect");
            fpsBadge.setText("VR 3D");
        } else {
            vrModeActive = false;
            videoCanvas.setVisible(true);
            arOverlay3D.setTransparentOverlay(true);
            arOverlay3D.setShowGridFloor(false);
            arOverlay3D.setAutoRotate(false);
            tracker.setTrackingMode(modeIdx == 0
                ? ArTracker.TrackingMode.SURFACE_MARKERLESS
                : ArTracker.TrackingMode.ARUCO_MARKER);
            loadSelectedPlacementModel();
            if (!tracker.isRunning()) startCamera();
        }
    }

    private void loadSelectedPlacementModel() {
        String sel = (String) placeModelSelect.getSelectedItem();
        if (sel == null || sel.startsWith("Full")) {
            arOverlay3D.setSceneNodes(PcSceneFactory.createFullMotherboardScene(ctx.getComponentMap(), false));
            return;
        }
        String key = switch (sel) {
            case "Motherboard" -> "motherboard";
            case "CPU" -> "cpu";
            case "RAM" -> "ram";
            case "GPU" -> "gpu";
            case "SSD" -> "ssd";
            case "HDD" -> "hdd";
            case "SMPS" -> "smps";
            case "Cooling Fan" -> "cooling_fan";
            case "Heat Sink" -> "heatsink";
            case "CMOS Battery" -> "cmos_battery";
            default -> "motherboard";
        };
        HardwareComponent hc = ctx.getComponent(key);
        if (hc != null) {
            arOverlay3D.setSceneNodes(PcSceneFactory.createSingleComponentScene(hc));
            showInspector(hc);
        }
    }

    private void speakCurrentComponent() {
        if (currentInspected == null) return;
        String script = currentInspected.getName() + ". "
            + currentInspected.getBeginnerSummary() + " "
            + currentInspected.getMainPurpose();
        SpeechHelper.speakAsync(script);
    }

    private void styleCombo(JComboBox<?> cb) {
        cb.setBackground(Theme.BG_CARD_SOLID);
        cb.setForeground(Theme.TEXT_PRIMARY);
        cb.setFont(Theme.FONT_SMALL);
    }

    private JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(Theme.TEXT_SECONDARY);
        l.setFont(Theme.FONT_SMALL);
        return l;
    }

    private void onSourceSelectionChanged() {
        if (suppressComboEvents) return;
        int idx = sourceSelect.getSelectedIndex();
        if (idx <= 2) {
            tracker.useWebcam(idx);
        } else if (idx == 3) {
            tracker.usePhoneIpStream(phoneUrlField.getText());
        } else {
            tracker.setVirtualDemoMode(true);
        }
    }

    private void cycleInspectedComponent(int delta) {
        var list = ctx.getComponents();
        if (list.isEmpty()) return;
        int cur = 0;
        if (currentInspected != null) {
            for (int i = 0; i < list.size(); i++) {
                if (list.get(i).getKey().equals(currentInspected.getKey())) {
                    cur = i;
                    break;
                }
            }
        }
        int next = (cur + delta + list.size()) % list.size();
        HardwareComponent target = list.get(next);
        showInspector(target);
        if (placeModelSelect.getSelectedIndex() > 0) {
            placeModelSelect.setSelectedIndex(next + 1);
        } else {
            arOverlay3D.selectByKey(target.getKey());
        }
    }

    private void styleCheck(JCheckBox cb) {
        cb.setOpaque(false);
        cb.setForeground(Theme.TEXT_PRIMARY);
        cb.setFont(Theme.FONT_SMALL);
        cb.setFocusPainted(false);
    }

    private void startCamera() {
        if (vrModeActive) return;
        onSourceSelectionChanged();
        tracker.start();
        startStopBtn.setText("Stop AR");
        startStopBtn.setAccent(Theme.CORAL);
        pauseResumeBtn.setEnabled(true);
        pauseResumeBtn.setText("Pause");
    }

    private void stopCamera() {
        tracker.stop();
        startStopBtn.setText("Start AR");
        startStopBtn.setAccent(Theme.EMERALD);
        pauseResumeBtn.setEnabled(false);
        if (!vrModeActive) statusBadge.setText("AR Camera Stopped");
    }

    private void onTrackingFrame(ArTrackingResult res) {
        if (vrModeActive) return;
        videoCanvas.updateFrame(res);
        statusBadge.setText(res.statusText);
        fpsBadge.setText(String.format("%.1f FPS", res.fps));

        if (res.virtualDemoActive && sourceSelect.getSelectedIndex() != 4) {
            suppressComboEvents = true;
            sourceSelect.setSelectedIndex(4);
            suppressComboEvents = false;
        }

        boolean showOverlay = (res.markerDetected || res.surfaceDetected) && res.viewMatrix != null && res.frameImage != null;
        if (showOverlay) {
            if (res.markerDetected && res.markerId != activeSceneMarkerId) {
                loadMarkerScene(res.markerId);
            }
            int vw = Math.max(1, arOverlay3D.getWidth());
            int vh = Math.max(1, arOverlay3D.getHeight());
            float sx = vw / (float) res.frameImage.getWidth();
            float sy = vh / (float) res.frameImage.getHeight();
            float scale = Math.min(sx, sy);
            float drawW = res.frameImage.getWidth() * scale;
            float drawH = res.frameImage.getHeight() * scale;
            float offX = (vw - drawW) * 0.5f;
            float offY = (vh - drawH) * 0.5f;

            arOverlay3D.setVisible(true);
            arOverlay3D.setArPose(
                true, res.viewMatrix,
                res.fx * scale, res.fy * scale,
                offX + res.cx * scale, offY + res.cy * scale
            );
            String viewedKey = res.markerDetected ? markerIdToKey(res.markerId) : "motherboard";
            if (markedArSession.add(viewedKey)) {
                java.util.concurrent.CompletableFuture.runAsync(() -> ctx.progressDao.markViewedAR(viewedKey));
            }
        } else {
            arOverlay3D.setVisible(false);
        }

        long nowMs = System.currentTimeMillis();
        if (mirrorServer.isRunning() && nowMs - lastMirrorUpdateMs >= 100 && arLayers.getWidth() > 0 && arLayers.getHeight() > 0) {
            lastMirrorUpdateMs = nowMs;
            BufferedImage snap = new BufferedImage(arLayers.getWidth(), arLayers.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D g2 = snap.createGraphics();
            arLayers.paint(g2);
            g2.dispose();
            java.util.concurrent.CompletableFuture.runAsync(() -> mirrorServer.updateFrame(snap));
        }
    }

    private void togglePhoneMirror() {
        try {
            if (!mirrorServer.isRunning()) {
                mirrorServer.start();
                phoneMirrorBtn.setText("Stop QR Stream");
                phoneMirrorBtn.setFilled(true);
                String url = mirrorServer.getUrl();
                BufferedImage qrImg = QrCodeHelper.generateQrImage(url, 260);
                QrCodeHelper.saveQrPng(url, "assets/markers/Phone_View_QR.png", 320);

                JPanel qrPanel = new JPanel(new BorderLayout(10, 10));
                qrPanel.setBackground(Theme.BG_CARD_SOLID);
                JLabel qrLbl = new JLabel(new javax.swing.ImageIcon(qrImg));
                qrLbl.setHorizontalAlignment(JLabel.CENTER);

                JTextArea msg = Theme.createReadOnlyText(
                    "1. Connect phone & laptop to the same Wi-Fi (or Mobile Hotspot).\n"
                    + "2. Scan this QR Code with your phone camera (or open URL below):\n\n   " + url
                );
                qrPanel.add(qrLbl, BorderLayout.CENTER);
                qrPanel.add(msg, BorderLayout.SOUTH);

                JOptionPane.showMessageDialog(this, qrPanel,
                    "Scan QR to Open AR View on Phone", JOptionPane.PLAIN_MESSAGE);
            } else {
                mirrorServer.stop();
                phoneMirrorBtn.setText("Phone QR View");
                phoneMirrorBtn.setFilled(false);
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Could not start phone stream: " + ex.getMessage(),
                "Stream Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showPhoneGuideDialog() {
        JPanel wrap = new JPanel(new BorderLayout(12, 10));
        wrap.setBackground(Theme.BG_CARD_SOLID);
        try {
            BufferedImage appQr = QrCodeHelper.generateQrImage(
                "https://play.google.com/store/apps/details?id=com.pas.webcam", 210);
            JPanel qrSide = new JPanel(new BorderLayout(4, 4));
            qrSide.setOpaque(false);
            JLabel qrTitle = new JLabel("Scan to Install IP Webcam", JLabel.CENTER);
            qrTitle.setForeground(Theme.NEON_CYAN);
            qrTitle.setFont(Theme.FONT_SMALL);
            qrSide.add(qrTitle, BorderLayout.NORTH);
            qrSide.add(new JLabel(new javax.swing.ImageIcon(appQr)), BorderLayout.CENTER);
            wrap.add(qrSide, BorderLayout.EAST);
        } catch (Exception ignored) {
        }

        String guide = """
            USE YOUR PHONE CAMERA FOR SURFACE AR / MARKER AR:

            1. Scan the QR code on the right to install 'IP Webcam' (Android).
            2. Connect your laptop & phone to the same Wi-Fi (or Phone Hotspot).
            3. Tap 'Start server' in IP Webcam -> enter http://<phone-ip>:8080/video
               in the 'Cam / Phone URL' box and click 'Connect'!
            4. In 'Surface AR (Markerless)' mode: point at your desk, drag to rotate,
               scroll to resize, or double-click / right-click on the surface to move the 3D model!
            """;
        JTextArea area = Theme.createReadOnlyText(guide);
        area.setPreferredSize(new Dimension(470, 260));
        wrap.add(area, BorderLayout.CENTER);
        JOptionPane.showMessageDialog(this, wrap, "Phone Camera & Surface AR Guide", JOptionPane.PLAIN_MESSAGE);
    }

    private String markerIdToKey(int markerId) {
        return switch (markerId) {
            case 1 -> "cpu";
            case 2 -> "ram";
            case 3 -> "gpu";
            case 4 -> "ssd";
            default -> "motherboard";
        };
    }

    private void loadMarkerScene(int markerId) {
        activeSceneMarkerId = markerId;
        if (markerId >= 1 && markerId <= 4) {
            HardwareComponent hc = ctx.getComponent(markerIdToKey(markerId));
            arOverlay3D.setSceneNodes(PcSceneFactory.createSingleComponentScene(hc));
            if (hc != null) showInspector(hc);
        } else {
            arOverlay3D.setSceneNodes(PcSceneFactory.createFullMotherboardScene(ctx.getComponentMap(), false));
        }
    }

    private void showInspector(HardwareComponent hc) {
        if (hc == null) return;
        this.currentInspected = hc;
        inspTitle.setText(hc.getName());
        inspCategory.setText(hc.getCategory() + "  •  " + ctx.getAppMode().getLabel());

        boolean beginner = ctx.getAppMode() == AppMode.BEGINNER;
        StringBuilder sb = new StringBuilder();
        sb.append("• ").append(hc.getBeginnerSummary()).append("\n\n");
        sb.append("KEY SPECS:\n").append(beginner ? hc.getSpecifications() : hc.getAdvancedSpecifications()).append("\n\n");
        sb.append("CONNECTS TO:\n").append(hc.getRelatedComponents());
        inspBody.setText(sb.toString());
        inspBody.setCaretPosition(0);
    }

    private void openPrintableMarkerSheet() {
        try {
            MarkerGenerator.ensureMarkersGenerated();
            File f = new File(MarkerGenerator.SHEET_PATH);
            if (f.exists() && Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(f);
            }
        } catch (Exception ex) {
            statusBadge.setText("Marker sheet saved at: " + MarkerGenerator.SHEET_PATH);
        }
    }

    private void toggleFullScreen() {
        if (!fullScreenAr) {
            remove(stagePanel);
            revalidate();
            repaint();

            fullScreenFrame = new JFrame("AR Computer Explorer — Full-Screen AR/VR Mode");
            fullScreenFrame.setUndecorated(true);
            fullScreenFrame.setExtendedState(JFrame.MAXIMIZED_BOTH);
            fullScreenFrame.getContentPane().setBackground(Theme.BG_BLACK);
            fullScreenFrame.setLayout(new BorderLayout());

            JPanel fsTop = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 8));
            fsTop.setBackground(new Color(8, 16, 32));
            NeonButton exitFs = new NeonButton("Exit Full-Screen", Theme.CORAL, true);
            exitFs.setPreferredSize(new Dimension(170, 32));
            exitFs.addActionListener(e -> toggleFullScreen());
            fsTop.add(exitFs);

            fullScreenFrame.add(fsTop, BorderLayout.NORTH);
            fullScreenFrame.add(stagePanel, BorderLayout.CENTER);
            fullScreenFrame.setVisible(true);
            fullScreenAr = true;
        } else {
            if (fullScreenFrame != null) {
                fullScreenFrame.remove(stagePanel);
                fullScreenFrame.dispose();
                fullScreenFrame = null;
            }
            add(stagePanel, BorderLayout.CENTER);
            revalidate();
            repaint();
            fullScreenAr = false;
        }
    }

    @Override
    public void onShow() {
        if (!vrModeActive && !tracker.isRunning()) {
            startCamera();
        }
    }

    @Override
    public void onHide() {
        SpeechHelper.stop();
        if (fullScreenAr) toggleFullScreen();
        if (mirrorServer.isRunning()) {
            mirrorServer.stop();
            phoneMirrorBtn.setText("Phone QR View");
            phoneMirrorBtn.setFilled(false);
        }
        stopCamera();
    }

    /**
     * Renders camera video + detected Surface Feature Points + Anchor Target Ring OR ArUco quad.
     */
    private static class VideoFeedCanvas extends JPanel {
        private BufferedImage frame;
        private Point[] corners;
        private List<Point> features;
        private Point surfaceAnchor;
        private boolean markerDetected;
        private boolean surfaceDetected;
        private int markerId;

        VideoFeedCanvas() {
            setBackground(Theme.BG_BLACK);
        }

        void updateFrame(ArTrackingResult res) {
            this.frame = res.frameImage;
            this.corners = res.markerCorners;
            this.features = res.surfaceFeatures;
            this.surfaceAnchor = res.surfaceAnchor;
            this.markerDetected = res.markerDetected;
            this.surfaceDetected = res.surfaceDetected;
            this.markerId = res.markerId;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            g2.setColor(Theme.BG_BLACK);
            g2.fillRect(0, 0, w, h);

            if (frame == null) {
                g2.setColor(Theme.NEON_CYAN);
                g2.setFont(Theme.FONT_TITLE);
                String msg = "Scanning Surface / Camera Feed...";
                g2.drawString(msg, Math.max(16, (w - g2.getFontMetrics().stringWidth(msg)) / 2), h / 2);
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
                // Draw detected surface ORB feature dots & glowing planar anchor ring
                if (features != null) {
                    g2.setColor(new Color(0, 229, 255, 115));
                    int step = Math.max(1, features.size() / 45);
                    for (int i = 0; i < features.size(); i += step) {
                        Point p = features.get(i);
                        g2.fillOval(ox + Math.round(p.x * scale) - 2, oy + Math.round(p.y * scale) - 2, 4, 4);
                    }
                }
                if (surfaceAnchor != null) {
                    int ax = ox + Math.round(surfaceAnchor.x * scale);
                    int ay = oy + Math.round(surfaceAnchor.y * scale);
                    g2.setColor(new Color(0, 229, 255, 150));
                    g2.setStroke(new BasicStroke(2f));
                    g2.drawOval(ax - 75, ay - 28, 150, 56);
                    g2.setColor(new Color(16, 185, 129, 175));
                    g2.drawOval(ax - 45, ay - 16, 90, 32);
                }
            }

            if (markerDetected && corners != null && corners.length == 4) {
                g2.setColor(Theme.EMERALD);
                g2.setStroke(new BasicStroke(2.4f));
                for (int i = 0; i < 4; i++) {
                    Point a = corners[i];
                    Point b = corners[(i + 1) % 4];
                    g2.drawLine(
                        ox + Math.round(a.x * scale), oy + Math.round(a.y * scale),
                        ox + Math.round(b.x * scale), oy + Math.round(b.y * scale)
                    );
                }
                g2.setFont(new Font("Consolas", Font.BOLD, 12));
                g2.drawString("ARUCO #" + markerId + " LOCKED",
                    ox + Math.round(corners[0].x * scale),
                    oy + Math.round(corners[0].y * scale) - 8);
            }
            g2.dispose();
        }
    }
}
