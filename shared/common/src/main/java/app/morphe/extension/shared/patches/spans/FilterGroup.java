package app.morphe.extension.shared.patches.spans;

import androidx.annotation.NonNull;

import app.reseam.runtime.ToggleValue;

public abstract class FilterGroup<T> {
    final static class FilterGroupResult {
        private ToggleValue setting;
        private int matchedIndex;
        // In the future it might be useful to include which pattern matched,
        // but for now that is not needed.

        FilterGroupResult() {
            this(null, -1);
        }

        FilterGroupResult(ToggleValue setting, int matchedIndex) {
            setValues(setting, matchedIndex);
        }

        public void setValues(ToggleValue setting, int matchedIndex) {
            this.setting = setting;
            this.matchedIndex = matchedIndex;
        }

        /**
         * A null value if the group has no setting,
         * or if no match is returned from {@link FilterGroupList#check(Object)}.
         */
        public ToggleValue getSetting() {
            return setting;
        }

        public boolean isFiltered() {
            return matchedIndex >= 0;
        }
    }

    protected final ToggleValue setting;
    protected final T[] filters;

    /**
     * Initialize a new filter group.
     *
     * @param setting The associated setting.
     * @param filters The filters.
     */
    @SafeVarargs
    public FilterGroup(final ToggleValue setting, final T... filters) {
        this.setting = setting;
        this.filters = filters;
        if (filters.length == 0) {
            throw new IllegalArgumentException("Must use one or more filter patterns (zero specified)");
        }
    }

    public boolean isEnabled() {
        return setting == null || setting.getValue();
    }

    /**
     * @return If {@link FilterGroupList} should include this group when searching.
     * Reseam settings do not tell whether they take effect only after a restart, so every group is
     * searched and {@link #isEnabled()} decides on each match.
     */
    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    public boolean includeInSearch() {
        return true;
    }

    @NonNull
    @Override
    public String toString() {
        return getClass().getSimpleName() + ": " + (setting == null ? "(null setting)" : setting);
    }

    public abstract FilterGroupResult check(final T stack);
}
