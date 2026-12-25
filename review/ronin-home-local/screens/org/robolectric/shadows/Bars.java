package org.robolectric.shadows;
/** Gives the pretend phone a status bar and a navigation bar (Robolectric keeps this class package-private). */
public final class Bars {
 public static void gestures(){SystemUi.systemUiForDefaultDisplay().setBehavior(SystemUi.STANDARD_STATUS_BAR,SystemUi.GESTURAL_NAVIGATION);}
 public static void animate(){ShadowValueAnimator.setDurationScale(1f);}
 public static void buttons(){SystemUi.systemUiForDefaultDisplay().setBehavior(SystemUi.STANDARD_STATUS_BAR,SystemUi.THREE_BUTTON_NAVIGATION);}
}
