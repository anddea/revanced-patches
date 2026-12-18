package app.morphe.patches.shared.settings

import app.reseam.patch.settings.About
import app.reseam.patch.settings.Brand
import app.reseam.patch.settings.Color
import app.reseam.patch.settings.ColorScheme
import app.reseam.patch.settings.Link
import app.reseam.patch.settings.Logo
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.Verbatim

private object RvxFiles

// Generated from the logo's #9BE40B with Material's vibrant scheme (2021 spec).
val rvxBrand = Brand(
    name = "RVX",
    light = ColorScheme(
        primary = Color.hex("#456900"),
        onPrimary = Color.hex("#FFFFFF"),
        primaryContainer = Color.hex("#A9F900"),
        onPrimaryContainer = Color.hex("#334F00"),
        secondaryContainer = Color.hex("#CFEBC1"),
        onSecondaryContainer = Color.hex("#364D2E"),
        surface = Color.hex("#F7FCE8"),
        surfaceContainerLow = Color.hex("#F1F6E2"),
        surfaceContainer = Color.hex("#ECF0DC"),
        surfaceContainerHigh = Color.hex("#E6EAD7"),
        surfaceContainerHighest = Color.hex("#E0E5D1"),
        onSurface = Color.hex("#191D11"),
        onSurfaceVariant = Color.hex("#434938"),
        outline = Color.hex("#737A66"),
        outlineVariant = Color.hex("#C3C9B3"),
        error = Color.hex("#BA1A1A"),
        onError = Color.hex("#FFFFFF"),
        errorContainer = Color.hex("#FFDAD6"),
        onErrorContainer = Color.hex("#93000A"),
        scrim = Color.hex("#000000"),
    ),
    dark = ColorScheme(
        primary = Color.hex("#94DB00"),
        onPrimary = Color.hex("#223600"),
        primaryContainer = Color.hex("#334F00"),
        onPrimaryContainer = Color.hex("#A9F900"),
        secondaryContainer = Color.hex("#364D2E"),
        onSecondaryContainer = Color.hex("#CFEBC1"),
        surface = Color.hex("#10150A"),
        surfaceContainerLow = Color.hex("#191D11"),
        surfaceContainer = Color.hex("#1D2115"),
        surfaceContainerHigh = Color.hex("#272C1F"),
        surfaceContainerHighest = Color.hex("#323629"),
        onSurface = Color.hex("#E0E5D1"),
        onSurfaceVariant = Color.hex("#C3C9B3"),
        outline = Color.hex("#8D937F"),
        outlineVariant = Color.hex("#434938"),
        error = Color.hex("#FFB4AB"),
        onError = Color.hex("#690005"),
        errorContainer = Color.hex("#93000A"),
        onErrorContainer = Color.hex("#FFDAD6"),
        scrim = Color.hex("#000000"),
    ),
    logo = Logo(Vector.svg(RvxFiles::class.java.getResource("/rvx/logo.svg")!!.readText())),
)

// The About buttons use the same 24 dp canvas and 0.75 stroke as the RVX backup icons.
private fun socialIcon(shape: String) = Vector.svg(
    """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24"
        fill="none" stroke="currentColor" stroke-width="0.75" stroke-linecap="round" stroke-linejoin="round">
        $shape
    </svg>""",
)

private val githubIcon = socialIcon(
    """<path d="M 9.5 20.4 A 8.75 8.75 0 1 1 14.5 20.4 L 14.5 17.5
        C 14.5 16.6 14.15 16.05 13.7 15.7 C 16.25 15.4 17.65 14.1 17.65 11.75
        C 17.65 10.75 17.3 9.9 16.65 9.2 C 16.85 8.45 16.8 7.45 16.45 6.65
        C 15.45 6.65 14.55 7.2 13.9 7.7 C 12.65 7.4 11.35 7.4 10.1 7.7
        C 9.45 7.2 8.55 6.65 7.55 6.65 C 7.2 7.45 7.15 8.45 7.35 9.2
        C 6.7 9.9 6.35 10.75 6.35 11.75 C 6.35 14.1 7.75 15.4 10.3 15.7
        C 9.85 16.05 9.5 16.65 9.5 17.5 L 9.5 20.4
        M 9.5 18.1 C 7 18.8 7.25 16.75 6 16.4"/>""",
)

