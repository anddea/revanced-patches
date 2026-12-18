/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.extension.shared.patches;

import app.morphe.extension.shared.patches.components.ContextInterface;
import app.reseam.runtime.Export;

public final class ConversionContext {
    public static final String ELEMENT_IDENTIFIER_COMPONENT = "ComponentType";
    public static final String ELEMENT_IDENTIFIER_CONTAINER = "Container";
    public static final String ELEMENT_IDENTIFIER_LAZILY = "LazilyConvertedElement";

    /**
     * Injection point.
     */
    @Export
    public static String describe(ContextInterface context) {
        StringBuilder builder = new StringBuilder("identifierProperty=")
                .append(context.patch_getIdentifier())
                .append(' ');
        StringBuilder path = context.patch_getPathBuilder();
        if (path != null) {
            builder.append(path);
        }
        return builder.toString();
    }
}
