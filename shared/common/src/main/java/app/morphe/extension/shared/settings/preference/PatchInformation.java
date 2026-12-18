/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.extension.shared.settings.preference;

import java.text.DateFormat;
import java.util.Date;

import app.morphe.extension.shared.patches.PatchStatus;
import app.morphe.extension.shared.settings.BaseAppSettings;
import app.morphe.extension.shared.utils.PackageUtils;
import app.reseam.runtime.Export;
import app.reseam.runtime.Reseam;

/** The app info rows of the patch information page: what was patched, with what, and when. */
public final class PatchInformation {

    private PatchInformation() {
    }

    @Export
    public static String appName() {
        return PackageUtils.getAppLabel();
    }

    @Export
    public static String appVersion() {
        return PackageUtils.getAppVersionName();
    }

    @Export
    public static String patchesVersion() {
        final String version = Reseam.bundle(BaseAppSettings.debug.getBundle()).getVersion();
        return version == null ? PatchStatus.PatchVersion() : version;
    }

    @Export
    public static String patchedDate() {
        return DateFormat.getDateTimeInstance().format(new Date(PatchStatus.PatchedTime()));
    }
}
