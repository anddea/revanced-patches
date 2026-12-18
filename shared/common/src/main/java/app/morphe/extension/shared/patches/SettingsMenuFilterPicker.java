/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/2029
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.extension.shared.patches;

import app.morphe.extension.shared.settings.SharedSettingsStrings;

import android.content.Context;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import app.morphe.extension.shared.ui.BrandUi;
import app.reseam.runtime.Export;
import app.reseam.runtime.ui.ListItem;
import app.reseam.runtime.ui.ListScreen;
import app.reseam.runtime.ui.SwitchView;
import app.reseam.runtime.ui.Ui;

/**
 * Selecting a category grays and locks its children because the filter hides descendants
 * recursively, keeping the picker state consistent with what actually gets hidden.
 */
public final class SettingsMenuFilterPicker {
    @Export
    public static void show(Context context) {
        Ui ui = BrandUi.of(context);
        ListScreen screen = ui.listScreen(SharedSettingsStrings.INSTANCE.getRevancedSettingsMenuFilterScreenTitle(), null);
        List<BaseSettingsMenuFilter.DiscoveredNode> tree = BaseSettingsMenuFilter.discoveredTree();
        if (tree.isEmpty()) {
            screen.group(null, List.of(ui.listItem(SharedSettingsStrings.INSTANCE.getRevancedSettingsMenuFilterPickerEmpty()))).show();
            return;
        }

        LinkedHashSet<String> roots = new LinkedHashSet<>();
        LinkedHashMap<String, LinkedHashSet<String>> childrenByParent = new LinkedHashMap<>();
        for (BaseSettingsMenuFilter.DiscoveredNode node : tree) {
            if (node.parent() == null) roots.add(node.title());
            else childrenByParent.computeIfAbsent(node.parent(), k -> new LinkedHashSet<>()).add(node.title());
        }

        List<Entry> entries = new ArrayList<>();
        Runnable refresh = () -> {
            Set<String> selected = new LinkedHashSet<>(BaseSettingsMenuFilter.activeFilterEntries());
            entries.forEach(entry -> entry.show(selected));
        };

        screen.group(null, List.of(ui.listItem(SharedSettingsStrings.INSTANCE.getRevancedSettingsReset()).onClick(v -> {
            BaseSettingsMenuFilter.clearFilter();
            refresh.run();
        })));
        List<ListItem> leaves = new ArrayList<>();
        for (String root : roots) {
            LinkedHashSet<String> children = childrenByParent.get(root);
            if (children == null || children.isEmpty()) {
                leaves.add(entry(ui, root, null, entries, refresh));
                continue;
            }
            List<ListItem> category = new ArrayList<>();
            category.add(entry(ui, root, null, entries, refresh));
            children.forEach(child -> category.add(entry(ui, child, root, entries, refresh)));
            screen.group(null, category);
        }
        if (!leaves.isEmpty()) screen.group(null, leaves);
        refresh.run();
        screen.show();
    }

    private static ListItem entry(Ui ui, String title, @Nullable String parent, List<Entry> entries, Runnable refresh) {
        SwitchView toggle = ui.switchView();
        ListItem item = ui.listItem(title).trailing(toggle).onClick(v -> toggle.toggle());
        toggle.setOnCheckedChangeListener((view, checked) -> {
            BaseSettingsMenuFilter.toggleInFilter(title);
            refresh.run();
        });
        entries.add(new Entry(title, parent, item, toggle));
        return item;
    }

    private record Entry(String title, @Nullable String parent, ListItem item, SwitchView toggle) {
        void show(Set<String> selectedLower) {
            boolean locked = parent != null && selectedLower.contains(parent.toLowerCase());
            toggle.setChecked(locked || selectedLower.contains(title.toLowerCase()));
            toggle.setClickable(!locked);
            item.setEnabled(!locked);
        }
    }
}
