/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/3942
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 * Modified by lavinhoque33, 2026: bind every panel header and theme search icons.
 * Adapted to Reseam, 2026-12-09.
 */

package app.morphe.extension.youtube.patches.components;

import app.morphe.extension.youtube.settings.YouTubeSettingsStrings;
import app.reseam.runtime.Export;

import app.morphe.extension.youtube.settings.PlayerButtonsSettings;
import static app.morphe.extension.youtube.settings.YouTubeActivityHook.USE_BOLD_ICONS;
import static app.morphe.extension.youtube.utils.ExtendedUtils.IS_20_22_OR_GREATER;

import android.app.Dialog;
import android.content.Context;
import android.graphics.drawable.Drawable;
import android.text.InputType;
import android.util.Pair;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;

import androidx.annotation.Nullable;

import org.apache.commons.lang3.StringUtils;

import java.lang.ref.WeakReference;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.ResourceUtils;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.shared.patches.components.Filter;
import app.morphe.extension.shared.patches.components.LegacyLithoFilterPatch;
import app.morphe.extension.shared.patches.components.StringFilterGroup;
import app.morphe.extension.shared.ui.CustomDialog;
import app.morphe.extension.shared.ui.Dim;
import app.morphe.extension.youtube.shared.VideoInformation;
import app.morphe.extension.youtube.shared.EngagementPanel;
import app.morphe.extension.youtube.utils.ThemeUtils;

/**
 * Shows only the comments that contain the searched words.
 * <p>
 * YouTube has no search of comments, so only the comments that are loaded are searched.
 * Comments are filtered when they are loaded, so after a search the comments are reloaded,
 * as when the sort order is changed.
 * As the hidden comments do not fill the list, scrolling loads the next comments sooner.
 */
@SuppressWarnings("unused")
public final class CommentsSearchFilter extends Filter {

    private static final String SEARCH_BUTTON_TAG = "revanced_search_comments_button";

    /**
     * Start of the ids of the comments panels of videos, posts and Shorts. Newer app versions use
     * the first id for videos, and the id of the panel of a post ends with the id of the post.
     * Other panels with "comment" in their id are not searched, such as the replies of a comment,
     * which open in a panel of their own.
     */
    private static final String[] COMMENTS_PANEL_ID_PREFIXES = {
            "comment-item-section",
            "engagement-panel-comments-section",
            "post-comments-",
            "shorts-comments-panel"
    };

    /**
     * Words and phrases of the search, all of which a comment must contain, or empty if not searching.
     */
    private static volatile List<String> searchTerms = Collections.emptyList();
    private static volatile String searchText = "";
    /**
     * The search applies only to the comments of the video it was made for.
     */
    private static volatile String searchVideoId = "";

    private static final String COMMENT_THREAD_PATH = "comment_thread.e";
    /**
     * Older thread buffers contain only the wrapper and reply button. The nested comment
     * buffer owns the author and text, so rejecting the wrapper would hide every result.
     */
    private static final String COMMENT_PATH = IS_20_22_OR_GREATER
            ? COMMENT_THREAD_PATH : "comment.e";

    /**
     * Shortest text of a buffer that is taken as an id, such as the id of a comment
     * or the token that loads its replies.
     */
    private static final int MIN_ID_LENGTH = 24;
    private static final int MAX_IDS_PER_COMMENT = 40;
    private static final int MAX_IDS = 4000;

    private static final Pattern SEARCH_TERM_PATTERN = Pattern.compile("\"([^\"]*)\"|(\\S+)");

    /**
     * The comment of each thread is laid out from its outermost component to its innermost.
     * Each component has a buffer of its own, and only the buffer of the outermost component
     * holds all of the comment, such as its author and its text. The comment is shown or hidden
     * as a whole by the outermost component, and its inner components are never hidden alone.
     * <p>
     * Litho lays out on more than one thread, so each thread keeps its own comment.
     */
    private static final ThreadLocal<CommentDecision> lastComment = new ThreadLocal<>();

    /**
     * Comments of the ids found in their buffers. The button that shows the replies of a comment
     * is not inside the comment, and it's found by the ids it shares with its comment,
     * as it can be laid out apart from its comment, such as when scrolling back to it.
     */
    private static final Map<String, CommentDecision> commentIds = Collections.synchronizedMap(
            Utils.createSizeRestrictedMap(MAX_IDS));

