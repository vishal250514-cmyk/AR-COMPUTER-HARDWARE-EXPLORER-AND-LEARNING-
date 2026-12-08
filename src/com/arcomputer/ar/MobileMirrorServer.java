package com.arcomputer.ar;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.nio.charset.StandardCharsets;
import java.util.Enumeration;
import java.util.concurrent.Executors;

/**
 * Lightweight pure-Java HTTP MJPEG streamer so the user can view the live AR Experience
 * on their phone browser over the same Wi-Fi / hotspot.
 */
public class MobileMirrorServer {

    private static final int DEFAULT_PORT = 8090;
    private HttpServer server;
    private int boundPort = DEFAULT_PORT;
    private volatile byte[] latestJpeg;
    private volatile boolean running = false;

    public synchronized void start() throws IOException {
        if (running) return;
        IOException lastErr = null;
        for (int p = DEFAULT_PORT; p <= DEFAULT_PORT + 10; p++) {
            try {
                server = HttpServer.create(new InetSocketAddress("0.0.0.0", p), 0);
                boundPort = p;
                break;
            } catch (IOException ex) {
                lastErr = ex;
            }
        }
        if (server == null) {
            server = HttpServer.create(new InetSocketAddress("0.0.0.0", 0), 0);
            boundPort = server.getAddress().getPort();
        }
        server.createContext("/", this::handleIndex);
        server.createContext("/stream.mjpeg", this::handleStream);
        server.createContext("/marker", this::handleMarkerPage);
        server.createContext("/marker.png", this::handleMarkerPng);
        server.setExecutor(Executors.newCachedThreadPool());
        server.start();
        running = true;
    }

    public synchronized void stop() {
        running = false;
        if (server != null) {
            server.stop(0);
            server = null;
        }
    }

    public boolean isRunning() {
        return running;
    }

    public void updateFrame(BufferedImage img) {
        if (!running || img == null) return;
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream(64 * 1024)) {
            ImageIO.write(img, "jpg", baos);
            latestJpeg = baos.toByteArray();
        } catch (IOException ignored) {
        }
    }

    public String getUrl() {
        return "http://" + getLanIp() + ":" + boundPort + "/";
    }

    public int getBoundPort() {
        return boundPort;
    }

    private void handleIndex(HttpExchange ex) throws IOException {
        String html = """
            <!doctype html>
            <html>
            <head>
              <meta name="viewport" content="width=device-width,initial-scale=1">
              <title>AR Computer Explorer - Phone View</title>
              <style>
                body{margin:0;background:#050912;color:#ecf4ff;font-family:system-ui,sans-serif;text-align:center}
                header{padding:10px 14px;background:#0a1224;border-bottom:1px solid #00e5ff66;color:#00e5ff;font-weight:700;display:flex;justify-content:space-between;align-items:center}
                a.btn{color:#050912;background:#00e5ff;padding:6px 12px;border-radius:8px;text-decoration:none;font-size:13px;font-weight:700}
                img{max-width:96%%;max-height:82vh;margin-top:10px;border:1px solid #00e5ff55;border-radius:10px}
              </style>
            </head>
            <body>
              <header>
                <span>AR COMPUTER EXPLORER • LIVE</span>
                <a class="btn" href="/marker">AR Marker #0</a>
              </header>
              <img src="/stream.mjpeg" alt="Live AR Stream"/>
            </body>
            </html>
            """;
        byte[] bytes = html.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
        ex.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    private void handleStream(HttpExchange ex) throws IOException {
        ex.getResponseHeaders().set("Content-Type", "multipart/x-mixed-replace; boundary=frame");
        ex.sendResponseHeaders(200, 0);
        try (OutputStream os = ex.getResponseBody()) {
            while (running) {
                byte[] jpg = latestJpeg;
                if (jpg != null) {
                    String hdr = "--frame\r\nContent-Type: image/jpeg\r\nContent-Length: " + jpg.length + "\r\n\r\n";
                    os.write(hdr.getBytes(StandardCharsets.US_ASCII));
                    os.write(jpg);
                    os.write("\r\n".getBytes(StandardCharsets.US_ASCII));
                    os.flush();
                }
                Thread.sleep(66);
            }
        } catch (Exception ignored) {
        }
    }

    private void handleMarkerPage(HttpExchange ex) throws IOException {
        String html = """
            <!doctype html>
            <html>
            <head>
              <meta name="viewport" content="width=device-width,initial-scale=1">
              <title>AR Marker #0 — Motherboard Base</title>
              <style>
                body{margin:0;background:#ffffff;color:#0a1224;font-family:system-ui,sans-serif;text-align:center;padding:18px}
                img{width:min(88vw,420px);border:2px solid #0a1224;border-radius:8px;margin-top:12px}
                a{display:inline-block;margin-top:16px;padding:10px 16px;background:#0a1224;color:#00e5ff;border-radius:8px;text-decoration:none;font-weight:700}
              </style>
            </head>
            <body>
              <h2>AR MARKER #0 — MOTHERBOARD BASE</h2>
              <p>Hold this screen in front of the AR camera to spawn the 3D Motherboard.</p>
              <img src="/marker.png" alt="ArUco Marker 0"/><br/>
              <a href="/">← Back to Live AR Stream</a>
            </body>
            </html>
            """;
        byte[] bytes = html.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
        ex.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    private void handleMarkerPng(HttpExchange ex) throws IOException {
        MarkerGenerator.ensureMarkersGenerated();
        BufferedImage m0 = MarkerGenerator.createArucoBufferedImage(0, 480);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(m0, "png", baos);
        byte[] bytes = baos.toByteArray();
        ex.getResponseHeaders().set("Content-Type", "image/png");
        ex.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    public static String getLanIp() {
        try {
            Enumeration<NetworkInterface> ifaces = NetworkInterface.getNetworkInterfaces();
            while (ifaces.hasMoreElements()) {
                NetworkInterface ni = ifaces.nextElement();
                if (!ni.isUp() || ni.isLoopback() || ni.isVirtual()) continue;
                Enumeration<InetAddress> addrs = ni.getInetAddresses();
                while (addrs.hasMoreElements()) {
                    InetAddress addr = addrs.nextElement();
                    if (addr instanceof Inet4Address && !addr.isLoopbackAddress()) {
                        return addr.getHostAddress();
                    }
                }
            }
            return InetAddress.getLocalHost().getHostAddress();
        } catch (Exception e) {
            return "127.0.0.1";
        }
    }
}
