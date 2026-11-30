package app.morphe.extension.shared.patches;

import app.morphe.extension.shared.settings.BaseAppSettings;
import android.annotation.SuppressLint;
import android.support.v7.widget.RecyclerView;
import android.view.View;
import android.widget.LinearLayout;

import app.reseam.runtime.Export;
import j$.util.Optional;

@SuppressWarnings({"unused", "SameParameterValue"})
public class CommentsPanelPatch {
    private static final boolean ENABLE_COMMENTS_SCROLL_TOP =
            BaseAppSettings.enableCommentsScrollTop.getValue();
    private static final boolean HIDE_COMMENTS_INFORMATION_BUTTON =
            BaseAppSettings.hideCommentsInformationButton.getValue();
    @SuppressLint("StaticFieldLeak")
    private static RecyclerView recyclerView;

    /**
     * Injection point.
     *
     * @param engagementPanel        Engagement panel whose RecyclerView the panel content is bound to.
     * @param engagementPanelMessage Message of the engagement panel that is bound.
     */
    @Export
    public static void onEngagementPanelBound(Object engagementPanel, Object engagementPanelMessage) {
        if (!ENABLE_COMMENTS_SCROLL_TOP) {
            return;
        }
        String engagementPanelId = CommentsPanelActions.engagementPanelId(engagementPanelMessage);
        if (engagementPanelId == null || !engagementPanelId.contains("comment")) {
            return;
        }
        Optional<?> commentsRecyclerView = CommentsPanelActions.recyclerView(engagementPanel);
        if (commentsRecyclerView.isPresent()) {
            onCommentsCreate((RecyclerView) commentsRecyclerView.get());
        }
    }

    /**
     * Injection point.
     */
    @Export
    public static void hideInformationButton(View view) {
        if (HIDE_COMMENTS_INFORMATION_BUTTON) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, 0);
            view.setLayoutParams(lp);
        }
    }

    /**
     * @param commentsRecyclerView The parent view to which the comment views are bound.
     */
    private static void onCommentsCreate(RecyclerView commentsRecyclerView) {
        recyclerView = commentsRecyclerView;
    }

    /**
     * Injection point.
     *
     * @param view Engagement panel title.
     */
    @Export
    public static void setContentHeader(View view) {
        if (ENABLE_COMMENTS_SCROLL_TOP) {
            view.setOnClickListener(v -> {
                if (recyclerView != null) {
                    CommentsPanelActions.smoothScrollToPosition(recyclerView, 0);
                }
            });
        }
    }
}