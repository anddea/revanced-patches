/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/1972
 * https://github.com/MorpheApp/morphe-patches/pull/2763
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.extension.youtube.patches.components;

import app.reseam.runtime.ToggleValue;
import app.reseam.runtime.TextValue;
import app.morphe.extension.shared.settings.SettingValues;
import app.morphe.extension.youtube.settings.AisListSettings;
import android.net.Uri;

import androidx.annotation.Nullable;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicLong;

import app.morphe.extension.shared.utils.ByteTrieSearch;
import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.TrieSearch;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.shared.patches.components.BufferHideStatsTracker;
import app.morphe.extension.shared.patches.components.BufferPhraseFilter;
import app.morphe.extension.shared.patches.components.StringFilterGroup;
import app.morphe.extension.youtube.patches.utils.requests.AiSListRequester;
import app.morphe.extension.youtube.shared.NavigationBar;
import app.morphe.extension.youtube.shared.PlayerType;

@SuppressWarnings({"unused", "unchecked"})
public final class AiSListFilter extends BufferPhraseFilter {

    private volatile ByteTrieSearch blocklistSearch;
    private volatile ByteTrieSearch warnlistSearch;
    private volatile String lastBlocklistParsed;
    private volatile String lastWarnlistParsed;

    private final AtomicLong lastRefreshCheckMs = new AtomicLong(0);

    /**
     * @return If the start and end indexes are not surrounded by other handle characters.
     *         YouTube handles can contain letters, numbers, underscores, hyphens, dots, and middle dots.
     */
    private static boolean keywordMatchIsWholeHandle(byte[] text, int keywordStartIndex, int keywordLength) {
        // No need to check before the match because handles starts with @ which is always the start.
        final Integer codePointAfter = getUtf8CodePointAt(text, keywordStartIndex + keywordLength);
        //noinspection RedundantIfStatement
        if (codePointAfter != null && isHandleCharacter(codePointAfter)) {
            return false;
        }

        return true;
    }

    /**
     * @return A copy of the bytes with the ASCII upper case letters in lower case.
     *         Handles are matched without case, as YouTube resolves them that way and the list
     *         does not always have the case the channel shows, such as @thecatfamilyworld
     *         for @TheCatFamilyWorld.
     */
    private static byte[] toLowerCaseAscii(byte[] bytes) {
        byte[] lowerCase = new byte[bytes.length];
        for (int i = 0; i < bytes.length; i++) {
            final byte b = bytes[i];
            lowerCase[i] = b >= 'A' && b <= 'Z'
                    ? (byte) (b + ('a' - 'A'))
                    : b;
        }
        return lowerCase;
    }

    private static boolean isHandleCharacter(int codePoint) {
        // A URL encoded character, such as of a handle that only starts with a handle of the list.
        return codePoint == '%' ||
                Character.isLetter(codePoint) ||
                Character.isDigit(codePoint) ||
                codePoint == '_' ||
                codePoint == '-' ||
                codePoint == '.' ||
                codePoint == '·';
    }


    public AiSListFilter() {
        super();
        reparseIfNeeded();
    }

    @Override
    protected void reparseIfNeeded() {
        // Skip network fetch and buffer parse while every scope toggle is off.
        if (!AisListSettings.hideAislistBlocklistHome.getValue()
                && !AisListSettings.hideAislistBlocklistSearch.getValue()
                && !AisListSettings.hideAislistWarnlistHome.getValue()
                && !AisListSettings.hideAislistWarnlistSearch.getValue()) {
            return;
        }

        final long now = System.currentTimeMillis();
        final long lastCheck = lastRefreshCheckMs.get();
        if (now - lastCheck > AiSListRequester.REFRESH_CHECK_INTERVAL_MS
                && lastRefreshCheckMs.compareAndSet(lastCheck, now)) {
            Utils.runOnBackgroundThread(AiSListRequester::fetchAndStore);
        }

        String currentBlocklist = AisListSettings.aislistBlocklistCache.getValue();
        //noinspection StringEquality
        if (currentBlocklist != lastBlocklistParsed) {
            parseBlocklist(currentBlocklist);
        }

        String currentWarnlist = AisListSettings.aislistWarnlistCache.getValue();
        //noinspection StringEquality
        if (currentWarnlist != lastWarnlistParsed) {
            parseWarnlist(currentWarnlist);
        }
    }

