package app.morphe.extension.music.sponsorblock;

import app.morphe.extension.shared.settings.SettingValues;
import app.morphe.extension.music.settings.SbSettings;
import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.UUID;

import app.morphe.extension.music.sponsorblock.objects.SegmentCategory;

public class SponsorBlockSettings {

    private static boolean initialized;

    /**
     * @return if the user has ever voted, created a segment, or imported existing SB settings.
     */
    public static boolean userHasSBPrivateId() {
        return !SbSettings.sbPrivateUserId.getValue().isEmpty();
    }

    /**
     * Use this only if a user id is required (creating segments, voting).
     */
    @NonNull
    public static String getSBPrivateUserID() {
        String uuid = SbSettings.sbPrivateUserId.getValue();
        if (uuid.isEmpty()) {
            uuid = (UUID.randomUUID().toString() +
                    UUID.randomUUID().toString() +
                    UUID.randomUUID().toString())
                    .replace("-", "");
            SbSettings.sbPrivateUserId.setValue(uuid);
        }
        return uuid;
    }

    public static void initialize() {
        if (initialized) {
            return;
        }
        initialized = true;

        SegmentCategory.updateEnabledCategories();
    }
}
