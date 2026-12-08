package app.morphe.patches.music.utils.fix.fileprovider

import app.reseam.patch.before

/**
 * For some reason, if the app gets "android.support.FILE_PROVIDER_PATHS",
 * the package name of YouTube is used, not the package name of the YT Music.
 *
 * There is no issue in the stock YT Music, but this is an issue in the GmsCore Build.
 * https://github.com/inotia00/ReVanced_Extended/issues/1830
 *
 * To solve this issue, replace the package name of YouTube with YT Music's package name.
 */
internal fun fixFileProviderAuthority(
    youtubePackageName: String,
    musicPackageName: String
) = fileProviderResolverFingerprint.before {
    val authority = param(1)
    listOf("com.google.android.youtube", youtubePackageName).forEach { packageName ->
        whenTrue(
            callStatic(
                "Ljava/util/Objects;",
                "equals",
                "(Ljava/lang/Object;Ljava/lang/Object;)Z",
                authority,
                string("$packageName.fileprovider"),
            )
        ) {
            authority.assign(string("$musicPackageName.fileprovider"))
        }
    }
}
