package org.ronininc.kingmaker.pixel;

import android.service.voice.VoiceInteractionService;
import android.service.voice.VoiceInteractionSession;

public final class PixelVoiceService extends VoiceInteractionService {
    @Override public void onReady() {
        super.onReady();
        // No screen or assist context is needed even in Ambient mode.
        setDisabledShowContext(VoiceInteractionSession.SHOW_WITH_ASSIST | VoiceInteractionSession.SHOW_WITH_SCREENSHOT);
    }
}
