package org.ronininc.kingmaker.pixel;

final class OrbMotion {
    private OrbMotion() {}
    static boolean crossedSlop(float x, float y, int slop) {
        return x * x + y * y > (float) slop * slop;
    }
    static float snapped(float angle, int count) {
        if (count < 2) return 0;
        float step = 360f / count;
        return (Math.round((angle % 360f) / step) * step) % 360f;
    }
    static int compare(long countA, long timeA, long countB, long timeB) {
        int frequency = Long.compare(countB, countA);
        return frequency != 0 ? frequency : Long.compare(timeB, timeA);
    }
}