    /** The list a channel is on. */
    public enum ListedIn {
        BLOCKLIST,
        WARNLIST
    }

    /**
     * @return The list the handle is on, or null if it is on neither.
     *         The cached text is scanned directly because the search tries are only
     *         built while a scope toggle is on.
     */
    @Nullable
    public static ListedIn listContainingHandle(String handle) {
        if (containsHandle(AisListSettings.aislistBlocklistCache.getValue(), handle)) {
            return ListedIn.BLOCKLIST;
        }
        if (containsHandle(AisListSettings.aislistWarnlistCache.getValue(), handle)) {
            return ListedIn.WARNLIST;
        }
        return null;
    }

    private static boolean containsHandle(String list, String handle) {
        final int handleLength = handle.length();
        final int listLength = list.length();

        int lineStart = 0;
        while (lineStart < listLength) {
            int lineEnd = list.indexOf('\n', lineStart);
            if (lineEnd < 0) {
                lineEnd = listLength;
            }

            int end = lineEnd;
            while (end > lineStart && Character.isWhitespace(list.charAt(end - 1))) {
                end--;
            }

            // Handles are compared without case because YouTube resolves them that way.
            if (end - lineStart == handleLength
                    && list.regionMatches(true, lineStart, handle, 0, handleLength)) {
                return true;
            }

            lineStart = lineEnd + 1;
        }

        return false;
    }

    private synchronized void parseBlocklist(String raw) {
        //noinspection StringEquality
        if (raw == lastBlocklistParsed) return;
        blocklistSearch = parseList(raw, "blocklist");
        lastBlocklistParsed = raw;
    }

    private synchronized void parseWarnlist(String raw) {
        //noinspection StringEquality
        if (raw == lastWarnlistParsed) return;
        warnlistSearch = parseList(raw, "warnlist");
        lastWarnlistParsed = raw;
    }

    @Nullable
    private static ByteTrieSearch parseList(String raw, String tag) {
        if (raw == null || raw.isBlank()) return null;

        ByteTrieSearch search = new ByteTrieSearch();
        int count = 0;
        for (String line : raw.split("\n")) {
            line = line.stripTrailing();
            if (line.isEmpty() || line.charAt(0) == '!') continue;
            // Only @handles are matched. UC channel IDs are dropped because they also
            // appear in unrelated URLs in the buffer (thumbnails, related-video endpoints)
            // and cannot be reliably distinguished without a URL-prefix match.
            if (line.charAt(0) != '@') continue;

            final String handle = line;
            TrieSearch.TriePatternMatchedCallback<byte[]> callback =
                    (textSearched, startIndex, matchLength, callbackParam) -> {
                        // Don't block on partial match so blocklist value of @alex does not filter @alex.notspam
                        if (!keywordMatchIsWholeHandle(textSearched, startIndex, matchLength)) {
                            return false;
                        }
                        ((MutableReference<String>) callbackParam).value = handle;
                        return true;
                    };
            search.addPattern(toLowerCaseAscii(handle.getBytes(StandardCharsets.UTF_8)), callback);

            // The buffer has the characters of a handle that are not ASCII URL encoded, such as
            // %C3%B3 for an o with an accent, but the list has some of them as they are.
            String encodedHandle = Uri.encode(handle, "@");
            if (!encodedHandle.equals(handle) && handle.indexOf('%') < 0) {
                search.addPattern(toLowerCaseAscii(encodedHandle.getBytes(StandardCharsets.US_ASCII)), callback);
            }
            count++;
        }

        final int total = count;
        Logger.printDebug(() -> "AiSList " + tag + ": parsed: " + total
                + " handles: " + search.getEstimatedMemorySize() + " KB");
        return count == 0 ? null : search;
    }

    @Override
    protected boolean isActiveForFeedContext() {
        // Any feed-scope toggle enables the base's guard; matchBuffer performs the per-list check.
        return blocklistActiveForFeedContext() || warnlistActiveForFeedContext();
    }

    private static boolean blocklistActiveForFeedContext() {
        return activeFor(AisListSettings.hideAislistBlocklistHome, AisListSettings.hideAislistBlocklistSearch);
    }