    /**
     * Section lists by their list view, to reload the comments of the panel that is searched.
     */
    private static final Map<View, WeakReference<Object>> sectionLists =
            Collections.synchronizedMap(new WeakHashMap<>());

    /**
     * Marks an id found in comments that are shown and in comments that are hidden,
     * such as an id of the layout, which tells nothing of the comment.
     */
    private static final CommentDecision AMBIGUOUS_ID = new CommentDecision("", Collections.emptyList(), false);

    private static final class CommentDecision {
        final String path;
        final List<String> terms;
        final boolean hidden;
        /**
         * If the replies of the hidden comment, which are laid out after it, are not yet hidden.
         */
        boolean hideReplies;

        CommentDecision(String path, List<String> terms, boolean hidden) {
            this.path = path;
            this.terms = terms;
            this.hidden = hidden;
            this.hideReplies = hidden;
        }
    }

    private final StringFilterGroup commentThread = new StringFilterGroup(
            PlayerButtonsSettings.searchComments,
            COMMENT_PATH
    );

    /**
     * The button that shows the replies of a comment is not inside the comment.
     */
    private final StringFilterGroup commentReplies = new StringFilterGroup(
            PlayerButtonsSettings.searchComments,
            "repl"
    );

    public CommentsSearchFilter() {
        addPathCallbacks(commentThread, commentReplies);
    }

    /**
     * Searches each comment's own buffer on older targets as well as the modern Litho bridge.
     */
    @Override
    public boolean useModernFilterDataInLegacyBridge() {
        return true;
    }

    @Override
    public boolean isFiltered(String path,
                              String identifier,
                              String accessibility,
                              byte[] buffer,
                              StringFilterGroup matchedGroup,
                              FilterContentType contentType,
                              int contentIndex) {
        List<String> terms = searchTerms;
        if (terms.isEmpty() || !isSearchForCurrentVideo()) {
            return false;
        }

        if (!IS_20_22_OR_GREATER && matchedGroup == commentThread
                && !isCommentRoot(path, contentIndex)) {
            // Legacy conversion visits children before their parent. Search only the complete
            // comment root, so a previous comment's decision cannot be inherited by a new child.
            return false;
        }

        // The legacy parser buffer can belong to a different component. The converter hook
        // supplies the current FlatBuffer, including on versions before the v20.21 bridge.
        if (!IS_20_22_OR_GREATER) {
            buffer = LegacyLithoFilterPatch.getDirectProtoBuffer();
        }

        CommentDecision last = lastComment.get();

        if (matchedGroup == commentReplies) {
            if (path.contains(COMMENT_PATH)) {
                return false; // Part of a comment.
            }
            return isRepliesHidden(path, buffer, terms, last);
        }

        if (last != null && last.terms == terms
                && path.length() > last.path.length() && path.startsWith(last.path)) {
            // Inner component of the comment that was already searched.
            return last.hidden;
        }

        if (buffer.length == 0) {
            return false; // Nothing to search, so the comment is left for its inner components.
        }

        // The buffer is not text, but the text of the comment is in it as UTF-8.
        String text = foldCase(new String(buffer, StandardCharsets.UTF_8));
        final boolean hidden = !containsAllTerms(text, terms);
        String commentPath = path.toString();
        CommentDecision decision = new CommentDecision(commentPath, terms, hidden);
        lastComment.set(decision);
        rememberIds(buffer, decision);
        Logger.printDebug(() -> (hidden ? "Hiding comment: " : "Showing comment: ") + commentPath);
        return hidden;
    }

    /** A root path ends after the component name, template hash, and its first layout type. */
    private static boolean isCommentRoot(String path, int contentIndex) {
        int end = contentIndex;
        for (int i = 0; i < 3; i++) {
            end = path.indexOf('|', end);
            if (end < 0) return false;
            end++;
        }
        return end == path.length();
    }

    private static boolean isRepliesHidden(CharSequence path, byte[] buffer,
                                           List<String> terms, @Nullable CommentDecision last) {
        CommentDecision comment = findCommentOfReplies(buffer, terms);
        if (comment == null) {
            // No id is shared with a comment, so the replies are of the comment laid out before them.
            if (last == null || last.terms != terms || !last.hideReplies) {
                return false;
            }
            comment = last;
        } else if (!comment.hidden) {
            return false;
        }

        comment.hideReplies = false;
        String repliesPath = path.toString();
        Logger.printDebug(() -> "Hiding replies of hidden comment: " + repliesPath);
        return true;
    }

