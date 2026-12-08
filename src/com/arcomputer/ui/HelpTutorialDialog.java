package com.arcomputer.ui;

import com.arcomputer.ar.MarkerGenerator;

import javax.swing.BorderFactory;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.io.File;

/**
 * Interactive Help, Exhibition Guide, and AR Marker quick-start dialog.
 */
public class HelpTutorialDialog extends JDialog {

    public HelpTutorialDialog(JFrame owner) {
        super(owner, "AR Computer Explorer — Help & Quick Start Guide", true);
        setSize(740, 560);
        setLocationRelativeTo(owner);

        JPanel root = new JPanel(new BorderLayout(14, 14));
        root.setBackground(Theme.BG_BLACK);
        root.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        JLabel title = new JLabel("HOW TO USE AR COMPUTER EXPLORER");
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Theme.NEON_CYAN);
        root.add(title, BorderLayout.NORTH);

        String guideText = """
            1. AR CAMERA EXPERIENCE (MODULES 1 & 3)
               • Click "Open Printable Marker Sheet" inside the AR module (saved at assets/markers/AR_Motherboard_Marker_Sheet.png).
               • Print the sheet or display Marker #0 on your smartphone screen and hold it in front of your laptop webcam.
               • OpenCV detects the ArUco marker and projects a 3D interactive Motherboard in real 6-DoF perspective!
               • Click any 3D part (CPU, RAM, GPU, SSD, CMOS Battery, Heatsink, Cooling Fan) to inspect its specs, toggle Bus Connections, or slide Exploded View in real time.
               • No physical webcam on your PC? Toggle "Virtual Marker Demo" to test the live OpenCV tracking pipeline with a simulated desk marker.

            2. 3D CONTROLS (EXPLORER, MOTHERBOARD, EXPLODED VIEW & ASSEMBLY)
               • Left-Drag: Orbit and inspect from any 3D angle
               • Mouse Scroll Wheel: Zoom in / out
               • Right-Drag: Pan viewport
               • Left-Click Component: Select and highlight component with neon wireframe & spec card

            3. VIRTUAL COMPUTER ASSEMBLY (MODULE 4)
               • Follow the 7-step build sequence (Motherboard -> CPU -> Cooling Fan -> RAM -> GPU -> SSD -> SMPS).
               • Drag a hardware card from the right tray and drop it onto the glowing target zone on the 3D Motherboard!
               • Installing out of order shows a helpful educational warning. Complete with 0 mistakes to unlock the "Zero-Mistake Technician" badge!

            4. BEGINNER vs ADVANCED MODE
               • Toggle between Beginner Mode (simple analogies & everyday terms) and Advanced Mode (architecture & electrical specs) at the top bar anytime.
            """;

        GlassPanel bodyCard = new GlassPanel(new BorderLayout());
        bodyCard.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        var area = Theme.createReadOnlyText(guideText);
        area.setFont(Theme.FONT_BODY);
        JScrollPane sp = new JScrollPane(area);
        Theme.styleScrollPane(sp);
        bodyCard.add(sp, BorderLayout.CENTER);
        root.add(bodyCard, BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        footer.setOpaque(false);

        NeonButton openMarkerBtn = new NeonButton("Open Printable AR Marker Sheet", Theme.ELECTRIC_BLUE, false);
        openMarkerBtn.setPreferredSize(new Dimension(260, 38));
        openMarkerBtn.addActionListener(e -> {
            try {
                MarkerGenerator.ensureMarkersGenerated();
                File f = new File(MarkerGenerator.SHEET_PATH);
                if (f.exists() && Desktop.isDesktopSupported()) {
                    Desktop.getDesktop().open(f);
                }
            } catch (Exception ignored) {
            }
        });

        NeonButton closeBtn = new NeonButton("Got It", Theme.NEON_CYAN, true);
        closeBtn.setPreferredSize(new Dimension(120, 38));
        closeBtn.addActionListener(e -> dispose());

        footer.add(openMarkerBtn);
        footer.add(closeBtn);
        root.add(footer, BorderLayout.SOUTH);

        setContentPane(root);
    }
}