    private static boolean warnlistActiveForFeedContext() {
        return activeFor(AisListSettings.hideAislistWarnlistHome, AisListSettings.hideAislistWarnlistSearch);
    }

    private static boolean activeFor(ToggleValue homeSetting, ToggleValue searchSetting) {
        // Player fullscreen: treat under-video results as home.
        if (PlayerType.getCurrent().isMaximizedOrFullscreen()) {
            return homeSetting.getValue();
        }
        if (NavigationBar.isSearchBarActive()) {
            return searchSetting.getValue();
        }
        NavigationBar.NavigationButton nav = NavigationBar.NavigationButton.getSelectedNavigationButton();
        // Unknown tab defaults to home; other tabs (Subscriptions, Library, Notifications) are skipped.
        if (nav == null || nav == NavigationBar.NavigationButton.HOME) return homeSetting.getValue();
        return false;
    }

    @Override
    @Nullable
    protected String matchBuffer(byte[] buffer, StringFilterGroup matchedGroup) {
        ByteTrieSearch bl = blocklistSearch;
        final boolean blActive = bl != null && blocklistActiveForFeedContext();
        ByteTrieSearch wl = warnlistSearch;
        final boolean wlActive = wl != null && warnlistActiveForFeedContext();
        if (!blActive && !wlActive) {
            return null;
        }

        // The handles of the lists are in lower case.
        byte[] lowerCaseBuffer = toLowerCaseAscii(buffer);

        if (blActive) {
            MutableReference<String> ref = new MutableReference<>();
            if (bl.matches(lowerCaseBuffer, ref)) {
                recordHide(matchedGroup, buffer);
                return ref.value;
            }
        }

        if (wlActive) {
            MutableReference<String> ref = new MutableReference<>();
            if (wl.matches(lowerCaseBuffer, ref)) {
                recordHide(matchedGroup, buffer);
                return ref.value;
            }
        }

        return null;
    }

    private void recordHide(StringFilterGroup matchedGroup, byte[] buffer) {
        Source source = detectSource(matchedGroup);
        String videoId = extractVideoIdFromBuffer(buffer);
        // If ID extraction fails the hide still happens; only stats are skipped
        // to avoid double-counting the same card as it re-enters the viewport.
        if (videoId == null) return;

        if (sharedTracker.recordHide(videoId, source, System.currentTimeMillis())) {
            TextValue counter = allTimeCounterFor(source);
            if (counter != null) SettingValues.save(counter, SettingValues.longValue(counter) + 1);
        }
    }

    private Source detectSource(StringFilterGroup matchedGroup) {
        // Player fullscreen: treat under-video results as home (mirrors activeFor).
        if (PlayerType.getCurrent().isMaximizedOrFullscreen()) return Source.HOME;
        if (NavigationBar.isSearchBarActive()) return Source.SEARCH;
        NavigationBar.NavigationButton nav = NavigationBar.NavigationButton.getSelectedNavigationButton();
        return nav == NavigationBar.NavigationButton.SUBSCRIPTIONS ? Source.SUBSCRIPTIONS : Source.HOME;
    }

    @Nullable
    private static TextValue allTimeCounterFor(Source source) {
        return switch (source) {
            case HOME -> AisListSettings.aislistHideCountHome;
            case SEARCH -> AisListSettings.aislistHideCountSearch;
            // Subscription feed and comments are not filtered by AiSList, so no counter exists.
            case SUBSCRIPTIONS, COMMENTS -> null;
        };
    }

    /** Returns the total 24h hide count across all sources. */
    public static int hidesInLast24Hours() {
        return sharedTracker.totalSize(System.currentTimeMillis());
    }

    /** Returns the 24h hide count for a given source. */
    public static int hidesInLast24Hours(Source source) {
        return sharedTracker.sourceSize(source, System.currentTimeMillis());
    }

    /** Clears the 24h tracker. Called from the reset dialogs. */
    public static void resetHidesTracker() {
        sharedTracker.reset();
    }

    /** Shared static reference so the UI can query without holding a filter instance. */
    private static final BufferHideStatsTracker sharedTracker =
            new BufferHideStatsTracker(AisListSettings.aislistHides24h);

    @Override
    protected void onHideConfirmed(String matched) {
        // Stats already recorded inside matchBuffer where the buffer and matched group are available.
    }
}
