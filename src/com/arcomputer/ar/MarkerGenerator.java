package com.arcomputer.ar;

import org.opencv.core.Mat;
import org.opencv.objdetect.Dictionary;
import org.opencv.objdetect.Objdetect;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

/**
 * Generates printable ArUco AR reference markers (DICT_4X4_50) for the Motherboard and sub-components.
 */
public final class MarkerGenerator {

    public static final String MARKER_DIR = "assets/markers";
    public static final String SHEET_PATH = MARKER_DIR + "/AR_Motherboard_Marker_Sheet.png";
    public static final String BASE_MARKER_PATH = MARKER_DIR + "/ar_marker_0_motherboard.png";

    private MarkerGenerator() {
    }

    public static void ensureMarkersGenerated() throws IOException {
        File dir = new File(MARKER_DIR);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        if (!OpenCVLoader.ensureLoaded()) {
            return;
        }

        File baseFile = new File(BASE_MARKER_PATH);
        if (!baseFile.exists()) {
            BufferedImage m0 = createArucoBufferedImage(0, 420);
            ImageIO.write(m0, "png", baseFile);
        }

        File sheetFile = new File(SHEET_PATH);
        if (!sheetFile.exists()) {
            BufferedImage sheet = createPrintableSheet();
            ImageIO.write(sheet, "png", sheetFile);
        }
    }

    public static BufferedImage createArucoBufferedImage(int markerId, int sizePx) {
        OpenCVLoader.ensureLoaded();
        Dictionary dict = Objdetect.getPredefinedDictionary(Objdetect.DICT_4X4_50);
        Mat mat = new Mat();
        Objdetect.generateImageMarker(dict, markerId, sizePx, mat, 1);

        BufferedImage img = new BufferedImage(sizePx, sizePx, BufferedImage.TYPE_BYTE_GRAY);
        byte[] data = new byte[sizePx * sizePx];
        mat.get(0, 0, data);
        img.getRaster().setDataElements(0, 0, sizePx, sizePx, data);
        mat.release();
        return img;
    }

    private static BufferedImage createPrintableSheet() {
        int w = 1200, h = 900;
        BufferedImage sheet = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = sheet.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g.setColor(Color.WHITE);
        g.fillRect(0, 0, w, h);

        // Header strip
        g.setColor(new Color(8, 16, 36));
        g.fillRect(0, 0, w, 96);
        g.setColor(new Color(0, 229, 255));
        g.setFont(new Font("Segoe UI", Font.BOLD, 30));
        g.drawString("AR COMPUTER EXPLORER  •  PRINTABLE AR MARKER SHEET", 40, 50);
        g.setColor(new Color(185, 225, 255));
        g.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        g.drawString("Point your laptop webcam at Marker #0 (Motherboard Base) or Markers #1–#4 to spawn 3D hardware in Augmented Reality.", 40, 78);

        // Main Marker #0 card
        g.setColor(new Color(235, 245, 255));
        g.fillRoundRect(55, 130, 560, 620, 24, 24);
        g.setColor(new Color(0, 150, 220));
        g.setStroke(new BasicStroke(3f));
        g.drawRoundRect(55, 130, 560, 620, 24, 24);

        BufferedImage m0 = createArucoBufferedImage(0, 440);
        g.setColor(Color.WHITE);
        g.fillRect(95, 165, 480, 480);
        g.drawImage(m0, 115, 185, null);

        g.setColor(new Color(10, 24, 48));
        g.setFont(new Font("Segoe UI", Font.BOLD, 24));
        drawCentered(g, "MARKER #0 — MOTHERBOARD BASE", 335, 688);
        g.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        drawCentered(g, "Spawns full interactive 3D ATX Motherboard + Mounted Components", 335, 718);

        // Side component markers #1..#4
        String[] titles = {
            "MARKER #1 — CPU", "MARKER #2 — RAM",
            "MARKER #3 — GPU", "MARKER #4 — SSD"
        };
        for (int i = 0; i < 4; i++) {
            int col = i % 2;
            int row = i / 2;
            int bx = 660 + col * 255;
            int by = 135 + row * 310;

            g.setColor(new Color(245, 248, 252));
            g.fillRoundRect(bx, by, 230, 285, 18, 18);
            g.setColor(new Color(160, 185, 210));
            g.setStroke(new BasicStroke(2f));
            g.drawRoundRect(bx, by, 230, 285, 18, 18);

            BufferedImage mi = createArucoBufferedImage(i + 1, 180);
            g.setColor(Color.WHITE);
            g.fillRect(bx + 15, by + 15, 200, 200);
            g.drawImage(mi, bx + 25, by + 25, null);

            g.setColor(new Color(12, 26, 52));
            g.setFont(new Font("Segoe UI", Font.BOLD, 16));
            drawCentered(g, titles[i], bx + 115, by + 252);
        }

        // Footer tip
        g.setColor(new Color(60, 80, 110));
        g.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        g.drawString("TIP: Keep bright even lighting and avoid glare on glossy paper. You can also display this image on a phone/tablet screen!", 55, 805);
        g.drawString("Dictionary: OpenCV ArUco DICT_4X4_50  |  Marker #0=Motherboard, #1=CPU, #2=RAM, #3=GPU, #4=SSD", 55, 832);
        g.dispose();
        return sheet;
    }

    private static void drawCentered(Graphics2D g, String text, int cx, int y) {
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, cx - fm.stringWidth(text) / 2, y);
    }
}
