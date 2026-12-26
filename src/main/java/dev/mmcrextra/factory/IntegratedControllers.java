package dev.mmcrextra.factory;

import cn.howxu.mmcr.internal.tile.MachineControllerBlockEntity;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceLocation;

/**
 * Startup-only opt-in. The machine owns its controller ID, factoryThreads and
 * maxParallelAmount. A policy follows a registered controller block through
 * chunk reloads, without a fake tile, extra structure position or saved budget.
 */
public final class IntegratedControllers {
    public enum Mode {
        EXTERNAL, DEDICATED, SHARED;

        /** A virtual scheduler must disappear together with its structure. */
        public boolean schedulerPresent(boolean physical, boolean formed) {
            return this == EXTERNAL ? physical : formed;
        }
    }
    private static final Map<ResourceLocation, Mode> TYPES = new ConcurrentHashMap<>();

    private IntegratedControllers() {}

    public static void dedicated(String machine) { register(machine, Mode.DEDICATED); }
    public static void shared(String machine) { register(machine, Mode.SHARED); }

    private static void register(String machine, Mode mode) {
        var id = ResourceLocation.parse(machine);
        Mode previous = TYPES.putIfAbsent(id, mode);
        if (previous != null && previous != mode)
            throw new IllegalArgumentException("Conflicting integrated controller policies for " + id);
    }

    public static Mode mode(ResourceLocation id) {
        return TYPES.getOrDefault(id, Mode.EXTERNAL);
    }

    public interface Binding {
        void mmcrExtra$bindFactory(Mode mode, MachineControllerBlockEntity owner);
        Mode mmcrExtra$factoryMode();
    }

    public static boolean shares(MachineControllerBlockEntity controller) {
        return ((Binding) (Object) controller.componentRuntime()).mmcrExtra$factoryMode() == Mode.SHARED;
    }
}
