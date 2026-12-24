package app.morphe.patches.shared.layout.branding;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.nio.file.Files;
import java.util.List;

import static org.junit.Assert.*;

public class CustomIconFilesTest {
    @Rule public TemporaryFolder root = new TemporaryFolder();

    private void file(String path) throws Exception {
        var target = root.getRoot().toPath().resolve(path);
        Files.createDirectories(target.getParent());
        Files.writeString(target, "fixture");
    }

    private CustomIconFiles index() {
        return new CustomIconFiles(root.getRoot());
    }

    @Test public void discoversResourcesInsideArbitraryDeepFolders() throws Exception {
        String path = "pack/release/android/assets/branding/green/header/drawable-xxhdpi/yt_wordmark_header_dark.png";
        file(path);
        file("pack/README.png");
        var files = index();
        assertEquals(List.of("drawable-xxhdpi"), files.getResourceDirectories());
        assertEquals(path, files.findFile("drawable-xxhdpi/yt_wordmark_header_dark.png"));
        assertNull(files.findFile("drawable/avd_anim.xml"));
    }

    @Test public void acceptsMixedCaseRepeatedProjectPrefixesAndCustomSuffix() throws Exception {
        String settings = "pack/drawable/RVX_Morphe_ReVanced_Settings_Icon_Custom.XML";
        String foreground = "pack/mipmap-mdpi/ReVanced_Adaptive_Foreground_Custom.PNG";
        file(settings);
        file(foreground);
        var files = index();
        assertEquals(settings, files.findIcon("drawable", List.of("revanced_rvx_settings_icon_custom")));
        assertEquals(foreground, files.findIcon("mipmap-mdpi", List.of("adaptive_foreground")));
    }

    @Test public void prefersRecognizedFullNamesOverNormalizedAliases() throws Exception {
        file("a/drawable/rvx_settings_icon_custom.xml");
        String exact = "z/drawable/SETTINGS_ICON.PNG";
        file(exact);
        assertEquals(exact, index().findIcon("drawable", List.of("settings_icon")));
    }

    @Test public void ignoresUnrelatedRolesAndUnsupportedExtensions() throws Exception {
        file("drawable/rvx_delete_account_custom.xml");
        file("drawable/rvx_settings_icon_custom.svg");
        assertNull(index().findIcon("drawable", List.of("settings_icon")));
    }

    @Test public void duplicatePathsPreferShallowThenAlphabeticalResources() throws Exception {
        file("z/drawable/settings_icon.xml");
        file("a/drawable/settings_icon.xml");
        assertEquals("a/drawable/settings_icon.xml", index().findFile("drawable/settings_icon.xml"));
        file("drawable/settings_icon.xml");
        assertEquals("drawable/settings_icon.xml", index().findFile("drawable/settings_icon.xml"));
    }

    @Test public void recognizesGeneratedHeadersAndStaticSplashAcrossDensities() throws Exception {
        for (String density : List.of("mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi")) {
            String directory = "drawable-" + density;
            for (String header : List.of("yt_wordmark_header", "yt_premium_wordmark_header")) {
                for (String theme : List.of("light", "dark")) {
                    String target = "revanced_custom_branding_header_custom_" + header + "_" + theme;
                    String path = directory + "/" + target + ".png";
                    file(path);
                    assertEquals(path, index().findArtwork(directory, target, header + "_" + theme, CustomIconRole.HEADER));
                }
            }
            String splash = "revanced_custom_branding_splash_custom";
            String path = directory + "/" + splash + ".png";
            file(path);
            assertEquals(path, index().findArtwork(directory, splash, "product_logo_youtube_color_144", CustomIconRole.SPLASH));
        }
    }

    @Test public void generatedHeaderWinsOverStockAndLegacyAlias() throws Exception {
        String target = "revanced_custom_branding_header_custom_yt_wordmark_header_light";
        String stock = "yt_wordmark_header_light";
        String legacy = "revanced_custom_branding_header_ccustom_yt_wordmark_header_light";
        file("drawable/" + legacy + ".png");
        assertEquals("drawable/" + legacy + ".png", index().findArtwork("drawable", target, stock, CustomIconRole.HEADER));
        file("drawable/" + stock + ".png");
        assertEquals("drawable/" + stock + ".png", index().findArtwork("drawable", target, stock, CustomIconRole.HEADER));
        file("drawable/" + target + ".png");
        assertEquals("drawable/" + target + ".png", index().findArtwork("drawable", target, stock, CustomIconRole.HEADER));
    }

    @Test public void acceptsMusicHeadersAndNormalizedGeneratedArtwork() throws Exception {
        String header = "pack/drawable/RVX_Morphe_Custom_Branding_Header_Custom_Action_Bar_Logo.PNG";
        String splash = "pack/drawable/ReVanced_Custom_Branding_Splash_Custom.PNG";
        file(header);
        file(splash);
        assertEquals(header, index().findArtwork("drawable",
            "revanced_custom_branding_header_custom_action_bar_logo", "action_bar_logo", CustomIconRole.HEADER));
        assertEquals(splash, index().findArtwork("drawable",
            "revanced_custom_branding_splash_custom", "product_logo_youtube_music_color_144", CustomIconRole.SPLASH));
    }

