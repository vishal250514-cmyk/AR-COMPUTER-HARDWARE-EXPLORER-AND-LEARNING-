package com.arcomputer.engine3d;

import com.arcomputer.model.HardwareComponent;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Loads cached Blender-compatible .obj meshes and builds single-component, motherboard,
 * tower system-unit, and complete PC Workstation setup 3D scenes.
 */
public final class PcSceneFactory {

    private static final Map<String, Mesh3D> MESH_CACHE = new HashMap<>();

    private PcSceneFactory() {
    }

    public static synchronized Mesh3D getMesh(HardwareComponent component) {
        if (component == null) return null;
        return getMeshByKey(component.getKey(), component.getModelFile());
    }

    public static synchronized Mesh3D getMeshByKey(String key, String modelPath) {
        if (MESH_CACHE.containsKey(key)) {
            return MESH_CACHE.get(key);
        }
        try {
            HardwareObjExporter.ensureModelsExist();
            Mesh3D mesh = ObjModelLoader.load(modelPath);
            MESH_CACHE.put(key, mesh);
            return mesh;
        } catch (IOException e) {
            throw new RuntimeException("Unable to load 3D model for " + key + " from " + modelPath, e);
        }
    }

    public static List<SceneNode> createSingleComponentScene(HardwareComponent component) {
        List<SceneNode> nodes = new ArrayList<>();
        if (component == null) return nodes;
        Mesh3D mesh = getMesh(component);
        float radius = Math.max(0.25f, mesh.getBoundingRadius());
        float normScale = 1.45f / radius;
        Vec3 center = mesh.getCenter();
        SceneNode node = new SceneNode(1, component, mesh)
            .setBaseTransform(new Vec3(-center.x * normScale, -center.y * normScale, -center.z * normScale),
                Vec3.ZERO, normScale);
        nodes.add(node);
        return nodes;
    }

    /**
     * Creates the mounted PC ATX motherboard + internal hardware in accurate physical slots.
     */
    public static List<SceneNode> createFullMotherboardScene(Map<String, HardwareComponent> byKey, boolean includeExternalDrivesAndPsu) {
        List<SceneNode> nodes = new ArrayList<>();
        int id = 1;

        addMounted(nodes, id++, byKey.get("motherboard"), new Vec3(0f, 0f, 0f), Vec3.ZERO, 1.0f);
        addMounted(nodes, id++, byKey.get("cpu"), new Vec3(-0.10f, 0.11f, -0.58f), Vec3.ZERO, 1.0f);
        addMounted(nodes, id++, byKey.get("heatsink"), new Vec3(-0.10f, 0.36f, -0.58f), Vec3.ZERO, 0.92f);
        addMounted(nodes, id++, byKey.get("cooling_fan"), new Vec3(-0.10f, 0.78f, -0.58f), Vec3.ZERO, 0.95f);
        addMounted(nodes, id++, byKey.get("ram"), new Vec3(0.74f, 0.25f, -0.58f), Vec3.ZERO, 1.0f);
        addMounted(nodes, id++, byKey.get("gpu"), new Vec3(-0.22f, 0.22f, 0.55f), Vec3.ZERO, 0.92f);
        addMounted(nodes, id++, byKey.get("ssd"), new Vec3(-0.10f, 0.09f, 0.18f), Vec3.ZERO, 1.0f);
        addMounted(nodes, id++, byKey.get("cmos_battery"), new Vec3(0.42f, 0.09f, 0.92f), Vec3.ZERO, 1.0f);

        if (includeExternalDrivesAndPsu) {
            addMounted(nodes, id++, byKey.get("hdd"), new Vec3(-2.15f, 0.16f, 0.55f), Vec3.ZERO, 0.90f);
            addMounted(nodes, id++, byKey.get("smps"), new Vec3(-2.15f, 0.38f, -1.05f), Vec3.ZERO, 0.90f);
        }
        return nodes;
    }

