package com.arcomputer.engine3d;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Loads Blender-compatible Wavefront .obj and .mtl 3D hardware models.
 */
public final class ObjModelLoader {

    private ObjModelLoader() {
    }

    public static Mesh3D load(String objPath) throws IOException {
        File objFile = new File(objPath);
        if (!objFile.exists()) {
            throw new IOException("OBJ model file not found: " + objFile.getAbsolutePath());
        }

        List<Vec3> vertices = new ArrayList<>();
        List<Vec3> normals = new ArrayList<>();
        List<Triangle> triangles = new ArrayList<>();
        Map<String, MeshMaterial> materials = new HashMap<>();

        MeshMaterial defaultMat = new MeshMaterial("default", 0.7f, 0.75f, 0.82f, 0.45f, 32f, 0f, 1f);
        MeshMaterial currentMat = defaultMat;
        int currentSpinGroupId = 0;

        try (BufferedReader br = new BufferedReader(new FileReader(objFile, StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;

                String[] parts = line.split("\\s+");
                switch (parts[0]) {
                    case "mtllib" -> {
                        if (parts.length > 1) {
                            File mtlFile = new File(objFile.getParentFile(), parts[1]);
                            if (mtlFile.exists()) {
                                materials.putAll(loadMtl(mtlFile));
                            }
                        }
                    }
                    case "usemtl" -> {
                        if (parts.length > 1) {
                            currentMat = materials.getOrDefault(parts[1], defaultMat);
                        }
                    }
                    case "g", "o" -> {
                        if (parts.length > 1) {
                            String grp = parts[1].toLowerCase();
                            if (grp.contains("spin") || grp.contains("blade") || grp.contains("rotor")) {
                                if (grp.contains("left") || grp.contains("_1")) {
                                    currentSpinGroupId = 1;
                                } else if (grp.contains("right") || grp.contains("_2")) {
                                    currentSpinGroupId = 2;
                                } else {
                                    currentSpinGroupId = 1;
                                }
                            } else {
                                currentSpinGroupId = 0;
                            }
                        }
                    }
                    case "v" -> {
                        if (parts.length >= 4) {
                            vertices.add(new Vec3(
                                Float.parseFloat(parts[1]),
                                Float.parseFloat(parts[2]),
                                Float.parseFloat(parts[3])
                            ));
                        }
                    }
                    case "vn" -> {
                        if (parts.length >= 4) {
                            normals.add(new Vec3(
                                Float.parseFloat(parts[1]),
                                Float.parseFloat(parts[2]),
                                Float.parseFloat(parts[3])
                            ).normalize());
                        }
                    }
                    case "f" -> {
                        if (parts.length >= 4) {
                            int n = parts.length - 1;
                            int[] vIdx = new int[n];
                            int[] nIdx = new int[n];
                            for (int i = 0; i < n; i++) {
                                String[] tok = parts[i + 1].split("/");
                                vIdx[i] = parseObjIndex(tok[0], vertices.size());
                                nIdx[i] = (tok.length >= 3 && !tok[2].isEmpty())
                                    ? parseObjIndex(tok[2], normals.size())
                                    : -1;
                            }
                            for (int i = 1; i < n - 1; i++) {
                                Vec3 a = vertices.get(vIdx[0]);
                                Vec3 b = vertices.get(vIdx[i]);
                                Vec3 c = vertices.get(vIdx[i + 1]);
                                Vec3 faceNormal = b.sub(a).cross(c.sub(a)).normalize();
                                Vec3 na = nIdx[0] >= 0 ? normals.get(nIdx[0]) : faceNormal;
                                Vec3 nb = nIdx[i] >= 0 ? normals.get(nIdx[i]) : faceNormal;
                                Vec3 nc = nIdx[i + 1] >= 0 ? normals.get(nIdx[i + 1]) : faceNormal;
                                triangles.add(new Triangle(a, b, c, na, nb, nc, currentMat, currentSpinGroupId));
                            }
                        }
                    }
                    default -> {
                    }
                }
            }
        }
        return new Mesh3D(objFile.getName(), triangles);
    }

    private static int parseObjIndex(String token, int size) {
        int idx = Integer.parseInt(token);
        return idx < 0 ? size + idx : idx - 1;
    }

    private static Map<String, MeshMaterial> loadMtl(File mtlFile) throws IOException {
        Map<String, MeshMaterial> map = new HashMap<>();
        String name = null;
        float r = 0.7f, g = 0.7f, b = 0.7f;
        float spec = 0.4f, shininess = 32f, emissive = 0f, alpha = 1f;

        try (BufferedReader br = new BufferedReader(new FileReader(mtlFile, StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                String[] p = line.split("\\s+");
                switch (p[0]) {
                    case "newmtl" -> {
                        if (name != null) {
                            map.put(name, new MeshMaterial(name, r, g, b, spec, shininess, emissive, alpha));
                        }
                        name = p.length > 1 ? p[1] : "mat";
                        r = g = b = 0.7f; spec = 0.4f; shininess = 32f; emissive = 0f; alpha = 1f;
                    }
                    case "Kd" -> {
                        if (p.length >= 4) {
                            r = Float.parseFloat(p[1]);
                            g = Float.parseFloat(p[2]);
                            b = Float.parseFloat(p[3]);
                        }
                    }
                    case "Ks" -> {
                        if (p.length >= 4) {
                            spec = (Float.parseFloat(p[1]) + Float.parseFloat(p[2]) + Float.parseFloat(p[3])) / 3f;
                        }
                    }
                    case "Ns" -> {
                        if (p.length >= 2) shininess = Float.parseFloat(p[1]);
                    }
                    case "Ke" -> {
                        if (p.length >= 4) {
                            emissive = Math.max(Float.parseFloat(p[1]),
                                Math.max(Float.parseFloat(p[2]), Float.parseFloat(p[3])));
                        }
                    }
                    case "d" -> {
                        if (p.length >= 2) alpha = Float.parseFloat(p[1]);
                    }
                    default -> {
                    }
                }
            }
            if (name != null) {
                map.put(name, new MeshMaterial(name, r, g, b, spec, shininess, emissive, alpha));
            }
        }
        return map;
    }
}
