package org.ronininc.kingmaker.pixel;
public final class OrbMotionChecks {
    private static void check(boolean condition) { if (!condition) throw new AssertionError(); }
    public static void main(String[] args) {
        check(!OrbMotion.crossedSlop(3, 4, 5));
        check(OrbMotion.crossedSlop(4, 4, 5));
        check(OrbMotion.crossedSlop(-7, 0, 5));
        check(OrbMotion.snapped(80, 5) == 72);
        check(OrbMotion.snapped(-140, 5) == -144);
        check(OrbMotion.snapped(445, 5) == 72);
        check(OrbMotion.snapped(100, 1) == 0);
        check(OrbMotion.compare(5, 1, 4, 2) < 0);
        check(OrbMotion.compare(5, 1, 5, 2) > 0);
        check(OrbMotion.compare(0, 0, 0, 0) == 0);
        System.out.println("10 orb gesture and ranking checks passed");
    }
}
