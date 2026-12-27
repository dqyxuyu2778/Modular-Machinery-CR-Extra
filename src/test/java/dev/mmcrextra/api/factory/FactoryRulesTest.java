package dev.mmcrextra.api.factory;

import cn.howxu.mmcr.api.machine.FactoryThreadSpec;
import cn.howxu.mmcr.api.recipe.MachineRecipe;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FactoryRulesTest {
    private static ResourceLocation id(String value) { return ResourceLocation.parse("fixture:" + value); }
    private static final ResourceLocation POOL = id("shared");

    @BeforeAll static void bootstrap() {
        if (net.neoforged.fml.loading.LoadingModList.get() == null)
            net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static MachineRecipe recipe(String name, int ticks) {
        return new MachineRecipe(id(name), POOL, ticks, List.of(), List.of(), List.of(), 0, 1,
                false, false, false, Set.of());
    }

    @Test void fallbackOnlyFillsEmptyDefinitionsAndNeverRaisesTheNativeLimit() {
        var machine = id("dedicated");
        var fallback = new FactoryThreadSpec("second", List.of(id("b")));
        var mutable = new ArrayList<>(List.of(fallback));
        FactoryRules.machine(machine).fallbackThreads(mutable).limit(3).limit(8).register();
        mutable.clear();
        var nativeList = List.of(new FactoryThreadSpec("native", List.of(id("a"))));
        assertSame(nativeList, FactoryRules.threads(machine, nativeList));
        assertEquals(List.of(fallback), FactoryRules.threads(machine, List.of()));
        assertEquals(3, FactoryRules.limit(machine, 12));
        assertEquals(1, FactoryRules.limit(machine, 1));
        assertEquals(12, FactoryRules.limit(id("other"), 12));
        assertThrows(IllegalStateException.class, () -> FactoryRules.machine(machine).register());
        assertThrows(IllegalArgumentException.class, () -> FactoryRules.machine(machine).limit(0));
    }

    @Test void machineAndPoolMustBothMatch() {
        var machine = id("split_pools");
        var second = id("other_pool");
        var rule = FactoryPolicy.builder().build();
        var other = FactoryPolicy.builder().build();
        var builder = FactoryRules.machine(machine).pool(POOL, rule).pool(second, other);
        assertThrows(IllegalArgumentException.class, () -> builder.pool(POOL, other));
        builder.register();
        assertSame(rule, FactoryRules.policy(machine, POOL));
        assertSame(other, FactoryRules.policy(machine, second));
        assertNull(FactoryRules.policy(machine, id("other")));
        assertNull(FactoryRules.policy(id("unregistered"), POOL));
        assertNull(FactoryRules.policy(null, POOL));
    }

    @Test void modeChangeAndReloadAlwaysUseTheLiveNativeRecipeObject() {
        var first = recipe("a", 20);
        var second = recipe("b", 40);
        var selected = new AtomicReference<FactoryPolicy.Selection>();
        var policy = FactoryPolicy.builder().select(owner -> selected.get()).build();
        var source = List.of(first, second);
        assertTrue(policy.filter(null, null, POOL, source).isEmpty());
        selected.set(new FactoryPolicy.Selection("base", first.id()));
        assertSame(first, policy.filter(null, null, POOL, source).getFirst());
        selected.set(new FactoryPolicy.Selection("core-second", second.id()));
        assertSame(second, policy.filter(null, null, POOL, source).getFirst());
        var reloaded = recipe("b", 80);
        var singleton = List.of(reloaded);
        assertSame(singleton, policy.filter(null, null, POOL, singleton));
        assertSame(reloaded, policy.filter(null, null, POOL, List.of(first, reloaded)).getFirst());
        assertTrue(policy.filter(null, null, POOL, List.of(first)).isEmpty());
        assertNull(selected.get().find(singleton, id("other_pool")));
        selected.set(null);
        assertTrue(policy.filter(null, null, POOL, singleton).isEmpty());
        assertEquals(List.of(first, second), source);
    }

    @Test void searchOnlyNarrowsInOrderAndKeepsUnchangedLists() {
        var first = recipe("a", 20);
        var second = recipe("b", 40);
        var third = recipe("c", 60);
        var source = List.of(first, second, third);
        var policy = FactoryPolicy.builder().discover((owner, r) -> r != second).build();
        var subset = policy.filter(null, null, POOL, source);
        assertEquals(List.of(first, third), subset);
        assertSame(subset, policy.filter(null, null, POOL, subset));
        assertThrows(UnsupportedOperationException.class, () -> subset.add(first));
        assertEquals(3, source.size());
    }

    @Test void sharedProbesAndSourceSpecificRulesAreDifferentStages() {
        var patternOnly = FactoryPolicy.builder().automatic((c, r) -> false).build();
        var autoOnly = FactoryPolicy.builder().pattern((c, r) -> false).build();
        var item = recipe("a", 20);
        assertTrue(patternOnly.permits(null, item, false));
        assertFalse(patternOnly.permitsSource(null, item, false));
        assertTrue(patternOnly.permitsSource(null, item, true));
        assertTrue(autoOnly.permits(null, item, false));
        assertTrue(autoOnly.permitsSource(null, item, false));
        assertFalse(autoOnly.permitsSource(null, item, true));
        assertFalse(autoOnly.acceptsPattern(null, item));
        assertTrue(patternOnly.acceptsPattern(null, item));
        var chosen = new AtomicReference<FactoryPolicy.Selection>();
        var live = FactoryPolicy.builder().select(owner -> chosen.get()).build();
        assertFalse(live.acceptsPattern(null, item));
        chosen.set(new FactoryPolicy.Selection("base", item.id()));
        assertTrue(live.acceptsPattern(null, item));
        assertFalse(live.acceptsPattern(null, recipe("b", 40)));
        var restricted = FactoryPolicy.builder().require((lane, r) -> false).require((lane, r) -> true).build();
        assertFalse(restricted.permits(null, item, false));
        assertFalse(restricted.permits(null, item, true));
    }

    @Test void emptyCapacityCannotAnswerALiveLanePredicate() {
        var coal = recipe("coal", 20);
        var iron = recipe("iron", 20);
        var installed = FactoryPolicy.builder().candidates((lane, r) -> lane.isBaseThread()).build();
        assertFalse(installed.allowsVacancy(null, coal));
        assertFalse(FactoryPolicy.builder().select(c -> new FactoryPolicy.Selection("core-x", iron.id()))
                .build().allowsVacancy(null, iron));
        assertTrue(FactoryPolicy.builder().build().allowsVacancy(null, iron));
        assertTrue(FactoryPolicy.builder().baseRecipes(Set.of(coal.id()), true).build().allowsVacancy(null, iron));
        assertFalse(FactoryPolicy.builder().baseRecipes(Set.of(coal.id()), false).build().allowsVacancy(null, iron));
        var allow = new AtomicReference<>(iron.id());
        var builder = FactoryPolicy.builder().candidates((lane, r) -> lane.isBaseThread(),
                (owner, r) -> allow.get().equals(r.id()));
        var one = builder.build();
        assertTrue(one.allowsVacancy(null, iron));
        assertFalse(one.allowsVacancy(null, coal));
        allow.set(coal.id());
        assertFalse(one.allowsVacancy(null, iron));
        var both = builder.candidates((lane, r) -> true, (owner, r) -> r.id().equals(iron.id())).build();
        assertTrue(one.allowsVacancy(null, coal));
        assertFalse(both.allowsVacancy(null, coal));
        assertFalse(builder.baseRecipes(Set.of(iron.id()), false).build().allowsVacancy(null, coal));
        assertFalse(FactoryPolicy.builder().candidates((lane, r) -> true)
                .baseRecipes(Set.of(iron.id()), true).build().allowsVacancy(null, coal));
    }
}
