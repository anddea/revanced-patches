package app.morphe.extension.youtube.patches.misc;

import app.reseam.runtime.Export;

import app.morphe.extension.youtube.settings.MiscellaneousSettings;

@SuppressWarnings("unused")
public class OpenLinksExternallyPatch {

    // renamed from 'enableExternalBrowser'
    @Export
    public static String openLinksExternally(final String original) {
        if (!MiscellaneousSettings.openLinksExternally.getValue())
            return original;

        return "";
    }
}
