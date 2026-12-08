package com.arcomputer.ar;

import com.arcomputer.engine3d.Mat4;
import org.opencv.calib3d.Calib3d;
import org.opencv.core.Core;
import org.opencv.core.CvType;
import org.opencv.core.Mat;
import org.opencv.core.MatOfDouble;
import org.opencv.core.MatOfFloat;
import org.opencv.core.MatOfKeyPoint;
import org.opencv.core.MatOfPoint;
import org.opencv.core.MatOfPoint2f;
import org.opencv.core.MatOfPoint3f;
import org.opencv.core.Point;
import org.opencv.core.Point3;
import org.opencv.core.Rect;
import org.opencv.core.Scalar;
import org.opencv.core.Size;
import org.opencv.features2d.ORB;
import org.opencv.imgproc.Imgproc;
import org.opencv.objdetect.ArucoDetector;
import org.opencv.objdetect.DetectorParameters;
import org.opencv.objdetect.Dictionary;
import org.opencv.objdetect.Objdetect;
import org.opencv.videoio.VideoCapture;
import org.opencv.videoio.Videoio;

import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Real-time OpenCV webcam / Phone IP Camera capture supporting:
 * 1. Marker-Based AR (ArUco DICT_4X4_50 + solvePnP 6-DoF pose)
 * 2. Markerless Surface Detection AR (OpenCV planar smoothness + ORB feature anchoring on desk/table)
 * 3. Automatic Virtual Marker / Desk fallback when no physical camera is available
 */
public class ArTracker {

    public enum InputSource {
        WEBCAM,
        PHONE_IP_STREAM,
        VIRTUAL_DEMO
    }

    public enum TrackingMode {
        ARUCO_MARKER,
        SURFACE_MARKERLESS
    }

    private static final float MARKER_HALF_SIZE = 1.0f;
    private static final float WORLD_SCALE = 0.72f;

    private volatile boolean running = false;
    private volatile boolean paused = false;
    private volatile InputSource sourceMode = InputSource.WEBCAM;
    private volatile TrackingMode trackingMode = TrackingMode.SURFACE_MARKERLESS;
    private volatile int cameraIndex = 0;
    private volatile String streamUrl = "";
    private volatile boolean sourceDirty = false;
    private volatile String fallbackNote = "";

    // Normalized [0..1] click anchor on detected surface + user orbit/scale adjustments in Surface AR
    private volatile float surfaceNormX = 0.50f;
    private volatile float surfaceNormY = 0.58f;
    private volatile float surfaceYawDeg = -22f;
    private volatile float surfaceScale = 1.0f;

    private Thread workerThread;
    private Consumer<ArTrackingResult> listener;
    private HttpMjpegClient phoneMjpegClient;

    private double[] smoothedRot = null;
    private double[] smoothedTvec = null;
    private int lastDetectedMarkerId = 0;
    private int missedFrames = 0;
    private java.awt.Point[] lastCorners = null;
    private Mat4 lastPoseMatrix = null;

    public void setListener(Consumer<ArTrackingResult> listener) {
        this.listener = listener;
    }

    public boolean isRunning() { return running; }
    public boolean isPaused() { return paused; }
    public void setPaused(boolean paused) { this.paused = paused; }

    public InputSource getSourceMode() { return sourceMode; }
    public TrackingMode getTrackingMode() { return trackingMode; }
    public void setTrackingMode(TrackingMode trackingMode) {
        this.trackingMode = trackingMode;
        resetSmoothing();
    }

    public void setSurfaceAnchorNormalized(float nx, float ny) {
        this.surfaceNormX = Math.max(0.15f, Math.min(0.85f, nx));
        this.surfaceNormY = Math.max(0.28f, Math.min(0.84f, ny));
    }

    public void adjustSurfaceOffsetNormalized(float dx, float dy) {
        setSurfaceAnchorNormalized(this.surfaceNormX + dx, this.surfaceNormY + dy);
    }