    /**
     * @return The comment that shares an id with the replies, preferring a shown comment
     *         so the replies of a shown comment are never hidden, or null if none is found.
     */
    @Nullable
    private static CommentDecision findCommentOfReplies(byte[] buffer, List<String> terms) {
        CommentDecision hiddenComment = null;
        for (String id : findIds(buffer)) {
            CommentDecision decision = commentIds.get(id);
            if (decision == null || decision == AMBIGUOUS_ID || decision.terms != terms) {
                continue;
            }
            if (!decision.hidden) {
                return decision;
            }
            hiddenComment = decision;
        }
        return hiddenComment;
    }

    private static void rememberIds(byte[] buffer, CommentDecision decision) {
        List<String> ids = findIds(buffer);
        synchronized (commentIds) {
            for (String id : ids) {
                CommentDecision existing = commentIds.get(id);
                if (existing == AMBIGUOUS_ID) {
                    continue; // Stays ambiguous until the search changes.
                }
                if (existing == null || existing.terms != decision.terms
                        // The same comment, such as when scrolled back to, or a comment of the same result.
                        || existing.hidden == decision.hidden) {
                    commentIds.put(id, decision);
                } else {
                    commentIds.put(id, AMBIGUOUS_ID);
                }
            }
        }
    }

    /**
     * @return Texts of the buffer that look like ids, such as the id of the comment.
     */
    private static List<String> findIds(byte[] buffer) {
        List<String> ids = new ArrayList<>();
        int start = -1;
        for (int i = 0, length = buffer.length; i <= length; i++) {
            if (i < length && isIdCharacter(buffer[i])) {
                if (start < 0) start = i;
                continue;
            }
            if (start >= 0) {
                if (i - start >= MIN_ID_LENGTH) {
                    ids.add(new String(buffer, start, i - start, StandardCharsets.US_ASCII));
                    if (ids.size() >= MAX_IDS_PER_COMMENT) break;
                }
                start = -1;
            }
        }
        return ids;
    }

    private static boolean isIdCharacter(byte b) {
        return (b >= 'A' && b <= 'Z')
                || (b >= 'a' && b <= 'z')
                || (b >= '0' && b <= '9')
                || b == '-' || b == '_';
    }

