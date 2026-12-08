package com.arcomputer.ar;

/**
 * Loads the OpenCV native library bundled inside org.openpnp:opencv.
 */
public final class OpenCVLoader {
    private static boolean initialized = false;
    private static boolean available = false;
    private static String statusMessage = "Not initialized";

    private OpenCVLoader() {
    }

    public static synchronized boolean ensureLoaded() {
        if (initialized) {
            return available;
        }
        initialized = true;
        try {
            nu.pattern.OpenCV.loadLocally();
            available = true;
            statusMessage = "OpenCV " + org.opencv.core.Core.VERSION + " loaded successfully";
        } catch (Throwable t) {
            available = false;
            statusMessage = "OpenCV load failed: " + t.getMessage();
        }
        return available;
    }

    public static boolean isAvailable() {
        ensureLoaded();
        return available;
    }

    public static String getStatusMessage() {
        ensureLoaded();
        return statusMessage;
    }
}
