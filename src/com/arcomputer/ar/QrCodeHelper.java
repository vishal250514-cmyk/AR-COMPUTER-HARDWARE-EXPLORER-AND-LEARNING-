package com.arcomputer.ar;

import org.opencv.core.Mat;
import org.opencv.objdetect.QRCodeEncoder;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

/**
 * Generates crisp, scannable QR codes using OpenCV's built-in QRCodeEncoder.
 */
public final class QrCodeHelper {

    private QrCodeHelper() {
    }

    public static BufferedImage generateQrImage(String text, int targetSizePx) {
        OpenCVLoader.ensureLoaded();
        QRCodeEncoder encoder = QRCodeEncoder.create();
        Mat qrMat = new Mat();
        encoder.encode(text, qrMat);

        int rows = qrMat.rows();
        int cols = qrMat.cols();
        if (rows <= 0 || cols <= 0) {
            qrMat.release();
            throw new IllegalStateException("QRCodeEncoder produced an empty matrix for: " + text);
        }

        // Scale integer module grid cleanly with a 4-module white quiet zone
        int quietModules = 4;
        int totalModules = Math.max(rows, cols) + quietModules * 2;
        int cellPx = Math.max(2, targetSizePx / totalModules);
        int imgSize = totalModules * cellPx;

        BufferedImage img = new BufferedImage(imgSize, imgSize, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, imgSize, imgSize);

        g.setColor(Color.BLACK);
        byte[] buf = new byte[rows * cols];
        qrMat.get(0, 0, buf);
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                int val = buf[r * cols + c] & 0xFF;
                if (val == 0) {
                    g.fillRect((c + quietModules) * cellPx, (r + quietModules) * cellPx, cellPx, cellPx);
                }
            }
        }
        g.dispose();
        qrMat.release();
        return img;
    }

    public static File saveQrPng(String text, String filePath, int sizePx) throws IOException {
        File out = new File(filePath);
        File parent = out.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
        BufferedImage img = generateQrImage(text, sizePx);
        ImageIO.write(img, "png", out);
        return out;
    }
}
