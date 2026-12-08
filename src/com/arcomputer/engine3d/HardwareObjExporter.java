package com.arcomputer.engine3d;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * Generates realistic multi-part Wavefront .obj and .mtl 3D models (Blender-compatible)
 * for all 10 computer hardware components in assets/models/.
 */
public final class HardwareObjExporter {

    private static final String MODEL_DIR = "assets/models";

    private HardwareObjExporter() {
    }

    public static void ensureModelsExist() throws IOException {
        File dir = new File(MODEL_DIR);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        writeMaterials(new File(dir, "hardware.mtl"));

        File versionStamp = new File(dir, ".models_v3");
        String[] names = {
            "motherboard.obj", "cpu.obj", "ram.obj", "gpu.obj", "ssd.obj",
            "hdd.obj", "smps.obj", "cooling_fan.obj", "heatsink.obj", "cmos_battery.obj",
            "pc_case.obj", "case_glass.obj", "monitor.obj", "keyboard.obj", "mouse.obj"
        };
        boolean allPresent = versionStamp.exists();
        if (allPresent) {
            for (String n : names) {
                if (!new File(dir, n).exists()) {
                    allPresent = false;
                    break;
                }
            }
        }
        if (allPresent) return;

        exportMotherboard(new File(dir, "motherboard.obj"));
        exportCpu(new File(dir, "cpu.obj"));
        exportRam(new File(dir, "ram.obj"));
        exportGpu(new File(dir, "gpu.obj"));
        exportSsd(new File(dir, "ssd.obj"));
        exportHdd(new File(dir, "hdd.obj"));
        exportSmps(new File(dir, "smps.obj"));
        exportCoolingFan(new File(dir, "cooling_fan.obj"));
        exportHeatsink(new File(dir, "heatsink.obj"));
        exportCmosBattery(new File(dir, "cmos_battery.obj"));
        exportPcCase(new File(dir, "pc_case.obj"));
        exportCaseGlass(new File(dir, "case_glass.obj"));
        exportMonitor(new File(dir, "monitor.obj"));
        exportKeyboard(new File(dir, "keyboard.obj"));
        exportMouse(new File(dir, "mouse.obj"));
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(versionStamp, StandardCharsets.UTF_8))) {
            bw.write("v3-whole-pc-setup\n");
        }
    }

    private static void writeMaterials(File file) throws IOException {
        String mtl = """
            # AR Computer Explorer - Blender Compatible Material Library
            newmtl pcb_dark
            Kd 0.05 0.09 0.14
            Ks 0.25 0.28 0.35
            Ns 36
            d 1.0

            newmtl pcb_teal
            Kd 0.04 0.32 0.26
            Ks 0.30 0.45 0.40
            Ns 42
            d 1.0

            newmtl pcb_black
            Kd 0.07 0.08 0.10
            Ks 0.20 0.22 0.25
            Ns 28
            d 1.0

            newmtl aluminum
            Kd 0.68 0.73 0.78
            Ks 0.85 0.88 0.92
            Ns 96
            d 1.0

            newmtl dark_metal
            Kd 0.20 0.23 0.29
            Ks 0.70 0.75 0.82
            Ns 72
            d 1.0

            newmtl copper
            Kd 0.78 0.42 0.20
            Ks 0.88 0.62 0.42
            Ns 88
            d 1.0

            newmtl gold
            Kd 0.88 0.70 0.22
            Ks 0.92 0.84 0.45
            Ns 110
            d 1.0

            newmtl silver_chrome
            Kd 0.82 0.85 0.90
            Ks 0.95 0.95 0.98
            Ns 128
            d 1.0

            newmtl plastic_dark
            Kd 0.11 0.13 0.17
            Ks 0.28 0.30 0.34
            Ns 24
            d 1.0

            newmtl neon_cyan
            Kd 0.00 0.85 1.00
            Ks 0.90 0.98 1.00
            Ns 100
            Ke 0.55 0.90 1.00
            d 1.0

            newmtl neon_blue
            Kd 0.15 0.48 1.00
            Ks 0.80 0.90 1.00
            Ns 90
            Ke 0.30 0.55 0.95
            d 1.0

            newmtl accent_red
            Kd 0.88 0.18 0.22
            Ks 0.60 0.40 0.40
            Ns 45
            Ke 0.18 0.02 0.02
            d 1.0

            newmtl accent_orange
            Kd 0.95 0.55 0.10
            Ks 0.70 0.55 0.35
            Ns 55
            Ke 0.22 0.10 0.00
            d 1.0

            newmtl accent_green
            Kd 0.05 0.82 0.48
            Ks 0.65 0.85 0.70
            Ns 60
            Ke 0.10 0.40 0.25
            d 1.0

            newmtl tempered_glass
            Kd 0.15 0.55 0.75
            Ks 0.95 0.98 1.00
            Ns 128
            Ke 0.04 0.14 0.20
            d 0.32

            newmtl monitor_screen
            Kd 0.05 0.22 0.38
            Ks 0.80 0.90 1.00
            Ns 110
            Ke 0.10 0.35 0.55
            d 1.0
            """;
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(file, StandardCharsets.UTF_8))) {
            bw.write(mtl);
        }
    }

    private static class ObjBuilder {
        private final StringBuilder sb = new StringBuilder();
        private int vertexOffset = 1;
        private int normalOffset = 1;

        ObjBuilder(String name) {
            sb.append("# AR Computer Explorer 3D Hardware Model: ").append(name).append("\n");
            sb.append("mtllib hardware.mtl\n");
            sb.append("o ").append(name).append("\n");
        }

        void group(String grp) {
            sb.append("g ").append(grp).append("\n");
        }

        void mat(String matName) {
            sb.append("usemtl ").append(matName).append("\n");
        }

        void addBox(float cx, float cy, float cz, float sx, float sy, float sz) {
            float hx = sx * 0.5f, hy = sy * 0.5f, hz = sz * 0.5f;
            float[][] v = {
                {cx - hx, cy - hy, cz + hz}, {cx + hx, cy - hy, cz + hz},
                {cx + hx, cy + hy, cz + hz}, {cx - hx, cy + hy, cz + hz},
                {cx - hx, cy - hy, cz - hz}, {cx + hx, cy - hy, cz - hz},
                {cx + hx, cy + hy, cz - hz}, {cx - hx, cy + hy, cz - hz}
            };
            float[][] n = {
                {0, 0, 1}, {0, 0, -1}, {1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}
            };
            int[][] f = {
                {0, 1, 2, 3, 0}, // +Z
                {5, 4, 7, 6, 1}, // -Z
                {1, 5, 6, 2, 2}, // +X
                {4, 0, 3, 7, 3}, // -X
                {3, 2, 6, 7, 4}, // +Y
                {4, 5, 1, 0, 5}  // -Y
            };
            for (float[] pt : v) {
                sb.append(String.format(Locale.US, "v %.4f %.4f %.4f\n", pt[0], pt[1], pt[2]));
            }
            for (float[] nm : n) {
                sb.append(String.format(Locale.US, "vn %.4f %.4f %.4f\n", nm[0], nm[1], nm[2]));
            }
            for (int[] q : f) {
                int ni = normalOffset + q[4];
                sb.append(String.format(Locale.US, "f %d//%d %d//%d %d//%d %d//%d\n",
                    vertexOffset + q[0], ni, vertexOffset + q[1], ni,
                    vertexOffset + q[2], ni, vertexOffset + q[3], ni));
            }
            vertexOffset += 8;
            normalOffset += 6;
        }

        /**
         * Adds a cylinder aligned along Y axis.
         */
        void addCylinderY(float cx, float cy, float cz, float radius, float height, int segs) {
            float hy = height * 0.5f;
            int topCenter = vertexOffset++;
            sb.append(String.format(Locale.US, "v %.4f %.4f %.4f\n", cx, cy + hy, cz));
            int botCenter = vertexOffset++;
            sb.append(String.format(Locale.US, "v %.4f %.4f %.4f\n", cx, cy - hy, cz));

            int nTop = normalOffset++;
            sb.append("vn 0 1 0\n");
            int nBot = normalOffset++;
            sb.append("vn 0 -1 0\n");

            int[] topRing = new int[segs];
            int[] botRing = new int[segs];
            int[] sideNormals = new int[segs];

            for (int i = 0; i < segs; i++) {
                double a = (2 * Math.PI * i) / segs;
                float cos = (float) Math.cos(a), sin = (float) Math.sin(a);
                float px = cx + cos * radius, pz = cz + sin * radius;
                topRing[i] = vertexOffset++;
                sb.append(String.format(Locale.US, "v %.4f %.4f %.4f\n", px, cy + hy, pz));
                botRing[i] = vertexOffset++;
                sb.append(String.format(Locale.US, "v %.4f %.4f %.4f\n", px, cy - hy, pz));
                sideNormals[i] = normalOffset++;
                sb.append(String.format(Locale.US, "vn %.4f 0 %.4f\n", cos, sin));
            }

            for (int i = 0; i < segs; i++) {
                int j = (i + 1) % segs;
                sb.append(String.format(Locale.US, "f %d//%d %d//%d %d//%d\n",
                    topCenter, nTop, topRing[j], nTop, topRing[i], nTop));
                sb.append(String.format(Locale.US, "f %d//%d %d//%d %d//%d\n",
                    botCenter, nBot, botRing[i], nBot, botRing[j], nBot));
                sb.append(String.format(Locale.US, "f %d//%d %d//%d %d//%d %d//%d\n",
                    botRing[i], sideNormals[i], topRing[i], sideNormals[i],
                    topRing[j], sideNormals[j], botRing[j], sideNormals[j]));
            }
        }

        /**
         * Adds a twisted fan blade radiating from origin in XZ plane.
         */
        void addFanBlade(float cx, float cy, float cz, float innerR, float outerR, float angleRad, float width, float twistRad) {
            float cos = (float) Math.cos(angleRad), sin = (float) Math.sin(angleRad);
            float tx = -sin, tz = cos;
            float w2 = width * 0.5f;
            float dy = (float) Math.sin(twistRad) * w2;
            float dw = (float) Math.cos(twistRad) * w2;

            float[][] pts = {
                {cx + cos * innerR - tx * dw * 0.7f, cy - dy * 0.7f, cz + sin * innerR - tz * dw * 0.7f},
                {cx + cos * outerR - tx * dw,        cy - dy,        cz + sin * outerR - tz * dw},
                {cx + cos * outerR + tx * dw,        cy + dy,        cz + sin * outerR + tz * dw},
                {cx + cos * innerR + tx * dw * 0.7f, cy + dy * 0.7f, cz + sin * innerR + tz * dw * 0.7f}
            };
            float th = 0.012f;
            int base = vertexOffset;
            for (float[] p : pts) {
                sb.append(String.format(Locale.US, "v %.4f %.4f %.4f\n", p[0], p[1] + th, p[2]));
            }
            for (float[] p : pts) {
                sb.append(String.format(Locale.US, "v %.4f %.4f %.4f\n", p[0], p[1] - th, p[2]));
            }
            vertexOffset += 8;
            sb.append(String.format(Locale.US, "f %d %d %d %d\n", base, base + 1, base + 2, base + 3));
            sb.append(String.format(Locale.US, "f %d %d %d %d\n", base + 7, base + 6, base + 5, base + 4));
            sb.append(String.format(Locale.US, "f %d %d %d %d\n", base, base + 4, base + 5, base + 1));
            sb.append(String.format(Locale.US, "f %d %d %d %d\n", base + 2, base + 6, base + 7, base + 3));
            sb.append(String.format(Locale.US, "f %d %d %d %d\n", base + 1, base + 5, base + 6, base + 2));
            sb.append(String.format(Locale.US, "f %d %d %d %d\n", base + 3, base + 7, base + 4, base));
        }

        void writeTo(File file) throws IOException {
            try (BufferedWriter bw = new BufferedWriter(new FileWriter(file, StandardCharsets.UTF_8))) {
                bw.write(sb.toString());
            }
        }
    }

    private static void exportMotherboard(File file) throws IOException {
        ObjBuilder b = new ObjBuilder("Motherboard");
        // Main ATX 6-layer PCB
        b.mat("pcb_dark");
        b.addBox(0f, 0f, 0f, 2.90f, 0.08f, 3.50f);

        // Glowing cyan PCB circuit accents
        b.mat("neon_cyan");
        b.addBox(-1.42f, 0.042f, 0f, 0.03f, 0.01f, 3.30f);
        b.addBox(1.42f, 0.042f, 0f, 0.03f, 0.01f, 3.30f);
        b.addBox(0f, 0.042f, 1.72f, 2.80f, 0.01f, 0.03f);
        // Trace lines CPU -> RAM & CPU -> PCIe
        b.addBox(0.28f, 0.043f, -0.58f, 0.42f, 0.008f, 0.02f);
        b.addBox(-0.18f, 0.043f, 0.00f, 0.02f, 0.008f, 0.90f);

        // Corner gold mounting standoffs
        b.mat("gold");
        float[][] standoffs = {{-1.32f, -1.62f}, {1.32f, -1.62f}, {-1.32f, 1.62f}, {1.32f, 1.62f}, {0f, -1.62f}, {0f, 1.62f}};
        for (float[] s : standoffs) {
            b.addCylinderY(s[0], 0.045f, s[1], 0.045f, 0.02f, 10);
        }

        // Rear I/O Armor & Ports (Top-left)
        b.mat("dark_metal");
        b.addBox(-1.18f, 0.18f, -1.25f, 0.48f, 0.28f, 0.92f);
        b.mat("silver_chrome");
        b.addBox(-1.43f, 0.16f, -1.50f, 0.06f, 0.16f, 0.26f); // USB stack
        b.addBox(-1.43f, 0.16f, -1.15f, 0.06f, 0.16f, 0.22f); // Ethernet/HDMI
        b.mat("accent_red");
        b.addBox(-1.43f, 0.14f, -0.88f, 0.06f, 0.12f, 0.14f); // Audio jacks

        // VRM Heatsinks (Top & Left around CPU socket)
        b.mat("aluminum");
        b.addBox(-0.12f, 0.16f, -1.32f, 1.10f, 0.24f, 0.28f);
        b.addBox(-0.92f, 0.16f, -0.58f, 0.26f, 0.24f, 0.95f);
        b.mat("neon_blue");
        b.addBox(-0.12f, 0.285f, -1.32f, 0.90f, 0.015f, 0.06f);

        // VRM Chokes & Solid Capacitors
        b.mat("dark_metal");
        for (int i = 0; i < 6; i++) {
            b.addBox(-0.62f + i * 0.18f, 0.09f, -1.05f, 0.10f, 0.10f, 0.10f);
        }
        b.mat("silver_chrome");
        for (int i = 0; i < 6; i++) {
            b.addCylinderY(-0.66f, 0.09f, -0.92f + i * 0.15f, 0.036f, 0.10f, 10);
        }

        // LGA CPU Socket base frame at (-0.10, 0.04, -0.58)
        b.mat("plastic_dark");
        b.addBox(-0.10f, 0.06f, -0.58f, 0.62f, 0.045f, 0.62f);
        b.mat("silver_chrome");
        b.addBox(-0.10f, 0.075f, -0.58f, 0.56f, 0.025f, 0.56f);
        b.mat("gold");
        b.addBox(-0.10f, 0.088f, -0.58f, 0.44f, 0.01f, 0.44f);

        // 4x DDR5 RAM DIMM Slots at x = 0.56..0.96
        for (int i = 0; i < 4; i++) {
            float rx = 0.56f + i * 0.13f;
            b.mat(i % 2 == 0 ? "plastic_dark" : "dark_metal");
            b.addBox(rx, 0.08f, -0.58f, 0.065f, 0.085f, 1.18f);
            b.mat("silver_chrome");
            b.addBox(rx, 0.09f, -1.19f, 0.07f, 0.08f, 0.05f);
            b.addBox(rx, 0.09f, 0.03f, 0.07f, 0.08f, 0.05f);
        }

        // M.2 NVMe Socket Stand-offs at (-0.10, 0.06, 0.18)
        b.mat("plastic_dark");
        b.addBox(-0.55f, 0.06f, 0.18f, 0.10f, 0.05f, 0.24f);
        b.mat("gold");
        b.addCylinderY(0.32f, 0.06f, 0.18f, 0.03f, 0.05f, 8);

        // Reinforced PCIe x16 Slots (Primary & Secondary)
        b.mat("silver_chrome");
        b.addBox(-0.25f, 0.085f, 0.55f, 1.25f, 0.09f, 0.11f);
        b.mat("plastic_dark");
        b.addBox(-0.25f, 0.085f, 1.05f, 1.25f, 0.085f, 0.10f);
        b.addBox(-0.48f, 0.08f, 0.80f, 0.48f, 0.07f, 0.08f); // PCIe x1

        // PCH Chipset Diamond Heatsink at (0.85, 0.10, 1.10)
        b.mat("dark_metal");
        b.addBox(0.85f, 0.11f, 1.10f, 0.72f, 0.14f, 0.72f);
        b.mat("neon_cyan");
        b.addBox(0.85f, 0.185f, 1.10f, 0.42f, 0.015f, 0.42f);

        // 24-pin ATX Power & 8-pin EPS Headers + SATA ports
        b.mat("plastic_dark");
        b.addBox(1.28f, 0.10f, -0.35f, 0.16f, 0.13f, 0.56f);
        b.addBox(-0.92f, 0.10f, -1.56f, 0.26f, 0.12f, 0.16f);
        b.mat("accent_orange");
        b.addBox(1.28f, 0.09f, 0.88f, 0.16f, 0.11f, 0.48f);

        // CMOS Battery Socket Base at (0.42, 0.06, 0.92)
        b.mat("plastic_dark");
        b.addCylinderY(0.42f, 0.065f, 0.92f, 0.16f, 0.05f, 18);

        b.writeTo(file);
    }

    private static void exportCpu(File file) throws IOException {
        ObjBuilder b = new ObjBuilder("CPU_Processor");
        // Substrate multilayer PCB
        b.mat("pcb_teal");
        b.addBox(0f, 0f, 0f, 0.50f, 0.035f, 0.50f);
        // Gold bottom pad frame
        b.mat("gold");
        b.addBox(0f, -0.02f, 0f, 0.46f, 0.012f, 0.46f);
        // Pin-1 alignment triangle marker
        b.addBox(-0.20f, 0.022f, -0.20f, 0.05f, 0.01f, 0.05f);
        // Nickel-plated Integrated Heat Spreader (IHS)
        b.mat("silver_chrome");
        b.addBox(0f, 0.035f, 0f, 0.42f, 0.045f, 0.42f);
        b.addBox(0f, 0.065f, 0f, 0.36f, 0.025f, 0.36f);
        // Core laser-etched emblem
        b.mat("neon_cyan");
        b.addBox(0f, 0.080f, 0f, 0.14f, 0.008f, 0.14f);
        b.writeTo(file);
    }

    private static void exportRam(File file) throws IOException {
        ObjBuilder b = new ObjBuilder("RAM_DDR5_Kit");
        for (int s = 0; s < 2; s++) {
            float xOff = (s == 0) ? -0.11f : 0.11f;
            b.mat("pcb_black");
            b.addBox(xOff, 0f, 0f, 0.028f, 0.32f, 1.14f);
            b.mat("gold");
            b.addBox(xOff, -0.17f, -0.30f, 0.030f, 0.04f, 0.50f);
            b.addBox(xOff, -0.17f, 0.30f, 0.030f, 0.04f, 0.50f);
            b.mat("dark_metal");
            b.addBox(xOff, 0.02f, 0f, 0.056f, 0.28f, 1.16f);
            b.mat("aluminum");
            for (int f = -2; f <= 2; f++) {
                b.addBox(xOff, 0.17f, f * 0.21f, 0.058f, 0.035f, 0.15f);
            }
            // Multi-zone vibrant RGB lightbar
            b.mat(s == 0 ? "neon_cyan" : "accent_green");
            b.addBox(xOff, 0.195f, -0.28f, 0.044f, 0.038f, 0.52f);
            b.mat("neon_blue");
            b.addBox(xOff, 0.195f, 0.28f, 0.044f, 0.038f, 0.52f);
        }
        b.writeTo(file);
    }

    private static void exportGpu(File file) throws IOException {
        ObjBuilder b = new ObjBuilder("GPU_Graphics_Card");
        // Perforated metallic backplate underneath PCB
        b.mat("dark_metal");
        b.addBox(0f, 0.015f, 0f, 1.98f, 0.018f, 0.74f);
        // Main GPU PCB
        b.mat("pcb_black");
        b.addBox(0f, 0.045f, 0f, 1.95f, 0.032f, 0.72f);
        // Gold PCIe x16 edge fingers + 8-pin power connector
        b.mat("gold");
        b.addBox(-0.20f, -0.02f, 0f, 1.05f, 0.06f, 0.04f);
        b.mat("plastic_dark");
        b.addBox(0.76f, 0.14f, 0.36f, 0.18f, 0.10f, 0.08f);

        // Aluminum fin block + 3 Copper heatpipes
        b.mat("aluminum");
        for (int i = 0; i < 16; i++) {
            b.addBox(-0.82f + i * 0.11f, 0.15f, 0.02f, 0.04f, 0.17f, 0.62f);
        }
        b.mat("copper");
        b.addBox(0f, 0.22f, 0.34f, 1.78f, 0.032f, 0.032f);
        b.addBox(0f, 0.16f, 0.34f, 1.78f, 0.032f, 0.032f);

        // Futuristic GPU Shroud frame rails around two circular fan wells (no overlapping solid roof over blades!)
        b.mat("dark_metal");
        b.addBox(0f, 0.255f, -0.33f, 2.02f, 0.065f, 0.10f); // Back rail
        b.addBox(0f, 0.255f, 0.33f, 2.02f, 0.065f, 0.10f);  // Front rail
        b.addBox(-0.94f, 0.255f, 0f, 0.14f, 0.065f, 0.66f); // Left end cap
        b.addBox(0.94f, 0.255f, 0f, 0.14f, 0.065f, 0.66f);  // Right end cap
        b.addBox(0f, 0.255f, 0f, 0.18f, 0.065f, 0.56f);     // Center bridge between the two fans
        // Silver accent trim & I/O bracket
        b.mat("silver_chrome");
        b.addBox(0f, 0.292f, -0.33f, 1.80f, 0.014f, 0.03f);
        b.addBox(0f, 0.292f, 0.33f, 1.80f, 0.014f, 0.03f);
        b.addBox(-0.99f, 0.15f, 0f, 0.05f, 0.25f, 0.78f);
        b.mat("gold");
        b.addBox(-1.03f, 0.16f, -0.18f, 0.04f, 0.065f, 0.13f); // HDMI
        b.addBox(-1.03f, 0.16f, 0.12f, 0.04f, 0.065f, 0.13f);  // DisplayPort

        // Glowing RTX-style cyan light strip
        b.mat("neon_cyan");
        b.addBox(0.10f, 0.26f, 0.388f, 1.25f, 0.028f, 0.018f);

        // Dual independently spinning axial cooling fans (each tagged with its own group so it rotates around its own hub!)
        for (int f = 0; f < 2; f++) {
            float fx = (f == 0) ? -0.46f : 0.46f;
            b.group(f == 0 ? "fan_blades_left" : "fan_blades_right");
            b.mat("plastic_dark");
            b.addCylinderY(fx, 0.265f, 0f, 0.095f, 0.045f, 16);
            b.mat("aluminum");
            for (int bl = 0; bl < 9; bl++) {
                float ang = (float) (bl * (2 * Math.PI / 9.0));
                b.addFanBlade(fx, 0.265f, 0f, 0.085f, 0.295f, ang, 0.085f, 0.40f);
            }
            b.mat("neon_cyan");
            b.addCylinderY(fx, 0.290f, 0f, 0.042f, 0.012f, 14);
        }
        b.writeTo(file);
    }

    private static void exportSsd(File file) throws IOException {
        ObjBuilder b = new ObjBuilder("SSD_NVMe_M2");
        // M.2 2280 PCB
        b.mat("pcb_black");
        b.addBox(0f, 0f, 0f, 0.88f, 0.025f, 0.26f);
        // Gold M-key edge connector
        b.mat("gold");
        b.addBox(-0.45f, 0f, 0f, 0.06f, 0.027f, 0.22f);
        // Controller IC & DRAM & NAND Flash chips
        b.mat("silver_chrome");
        b.addBox(-0.26f, 0.024f, 0f, 0.16f, 0.025f, 0.16f);
        b.mat("plastic_dark");
        b.addBox(0.02f, 0.024f, 0f, 0.22f, 0.024f, 0.20f);
        b.addBox(0.28f, 0.024f, 0f, 0.22f, 0.024f, 0.20f);
        // Copper-graphene thermal spreader strip
        b.mat("copper");
        b.addBox(0.06f, 0.039f, 0f, 0.72f, 0.01f, 0.22f);
        b.mat("neon_cyan");
        b.addBox(0.06f, 0.046f, 0f, 0.42f, 0.005f, 0.04f);
        b.writeTo(file);
    }

    private static void exportHdd(File file) throws IOException {
        ObjBuilder b = new ObjBuilder("HDD_3_5_Inch");
        // Cast dark-metal drive chassis
        b.mat("dark_metal");
        b.addBox(0f, 0f, 0f, 1.00f, 0.26f, 1.42f);
        // Brushed aluminum top plate
        b.mat("aluminum");
        b.addBox(0f, 0.135f, 0f, 0.94f, 0.025f, 1.34f);
        // Platter spindle & circular housing detail
        b.mat("silver_chrome");
        b.addCylinderY(0f, 0.155f, -0.15f, 0.36f, 0.025f, 24);
        b.mat("gold");
        b.addCylinderY(0f, 0.172f, -0.15f, 0.09f, 0.02f, 16);
        // Actuator arm & voice coil corner
        b.mat("accent_orange");
        b.addBox(0.22f, 0.165f, 0.34f, 0.24f, 0.02f, 0.24f);
        // SATA data & power L-connectors
        b.mat("plastic_dark");
        b.addBox(-0.18f, -0.02f, 0.72f, 0.22f, 0.08f, 0.08f);
        b.addBox(0.18f, -0.02f, 0.72f, 0.32f, 0.08f, 0.08f);
        b.writeTo(file);
    }

    private static void exportSmps(File file) throws IOException {
        ObjBuilder b = new ObjBuilder("SMPS_Power_Supply");
        // Matte black ATX PSU enclosure
        b.mat("dark_metal");
        b.addBox(0f, 0f, 0f, 1.35f, 0.80f, 1.25f);
        // Top intake circular fan & grille
        b.group("fan_blades");
        b.mat("plastic_dark");
        b.addCylinderY(0f, 0.38f, 0f, 0.13f, 0.05f, 14);
        for (int bl = 0; bl < 7; bl++) {
            b.addFanBlade(0f, 0.38f, 0f, 0.11f, 0.44f, (float) (bl * (2 * Math.PI / 7.0)), 0.14f, 0.35f);
        }
        b.group("psu_chassis");
        b.mat("silver_chrome");
        b.addBox(0f, 0.415f, -0.46f, 0.95f, 0.02f, 0.03f);
        b.addBox(0f, 0.415f, 0.46f, 0.95f, 0.02f, 0.03f);
        b.addBox(-0.46f, 0.415f, 0f, 0.03f, 0.02f, 0.95f);
        b.addBox(0.46f, 0.415f, 0f, 0.03f, 0.02f, 0.95f);
        // Rear AC IEC inlet & illuminated red switch
        b.mat("plastic_dark");
        b.addBox(-0.69f, -0.10f, -0.22f, 0.05f, 0.22f, 0.30f);
        b.mat("accent_red");
        b.addBox(-0.69f, -0.10f, 0.18f, 0.06f, 0.18f, 0.12f);
        // Modular DC output ports & braided 24-pin loom
        b.mat("neon_cyan");
        b.addBox(0.68f, 0.16f, -0.32f, 0.05f, 0.16f, 0.34f);
        b.mat("accent_orange");
        b.addBox(0.68f, -0.14f, 0.18f, 0.05f, 0.18f, 0.36f);
        b.mat("plastic_dark");
        b.addCylinderY(0.85f, -0.10f, -0.15f, 0.07f, 0.35f, 10);
        b.writeTo(file);
    }

    private static void exportCoolingFan(File file) throws IOException {
        ObjBuilder b = new ObjBuilder("CPU_Cooling_Fan");
        // Square 120mm outer frame rails
        b.mat("plastic_dark");
        b.addBox(-0.37f, 0f, 0f, 0.08f, 0.18f, 0.82f);
        b.addBox(0.37f, 0f, 0f, 0.08f, 0.18f, 0.82f);
        b.addBox(0f, 0f, -0.37f, 0.82f, 0.18f, 0.08f);
        b.addBox(0f, 0f, 0.37f, 0.82f, 0.18f, 0.08f);
        // Corner anti-vibration cyan pads
        b.mat("neon_cyan");
        float[][] corners = {{-0.37f, -0.37f}, {0.37f, -0.37f}, {-0.37f, 0.37f}, {0.37f, 0.37f}};
        for (float[] c : corners) {
            b.addBox(c[0], 0f, c[1], 0.10f, 0.20f, 0.10f);
        }
        // Spinning rotor hub + 7 curved blades
        b.group("fan_blades");
        b.mat("dark_metal");
        b.addCylinderY(0f, 0f, 0f, 0.11f, 0.14f, 16);
        b.mat("neon_blue");
        b.addCylinderY(0f, 0.075f, 0f, 0.055f, 0.02f, 14);
        b.mat("aluminum");
        for (int i = 0; i < 7; i++) {
            float ang = (float) (i * (2 * Math.PI / 7.0));
            b.addFanBlade(0f, 0f, 0f, 0.10f, 0.33f, ang, 0.11f, 0.42f);
        }
        b.writeTo(file);
    }

    private static void exportHeatsink(File file) throws IOException {
        ObjBuilder b = new ObjBuilder("CPU_Tower_Heatsink");
        // Copper thermal contact base
        b.mat("copper");
        b.addBox(0f, -0.20f, 0f, 0.40f, 0.06f, 0.40f);
        // 4 Copper heatpipes rising vertically through fins
        float[][] pipes = {{-0.12f, -0.14f}, {0.12f, -0.14f}, {-0.12f, 0.14f}, {0.12f, 0.14f}};
        for (float[] p : pipes) {
            b.addCylinderY(p[0], 0.08f, p[1], 0.028f, 0.56f, 10);
        }
        // 11 thin brushed-aluminum cooling fins
        b.mat("aluminum");
        for (int i = 0; i < 11; i++) {
            float fy = -0.10f + i * 0.042f;
            b.addBox(0f, fy, 0f, 0.68f, 0.014f, 0.62f);
        }
        // Dark anodized top cover plate with neon accent
        b.mat("dark_metal");
        b.addBox(0f, 0.36f, 0f, 0.70f, 0.028f, 0.64f);
        b.mat("neon_cyan");
        b.addBox(0f, 0.38f, 0f, 0.26f, 0.01f, 0.06f);
        b.writeTo(file);
    }

    private static void exportCmosBattery(File file) throws IOException {
        ObjBuilder b = new ObjBuilder("CMOS_CR2032_Battery");
        // Plastic retention holder ring
        b.mat("plastic_dark");
        b.addCylinderY(0f, -0.02f, 0f, 0.20f, 0.06f, 22);
        // CR2032 Silver Lithium Coin Cell
        b.mat("silver_chrome");
        b.addCylinderY(0f, 0.02f, 0f, 0.165f, 0.055f, 24);
        // Positive brass spring clip & etched '+' ring
        b.mat("gold");
        b.addBox(0.14f, 0.045f, 0f, 0.09f, 0.025f, 0.06f);
        b.addBox(0f, 0.050f, 0f, 0.07f, 0.008f, 0.018f);
        b.addBox(0f, 0.050f, 0f, 0.018f, 0.008f, 0.07f);
        b.writeTo(file);
    }

    private static void exportPcCase(File file) throws IOException {
        ObjBuilder b = new ObjBuilder("PC_Tower_Chassis");
        // Bottom base & 4 rubberized feet (width X=2.45, height Y=3.05, depth Z=1.45)
        b.mat("dark_metal");
        b.addBox(0f, -1.48f, 0f, 2.48f, 0.08f, 1.48f);
        b.mat("plastic_dark");
        for (float fx : new float[]{-1.08f, 1.08f}) {
            for (float fz : new float[]{-0.58f, 0.58f}) {
                b.addBox(fx, -1.55f, fz, 0.22f, 0.08f, 0.22f);
            }
        }
        // Top ventilated roof + front I/O panel (USB + power LED)
        b.mat("dark_metal");
        b.addBox(0f, 1.48f, 0f, 2.48f, 0.08f, 1.48f);
        b.mat("neon_cyan");
        b.addBox(0.95f, 1.525f, 0.48f, 0.28f, 0.015f, 0.08f);
        // Back wall (-Z) motherboard tray & rear exhaust panel (-X)
        b.mat("pcb_dark");
        b.addBox(0f, 0f, -0.70f, 2.42f, 2.92f, 0.06f);
        b.mat("dark_metal");
        b.addBox(-1.21f, 0f, 0f, 0.06f, 2.92f, 1.44f);
        // Front mesh bezel (+X) with RGB vertical accent bars
        b.addBox(1.21f, 0f, 0f, 0.08f, 2.92f, 1.44f);
        b.mat("neon_cyan");
        b.addBox(1.255f, 0f, -0.58f, 0.02f, 2.75f, 0.04f);
        b.addBox(1.255f, 0f, 0.58f, 0.02f, 2.75f, 0.04f);
        // Lower PSU shroud divider shelf
        b.mat("dark_metal");
        b.addBox(0f, -0.78f, -0.02f, 2.38f, 0.05f, 1.38f);
        // Front twin spinning RGB intake fans
        for (int f = 0; f < 2; f++) {
            float fy = (f == 0) ? 0.65f : -0.15f;
            b.mat("neon_blue");
            b.addBox(1.14f, fy, 0f, 0.06f, 0.58f, 0.58f);
        }
        // Corner front frame rails on open +Z glass side
        b.mat("dark_metal");
        b.addBox(0f, 1.44f, 0.70f, 2.44f, 0.08f, 0.06f);
        b.addBox(0f, -1.44f, 0.70f, 2.44f, 0.08f, 0.06f);
        b.writeTo(file);
    }

    private static void exportCaseGlass(File file) throws IOException {
        ObjBuilder b = new ObjBuilder("Tempered_Glass_Panel");
        // Black thumb-screw edge trim
        b.mat("dark_metal");
        b.addBox(0f, 1.41f, 0f, 2.38f, 0.07f, 0.03f);
        b.addBox(0f, -1.41f, 0f, 2.38f, 0.07f, 0.03f);
        b.addBox(-1.16f, 0f, 0f, 0.07f, 2.76f, 0.03f);
        b.addBox(1.16f, 0f, 0f, 0.07f, 2.76f, 0.03f);
        // Translucent tinted glass sheet
        b.mat("tempered_glass");
        b.addBox(0f, 0f, 0f, 2.26f, 2.76f, 0.02f);
        // Corner chrome thumb screws
        b.mat("silver_chrome");
        for (float sx : new float[]{-1.12f, 1.12f}) {
            for (float sy : new float[]{-1.34f, 1.34f}) {
                b.addBox(sx, sy, 0.025f, 0.06f, 0.06f, 0.03f);
            }
        }
        b.writeTo(file);
    }

    private static void exportMonitor(File file) throws IOException {
        ObjBuilder b = new ObjBuilder("Monitor_Display");
        // Heavy V-stand base & neck
        b.mat("dark_metal");
        b.addBox(0f, -1.32f, 0.12f, 1.10f, 0.05f, 0.62f);
        b.addBox(0f, -0.78f, -0.22f, 0.18f, 1.10f, 0.12f);
        b.mat("silver_chrome");
        b.addBox(0f, -1.29f, 0.28f, 0.90f, 0.02f, 0.06f);
        // Ultra-slim outer chassis bezel
        b.mat("plastic_dark");
        b.addBox(0f, 0.08f, -0.08f, 2.85f, 1.62f, 0.08f);
        // Glowing HUD Display panel
        b.mat("monitor_screen");
        b.addBox(0f, 0.10f, -0.03f, 2.72f, 1.48f, 0.02f);
        // Simulated OS / AR telemetry bars on screen
        b.mat("neon_cyan");
        b.addBox(-0.75f, 0.45f, -0.015f, 0.90f, 0.08f, 0.01f);
        b.addBox(0.45f, 0.18f, -0.015f, 1.10f, 0.42f, 0.01f);
        b.mat("accent_green");
        b.addBox(-0.75f, 0.12f, -0.015f, 0.80f, 0.25f, 0.01f);
        b.mat("neon_blue");
        b.addBox(0f, -0.52f, -0.015f, 1.60f, 0.10f, 0.01f);
        b.writeTo(file);
    }

    private static void exportKeyboard(File file) throws IOException {
        ObjBuilder b = new ObjBuilder("Mechanical_Keyboard");
        // Brushed dark aluminum chassis angled slightly
        b.mat("dark_metal");
        b.addBox(0f, 0f, 0f, 1.75f, 0.08f, 0.62f);
        // RGB underglow strip
        b.mat("neon_cyan");
        b.addBox(0f, -0.03f, 0.315f, 1.72f, 0.025f, 0.015f);
        // Keycap rows
        b.mat("plastic_dark");
        for (int r = 0; r < 4; r++) {
            float kz = -0.19f + r * 0.125f;
            for (int c = 0; c < 11; c++) {
                float kx = -0.74f + c * 0.148f;
                b.addBox(kx, 0.06f, kz, 0.115f, 0.045f, 0.095f);
            }
        }
        // Highlighted WASD + Spacebar gaming caps
        b.mat("neon_blue");
        b.addBox(-0.44f, 0.065f, -0.065f, 0.115f, 0.045f, 0.095f);
        b.addBox(-0.44f, 0.065f, 0.060f, 0.115f, 0.045f, 0.095f);
        b.addBox(0f, 0.065f, 0.185f, 0.68f, 0.045f, 0.095f);
        b.writeTo(file);
    }

    private static void exportMouse(File file) throws IOException {
        ObjBuilder b = new ObjBuilder("Gaming_Mouse");
        b.mat("dark_metal");
        b.addBox(0f, 0f, 0f, 0.30f, 0.10f, 0.50f);
        b.addBox(0f, 0.06f, 0.04f, 0.26f, 0.06f, 0.34f);
        b.mat("plastic_dark");
        b.addBox(-0.07f, 0.065f, -0.15f, 0.11f, 0.03f, 0.16f);
        b.addBox(0.07f, 0.065f, -0.15f, 0.11f, 0.03f, 0.16f);
        b.mat("neon_cyan");
        b.addBox(0f, 0.085f, -0.14f, 0.03f, 0.04f, 0.08f); // Scroll wheel
        b.addBox(0f, 0.02f, 0.255f, 0.24f, 0.025f, 0.015f); // Rear RGB glow
        b.writeTo(file);
    }
}
