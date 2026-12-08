package com.arcomputer.ar;

import org.opencv.core.Mat;
import org.opencv.core.MatOfByte;
import org.opencv.imgcodecs.Imgcodecs;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;

/**
 * Pure-Java HTTP MJPEG & JPEG snapshot stream reader for Phone IP Cameras
 * (IP Webcam, DroidCam, Iriun, ESP32-CAM) without requiring OpenCV FFmpeg DLLs.
 */
public class HttpMjpegClient {

    private HttpURLConnection connection;
    private BufferedInputStream inputStream;
    private String activeUrl;
    private boolean snapshotMode = false;
    private volatile boolean closed = false;

    public String getActiveUrl() {
        return activeUrl;
    }

    public boolean isSnapshotMode() {
        return snapshotMode;
    }

    /**
     * Tries common phone camera stream endpoints derived from the user's input URL.
     */
    public boolean connect(String rawInput) {
        close();
        closed = false;
        List<String> candidates = buildCandidateUrls(rawInput);
        for (String url : candidates) {
            if (closed) return false;
            try {
                if (url.endsWith("/shot.jpg")) {
                    Mat test = fetchSingleJpeg(url);
                    if (test != null && !test.empty()) {
                        test.release();
                        this.activeUrl = url;
                        this.snapshotMode = true;
                        return true;
                    }
                } else {
                    HttpURLConnection conn = openConnection(url, 3500, 4500);
                    int code = conn.getResponseCode();
                    String ct = conn.getContentType();
                    if (code >= 200 && code < 300) {
                        if (ct != null && ct.toLowerCase().contains("image/jpeg")) {
                            conn.disconnect();
                            this.activeUrl = url;
                            this.snapshotMode = true;
                            return true;
                        }
                        this.connection = conn;
                        this.inputStream = new BufferedInputStream(conn.getInputStream(), 65536);
                        this.activeUrl = url;
                        this.snapshotMode = false;
                        return true;
                    }
                    conn.disconnect();
                }
            } catch (Exception ignored) {
            }
        }
        return false;
    }

    public boolean readFrame(Mat outMat) {
        if (closed || activeUrl == null) return false;
        if (snapshotMode) {
            Mat m = fetchSingleJpeg(activeUrl);
            if (m != null && !m.empty()) {
                m.copyTo(outMat);
                m.release();
                return true;
            }
            return false;
        }
        if (inputStream == null) return false;

        try {
            byte[] jpeg = readNextJpegFromStream(inputStream);
            if (jpeg == null || jpeg.length < 128) return false;
            MatOfByte mob = new MatOfByte(jpeg);
            Mat decoded = Imgcodecs.imdecode(mob, Imgcodecs.IMREAD_COLOR);
            mob.release();
            if (decoded != null && !decoded.empty()) {
                decoded.copyTo(outMat);
                decoded.release();
                return true;
            }
            if (decoded != null) decoded.release();
        } catch (IOException ignored) {
        }
        return false;
    }

    public synchronized void close() {
        closed = true;
        if (inputStream != null) {
            try { inputStream.close(); } catch (IOException ignored) {}
            inputStream = null;
        }
        if (connection != null) {
            connection.disconnect();
            connection = null;
        }
    }

    private Mat fetchSingleJpeg(String url) {
        HttpURLConnection conn = null;
        try {
            conn = openConnection(url, 2500, 2500);
            if (conn.getResponseCode() != 200) return null;
            try (InputStream is = conn.getInputStream()) {
                byte[] bytes = is.readAllBytes();
                if (bytes.length < 128) return null;
                MatOfByte mob = new MatOfByte(bytes);
                Mat m = Imgcodecs.imdecode(mob, Imgcodecs.IMREAD_COLOR);
                mob.release();
                return m;
            }
        } catch (Exception e) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static HttpURLConnection openConnection(String url, int connectMs, int readMs) throws IOException {
        HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
        conn.setConnectTimeout(connectMs);
        conn.setReadTimeout(readMs);
        conn.setRequestProperty("User-Agent", "ARComputerExplorer/1.0");
        conn.connect();
        return conn;
    }

    /**
     * Scans an MJPEG byte stream for JPEG Start-of-Image (0xFF 0xD8) and End-of-Image (0xFF 0xD9).
     */
    private byte[] readNextJpegFromStream(BufferedInputStream in) throws IOException {
        ByteArrayOutputStream buf = new ByteArrayOutputStream(65536);
        int prev = -1;
        int cur;
        boolean foundStart = false;

        // Limit header scan to 128 KB so non-MJPEG streams fail fast
        int guard = 0;
        while ((cur = in.read()) != -1) {
            if (!foundStart) {
                if (prev == 0xFF && cur == 0xD8) {
                    foundStart = true;
                    buf.write(0xFF);
                    buf.write(0xD8);
                } else if (++guard > 131072) {
                    return null;
                }
            } else {
                buf.write(cur);
                if (prev == 0xFF && cur == 0xD9) {
                    return buf.toByteArray();
                }
                if (buf.size() > 4 * 1024 * 1024) {
                    return null;
                }
            }
            prev = cur;
        }
        return null;
    }

    public static List<String> buildCandidateUrls(String raw) {
        List<String> list = new ArrayList<>();
        if (raw == null || raw.isBlank()) return list;
        String s = raw.trim();
        if (!s.startsWith("http://") && !s.startsWith("https://")) {
            s = "http://" + s;
        }
        if (s.endsWith("/")) {
            s = s.substring(0, s.length() - 1);
        }
        list.add(s);

        // If user entered bare host:port like http://192.168.43.1:8080, append common phone stream paths
        int schemeIdx = s.indexOf("://");
        int pathIdx = s.indexOf('/', schemeIdx + 3);
        if (pathIdx < 0) {
            list.add(s + "/video");       // IP Webcam & DroidCam
            list.add(s + "/mjpegfeed");   // DroidCam alt
            list.add(s + "/shot.jpg");    // IP Webcam JPEG fallback
            list.add(s + "/stream.mjpeg");// Mirror test
        } else if (s.endsWith("/video")) {
            String base = s.substring(0, s.length() - "/video".length());
            list.add(base + "/mjpegfeed");
            list.add(base + "/shot.jpg");
        }
        return list;
    }
}