    private static boolean containsAllTerms(String text, List<String> terms) {
        for (String term : terms) {
            if (!text.contains(term)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Ignores the case, and the dotted and dotless i of Turkish, whatever the language of the device.
     * Otherwise, with a Turkish device "IPHONE" is not found when searching "iphone".
     */
    private static String foldCase(String text) {
        return text.toLowerCase(Locale.ROOT)
                .replace("̇", "") // Combining dot above, left by lowercasing the dotted capital I.
                .replace('ı', 'i'); // Dotless small i.
    }

    /**
     * @return Words and quoted phrases of the search, all of which a comment must contain.
     */
    private static List<String> parseSearch(String text) {
        List<String> terms = new ArrayList<>();
        Matcher matcher = SEARCH_TERM_PATTERN.matcher(foldCase(text));
        while (matcher.find()) {
            String phrase = matcher.group(1);
            String term = phrase != null
                    ? phrase.trim().replaceAll("\\s+", " ")
                    // An unclosed quote is ignored.
                    : matcher.group(2).replace("\"", "");
            if (!term.isEmpty()) {
                terms.add(term);
            }
        }
        return terms;
    }

    private static boolean isSearchForCurrentVideo() {
        return searchVideoId.equals(VideoInformation.getVideoId());
    }

    private static boolean isSearching() {
        return !searchTerms.isEmpty() && isSearchForCurrentVideo();
    }

    private static void setSearch(String text) {
        text = text.trim();
        List<String> terms = parseSearch(text);

        // Set the video first, so a filter thread does not apply the terms to another video.
        searchVideoId = VideoInformation.getVideoId();
        searchText = text;
        searchTerms = Collections.unmodifiableList(terms);
        commentIds.clear();
        Logger.printDebug(() -> "Comments search: " + terms);
    }

    /**
     * Injection point.
     * Called when the controller of a section list is created.
     */
    @Export
    public static void onSectionListCreated(Object sectionList) {
        if (!PlayerButtonsSettings.searchComments.getValue()) {
            return;
        }

        // Older controllers initialize their view in a subclass, after this constructor hook.
        Utils.runOnMainThread(() -> {
            try {
                View listView = SectionListAccess.listView(sectionList);
                if (listView != null) {
                    sectionLists.put(listView, new WeakReference<>(sectionList));
                }
            } catch (Exception ex) {
                Logger.printException(() -> "onSectionListCreated failure", ex);
            }
        });
    }

    /**
     * Reloads the list of the panel of the search button, as when its sort order is changed,
     * so the search applies to all of its comments.
     *
     * @return If the list is reloaded.
     */
    private static boolean reloadPanelList(View searchButton) {
        Object sectionList = findPanelList(searchButton);
        if (sectionList == null) {
            Logger.printDebug(() -> "Panel list not found");
            return false;
        }
        return SectionListAccess.reload(sectionList);
    }

    /**
     * @return The shown section list closest to the view, which is the list of the panel of the view.
     */
    @Nullable
    private static Object findPanelList(View view) {
        List<ViewParent> ancestors = new ArrayList<>();
        for (ViewParent parent = view.getParent(); parent != null; parent = parent.getParent()) {
            ancestors.add(parent);
        }

        Object closestList = null;
        int closestDistance = Integer.MAX_VALUE;
        synchronized (sectionLists) {
            for (Map.Entry<View, WeakReference<Object>> entry : sectionLists.entrySet()) {
                View listView = entry.getKey();
                Object sectionList = entry.getValue().get();
                if (sectionList == null || !listView.isShown()) {
                    continue;
                }
                // The distance to the first ancestor of the view that is also an ancestor of the list.
                for (ViewParent parent = listView.getParent(); parent != null; parent = parent.getParent()) {
                    final int distance = ancestors.indexOf(parent);
                    if (distance >= 0) {
                        if (distance < closestDistance) {
                            closestDistance = distance;
                            closestList = sectionList;
                        }
                        break;
                    }
                }
            }
        }
        return closestList;
    }

    /**
     * Injection point.
     * Called on the main thread for every engagement-panel header, including panels without a subheader.
     */
    @Export
    public static void onPanelHeaderBound(@Nullable View closeButton) {
        if (closeButton == null || !(closeButton.getParent() instanceof ViewGroup header)) {
            return;
        }

        // A recycled header must not keep the old panel's button while its new identity is being set.
        View searchButton = header.findViewWithTag(SEARCH_BUTTON_TAG);
        if (searchButton != null) {
            searchButton.setVisibility(View.GONE);
        }

        if (!PlayerButtonsSettings.searchComments.getValue()) {
            return;
        }

        // The panel is opened after its header is set up. Read the current ID when this runs,
        // not the old ID at bind time, including when another panel replaces it before dispatch.
        header.post(() -> {
            try {
                updateSearchButton(header, closeButton);
            } catch (Exception ex) {
                Logger.printException(() -> "updateSearchButton failure", ex);
            }
        });
    }

    private static void updateSearchButton(ViewGroup header, View closeButton) {
        View searchButton = header.findViewWithTag(SEARCH_BUTTON_TAG);
        if (!PlayerButtonsSettings.searchComments.getValue() || !isCommentsPanel(EngagementPanel.getLastOpenedPanelId())) {
            if (searchButton != null) {
                searchButton.setVisibility(View.GONE);
            }
            return;
        }

        if (searchButton == null) {
            searchButton = createSearchButton(header, closeButton);
            if (searchButton == null) {
                return;
            }
        }

        searchButton.setVisibility(View.VISIBLE);
        updateSearchButtonIcon(searchButton);
    }

    /**
     * Replies intentionally retain their native header: only top-level comments can be searched.
     */
    static boolean isCommentsPanel(@Nullable String panelId) {
        return StringUtils.startsWithAny(panelId, COMMENTS_PANEL_ID_PREFIXES);
    }

    @Nullable
    private static View createSearchButton(ViewGroup header, View closeButton) {
        Context context = header.getContext();
        Drawable icon = getSearchButtonIcon(false);
        if (icon == null) {
            Logger.printException(() -> "Search comments drawable not found");
            return null;
        }

        ViewGroup.LayoutParams params;
        if (header instanceof LinearLayout) {
            LinearLayout.LayoutParams linearParams = new LinearLayout.LayoutParams(Dim.dp48, Dim.dp48);
            linearParams.gravity = Gravity.CENTER_VERTICAL;
            params = linearParams;
        } else if (header instanceof RelativeLayout && closeButton.getId() != View.NO_ID) {
            RelativeLayout.LayoutParams relativeParams = new RelativeLayout.LayoutParams(Dim.dp48, Dim.dp48);
            relativeParams.addRule(RelativeLayout.START_OF, closeButton.getId());
            // The header can include a search/tag link above the title row. Align with
            // the close button rather than centering across the entire expanded header.
            relativeParams.addRule(RelativeLayout.ALIGN_TOP, closeButton.getId());
            relativeParams.addRule(RelativeLayout.ALIGN_BOTTOM, closeButton.getId());
            params = relativeParams;
        } else {
            Logger.printDebug(() -> "Unsupported panel header layout: " + header.getClass().getName());
            return null;
        }

        FrameLayout button = new FrameLayout(context);
        button.setTag(SEARCH_BUTTON_TAG);
        button.setContentDescription(YouTubeSettingsStrings.INSTANCE.getRevancedSearchCommentsTitle());
        button.setClickable(true);
        button.setFocusable(true);

        ImageView iconView = new ImageView(context);
        iconView.setImageDrawable(icon);
        iconView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        button.addView(iconView, new FrameLayout.LayoutParams(Dim.dp24, Dim.dp24, Gravity.CENTER));
        button.setOnClickListener(view -> showSearchDialog(view.getContext(), view));

        header.addView(button, Math.max(header.indexOfChild(closeButton), 0), params);
        return button;
    }

    /**
     * The icon of the icon style used by YouTube and the custom flyout actions, for both search states.
     * The drawables are white, so the icon is tinted to the foreground color of the app theme,
     * which keeps it visible in the light and the dark theme.
     */
    @Nullable
    private static Drawable getSearchButtonIcon(boolean active) {
        String iconName = active ? "revanced_search_comments_button_active" : "revanced_search_comments_button";
        Drawable icon = ResourceUtils.getDrawable(USE_BOLD_ICONS ? iconName + "_bold" : iconName);
        if (icon == null) {
            return null;
        }

        // Drawables of a resource share their state, so the tint is set on a copy.
        icon = icon.mutate();
        icon.setTint(ThemeUtils.getAppForegroundColor());
        return icon;
    }

    /**
     * A dot marks an active search, so it's clear why comments are missing.
     */
    private static void updateSearchButtonIcon(View searchButton) {
        if (searchButton instanceof ViewGroup group && group.getChildAt(0) instanceof ImageView iconView) {
            Drawable icon = getSearchButtonIcon(isSearching());
            if (icon != null) {
                iconView.setImageDrawable(icon);
            }
        }
    }

    private static void showSearchDialog(Context context, View searchButton) {
        try {
            EditText editText = CustomDialog.createEditText(context);
            editText.setHint(YouTubeSettingsStrings.INSTANCE.getRevancedSearchCommentsHint());
            editText.setSingleLine(true);
            editText.setInputType(InputType.TYPE_CLASS_TEXT);
            String text = isSearching() ? searchText : "";
            editText.setText(text);
            editText.setSelection(text.length());

            Pair<Dialog, LinearLayout> dialogPair = CustomDialog.create(
                    context,
                    YouTubeSettingsStrings.INSTANCE.getRevancedSearchCommentsTitle(),
                    null,
                    editText,
                    YouTubeSettingsStrings.INSTANCE.getRevancedChangeStartPageEntrySearch(),
                    () -> {
                        String newText = editText.getText().toString();
                        setSearch(newText);
                        updateSearchButtonIcon(searchButton);
                        if (!reloadPanelList(searchButton)) {
                            // Such as only quotes, which are not a search.
                            Utils.showToastLong((!isSearching() ? YouTubeSettingsStrings.INSTANCE.getRevancedSearchCommentsCleared() : YouTubeSettingsStrings.INSTANCE.getRevancedSearchCommentsApplied()));
                        }
                    },
                    () -> {},
                    YouTubeSettingsStrings.INSTANCE.getRevancedSearchCommentsClear(),
                    () -> {
                        setSearch("");
                        updateSearchButtonIcon(searchButton);
                        if (!reloadPanelList(searchButton)) {
                            Utils.showToastLong(YouTubeSettingsStrings.INSTANCE.getRevancedSearchCommentsCleared());
                        }
                    },
                    true
            );
            Dialog dialog = dialogPair.first;
            Window window = dialog.getWindow();
            if (window != null) {
                window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
            }
            editText.requestFocus();
            dialog.show();
        } catch (Exception ex) {
            Logger.printException(() -> "showSearchDialog failure", ex);
        }
    }
}