private val telegramIcon = socialIcon(
    """<circle cx="12" cy="12" r="8.75"/>
    <path d="M 6.3 11.65 L 17.1 7.6 L 15.35 16.65
        C 15.25 17.15 14.95 17.3 14.55 17 L 11.75 14.85 L 10.3 16.25
        L 10.55 13.6 L 15.35 9.45 L 9.2 13.1 L 6.35 12.2 C 6 12.1 5.95 11.8 6.3 11.65 Z"/>""",
)

private val redditIcon = socialIcon(
    """<ellipse cx="12" cy="14.2" rx="7.35" ry="4.55"/>
    <path d="M 4.9 12.95 C 2.45 12.85 2.65 9.4 4.85 9.4 C 5.6 9.4 6.15 9.8 6.5 10.4
        M 19.1 12.95 C 21.55 12.85 21.35 9.4 19.15 9.4 C 18.4 9.4 17.85 9.8 17.5 10.4
        M 12 9.65 L 13.15 5.35 L 16.85 6.15 M 9.25 16 C 10.3 17.15 13.7 17.15 14.75 16"/>
    <circle cx="18.1" cy="6.4" r="1.2"/>
    <circle cx="9" cy="13.5" r="0.85" fill="currentColor" stroke="none"/>
    <circle cx="15" cy="13.5" r="0.85" fill="currentColor" stroke="none"/>""",
)

val rvxAbout = About(
    links = listOf(
        Link(Verbatim("GitHub"), "https://github.com/anddea/revanced-patches", githubIcon),
        Link(Verbatim("Telegram"), "https://t.me/AnddeaChat", telegramIcon),
        Link(Verbatim("Reddit"), "https://www.reddit.com/r/YTadvanced", redditIcon),
    ),
    actions = listOf(
        Link(Verbatim("RVX Wiki"), "https://github.com/anddea/revanced-patches/wiki", Vector.lucide("book-open")),
        Link(Verbatim("Translations"), "https://rvxtranslate.vercel.app/", Vector.lucide("languages")),
        Link(Verbatim("Credits"), "https://github.com/anddea/revanced-patches/wiki/Credits", Vector.lucide("users")),
    ),
)

// Keep neutral surfaces independent of the red controls in both modes.
val youtubeBrand = Brand(
    name = "RVX",
    light = ColorScheme(
        primary = Color.hex("#C40027"),
        onPrimary = Color.hex("#FFFFFF"),
        primaryContainer = Color.hex("#FFDBDE"),
        onPrimaryContainer = Color.hex("#730017"),
        secondaryContainer = Color.hex("#E8E8E8"),
        onSecondaryContainer = Color.hex("#242424"),
        surface = Color.hex("#FFFFFF"),
        surfaceContainerLow = Color.hex("#F8F8F8"),
        surfaceContainer = Color.hex("#F2F2F2"),
        surfaceContainerHigh = Color.hex("#EBEBEB"),
        surfaceContainerHighest = Color.hex("#E4E4E4"),
        onSurface = Color.hex("#151515"),
        onSurfaceVariant = Color.hex("#444444"),
        outline = Color.hex("#707070"),
        outlineVariant = Color.hex("#C6C6C6"),
        error = Color.hex("#BA1A1A"),
        onError = Color.hex("#FFFFFF"),
        errorContainer = Color.hex("#FFDAD6"),
        onErrorContainer = Color.hex("#93000A"),
        scrim = Color.hex("#000000"),
    ),
    dark = ColorScheme(
        primary = Color.hex("#FF8793"),
        onPrimary = Color.hex("#49000E"),
        primaryContainer = Color.hex("#790019"),
        onPrimaryContainer = Color.hex("#FFDADF"),
        secondaryContainer = Color.hex("#383838"),
        onSecondaryContainer = Color.hex("#F1F1F1"),
        surface = Color.hex("#0F0F0F"),
        surfaceContainerLow = Color.hex("#181818"),
        surfaceContainer = Color.hex("#212121"),
        surfaceContainerHigh = Color.hex("#292929"),
        surfaceContainerHighest = Color.hex("#333333"),
        onSurface = Color.hex("#F5F5F5"),
        onSurfaceVariant = Color.hex("#C8C8C8"),
        outline = Color.hex("#A0A0A0"),
        outlineVariant = Color.hex("#484848"),
        error = Color.hex("#FFB4AB"),
        onError = Color.hex("#690005"),
        errorContainer = Color.hex("#93000A"),
        onErrorContainer = Color.hex("#FFDAD6"),
        scrim = Color.hex("#000000"),
    ),
    logo = Logo(Vector.svg(RvxFiles::class.java.getResource("/rvx/logo_youtube.svg")!!.readText())),
)
