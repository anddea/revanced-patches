package app.morphe.extension.youtube.patches.general.offline;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertEquals;

import org.junit.Test;
import org.junit.BeforeClass;

import app.morphe.extension.music.patches.lyrics.LyricsTestEnv;

import app.morphe.extension.youtube.settings.OfflineDownloadsSettings;
import app.morphe.extension.youtube.settings.SbSettings;
import app.morphe.extension.youtube.sponsorblock.requests.SBRequester;

public class OfflineSponsorBlockPrivacyTest {
    @BeforeClass
    public static void initializeSettings() {
        LyricsTestEnv.bootstrap();
    }

    @Test
    public void disabledDownloadOptionDoesNotScheduleLookup() {
        boolean previous = OfflineDownloadsSettings.offlineSponsorblockInclude.getValue();
        try {
            OfflineDownloadsSettings.offlineSponsorblockInclude.setValue(false);
            OfflineSponsorBlock.Picker picker = new OfflineSponsorBlock.Picker(false, () -> true);
            picker.fetch("abcdefghijk");
            assertFalse(picker.selection().include());
        } finally {
            OfflineDownloadsSettings.offlineSponsorblockInclude.setValue(previous);
        }
    }

    @Test
    public void globalDisableBlocksPickerAndDirectBatchLookup() {
        boolean enabled = SbSettings.sbEnabled.getValue();
        boolean include = OfflineDownloadsSettings.offlineSponsorblockInclude.getValue();
        try {
            SbSettings.sbEnabled.setValue(false);
            OfflineDownloadsSettings.offlineSponsorblockInclude.setValue(true);
            OfflineSponsorBlock.Picker picker = new OfflineSponsorBlock.Picker(true, () -> true);
            picker.fetch("abcdefghijk");
            assertFalse(picker.selection().include());
            assertEquals(SBRequester.DownloadStatus.NONE, OfflineSponsorBlock.fetch("abcdefghijk").status());
        } finally {
            SbSettings.sbEnabled.setValue(enabled);
            OfflineDownloadsSettings.offlineSponsorblockInclude.setValue(include);
        }
    }
}
