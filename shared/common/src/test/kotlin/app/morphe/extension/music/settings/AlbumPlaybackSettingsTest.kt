package app.morphe.extension.music.settings

import app.morphe.extension.music.patches.lyrics.LyricsTestEnv
import app.morphe.extension.music.patches.misc.AlbumMusicVideoPatch
import app.morphe.extension.music.patches.misc.requests.PlaylistRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import app.morphe.extension.music.settings.preference.ConfirmChanges

class AlbumPlaybackSettingsTest {
    @Test
    fun albumQueueAndRedirectOptionsDisableEachOther() {
        LyricsTestEnv.bootstrap()
        val queue = MiscellaneousSettings.playAlbumSongs.value
        val redirect = MiscellaneousSettings.disableMusicVideoInAlbum.value
        try {
            MiscellaneousSettings.disableMusicVideoInAlbum.value = true
            MiscellaneousSettings.playAlbumSongs.value = true
            ConfirmChanges.playAlbumSongs()
            assertTrue(MiscellaneousSettings.playAlbumSongs.value)
            assertFalse(MiscellaneousSettings.disableMusicVideoInAlbum.value)
            MiscellaneousSettings.disableMusicVideoInAlbum.value = true
            ConfirmChanges.albumVideoRedirect()
            assertFalse(MiscellaneousSettings.playAlbumSongs.value)
            assertTrue(MiscellaneousSettings.disableMusicVideoInAlbum.value)
        } finally {
            MiscellaneousSettings.playAlbumSongs.value = queue
            MiscellaneousSettings.disableMusicVideoInAlbum.value = redirect
        }
    }

    @Test
    fun lateLookupPopulatesTapTargetAfterVideoWasLoaded() {
        LyricsTestEnv.bootstrap()
        val redirect = MiscellaneousSettings.disableMusicVideoInAlbum.value
        val mode = MiscellaneousSettings.disableMusicVideoInAlbumRedirectType.value
        try {
            MiscellaneousSettings.disableMusicVideoInAlbum.value = true
            MiscellaneousSettings.disableMusicVideoInAlbumRedirectType.value = "ON_CLICK"
            val song = PlaylistRequest.Song("v10IaEA5NeA", "Stan", "Eminem", 405)
            AlbumMusicVideoPatch.newVideoLoaded("lateVideo00")
            assertNull(AlbumMusicVideoPatch.getSong("lateVideo00"))
            AlbumMusicVideoPatch.onSongResolved("lateVideo00", song)
            assertEquals(song, AlbumMusicVideoPatch.getSong("lateVideo00"))

            // A result in flight must not reactivate a disabled patch.
            MiscellaneousSettings.disableMusicVideoInAlbum.value = false
            AlbumMusicVideoPatch.onSongResolved("otherVideo0", song)
            assertNull(AlbumMusicVideoPatch.getSong("otherVideo0"))
        } finally {
            MiscellaneousSettings.disableMusicVideoInAlbum.value = redirect
            MiscellaneousSettings.disableMusicVideoInAlbumRedirectType.value = mode
        }
    }

}
