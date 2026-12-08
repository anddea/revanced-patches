#!/usr/bin/env python3
"""Exercise the production header lifecycle and icon hooks with a queued fake UI."""
from pathlib import Path
import os
import subprocess
import tempfile

ROOT = Path(__file__).resolve().parents[2]
SOURCE = ROOT / 'shared/common/src/main/java/app/morphe/extension/youtube/patches/components/CommentsSearchFilter.java'


def method(source, signature):
    start = source.index(signature)
    opening = source.index('{', start)
    depth, end = 1, opening + 1
    while depth:
        depth += (source[end] == '{') - (source[end] == '}')
        end += 1
    return source[start:end].replace('@Nullable ', '')


source = SOURCE.read_text()
start = source.index('    private static final String[] COMMENTS_PANEL_ID_PREFIXES')
constants = source[start:source.index(';', start) + 1]
hooks = '\n'.join(method(source, signature) for signature in (
    'public static void onPanelHeaderBound(',
    'private static void updateSearchButton(',
    'static boolean isCommentsPanel(',
    'private static Drawable getSearchButtonIcon(',
    'private static void updateSearchButtonIcon(',
))
java = '''
import java.util.*;
import java.util.function.Supplier;
public class CommentsSearchTest {
    static final String SEARCH_BUTTON_TAG = "revanced_search_comments_button";
    static boolean USE_BOLD_ICONS, searching;
    static boolean isSearching() { return searching; }
    static class View {
        static final int GONE=8, VISIBLE=0;
        ViewGroup parent;
        int visibility=VISIBLE;
        Object getParent() { return parent; }
        void setVisibility(int value) { visibility=value; }
    }
    static class ViewGroup extends View {
        View button;
        final List<Runnable> posted = new ArrayList<>();
        View findViewWithTag(String tag) { return button; }
        View getChildAt(int i) { return null; }
        boolean post(Runnable action) { posted.add(action); return true; }
        void dispatch() {
            var copy = new ArrayList<>(posted); posted.clear();
            copy.forEach(Runnable::run);
        }
    }
    static class ImageView extends View {
        Drawable icon;
        void setImageDrawable(Drawable value) { icon=value; }
    }
    static class Button extends ViewGroup {
        final ImageView image = new ImageView();
        @Override View getChildAt(int i) { return image; }
    }
    static class Drawable {
        int tint;
        boolean mutated;
        Drawable mutate() { var copy=new Drawable(); copy.mutated=true; return copy; }
        void setTint(int value) { tint=value; }
    }
    static class Flag { boolean value; boolean getValue() { return value; } }
    static class PlayerButtonsSettings { static final Flag searchComments=new Flag(); }
    static class EngagementPanel {
        static String id;
        static String getLastOpenedPanelId() { return id; }
    }
    static class StringUtils {
        static boolean startsWithAny(String value, String[] prefixes) {
            if(value==null) return false;
            return Arrays.stream(prefixes).anyMatch(value::startsWith);
        }
    }
    static class Logger {
        static void printException(Supplier<String> message, Exception ex) { throw new AssertionError(ex); }
    }
    static class ThemeUtils {
        static int foreground;
        static int getAppForegroundColor() { return foreground; }
    }
    static class ResourceUtils {
        static String requested;
        static boolean missing;
        static final Drawable shared=new Drawable();
        static Drawable getDrawable(String name) { requested=name; return missing?null:shared; }
    }
    static int created;
    static View createSearchButton(ViewGroup header, View close) {
        created++;
        return header.button=new Button();
    }
''' + constants + '\n' + hooks + '''
    static int checks;
    static void check(boolean ok) { checks++; if(!ok) throw new AssertionError("check "+checks); }
    public static void main(String[] args) {
        PlayerButtonsSettings.searchComments.value=true;
        var header=new ViewGroup();
        var close=new View(); close.parent=header;
        onPanelHeaderBound(null);
        onPanelHeaderBound(new View());
        for(String id: new String[]{"comment-item-section", "engagement-panel-comments-section",
                "post-comments-UgExample", "shorts-comments-panel"}) {
            check(isCommentsPanel(id));
            EngagementPanel.id=id;
            onPanelHeaderBound(close);
            if(header.button!=null) check(header.button.visibility==View.GONE);
            header.dispatch();
            check(header.button.visibility==View.VISIBLE);
            check(created==1);
        }
        for(String id: new String[]{null, "", "video-description-ep-identifier",
                "engagement-panel-macro-markers-description-chapters", "engagement-panel-searchable-transcript",
                "live-chat-panel", "comment-replies-item-section", "engagement-panel-comment-replies-section",
                "description-comment-item-section", "unknown-panel"}) {
            check(!isCommentsPanel(id));
            EngagementPanel.id="engagement-panel-comments-section";
            onPanelHeaderBound(close);
            check(header.button.visibility==View.GONE);
            EngagementPanel.id=id;
            header.dispatch();
            check(header.button.visibility==View.GONE);
        }
        // Identity is set after binding; use the current identity at dispatch.
        EngagementPanel.id="video-description-ep-identifier";
        onPanelHeaderBound(close);
        EngagementPanel.id="shorts-comments-panel";
        header.dispatch();
        check(header.button.visibility==View.VISIBLE);
        onPanelHeaderBound(close);
        PlayerButtonsSettings.searchComments.value=false;
        header.dispatch();
        check(header.button.visibility==View.GONE);
        header.button.visibility=View.VISIBLE;
        onPanelHeaderBound(close);
        check(header.button.visibility==View.GONE && header.posted.isEmpty());
        header.button=null;
        PlayerButtonsSettings.searchComments.value=true;
        EngagementPanel.id="video-description-ep-identifier";
        onPanelHeaderBound(close); header.dispatch();
        check(header.button==null && created==1);
        for(boolean bold:new boolean[]{false,true})
        for(boolean active:new boolean[]{false,true})
        for(int foreground:new int[]{0xff111111,0xffeeeeee}) {
            USE_BOLD_ICONS=bold; searching=active; ThemeUtils.foreground=foreground;
            var icon=getSearchButtonIcon(active);
            check(icon.mutated && icon.tint==foreground);
            check(ResourceUtils.shared.tint==0);
            check(ResourceUtils.requested.equals("revanced_search_comments_button"+(active?"_active":"")+(bold?"_bold":"")));
            var button=new Button(); updateSearchButtonIcon(button);
            check(button.image.icon.tint==foreground);
        }
        ResourceUtils.missing=true;
        check(getSearchButtonIcon(false)==null);
        updateSearchButtonIcon(new Button());
        System.out.println("Comment search: "+checks+" checks passed");
    }
}
'''
with tempfile.TemporaryDirectory(prefix='rvx-comment-search-tests-') as directory:
    output = Path(directory)
    (output / 'CommentsSearchTest.java').write_text(java)
    java_home = os.environ.get('JAVA_HOME')
    def tool(name):
        return str(Path(java_home) / 'bin' / name) if java_home else name
    subprocess.run([tool('javac'), '-d', str(output), str(output / 'CommentsSearchTest.java')], check=True)
    subprocess.run([tool('java'), '-cp', str(output), 'CommentsSearchTest'], check=True)
