package app.morphe.extension.shared.patches;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import app.morphe.extension.shared.innertube.SavedVideo.OfflineState;
import app.morphe.extension.shared.innertube.SavedVideo.OfflineStateAction;

public class OfflineStateTest {
    @Test
    public void renewShortOrDisabledStatesOnly() {
        var state = OfflineState.newBuilder().setAction(OfflineStateAction.OFFLINE_STATE_ACTION_OK)
                .setPolicyLifetimeSeconds(3600);
        assertTrue(BaseInAppDownloadsPatch.needsPlayableState(state.build()));
        state.setPolicyLifetimeSeconds(BaseInAppDownloadsPatch.OFFLINE_POLICY_LIFETIME_SECONDS);
        assertFalse(BaseInAppDownloadsPatch.needsPlayableState(state.build()));
        state.setAction(OfflineStateAction.OFFLINE_STATE_ACTION_DISABLE);
        assertTrue(BaseInAppDownloadsPatch.needsPlayableState(state.build()));
    }
}