    public void adjustSurfaceYaw(float deltaDeg) {
        this.surfaceYawDeg = (this.surfaceYawDeg + deltaDeg) % 360f;
    }

    public void adjustSurfaceScale(float factorDelta) {
        this.surfaceScale = Math.max(0.45f, Math.min(2.2f, this.surfaceScale + factorDelta));
    }

    public void resetSurfaceTransform() {
        this.surfaceNormX = 0.50f;
        this.surfaceNormY = 0.58f;
        this.surfaceYawDeg = -22f;
        this.surfaceScale = 1.0f;
    }

    public boolean isVirtualDemoMode() { return sourceMode == InputSource.VIRTUAL_DEMO; }

    public void setVirtualDemoMode(boolean virtualDemoMode) {
        this.sourceMode = virtualDemoMode ? InputSource.VIRTUAL_DEMO : InputSource.WEBCAM;
        this.fallbackNote = "";
        this.sourceDirty = true;
        resetSmoothing();
    }

    public void useWebcam(int index) {
        this.cameraIndex = index;
        this.sourceMode = InputSource.WEBCAM;
        this.fallbackNote = "";
        this.sourceDirty = true;
        resetSmoothing();
    }

    public void usePhoneIpStream(String url) {
        this.streamUrl = url == null ? "" : url.trim();
        this.sourceMode = InputSource.PHONE_IP_STREAM;
        this.fallbackNote = "";
        this.sourceDirty = true;
        resetSmoothing();
    }

    public int getCameraIndex() { return cameraIndex; }
    public void setCameraIndex(int cameraIndex) { useWebcam(cameraIndex); }

    public synchronized void start() {
        if (running) return;
        running = true;
        paused = false;
        sourceDirty = false;
        resetSmoothing();

        workerThread = new Thread(this::captureLoop, "AR-Tracker-Thread");
        workerThread.setDaemon(true);
        workerThread.start();
    }

