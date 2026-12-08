package com.arcomputer.ui;

/**
 * Non-blocking layman audio narrator using Windows built-in SAPI speech synthesis.
 */
public final class SpeechHelper {

    private static Process currentSpeech;

    private SpeechHelper() {
    }

    public static synchronized void speakAsync(String text) {
        stop();
        if (text == null || text.isBlank()) return;
        String clean = text.replace("\"", " ").replace("'", " ").replace("\r", " ").replace("\n", ". ");
        if (clean.length() > 700) {
            clean = clean.substring(0, 700);
        }
        final String script = "Add-Type -AssemblyName System.Speech; "
            + "$s = New-Object System.Speech.Synthesis.SpeechSynthesizer; "
            + "$s.Rate = 0; $s.Speak('" + clean + "')";
        Thread t = new Thread(() -> {
            try {
                ProcessBuilder pb = new ProcessBuilder("powershell", "-NoProfile", "-WindowStyle", "Hidden", "-Command", script);
                synchronized (SpeechHelper.class) {
                    currentSpeech = pb.start();
                }
            } catch (Exception ignored) {
            }
        }, "Audio-Guide-TTS");
        t.setDaemon(true);
        t.start();
    }

    public static synchronized void stop() {
        if (currentSpeech != null && currentSpeech.isAlive()) {
            currentSpeech.destroyForcibly();
        }
        currentSpeech = null;
    }
}
