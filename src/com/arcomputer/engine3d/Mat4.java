package com.arcomputer.engine3d;

/**
 * Row-major 4x4 transformation matrix supporting orbital cameras and OpenCV 6-DoF AR poses.
 */
public final class Mat4 {
    public final float[] m = new float[16];

    public Mat4() {
        m[0] = m[5] = m[10] = m[15] = 1f;
    }

    public static Mat4 identity() {
        return new Mat4();
    }

    public Mat4 multiply(Mat4 b) {
        Mat4 r = new Mat4();
        for (int row = 0; row < 4; row++) {
            for (int col = 0; col < 4; col++) {
                r.m[row * 4 + col] =
                    m[row * 4] * b.m[col] +
                    m[row * 4 + 1] * b.m[4 + col] +
                    m[row * 4 + 2] * b.m[8 + col] +
                    m[row * 4 + 3] * b.m[12 + col];
            }
        }
        return r;
    }

    public static Mat4 translation(float x, float y, float z) {
        Mat4 r = new Mat4();
        r.m[3] = x;
        r.m[7] = y;
        r.m[11] = z;
        return r;
    }

    public static Mat4 scale(float sx, float sy, float sz) {
        Mat4 r = new Mat4();
        r.m[0] = sx;
        r.m[5] = sy;
        r.m[10] = sz;
        return r;
    }

    public static Mat4 rotationX(float rad) {
        Mat4 r = new Mat4();
        float c = (float) Math.cos(rad), s = (float) Math.sin(rad);
        r.m[5] = c; r.m[6] = -s;
        r.m[9] = s; r.m[10] = c;
        return r;
    }

    public static Mat4 rotationY(float rad) {
        Mat4 r = new Mat4();
        float c = (float) Math.cos(rad), s = (float) Math.sin(rad);
        r.m[0] = c; r.m[2] = s;
        r.m[8] = -s; r.m[10] = c;
        return r;
    }

    public static Mat4 rotationZ(float rad) {
        Mat4 r = new Mat4();
        float c = (float) Math.cos(rad), s = (float) Math.sin(rad);
        r.m[0] = c; r.m[1] = -s;
        r.m[4] = s; r.m[5] = c;
        return r;
    }

    public static Mat4 lookAt(Vec3 eye, Vec3 target, Vec3 up) {
        Vec3 zAxis = eye.sub(target).normalize();
        Vec3 xAxis = up.cross(zAxis).normalize();
        Vec3 yAxis = zAxis.cross(xAxis);

        Mat4 r = new Mat4();
        r.m[0] = xAxis.x; r.m[1] = xAxis.y; r.m[2] = xAxis.z;  r.m[3] = -xAxis.dot(eye);
        r.m[4] = yAxis.x; r.m[5] = yAxis.y; r.m[6] = yAxis.z;  r.m[7] = -yAxis.dot(eye);
        r.m[8] = zAxis.x; r.m[9] = zAxis.y; r.m[10] = zAxis.z; r.m[11] = -zAxis.dot(eye);
        r.m[12] = 0;      r.m[13] = 0;      r.m[14] = 0;       r.m[15] = 1;
        return r;
    }

    /**
     * Converts OpenCV solvePnP 3x3 rotation matrix (row-major 9 floats) + translation vector (tx, ty, tz)
     * into renderer view space (-Z forward, +Y up, +X right) where model +Y rises out of the printed marker
     * toward the camera and model +Z points down the marker page.
     */
    public static Mat4 fromOpenCvMarkerPose(double[] rot3x3, double tx, double ty, double tz, float worldScale) {
        Mat4 pose = new Mat4();
        pose.m[0] = (float) rot3x3[0];  pose.m[1] = (float) rot3x3[1];  pose.m[2] = (float) rot3x3[2];  pose.m[3] = (float) tx;
        pose.m[4] = (float) -rot3x3[3]; pose.m[5] = (float) -rot3x3[4]; pose.m[6] = (float) -rot3x3[5]; pose.m[7] = (float) -ty;
        pose.m[8] = (float) -rot3x3[6]; pose.m[9] = (float) -rot3x3[7]; pose.m[10] = (float) -rot3x3[8]; pose.m[11] = (float) -tz;
        pose.m[12] = 0; pose.m[13] = 0; pose.m[14] = 0; pose.m[15] = 1;

        Mat4 align = new Mat4();
        align.m[0] = worldScale; align.m[1] = 0;          align.m[2] = 0;           align.m[3] = 0;
        align.m[4] = 0;          align.m[5] = 0;          align.m[6] = -worldScale; align.m[7] = 0;
        align.m[8] = 0;          align.m[9] = worldScale; align.m[10] = 0;          align.m[11] = 0;
        align.m[12] = 0;         align.m[13] = 0;         align.m[14] = 0;          align.m[15] = 1;
        return pose.multiply(align);
    }

    public Vec3 transformPoint(Vec3 v) {
        float x = m[0] * v.x + m[1] * v.y + m[2] * v.z + m[3];
        float y = m[4] * v.x + m[5] * v.y + m[6] * v.z + m[7];
        float z = m[8] * v.x + m[9] * v.y + m[10] * v.z + m[11];
        float w = m[12] * v.x + m[13] * v.y + m[14] * v.z + m[15];
        if (Math.abs(w) > 1e-6f && Math.abs(w - 1f) > 1e-6f) {
            return new Vec3(x / w, y / w, z / w);
        }
        return new Vec3(x, y, z);
    }

    public Vec3 transformDirection(Vec3 v) {
        return new Vec3(
            m[0] * v.x + m[1] * v.y + m[2] * v.z,
            m[4] * v.x + m[5] * v.y + m[6] * v.z,
            m[8] * v.x + m[9] * v.y + m[10] * v.z
        );
    }
}