    /**
     * Builds the Complete PC Workstation Setup (Tower Chassis, Glass Side Panel, Vertical Motherboard + all
     * internal components inside the case, plus Monitor, Keyboard, and Mouse on the desk)
     * with clean radial 3D Exploded View vectors and Reassemble support.
     */
    public static List<SceneNode> createWholeSetupScene(Map<String, HardwareComponent> byKey, boolean includePeripherals) {
        List<SceneNode> nodes = new ArrayList<>();
        int id = 1;

        float towerX = includePeripherals ? 1.70f : 0f;
        float towerY = 0.05f;
        float towerZ = -0.10f;

        // 1. Tower Chassis
        HardwareComponent caseComp = studioStub("pc_case", "PC Tower Case", "CHASSIS", "#38BDF8", "assets/models/pc_case.obj");
        SceneNode caseNode = new SceneNode(id++, caseComp, getMesh(caseComp))
            .setBaseTransform(new Vec3(towerX, towerY, towerZ), Vec3.ZERO, 0.92f);
        caseNode.setExplodeOffset(new Vec3(0.35f, 0f, -1.55f));
        nodes.add(caseNode);

        // 2. Upright Motherboard inside Tower (rotated +90 deg around X so +Y faces +Z out the glass window!)
        float mbScale = 0.62f;
        float mbX = towerX - 0.06f;
        float mbY = towerY + 0.30f;
        float mbZ = towerZ - 0.52f;
        Vec3 upright = new Vec3(90f, 0f, 0f);

        addTowerInternal(nodes, id++, byKey.get("motherboard"), mbX, mbY, mbZ, 0f, 0f, 0f, mbScale, upright, new Vec3(0f, 0f, -0.35f));
        addTowerInternal(nodes, id++, byKey.get("cpu"), mbX, mbY, mbZ, -0.10f, 0.11f, -0.58f, mbScale, upright, new Vec3(0f, 0.15f, 0.85f));
        addTowerInternal(nodes, id++, byKey.get("heatsink"), mbX, mbY, mbZ, -0.10f, 0.36f, -0.58f, mbScale * 0.92f, upright, new Vec3(0f, 0.25f, 1.55f));
        addTowerInternal(nodes, id++, byKey.get("cooling_fan"), mbX, mbY, mbZ, -0.10f, 0.78f, -0.58f, mbScale * 0.95f, upright, new Vec3(0f, 0.35f, 2.25f));
        addTowerInternal(nodes, id++, byKey.get("ram"), mbX, mbY, mbZ, 0.74f, 0.25f, -0.58f, mbScale, upright, new Vec3(0.95f, 0.35f, 1.45f));
        addTowerInternal(nodes, id++, byKey.get("gpu"), mbX, mbY, mbZ, -0.22f, 0.24f, 0.55f, mbScale * 0.92f, upright, new Vec3(-0.35f, -0.20f, 1.75f));
        addTowerInternal(nodes, id++, byKey.get("ssd"), mbX, mbY, mbZ, -0.10f, 0.09f, 0.18f, mbScale, upright, new Vec3(-0.55f, 0.0f, 1.15f));
        addTowerInternal(nodes, id++, byKey.get("cmos_battery"), mbX, mbY, mbZ, 0.42f, 0.09f, 0.92f, mbScale, upright, new Vec3(0.75f, -0.45f, 1.15f));

        // 3. SMPS & HDD inside bottom shroud bay of Tower
        HardwareComponent smps = byKey.get("smps");
        if (smps != null) {
            SceneNode n = new SceneNode(id++, smps, getMesh(smps))
                .setBaseTransform(new Vec3(towerX - 0.46f, towerY - 1.02f, towerZ - 0.08f), Vec3.ZERO, 0.56f);
            n.setExplodeOffset(new Vec3(-0.95f, -0.85f, 1.15f));
            nodes.add(n);
        }
        HardwareComponent hdd = byKey.get("hdd");
        if (hdd != null) {
            SceneNode n = new SceneNode(id++, hdd, getMesh(hdd))
                .setBaseTransform(new Vec3(towerX + 0.52f, towerY - 1.04f, towerZ + 0.04f), Vec3.ZERO, 0.58f);
            n.setExplodeOffset(new Vec3(1.15f, -0.80f, 1.25f));
            nodes.add(n);
        }

        // 4. External Peripherals (Monitor, Keyboard, Mouse)
        if (includePeripherals) {
            HardwareComponent mon = studioStub("monitor", "4K Studio Monitor", "DISPLAY", "#06B6D4", "assets/models/monitor.obj");
            SceneNode monNode = new SceneNode(id++, mon, getMesh(mon))
                .setBaseTransform(new Vec3(-1.35f, -0.05f, -0.35f), new Vec3(0f, 12f, 0f), 0.92f);
            monNode.setExplodeOffset(new Vec3(-1.35f, 0.75f, -0.95f));
            nodes.add(monNode);

            HardwareComponent kb = studioStub("keyboard", "Mechanical Keyboard", "INPUT", "#3B82F6", "assets/models/keyboard.obj");
            SceneNode kbNode = new SceneNode(id++, kb, getMesh(kb))
                .setBaseTransform(new Vec3(-1.45f, -1.32f, 0.95f), new Vec3(0f, 8f, 0f), 0.95f);
            kbNode.setExplodeOffset(new Vec3(-0.85f, -0.55f, 1.35f));
            nodes.add(kbNode);

            HardwareComponent mouse = studioStub("mouse", "Gaming Mouse", "INPUT", "#10B981", "assets/models/mouse.obj");
            SceneNode mouseNode = new SceneNode(id++, mouse, getMesh(mouse))
                .setBaseTransform(new Vec3(-0.20f, -1.32f, 0.98f), Vec3.ZERO, 0.95f);
            mouseNode.setExplodeOffset(new Vec3(-0.15f, -0.45f, 1.55f));
            nodes.add(mouseNode);
        }

        // 5. Translucent Tempered Glass Panel LAST so internal components are visible through it!
        HardwareComponent glassComp = studioStub("case_glass", "Tempered Glass Side", "PANEL", "#38BDF8", "assets/models/case_glass.obj");
        SceneNode glassNode = new SceneNode(id++, glassComp, getMesh(glassComp))
            .setBaseTransform(new Vec3(towerX, towerY, towerZ + 0.68f), Vec3.ZERO, 0.92f);
        glassNode.setExplodeOffset(new Vec3(0.15f, 0f, 2.85f));
        nodes.add(glassNode);

        return nodes;
    }

