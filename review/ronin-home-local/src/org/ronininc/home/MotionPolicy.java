package org.ronininc.home;
/** Bounded presentation-only motion. Never changes hit targets or application actions. */
final class MotionPolicy {
 private MotionPolicy(){}
 static float unit(float v){return Float.isFinite(v)?Math.max(0f,Math.min(1f,v)):0f;}
 static float pageScale(float distance){return 1f-.045f*unit(Math.abs(distance));}
 static float pageAlpha(float distance){return 1f-.16f*unit(Math.abs(distance));}
 static float indicator(float distance){return 1f+1.8f*(1f-unit(Math.abs(distance)));}
 static float indicatorAlpha(float distance){return .48f+.52f*(1f-unit(Math.abs(distance)));}
 static int settleMillis(float pageDistance){return Math.round(135+165*unit(Math.abs(pageDistance)));}
 static float searchShift(float distanceDp){return -24f*unit(distanceDp/96f);}
}
