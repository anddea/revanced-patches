import java.util.*;
import java.util.zip.*;
import com.android.tools.smali.dexlib2.*;
import com.android.tools.smali.dexlib2.dexbacked.*;
import com.android.tools.smali.dexlib2.iface.*;
import com.android.tools.smali.dexlib2.iface.instruction.*;

/** Inspect real APK DEX, including branch targets and the preserved dispatch body. */
public class Verify {
    static final String HOOK = "Lapp/morphe/extension/youtube/patches/player/PlayerPatch;->disableAutoPlayerPopupPanels()Z";
    static String ref(Instruction i) {
        return i instanceof ReferenceInstruction r ? r.getReference().toString() : "";
    }
    static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
    static Map<String, List<Instruction>> read(String apk) throws Exception {
        var methods = new HashMap<String, List<Instruction>>();
        try (var zip = new ZipFile(apk)) {
            var entries = zip.entries();
            while (entries.hasMoreElements()) {
                var entry = entries.nextElement();
                if (!entry.getName().endsWith(".dex")) continue;
                var dex = new DexBackedDexFile(Opcodes.getDefault(), zip.getInputStream(entry).readAllBytes());
                for (var cls : dex.getClasses()) for (var method : cls.getMethods()) {
                    if (method.getImplementation() == null) continue;
                    var code = new ArrayList<Instruction>();
                    method.getImplementation().getInstructions().forEach(code::add);
                    methods.put(method.toString(), code);
                }
            }
        }
        return methods;
    }
    static List<String> refs(List<Instruction> code) {
        return code.stream().map(Verify::ref).filter(s -> !s.isEmpty() && !s.equals(HOOK)).toList();
    }
    static void verifyGuard(List<Instruction> original, List<Instruction> code) {
        check(code != null, "Dispatcher missing in output");
        int hook = -1;
        for (int i = 0; i < code.size(); i++) if (ref(code.get(i)).equals(HOOK)) {
            check(hook == -1, "Duplicate guard"); hook = i;
        }
        check(hook >= 0 && hook <= 2, "Guard must run at method entry");
        check(code.get(hook + 1).getOpcode() == Opcode.MOVE_RESULT, "Missing boolean result");
        var branch = code.get(hook + 2);
        check(branch.getOpcode() == Opcode.IF_EQZ, "Disabled setting must branch into original code");
        check(((OneRegisterInstruction) code.get(hook + 1)).getRegisterA() ==
              ((OneRegisterInstruction) branch).getRegisterA(), "Guard must test its returned value");
        check(code.get(hook + 3).getOpcode() == Opcode.RETURN_VOID, "Enabled setting must return");
        int branchAddress = 0;
        for (int i = 0; i < hook + 2; i++) branchAddress += code.get(i).getCodeUnits();
        int destination = branchAddress + ((OffsetInstruction) branch).getCodeOffset();
        int address = 0, targetIndex = -1;
        for (int i = 0; i < code.size(); i++) {
            if (address == destination) targetIndex = i;
            address += code.get(i).getCodeUnits();
        }
        check(targetIndex > hook + 3, "Disabled branch must skip the early return");
        check(refs(code).equals(refs(original)), "Original dispatcher references changed");
    }
    public static void main(String[] args) throws Exception {
        var stock = read(args[0]);
        var patched = read(args[1]);
        var dispatchers = stock.entrySet().stream().filter(e ->
            e.getKey().matches(".*\\(L[^;]+;Ljava/util/Map;L[^;]+;\\)V") &&
            e.getValue().stream().anyMatch(i -> ref(i).equals("triggered_on_ui_ready"))).toList();
        check(dispatchers.size() == 1, "Expected exactly one stock dispatcher");
        var targets = new ArrayList<>(dispatchers);
        // Older YouTube has a second route that can bypass the dispatcher.
        var legacy = stock.entrySet().stream().filter(e -> {
            var references = refs(e.getValue());
            return e.getKey().endsWith("(Lcom/google/android/libraries/youtube/innertube/model/WatchNextResponseModel;)V") &&
                references.contains("triggered_on_ui_ready") && references.contains("sectionListController") &&
                references.contains("com.google.android.libraries.youtube.innertube.endpoint.tag");
        }).toList();
        check(legacy.size() <= 1, "Ambiguous legacy route");
        targets.addAll(legacy);
        for (var target : targets) verifyGuard(target.getValue(), patched.get(target.getKey()));
        int calls = 0;
        for (var e : patched.entrySet()) for (var instruction : e.getValue()) {
            String reference = ref(instruction);
            if (reference.equals(HOOK)) {
                calls++;
                check(targets.stream().anyMatch(t -> t.getKey().equals(e.getKey())),
                      "Hook must not block manual/controller methods");
            }
            check(!reference.contains("PlayerPatch;->setInitVideoPanel("), "Obsolete init hook remains");
            check(!reference.contains("PlayerPatch;->disableAutoPlayerPopupPanel("), "Obsolete panel hook remains");
            check(!reference.contains("PlayerPatch;->disableAutoPlayerPopupPanels(") || reference.equals(HOOK),
                  "Obsolete timer hook remains");
        }
        check(calls == targets.size(), "Expected one hook per startup route");
        var extension = patched.get(HOOK);
        check(extension != null, "Extension missing");
        check(extension.stream().anyMatch(i -> ref(i).contains("disableAutoPlayerPopupPanels")),
              "Extension must read the existing setting");
        check(extension.stream().noneMatch(i -> ref(i).contains("runOnMainThreadDelayed")), "Timer remains");
        System.out.println("PASS " + args[1] + ": " + targets.stream().map(Map.Entry::getKey).toList() +
            "; enabled early return, disabled continuation, preserved dispatch bodies, dispatcher and legacy popup route guarded, existing setting, no obsolete hooks");
    }
}