    private static void addTowerInternal(List<SceneNode> nodes, int pickId, HardwareComponent hc,
                                         float mbX, float mbY, float mbZ,
                                         float mx, float my, float mz,
                                         float scale, Vec3 rotDeg, Vec3 explodeVec) {
        if (hc == null) return;
        // rotationX(+90) maps (mx, my, mz) -> (mx, -mz, my)
        Vec3 pos = new Vec3(mbX + mx * 0.62f, mbY - mz * 0.62f, mbZ + my * 0.62f);
        SceneNode n = new SceneNode(pickId, hc, getMesh(hc)).setBaseTransform(pos, rotDeg, scale);
        n.setExplodeOffset(explodeVec);
        nodes.add(n);
    }

    private static HardwareComponent studioStub(String key, String name, String shortLabel, String colorHex, String modelFile) {
        HardwareComponent hc = new HardwareComponent();
        hc.setKey(key);
        hc.setName(name);
        hc.setShortLabel(shortLabel);
        hc.setAccentColorHex(colorHex);
        hc.setModelFile(modelFile);
        return hc;
    }

    private static void addMounted(List<SceneNode> nodes, int pickId, HardwareComponent hc,
                                   Vec3 pos, Vec3 rotDeg, float scale) {
        if (hc == null) return;
        Mesh3D mesh = getMesh(hc);
        nodes.add(new SceneNode(pickId, hc, mesh).setBaseTransform(pos, rotDeg, scale));
    }
}
