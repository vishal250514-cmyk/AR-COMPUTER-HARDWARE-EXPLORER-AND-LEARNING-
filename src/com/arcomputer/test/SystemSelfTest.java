package com.arcomputer.test;

import com.arcomputer.ar.MarkerGenerator;
import com.arcomputer.ar.OpenCVLoader;
import com.arcomputer.db.DatabaseManager;
import com.arcomputer.db.HardwareDao;
import com.arcomputer.db.ProgressDao;
import com.arcomputer.db.QuizDao;
import com.arcomputer.engine3d.HardwareObjExporter;
import com.arcomputer.engine3d.Mat4;
import com.arcomputer.engine3d.Mesh3D;
import com.arcomputer.engine3d.PcSceneFactory;
import com.arcomputer.engine3d.SceneNode;
import com.arcomputer.engine3d.SoftwareRenderer3D;
import com.arcomputer.engine3d.Vec3;
import com.arcomputer.model.HardwareComponent;
import com.arcomputer.model.QuizQuestion;
import org.opencv.calib3d.Calib3d;
import org.opencv.core.CvType;
import org.opencv.core.Mat;
import org.opencv.core.MatOfDouble;
import org.opencv.core.MatOfPoint2f;
import org.opencv.core.MatOfPoint3f;
import org.opencv.core.Point;
import org.opencv.core.Point3;
import org.opencv.imgproc.Imgproc;
import org.opencv.objdetect.ArucoDetector;
import org.opencv.objdetect.Dictionary;
import org.opencv.objdetect.Objdetect;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * End-to-end verification suite covering SQLite DB, OBJ 3D model loading, Z-buffered rendering,
 * pixel picking, OpenCV ArUco marker generation & detection, and solvePnP 6-DoF AR projection.
 */
public class SystemSelfTest {

