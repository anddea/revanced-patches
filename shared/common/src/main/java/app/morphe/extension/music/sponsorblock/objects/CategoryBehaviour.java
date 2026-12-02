package app.morphe.extension.music.sponsorblock.objects;


import java.util.function.Supplier;
import app.morphe.extension.music.settings.MusicSettingsStrings;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Objects;


public enum CategoryBehaviour {
    SKIP_AUTOMATICALLY("skip", 2, true, MusicSettingsStrings.INSTANCE::getRevancedSbSkipAutomatically),
    // desktop does not have skip-once behavior. Key is unique to ReVanced
    SKIP_AUTOMATICALLY_ONCE("skip-once", 3, true, MusicSettingsStrings.INSTANCE::getRevancedSbSkipAutomaticallyOnce),
    // ignored categories are not exported to json, and ignore is the default behavior when importing
    IGNORE("ignore", -1, false, MusicSettingsStrings.INSTANCE::getRevancedSbSkipIgnore);

    /**
     * ReVanced specific value.
     */
    @NonNull
    public final String reVancedKeyValue;
    /**
     * Desktop specific value.
     */
    public final int desktopKeyValue;
    /**
     * If the segment should skip automatically
     */
    public final boolean skipAutomatically;
    @NonNull
    public final Supplier<String> description;

    CategoryBehaviour(String reVancedKeyValue, int desktopKeyValue, boolean skipAutomatically, Supplier<String> description) {
        this.reVancedKeyValue = Objects.requireNonNull(reVancedKeyValue);
        this.desktopKeyValue = desktopKeyValue;
        this.skipAutomatically = skipAutomatically;
        this.description = Objects.requireNonNull(description);
    }

    @Nullable
    public static CategoryBehaviour byReVancedKeyValue(@NonNull String keyValue) {
        for (CategoryBehaviour behaviour : values()) {
            if (behaviour.reVancedKeyValue.equals(keyValue)) {
                return behaviour;
            }
        }
        return null;
    }
}