    @Test public void artworkLookupDoesNotBypassAnimatedSplashValidation() throws Exception {
        String target = "revanced_custom_branding_splash_custom";
        file("drawable/" + target + ".xml");
        assertNull(index().findArtwork("drawable", target, "product_logo_youtube_color_144", CustomIconRole.SPLASH));
        file("drawable/" + target + ".png");
        assertEquals("drawable/" + target + ".png",
            index().findArtwork("drawable", target, "product_logo_youtube_color_144", CustomIconRole.SPLASH));
    }

    @Test public void matchesArbitraryHeaderNamesWithoutMixingVariants() throws Exception {
        for (String premium : List.of("", "premium_")) {
            for (String theme : List.of("light", "dark")) {
                String path = "pack/drawable-xhdpi/ANY_" + premium + "HEADER_brand_" + theme + ".PNG";
                file(path);
            }
        }
        var files = index();
        for (String premium : List.of("", "premium_")) {
            for (String theme : List.of("light", "dark")) {
                String source = "yt_" + premium + "wordmark_header_" + theme;
                assertEquals("pack/drawable-xhdpi/ANY_" + premium + "HEADER_brand_" + theme + ".PNG",
                    files.findArtwork("drawable-xhdpi", "generated_" + source, source, CustomIconRole.HEADER));
            }
        }
        assertNull(files.findArtwork("drawable-hdpi", "target", "yt_wordmark_header_light", CustomIconRole.HEADER));
    }

    @Test public void doesNotSubstituteWrongHeaderThemeOrPremiumVariant() throws Exception {
        file("drawable/brand_header_premium_dark.png");
        assertNull(index().findArtwork("drawable", "target", "yt_wordmark_header_dark", CustomIconRole.HEADER));
        assertNull(index().findArtwork("drawable", "target", "yt_premium_wordmark_header_light", CustomIconRole.HEADER));
    }

    @Test public void matchesArbitrarySplashLauncherAndMusicHeaderNames() throws Exception {
        file("drawable/brand_SPLASH_release.PNG");
        file("drawable/brand_HEADER_release.PNG");
        file("mipmap-mdpi/brand_LAUNCHER_release.PNG");
        file("mipmap-anydpi/brand_LAUNCHER_release.XML");
        var files = index();
        assertEquals("drawable/brand_SPLASH_release.PNG", files.findArtwork("drawable",
            "target", "product_logo_youtube_color_144", CustomIconRole.SPLASH));
        assertEquals("drawable/brand_HEADER_release.PNG", files.findArtwork("drawable",
            "target", "action_bar_logo", CustomIconRole.HEADER));
        assertEquals("mipmap-mdpi/brand_LAUNCHER_release.PNG",
            files.findLauncher("mipmap-mdpi", List.of("ic_launcher")));
        assertEquals("mipmap-anydpi/brand_LAUNCHER_release.XML",
            files.findLauncher("mipmap-anydpi", List.of("ic_launcher")));
    }

    @Test public void roleMatchingKeepsExactNamePriorityAndRejectsUnsupportedFiles() throws Exception {
        file("drawable/a_splash.png");
        file("drawable/product_logo_youtube_color_144.png");
        file("mipmap-mdpi/a_launcher.png");
        file("mipmap-mdpi/ic_launcher.png");
        assertEquals("drawable/product_logo_youtube_color_144.png", index().findArtwork("drawable",
            "target", "product_logo_youtube_color_144", CustomIconRole.SPLASH));
        assertEquals("mipmap-mdpi/ic_launcher.png", index().findLauncher("mipmap-mdpi", List.of("ic_launcher")));
        file("drawable-hdpi/header_light.svg");
        file("drawable-hdpi/splash.xml");
        file("mipmap-hdpi/launcher.webp");
        assertNull(index().findArtwork("drawable-hdpi", "target", "header_light", CustomIconRole.HEADER));
        assertNull(index().findArtwork("drawable-hdpi", "target", "splash", CustomIconRole.SPLASH));
        assertNull(index().findLauncher("mipmap-hdpi", List.of("ic_launcher")));
    }

    @Test public void findsRenamedSplashXmlForValidatedAnimationCopying() throws Exception {
        file("drawable/brand_SPLASH_release.XML");
        assertEquals("drawable/brand_SPLASH_release.XML",
            index().findSplashAnimation("drawable", List.of("revanced_custom_branding_splash_custom", "avd_anim")));
        file("drawable/avd_anim.xml");
        assertEquals("drawable/avd_anim.xml",
            index().findSplashAnimation("drawable", List.of("revanced_custom_branding_splash_custom", "avd_anim")));
    }

}
