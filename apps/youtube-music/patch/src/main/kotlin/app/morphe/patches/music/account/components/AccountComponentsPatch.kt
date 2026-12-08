/*
 * Copyright (C) 2026 anddea
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Original author(s):
 * - anddea (https://github.com/anddea)
 * - inotia00 (https://github.com/inotia00)
 *
 * Licensed under the GNU General Public License v3.0.
 *
 * ------------------------------------------------------------------------
 * GPLv3 Section 7 – Additional Terms & Attribution Requirements
 * ------------------------------------------------------------------------
 *
 * This file contains substantial original work by the author(s) listed above.
 *
 * In accordance with Section 7 of the GNU General Public License v3.0,
 * the following additional terms apply to this file:
 *
 * 1. Source Credit Preservation (Section 7(b)): This specific copyright notice
 *    and the list of original authors above must be preserved in any copy
 *    or derivative work. You may add your own copyright notice below it,
 *    but you may not remove the original one.
 *
 * 2. Origin & Modification Marking (Section 7(c)): Modified versions must be
 *    clearly marked as such (e.g., by adding a "Modified by" line or a new
 *    copyright notice) and must not be misrepresented as the original work.
 *
 * 3. Version Control Attribution (Section 7(b)): Any ports or substantial
 *    modifications must retain historical authorship credit in version control
 *    systems (e.g., Git), listing original author(s) appropriately and
 *    modifiers as committers or co-authors.
 *
 * 4. User Interface Attribution (Section 7(b)): Any works containing or
 *    derived from this material must maintain a visible credit or
 *    acknowledgment to the original author(s) within the application's
 *    user interface (e.g., in an "About" or "Credits" section).
 */

package app.morphe.patches.music.account.components

import app.morphe.extension.music.patches.account.bindings.AccountPatch
import app.morphe.patches.music.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE_MUSIC
import app.morphe.patches.music.utils.patch.PatchList.HIDE_ACCOUNT_COMPONENTS
import app.morphe.patches.music.utils.playservice.is_8_51_or_greater
import app.morphe.patches.music.utils.resourceid.channelHandle
import app.morphe.patches.music.utils.resourceid.sharedResourceIdPatch
import app.morphe.patches.music.utils.settings.CategoryType
import app.morphe.patches.music.utils.settings.SettingsRows
import app.morphe.patches.music.utils.settings.musicSettings
import app.morphe.patches.music.utils.settings.settingsPatch
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.redirectTo

private val rows = SettingsRows()

@Suppress("unused")
val accountComponentsPatch = patch(HIDE_ACCOUNT_COMPONENTS.title) {
    description(HIDE_ACCOUNT_COMPONENTS.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE_MUSIC)

    dependsOn(
        sharedResourceIdPatch,
        settingsPatch,
    )

    settings(musicSettings) { rows.sections() }

    execute {

        // region patch for hide account menu

        menuEntryFingerprint.point { invokeVirtual { name("addView") } }
            .writer(1)
            .captureAs("view")
            .next { invokeVirtual { name("setText") } }
            .captureArgumentAs("text", 1)
            .after { AccountPatch.hideAccountMenu(capture("text"), capture("view")) }

        // endregion

        // region patch for hide handle

        // account menu
        accountSwitcherAccessibilityLabelFingerprint.point { invokeVirtual { name("setTextColor") } }
            .next { invokeVirtual { name("setVisibility") } }
            .redirectTo(AccountPatch.hideHandleView)

        // account switcher
        val textViewField = channelHandleFingerprint.point { literal(channelHandle) }
            .next { opcode(Opcode.IPUT_OBJECT); field { type("Landroid/widget/TextView;") } }
            .field()

        if (!is_8_51_or_greater) {
            val isEmptyCheck = namesInactiveAccountThumbnailSizeFingerprint.points {
                opcode(Opcode.IF_NEZ)
                then { opcode(Opcode.IGET_OBJECT); field { owner(textViewField.owner); name(textViewField.name) } }
            }.all.firstOrNull()?.previous { opcode(Opcode.IF_NEZ) }
                ?: error("Could not find TextUtils.isEmpty() index")
            isEmptyCheck.captureArgumentAs("isEmpty", 0, "Z")
                .before { capture("isEmpty").assign(AccountPatch.hideHandle(capture("isEmpty"))) }
        }

        // endregion

        // region patch for hide terms container

        val footerVisibility = termsOfServiceFingerprint.point {
            invokeVirtual { name("setVisibility") }
            where { methodRef?.definingClass?.endsWith("/PrivacyTosFooter;") == true }
        }.captureArgumentAs("visibility", 1)
        footerVisibility.before { capture("visibility").assign(AccountPatch.hideTermsContainer()) }
        footerVisibility.after { capture("visibility").assign(int(0)) }

        // endregion

        rows.addSwitchPreference(CategoryType.ACCOUNT, "revanced_hide_account_menu")
        rows.addTextPreference(CategoryType.ACCOUNT, "revanced_hide_account_menu_filter_strings")
        rows.addSwitchPreference(CategoryType.ACCOUNT, "revanced_hide_account_menu_empty_component")
        if (!is_8_51_or_greater) {
            rows.addSwitchPreference(CategoryType.ACCOUNT, "revanced_hide_handle")
        } else {
            log.warn("\"Hide handle\" is not supported in this version. Use YouTube Music 8.30.54 or earlier.")
        }
        rows.addSwitchPreference(CategoryType.ACCOUNT, "revanced_hide_terms_container")

        HIDE_ACCOUNT_COMPONENTS.markIncluded()

    }
}
