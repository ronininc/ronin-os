package org.ronininc.kingmaker.pixel;
import android.content.Intent;
import android.os.Bundle;
import android.service.voice.VoiceInteractionSession;
import android.service.voice.VoiceInteractionSessionService;

public final class PixelSessionService extends VoiceInteractionSessionService {
    @Override public VoiceInteractionSession onNewSession(Bundle args) {
        return new VoiceInteractionSession(this) {
            @Override public void onShow(Bundle state, int flags) {
                super.onShow(state, flags);
                setUiEnabled(false);
                try {
                    startAssistantActivity(new Intent(PixelSessionService.this, TrustedAssistActivity.class));
                } catch (RuntimeException ex) {
                    // No secondary mic path if the device declines native assistant launch.
                } finally { finish(); }
            }
        };
    }
}
