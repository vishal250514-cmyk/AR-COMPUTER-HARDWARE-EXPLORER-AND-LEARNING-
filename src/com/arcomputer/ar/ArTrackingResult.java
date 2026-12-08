package com.arcomputer.ar;

import com.arcomputer.engine3d.Mat4;

import java.awt.Point;
import java.awt.image.BufferedImage;
import java.util.Collections;
import java.util.List;

/**
 * Snapshot emitted per camera frame containing the video image, marker or surface detection status,
 * tracked feature points, and smoothed 6-DoF 3D pose matrix.
 */
public class ArTrackingResult {
    public final BufferedImage frameImage;
    public final boolean markerDetected;
    public final boolean surfaceDetected;
    public final int markerId;
    public final Point[] markerCorners;
    public final List<Point> surfaceFeatures;
    public final Point surfaceAnchor;
    public final Mat4 viewMatrix;
    public final float fx, fy, cx, cy;
    public final double fps;
    public final boolean virtualDemoActive;
    public final String statusText;

    public ArTrackingResult(BufferedImage frameImage, boolean markerDetected, boolean surfaceDetected,
                            int markerId, Point[] markerCorners, List<Point> surfaceFeatures, Point surfaceAnchor,
                            Mat4 viewMatrix, float fx, float fy, float cx, float cy,
                            double fps, boolean virtualDemoActive, String statusText) {
        this.frameImage = frameImage;
        this.markerDetected = markerDetected;
        this.surfaceDetected = surfaceDetected;
        this.markerId = markerId;
        this.markerCorners = markerCorners;
        this.surfaceFeatures = surfaceFeatures == null ? Collections.emptyList() : surfaceFeatures;
        this.surfaceAnchor = surfaceAnchor;
        this.viewMatrix = viewMatrix;
        this.fx = fx;
        this.fy = fy;
        this.cx = cx;
        this.cy = cy;
        this.fps = fps;
        this.virtualDemoActive = virtualDemoActive;
        this.statusText = statusText;
    }
}