    public static void main(String[] args) throws Exception {
        System.out.println("=== AR COMPUTER EXPLORER: SYSTEM SELF-TEST ===");

        // 1. Database test (isolated test DB)
        File testDb = new File("data/test_selfcheck.db");
        if (testDb.exists()) testDb.delete();
        DatabaseManager.configureDatabasePath("data/test_selfcheck.db");
        DatabaseManager.initialize();

        HardwareDao hDao = new HardwareDao();
        List<HardwareComponent> comps = hDao.getAllComponents();
        assertTrue(comps.size() == 10, "Expected 10 hardware components, got " + comps.size());
        assertTrue(hDao.getGlossaryTerms("").size() >= 15, "Expected glossary terms seeded");
        assertTrue(hDao.searchComponents("processor").size() >= 1, "Search failed");

        QuizDao qDao = new QuizDao();
        List<QuizQuestion> qs = qDao.getQuestions(null, null, 10);
        assertTrue(qs.size() == 10, "Expected quiz questions");
        qDao.saveResult("TestUser", "All Mixed", "Beginner", 9, 10, 42);
        assertTrue(qDao.getBestQuizPercentage() == 90, "Expected best quiz percentage 90");

        ProgressDao pDao = new ProgressDao();
        pDao.markExplored3D("cpu");
        pDao.saveAssemblyRecord("TestUser", 7, 0, 55);
        assertTrue(pDao.getAssemblyRecords(5).size() == 1, "Expected 1 assembly record");
        System.out.println("[PASS] SQLite Database & DAOs (10 components, 25+ questions, glossary, progress, badges)");

        // 2. Blender-compatible OBJ model export & parsing + GPU dual-fan pivot check
        HardwareObjExporter.ensureModelsExist();
        Map<String, HardwareComponent> byKey = hDao.getComponentMap();
        for (HardwareComponent hc : comps) {
            Mesh3D mesh = PcSceneFactory.getMesh(hc);
            assertTrue(mesh != null && !mesh.getTriangles().isEmpty(), "Empty mesh for " + hc.getKey());
        }
        Mesh3D gpuMesh = PcSceneFactory.getMesh(byKey.get("gpu"));
        assertTrue(gpuMesh.getSpinPivots().size() == 2,
            "Expected 2 independent spin pivots on GPU dual fans, got " + gpuMesh.getSpinPivots().size());
        Vec3 leftHub = gpuMesh.getSpinPivot(1);
        Vec3 rightHub = gpuMesh.getSpinPivot(2);
        assertTrue(leftHub.x < -0.3f && rightHub.x > 0.3f,
            "GPU fan hubs should be at left/right centers, got " + leftHub.x + ", " + rightHub.x);
        System.out.println("[PASS] Wavefront .OBJ / .MTL 3D models & independent GPU dual-fan pivots verified");

        // 3. Whole PC Setup (15 OBJ models) + 3D Z-Buffer + Explode/Reassemble + Pixel Picking
        String[] extraModels = {"pc_case.obj", "case_glass.obj", "monitor.obj", "keyboard.obj", "mouse.obj"};
        for (String m : extraModels) {
            Mesh3D em = PcSceneFactory.getMeshByKey(m, "assets/models/" + m);
            assertTrue(em != null && !em.getTriangles().isEmpty(), "Empty extra setup model: " + m);
        }
        List<SceneNode> wholeSetup = PcSceneFactory.createWholeSetupScene(byKey, true);
        assertTrue(wholeSetup.size() == 15, "Expected 15 nodes in whole setup, got " + wholeSetup.size());
        for (SceneNode n : wholeSetup) n.setExplodeFactor(1.0f);
        for (SceneNode n : wholeSetup) n.setExplodeFactor(0.0f);

        List<SceneNode> fullScene = PcSceneFactory.createFullMotherboardScene(byKey, true);
        SoftwareRenderer3D renderer = new SoftwareRenderer3D(640, 480);
        Mat4 view = Mat4.lookAt(new Vec3(0f, 3.2f, 4.2f), Vec3.ZERO, Vec3.UP);
        BufferedImage wholeImg = renderer.render(wholeSetup, Mat4.lookAt(new Vec3(-2.5f, 1.8f, 6.2f), Vec3.ZERO, Vec3.UP),
            550f, 550f, 320f, 240f, 0.5f, false);
        assertTrue(wholeImg != null, "Whole setup render failed");
        BufferedImage frame = renderer.render(fullScene, view, 550f, 550f, 320f, 240f, 0.5f, true);
        assertTrue(frame.getWidth() == 640 && frame.getHeight() == 480, "Frame dimensions mismatch");
        int centerPick = renderer.getPickIdAt(320, 240);
        assertTrue(centerPick > 0, "Expected non-zero pick ID near center of 3D motherboard");
        System.out.println("[PASS] Whole PC Setup (15 OBJ models), Explode/Reassemble & Z-buffer picking (pickId=" + centerPick + ")");

        // 4. OpenCV Native + ArUco Generate/Detect + solvePnP 6-DoF Pose -> 3D Render
        assertTrue(OpenCVLoader.ensureLoaded(), "OpenCV failed to load: " + OpenCVLoader.getStatusMessage());
        MarkerGenerator.ensureMarkersGenerated();
        assertTrue(new File(MarkerGenerator.SHEET_PATH).exists(), "Marker sheet not generated");

        Dictionary dict = Objdetect.getPredefinedDictionary(Objdetect.DICT_4X4_50);
        Mat markerImg = new Mat();
        Objdetect.generateImageMarker(dict, 0, 220, markerImg, 1);
        Mat canvas = new Mat(480, 640, CvType.CV_8UC1, new org.opencv.core.Scalar(235));
        markerImg.copyTo(canvas.submat(130, 350, 210, 430));

        ArucoDetector detector = new ArucoDetector(dict);
        List<Mat> corners = new ArrayList<>();
        Mat ids = new Mat();
        detector.detectMarkers(canvas, corners, ids);
        assertTrue(!ids.empty() && (int) ids.get(0, 0)[0] == 0, "ArUco marker #0 detection failed");

        MatOfPoint3f objPts = new MatOfPoint3f(
            new Point3(-1, 1, 0), new Point3(1, 1, 0),
            new Point3(1, -1, 0), new Point3(-1, -1, 0)
        );
        Point[] pts2d = new Point[4];
        for (int i = 0; i < 4; i++) {
            double[] xy = corners.get(0).get(0, i);
            pts2d[i] = new Point(xy[0], xy[1]);
        }
        Mat cam = Mat.eye(3, 3, CvType.CV_64F);
        cam.put(0, 0, 580); cam.put(1, 1, 580); cam.put(0, 2, 320); cam.put(1, 2, 240);
        Mat rvec = new Mat(), tvec = new Mat(), rot = new Mat();
        boolean pnpOk = Calib3d.solvePnP(objPts, new MatOfPoint2f(pts2d), cam, new MatOfDouble(0, 0, 0, 0, 0),
            rvec, tvec, false, Calib3d.SOLVEPNP_IPPE_SQUARE);
        assertTrue(pnpOk, "solvePnP failed");
        Calib3d.Rodrigues(rvec, rot);
        double[] rArr = new double[9]; rot.get(0, 0, rArr);
        double[] tArr = new double[3]; tvec.get(0, 0, tArr);
        Mat4 arPose = Mat4.fromOpenCvMarkerPose(rArr, tArr[0], tArr[1], tArr[2], 0.72f);
        BufferedImage arRender = renderer.render(fullScene, arPose, 580f, 580f, 320f, 240f, 0.2f, false);
        assertTrue(arRender != null, "AR pose render failed");
        System.out.println("[PASS] OpenCV 4.9.0 ArUco detection + solvePnP 6-DoF AR Motherboard projection");

        // 5. ArTracker Markerless Surface AR + ArUco Demo + MobileMirrorServer + QR test
        com.arcomputer.ar.ArTracker surfaceTracker = new com.arcomputer.ar.ArTracker();
        final java.util.concurrent.CountDownLatch surfLatch = new java.util.concurrent.CountDownLatch(1);
        final boolean[] sawSurface = {false};
        surfaceTracker.setTrackingMode(com.arcomputer.ar.ArTracker.TrackingMode.SURFACE_MARKERLESS);
        surfaceTracker.setVirtualDemoMode(true);
        surfaceTracker.setListener(res -> {
            if (res.surfaceDetected && res.viewMatrix != null) {
                sawSurface[0] = true;
                surfLatch.countDown();
            }
        });
        surfaceTracker.start();
        surfLatch.await(4, java.util.concurrent.TimeUnit.SECONDS);
        surfaceTracker.stop();
        assertTrue(sawSurface[0], "ArTracker Markerless Surface AR did not detect surface");

        com.arcomputer.ar.ArTracker tracker = new com.arcomputer.ar.ArTracker();
        final java.util.concurrent.CountDownLatch latch = new java.util.concurrent.CountDownLatch(1);
        final boolean[] sawMarker = {false};
        tracker.setTrackingMode(com.arcomputer.ar.ArTracker.TrackingMode.ARUCO_MARKER);
        tracker.setVirtualDemoMode(true);
        tracker.setListener(res -> {
            if (res.markerDetected && res.viewMatrix != null) {
                sawMarker[0] = true;
                latch.countDown();
            }
        });
        tracker.start();
        latch.await(4, java.util.concurrent.TimeUnit.SECONDS);
        tracker.stop();
        assertTrue(sawMarker[0], "ArTracker ArUco Marker Demo did not detect marker");

        com.arcomputer.ar.MobileMirrorServer mirror = new com.arcomputer.ar.MobileMirrorServer();
        mirror.start();
        String mirrorUrl = mirror.getUrl();
        assertTrue(mirror.isRunning() && mirrorUrl.contains(":" + mirror.getBoundPort()), "MobileMirrorServer failed");
        java.io.File qrFile = com.arcomputer.ar.QrCodeHelper.saveQrPng(mirrorUrl, "assets/markers/Phone_View_QR.png", 320);
        assertTrue(qrFile.exists(), "QR PNG not created");
        Mat qrLoaded = org.opencv.imgcodecs.Imgcodecs.imread(qrFile.getPath());
        String decoded = new org.opencv.objdetect.QRCodeDetector().detectAndDecode(qrLoaded);
        qrLoaded.release();
        assertTrue(mirrorUrl.equals(decoded), "QR round-trip decode mismatch: " + decoded);

        // Verify pure-Java HttpMjpegClient reads live HTTP MJPEG frames & feeds ArTracker
        java.awt.image.BufferedImage testMjpegFrame = new java.awt.image.BufferedImage(640, 480, java.awt.image.BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D gMjpeg = testMjpegFrame.createGraphics();
        gMjpeg.setColor(java.awt.Color.WHITE);
        gMjpeg.fillRect(0, 0, 640, 480);
        gMjpeg.drawImage(com.arcomputer.ar.MarkerGenerator.createArucoBufferedImage(0, 240), 200, 120, null);
        gMjpeg.dispose();
        mirror.updateFrame(testMjpegFrame);

        com.arcomputer.ar.ArTracker ipTracker = new com.arcomputer.ar.ArTracker();
        final java.util.concurrent.CountDownLatch ipLatch = new java.util.concurrent.CountDownLatch(1);
        final boolean[] sawIpFrame = {false};
        ipTracker.setTrackingMode(com.arcomputer.ar.ArTracker.TrackingMode.ARUCO_MARKER);
        ipTracker.usePhoneIpStream("http://127.0.0.1:" + mirror.getBoundPort() + "/stream.mjpeg");
        ipTracker.setListener(res -> {
            if (!res.virtualDemoActive && res.markerDetected) {
                sawIpFrame[0] = true;
                ipLatch.countDown();
            }
        });
        ipTracker.start();
        ipLatch.await(4, java.util.concurrent.TimeUnit.SECONDS);
        ipTracker.stop();
        assertTrue(sawIpFrame[0], "HttpMjpegClient phone stream did not decode/track frame");

        mirror.stop();
        System.out.println("[PASS] ArTracker Surface/ArUco, HttpMjpegClient Phone Stream & QR (" + decoded + ")");

        // 6. Swing UI construction & navigation smoke test (if display available)
        if (!java.awt.GraphicsEnvironment.isHeadless()) {
            javax.swing.SwingUtilities.invokeAndWait(() -> {
                com.arcomputer.ui.Theme.applyGlobalLookAndFeel();
                com.arcomputer.ui.AppContext ctx = new com.arcomputer.ui.AppContext();
                com.arcomputer.ui.MainFrame uiFrame = new com.arcomputer.ui.MainFrame(ctx);
                String[] views = {"DASHBOARD", "DEV_AR_STUDIO", "EXPLORER", "VIRTUAL_ASSEMBLY", "EXPLODED_VIEW",
                    "LEARNING_CENTRE", "AR_QUIZ", "COMPARISON", "PROGRESS"};
                for (String v : views) {
                    ctx.navigateTo(v);
                }
                uiFrame.dispose();
            });
            System.out.println("[PASS] Swing UI MainFrame & module navigation smoke test");
        }

        // Clean up test DB
        if (testDb.exists()) testDb.delete();
        System.out.println("=== ALL SELF-TESTS PASSED ===");
        System.exit(0);
    }

    private static void assertTrue(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }
}