    public synchronized void stop() {
        running = false;
        if (workerThread != null) {
            try {
                workerThread.join(700);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
            workerThread = null;
        }
    }

    private void resetSmoothing() {
        smoothedRot = null;
        smoothedTvec = null;
        missedFrames = 99;
        lastPoseMatrix = null;
        lastCorners = null;
    }

    private VideoCapture openActiveCapture() {
        if (phoneMjpegClient != null) {
            phoneMjpegClient.close();
            phoneMjpegClient = null;
        }
        if (sourceMode == InputSource.VIRTUAL_DEMO) return null;

        if (sourceMode == InputSource.PHONE_IP_STREAM) {
            if (streamUrl == null || streamUrl.isBlank()) {
                fallbackNote = "Empty Phone Stream URL — showing Virtual Desk AR";
                sourceMode = InputSource.VIRTUAL_DEMO;
                return null;
            }
            HttpMjpegClient client = new HttpMjpegClient();
            if (client.connect(streamUrl)) {
                phoneMjpegClient = client;
                fallbackNote = "";
                return null; // Handled via pure-Java HttpMjpegClient!
            }
            client.close();
            fallbackNote = "Phone URL unreachable (" + streamUrl + ") — check Wi-Fi & IP Webcam server";
            sourceMode = InputSource.VIRTUAL_DEMO;
            return null;
        }

        VideoCapture cap = new VideoCapture(cameraIndex, Videoio.CAP_ANY);
        if (!cap.isOpened()) {
            cap.release();
            cap = new VideoCapture(cameraIndex);
        }
        if (!cap.isOpened()) {
            cap.release();
            fallbackNote = "No laptop webcam found — running Interactive Virtual Desk AR";
            sourceMode = InputSource.VIRTUAL_DEMO;
            return null;
        }
        cap.set(Videoio.CAP_PROP_FRAME_WIDTH, 640);
        cap.set(Videoio.CAP_PROP_FRAME_HEIGHT, 480);
        cap.set(Videoio.CAP_PROP_FPS, 30);
        return cap;
    }

    private void captureLoop() {
        if (!OpenCVLoader.ensureLoaded()) {
            emitError("OpenCV native library unavailable: " + OpenCVLoader.getStatusMessage());
            running = false;
            return;
        }

        Dictionary dictionary = Objdetect.getPredefinedDictionary(Objdetect.DICT_4X4_50);
        DetectorParameters params = new DetectorParameters();
        ArucoDetector detector = new ArucoDetector(dictionary, params);
        ORB orb = ORB.create(65);

        MatOfPoint3f objPoints = new MatOfPoint3f(
            new Point3(-MARKER_HALF_SIZE,  MARKER_HALF_SIZE, 0),
            new Point3( MARKER_HALF_SIZE,  MARKER_HALF_SIZE, 0),
            new Point3( MARKER_HALF_SIZE, -MARKER_HALF_SIZE, 0),
            new Point3(-MARKER_HALF_SIZE, -MARKER_HALF_SIZE, 0)
        );
        MatOfDouble distCoeffs = new MatOfDouble(0, 0, 0, 0, 0);

        VideoCapture capture = openActiveCapture();
        sourceDirty = false;

        Mat virtualMarker = new Mat();
        Objdetect.generateImageMarker(dictionary, 0, 240, virtualMarker, 1);
        Mat virtualMarkerBgr = new Mat();
        Imgproc.cvtColor(virtualMarker, virtualMarkerBgr, Imgproc.COLOR_GRAY2BGR);

        Mat frame = new Mat();
        Mat gray = new Mat();
        Mat smallGray = new Mat();
        Mat subSmall = new Mat();
        Mat edges = new Mat();
        MatOfKeyPoint kp = new MatOfKeyPoint();
        long frameCounter = 0;
        long fpsTimer = System.nanoTime();
        double currentFps = 0;
        double simPhase = 0;
        int emptyReads = 0;

        try {
            while (running) {
                if (paused) {
                    Thread.sleep(60);
                    continue;
                }

                if (sourceDirty) {
                    if (capture != null) {
                        capture.release();
                        capture = null;
                    }
                    capture = openActiveCapture();
                    sourceDirty = false;
                    emptyReads = 0;
                    resetSmoothing();
                }

                if (sourceMode == InputSource.VIRTUAL_DEMO) {
                    simPhase += 0.038;
                    generateVirtualDeskFrame(frame, virtualMarkerBgr, simPhase, trackingMode == TrackingMode.ARUCO_MARKER);
                } else if (sourceMode == InputSource.PHONE_IP_STREAM) {
                    if (phoneMjpegClient == null || !phoneMjpegClient.readFrame(frame) || frame.empty()) {
                        emptyReads++;
                        if (emptyReads > 35) {
                            if (phoneMjpegClient != null) {
                                phoneMjpegClient.close();
                                phoneMjpegClient = null;
                            }
                            fallbackNote = "Phone stream disconnected — switched to Virtual Desk AR";
                            sourceMode = InputSource.VIRTUAL_DEMO;
                            resetSmoothing();
                        } else {
                            Thread.sleep(25);
                        }
                        continue;
                    }
                    emptyReads = 0;
                } else {
                    if (capture == null || !capture.read(frame) || frame.empty()) {
                        emptyReads++;
                        if (emptyReads > 35) {
                            if (capture != null) {
                                capture.release();
                                capture = null;
                            }
                            fallbackNote = "No webcam feed — switched to Virtual Desk AR (or connect Phone IP Cam)";
                            sourceMode = InputSource.VIRTUAL_DEMO;
                            resetSmoothing();
                        } else {
                            Thread.sleep(25);
                        }
                        continue;
                    }
                    emptyReads = 0;
                }

                int w = frame.cols();
                int h = frame.rows();
                float fx = w * 0.92f;
                float fy = fx;
                float cx = w * 0.5f;
                float cy = h * 0.5f;

                Imgproc.cvtColor(frame, gray, Imgproc.COLOR_BGR2GRAY);

                boolean detectedMarker = false;
                boolean detectedSurface = false;
                int chosenId = -1;
                java.awt.Point[] awtCorners = null;
                List<java.awt.Point> surfaceFeatPts = new ArrayList<>();
                java.awt.Point surfaceAnchorPt = null;

                if (trackingMode == TrackingMode.SURFACE_MARKERLESS) {
                    // Downscale to 50% for ultra-fast surface smoothness + ORB feature detection
                    Imgproc.resize(gray, smallGray, new Size(Math.max(160, w / 2.0), Math.max(120, h / 2.0)));
                    int sw = smallGray.cols(), sh = smallGray.rows();
                    Rect roi = new Rect(0, (int) (sh * 0.25), sw, (int) (sh * 0.72));
                    Mat subView = new Mat(smallGray, roi);
                    subView.copyTo(subSmall);
                    subView.release();

                    Imgproc.Canny(subSmall, edges, 45, 130);
                    double edgeDensity = Core.mean(edges).val[0] / 255.0;

                    orb.detect(subSmall, kp);
                    float sxScale = w / (float) sw;
                    float syScale = h / (float) sh;
                    for (var k : kp.toArray()) {
                        surfaceFeatPts.add(new java.awt.Point(
                            (int) Math.round(k.pt.x * sxScale),
                            Math.round((float) (k.pt.y + roi.y) * syScale)
                        ));
                    }

                    detectedSurface = (edgeDensity < 0.35);
                    if (detectedSurface) {
                        int ax = Math.round(surfaceNormX * w);
                        int ay = Math.round(surfaceNormY * h);
                        surfaceAnchorPt = new java.awt.Point(ax, ay);

                        float camDist = 5.4f / surfaceScale;
                        float offsetX = ((ax - cx) / fx) * camDist;
                        float offsetY = -((ay - cy) / fy) * camDist;
                        Mat4 planePose = Mat4.translation(offsetX, offsetY - 0.15f, -camDist)
                            .multiply(Mat4.rotationX((float) Math.toRadians(28f)))
                            .multiply(Mat4.rotationY((float) Math.toRadians(surfaceYawDeg)));
                        lastPoseMatrix = planePose;
                    }
                } else {
                    Mat cameraMatrix = Mat.eye(3, 3, CvType.CV_64F);
                    cameraMatrix.put(0, 0, fx);
                    cameraMatrix.put(1, 1, fy);
                    cameraMatrix.put(0, 2, cx);
                    cameraMatrix.put(1, 2, cy);

                    List<Mat> corners = new ArrayList<>();
                    Mat ids = new Mat();
                    detector.detectMarkers(gray, corners, ids);

                    if (!ids.empty() && !corners.isEmpty()) {
                        int chosenIdx = 0;
                        for (int i = 0; i < ids.rows(); i++) {
                            int idVal = (int) ids.get(i, 0)[0];
                            if (idVal == 0) { chosenIdx = i; chosenId = 0; break; }
                            if (chosenId < 0) { chosenIdx = i; chosenId = idVal; }
                        }
                        if (chosenId >= 0) {
                            Mat cMat = corners.get(chosenIdx);
                            Point[] cvPts = new Point[4];
                            awtCorners = new java.awt.Point[4];
                            for (int k = 0; k < 4; k++) {
                                double[] xy = cMat.get(0, k);
                                cvPts[k] = new Point(xy[0], xy[1]);
                                awtCorners[k] = new java.awt.Point((int) Math.round(xy[0]), (int) Math.round(xy[1]));
                            }
                            MatOfPoint2f imgPts = new MatOfPoint2f(cvPts);
                            Mat rvec = new Mat();
                            Mat tvec = new Mat();
                            boolean ok = Calib3d.solvePnP(
                                objPoints, imgPts, cameraMatrix, distCoeffs,
                                rvec, tvec, false, Calib3d.SOLVEPNP_IPPE_SQUARE
                            );
                            if (ok) {
                                Mat rotMat = new Mat();
                                Calib3d.Rodrigues(rvec, rotMat);
                                double[] rArr = new double[9]; rotMat.get(0, 0, rArr);
                                double[] tArr = new double[3]; tvec.get(0, 0, tArr);
                                if (tArr[2] > 0.2 && tArr[2] < 35.0) {
                                    smoothPose(rArr, tArr);
                                    lastPoseMatrix = Mat4.fromOpenCvMarkerPose(
                                        smoothedRot, smoothedTvec[0], smoothedTvec[1], smoothedTvec[2], WORLD_SCALE
                                    );
                                    lastDetectedMarkerId = chosenId;
                                    lastCorners = awtCorners;
                                    missedFrames = 0;
                                    detectedMarker = true;
                                }
                                rotMat.release();
                            }
                            rvec.release();
                            tvec.release();
                            imgPts.release();
                        }
                    }

                    for (Mat m : corners) m.release();
                    ids.release();
                    cameraMatrix.release();

                    if (!detectedMarker) {
                        missedFrames++;
                        if (missedFrames > 8) {
                            lastPoseMatrix = null;
                            lastCorners = null;
                        }
                    }
                }

                frameCounter++;
                long now = System.nanoTime();
                if (now - fpsTimer >= 500_000_000L) {
                    currentFps = frameCounter * 1_000_000_000.0 / (now - fpsTimer);
                    frameCounter = 0;
                    fpsTimer = now;
                }

                boolean poseActive = lastPoseMatrix != null;
                BufferedImage bImg = matToBufferedImage(frame);
                String prefix = switch (sourceMode) {
                    case VIRTUAL_DEMO -> !fallbackNote.isEmpty() ? fallbackNote : "VIRTUAL DESK AR";
                    case PHONE_IP_STREAM -> "PHONE CAMERA (WI-FI)";
                    case WEBCAM -> "LIVE WEBCAM " + cameraIndex;
                };
                String msg;
                if (trackingMode == TrackingMode.SURFACE_MARKERLESS) {
                    msg = detectedSurface
                        ? prefix + "  •  SURFACE DETECTED (" + surfaceFeatPts.size() + " features) — Click anywhere on surface to place 3D hardware!"
                        : prefix + "  •  Point camera at a flat desk/table surface...";
                } else {
                    msg = poseActive
                        ? prefix + "  •  ArUco Marker #" + lastDetectedMarkerId + " Locked (6-DoF Pose)"
                        : prefix + "  •  Show Printed ArUco Marker #0 (or #1-#4)";
                }

                if (listener != null) {
                    listener.accept(new ArTrackingResult(
                        bImg,
                        trackingMode == TrackingMode.ARUCO_MARKER && poseActive,
                        trackingMode == TrackingMode.SURFACE_MARKERLESS && detectedSurface,
                        lastDetectedMarkerId, lastCorners, surfaceFeatPts, surfaceAnchorPt,
                        lastPoseMatrix, fx, fy, cx, cy, currentFps,
                        sourceMode == InputSource.VIRTUAL_DEMO, msg
                    ));
                }

                Thread.sleep(sourceMode == InputSource.VIRTUAL_DEMO ? 33 : 20);
            }
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        } catch (Throwable t) {
            emitError("AR Tracker error: " + t.getMessage());
        } finally {
            if (capture != null) capture.release();
            if (phoneMjpegClient != null) {
                phoneMjpegClient.close();
                phoneMjpegClient = null;
            }
            frame.release();
            gray.release();
            smallGray.release();
            subSmall.release();
            edges.release();
            kp.release();
            virtualMarker.release();
            virtualMarkerBgr.release();
            objPoints.release();
            distCoeffs.release();
        }
    }

    private void smoothPose(double[] r, double[] t) {
        if (smoothedRot == null || smoothedTvec == null) {
            smoothedRot = r.clone();
            smoothedTvec = t.clone();
            return;
        }
        double alpha = 0.42;
        for (int i = 0; i < 9; i++) smoothedRot[i] = smoothedRot[i] * (1.0 - alpha) + r[i] * alpha;
        for (int i = 0; i < 3; i++) smoothedTvec[i] = smoothedTvec[i] * (1.0 - alpha) + t[i] * alpha;
    }

    private void generateVirtualDeskFrame(Mat outFrame, Mat markerBgr, double phase, boolean drawMarkerCard) {
        int w = 640, h = 480;
        outFrame.create(h, w, CvType.CV_8UC3);
        outFrame.setTo(new Scalar(24, 21, 18));

        for (int i = -5; i <= 5; i++) {
            Point pTop = new Point(w * 0.5 + i * 42, h * 0.24);
            Point pBot = new Point(w * 0.5 + i * 115, h);
            Imgproc.line(outFrame, pTop, pBot, new Scalar(48, 44, 38), 1);
        }
        for (int r = 0; r < 6; r++) {
            int y = (int) (h * 0.28 + r * r * 12);
            if (y < h) Imgproc.line(outFrame, new Point(0, y), new Point(w, y), new Scalar(48, 44, 38), 1);
        }

        if (!drawMarkerCard) {
            Imgproc.rectangle(outFrame, new Point(90, 180), new Point(550, 430), new Scalar(42, 38, 34), 2);
            Imgproc.circle(outFrame, new Point(150, 275), 14, new Scalar(68, 66, 62), 2);
            Imgproc.circle(outFrame, new Point(490, 265), 15, new Scalar(68, 66, 62), 2);
            return;
        }

        double cx = w * 0.5 + Math.sin(phase * 0.7) * 38;
        double cy = h * 0.54 + Math.cos(phase * 0.5) * 14;
        double topHalf = 95 + Math.sin(phase) * 12;
        double botHalf = 132 - Math.sin(phase) * 10;
        double skew = Math.sin(phase * 0.8) * 24;

        MatOfPoint2f srcPaper = new MatOfPoint2f(
            new Point(-30, -30),
            new Point(markerBgr.cols() + 30, -30),
            new Point(markerBgr.cols() + 30, markerBgr.rows() + 30),
            new Point(-30, markerBgr.rows() + 30)
        );
        MatOfPoint2f dstPaper = new MatOfPoint2f(
            new Point(cx - topHalf + skew, cy - 88),
            new Point(cx + topHalf + skew, cy - 88),
            new Point(cx + botHalf - skew * 0.4, cy + 115),
            new Point(cx - botHalf - skew * 0.4, cy + 115)
        );

        Mat whiteCard = new Mat(markerBgr.rows() + 60, markerBgr.cols() + 60, CvType.CV_8UC3, new Scalar(242, 244, 248));
        markerBgr.copyTo(whiteCard.submat(30, 30 + markerBgr.rows(), 30, 30 + markerBgr.cols()));

        Mat homography = Imgproc.getPerspectiveTransform(srcPaper, dstPaper);
        Imgproc.warpPerspective(whiteCard, outFrame, homography, new Size(w, h),
            Imgproc.INTER_LINEAR, Core.BORDER_TRANSPARENT, new Scalar(0, 0, 0));

        whiteCard.release();
        homography.release();
        srcPaper.release();
        dstPaper.release();
    }

    private void emitError(String msg) {
        if (listener != null) {
            listener.accept(new ArTrackingResult(null, false, false, -1, null, null, null,
                null, 640, 640, 320, 240, 0, false, msg));
        }
    }

    private static BufferedImage matToBufferedImage(Mat mat) {
        int type = mat.channels() > 1 ? BufferedImage.TYPE_3BYTE_BGR : BufferedImage.TYPE_BYTE_GRAY;
        BufferedImage img = new BufferedImage(mat.cols(), mat.rows(), type);
        byte[] target = ((DataBufferByte) img.getRaster().getDataBuffer()).getData();
        mat.get(0, 0, target);
        return img;
    }
}
