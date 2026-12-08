package app.morphe.extension.youtube.shared;

/** JVM boundary for accessors implemented in the target APK by the patcher. */
public final class RootViewFields {
    public static String browseId(Object instance) { return (String) instance; }
    public static String searchQuery(Object instance) { return (String) instance; }
}
