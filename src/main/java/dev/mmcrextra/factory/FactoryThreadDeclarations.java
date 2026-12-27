package dev.mmcrextra.factory;

import cn.howxu.mmcr.api.machine.FactoryThreadSpec;
import cn.howxu.mmcr.publicapi.event.RegisterMachineDefinitionsEvent;
import cn.howxu.mmcr.publicapi.event.RegisterMachineStructuresEvent;
import cn.howxu.mmcr.publicapi.registration.MachineDefinitionProvider;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import cn.howxu.mmcr.publicapi.registration.MachineRegistrar;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.NeoForge;

/**
 * MMCR 0.2.6 preserves FactoryOptions.thread() in the public declaration but drops
 * it when materializing a MachineRegistration. Use the public startup events
 * to retain only immutable IDs, after all providers and definition listeners ran.
 */
public final class FactoryThreadDeclarations implements MachineDefinitionProvider, Consumer<RegisterMachineStructuresEvent> {
    private static volatile Map<ResourceLocation, List<FactoryThreadSpec>> declared = Map.of();
    private MachineRegistrar pending;

    @Override
    public void register(RegisterMachineDefinitionsEvent event) {
        pending = event.registrar();
        NeoForge.EVENT_BUS.addListener(RegisterMachineStructuresEvent.class, this);
    }

    @Override
    public void accept(RegisterMachineStructuresEvent ignored) {
        var registrar = pending;
        pending = null;
        NeoForge.EVENT_BUS.unregister(this);
        if (registrar == null) return;
        var result = new HashMap<ResourceLocation, List<FactoryThreadSpec>>();
        registrar.definitions().forEach((id, spec) -> {
            var factory = spec.factory();
            if (!factory.hasFactory()) return;
            var threads = factory.threads();
            if (!threads.isEmpty()) result.put(id, threads.stream()
                    .map(t -> new FactoryThreadSpec(t.name(), t.recipeIds())).toList());
        });
        declared = Map.copyOf(result);
    }

    public static List<FactoryThreadSpec> forMachine(ResourceLocation machine) {
        return machine == null ? List.of() : declared.getOrDefault(machine, List.of());
    }
}