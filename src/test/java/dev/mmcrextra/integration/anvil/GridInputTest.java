package dev.mmcrextra.integration.anvil;

import cn.howxu.mmcr.api.capability.*;
import cn.howxu.mmcr.api.capability.plan.*;
import cn.howxu.mmcr.api.recipe.requirement.MachineRequirement;
import cn.howxu.mmcr.api.recipe.requirement.RequirementExecutionPolicy;
import cn.howxu.mmcr.internal.capability.CapabilityFactories;
import cn.howxu.mmcr.internal.recipe.CompatSearchValues;
import cn.howxu.mmcr.internal.recipe.RequirementPlanner;
import cn.howxu.mmcr.util.IOType;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import dev.dubhe.anvilcraft.api.power.IPowerConsumer;
import dev.dubhe.anvilcraft.api.power.IPowerProducer;
import dev.dubhe.anvilcraft.api.power.PowerGrid;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** No client. Real AnvilCraft network and MMCR planning/commit, with simple producer/terminal fixtures. */
class GridInputTest {
    @BeforeAll static void init() {
        if (net.neoforged.fml.loading.LoadingModList.get() == null)
            net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        GridRequirement.register();
    }

    static final class Supply implements IPowerProducer {
        int kw = 1000;
        PowerGrid grid;
        public Level getCurrentLevel() { return null; }
        public BlockPos getPos() { return BlockPos.ZERO; }
        public int getOutputPower() { return kw; }
        public void setGrid(PowerGrid grid) { this.grid = grid; }
        public PowerGrid getGrid() { return grid; }
    }

    static class Terminal extends GridNode implements IPowerConsumer, MachineCapability, GridNode.Host {
        final BlockPos position;
        PowerGrid grid;
        int flushes;
        Terminal(int x) { position = new BlockPos(x,0,0); }
        @Override public GridNode gridNode() { return this; }
        @Override Object network() { return grid; }
        @Override int remaining() { return grid == null ? 0 : grid.getRemaining(); }
        @Override void changed() { flushes++; if (grid != null) { grid.markChanged(); grid.flush(); } }
        @Override public Level getCurrentLevel() { return null; }
        @Override public BlockPos getPos() { return position; }
        @Override public int getInputPower() { return demand(); }
        @Override public void setGrid(PowerGrid grid) { this.grid = grid; }
        @Override public PowerGrid getGrid() { return grid; }
        @Override public CapabilityType type() { return new CapabilityType(GridRequirement.ID); }
        @Override public CapabilityDirections directions() { return CapabilityDirections.of(IOType.INPUT); }
        @Override public CapabilityView view() { return CapabilityFactories.view(type(), directions()); }
        @Override public CapabilityOperation prepare(CapabilityRequest r) { throw new AssertionError("not FE"); }
    }

    private PowerGrid grid;
    private Terminal a, b;
    private Supply supply;
    private LaneReservations first, second;
    private final RequirementPlanner planner = new RequirementPlanner();

    @BeforeEach void setup() {
        grid = new PowerGrid(null);
        supply = new Supply();
        a = new Terminal(1);
        b = new Terminal(2);
        grid.add(supply, a, b);
        first = new LaneReservations();
        second = new LaneReservations();
        assertEquals(1000, grid.getRemaining());
    }

    private GridRequirement kw(int power) { return new GridRequirement(power, List.of()); }
    private PlanningContext owner(LaneReservations session, long count) {
        return new PlanningContext(count, 0, false, new PlanningReservations(), Map.of(), session);
    }
    private PlanningResult plan(LaneReservations session, long count, int power) {
        return planner.plan(List.of(kw(power)), List.of(a,b), owner(session, count));
    }
    private boolean start(PlanningResult result) {
        return result.successful() && result.plan().commitInputsRuntime(java.util.Set.of(), () -> {}, () -> true);
    }

    @Test void dispatchRoundTripAndBounds() {
        var codec = MachineRequirement.CODEC;
        var ops = JsonOps.INSTANCE;
        var tag = JsonParser.parseString("""
                {"type":"mmcr_extra:anvil_grid","kw":500,"tags":["pole"]}
                """);
        var need = codec.parse(ops,tag).getOrThrow();
        assertEquals(new GridRequirement(500,List.of("pole")),need);
        assertEquals(need,codec.parse(ops,codec.encodeStart(ops,need).getOrThrow()).getOrThrow());
        assertEquals(RequirementExecutionPolicy.TICK_IO,need.execution());
        assertFalse(need.displaysIngredientSlot());
        for (String bad : List.of("0","-1","0.1","500.7","2147483648","4294967297","null","false","\"500\"")) {
            assertTrue(codec.parse(ops, JsonParser.parseString("{\"type\":\"mmcr_extra:anvil_grid\",\"kw\":"+bad+"}")).isError());
        }
    }

    @Test void nativeDatapackAndNetworkSyncPreserveGridRequirements() {
        var serializer = cn.howxu.mmcr.api.recipe.MachineRecipeSerializer.INSTANCE;
        var json = JsonParser.parseString("""
                {"type":"mmcr:machine_recipe","recipe_pool":"mmcr_extra:test_grid","tick_time":200,
                 "requirements":[{"type":"mmcr_extra:anvil_grid","kw":500},
                                 {"type":"neoforge:energy","fe_per_tick":20}]}
                """);
        var recipe = serializer.codec().codec().parse(JsonOps.INSTANCE,json).getOrThrow();
        var buf = new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),
                net.minecraft.core.RegistryAccess.EMPTY, net.neoforged.neoforge.network.connection.ConnectionType.NEOFORGE);
        try {
            serializer.streamCodec().encode(buf,recipe);
            var read = serializer.streamCodec().decode(buf);
            assertEquals(200,read.tickTime());
            assertEquals(kw(500),read.requirements().getFirst());
            assertEquals(0,buf.readableBytes());
            // A valid power reservation cannot be used to replace a separate FE input.
            assertFalse(planner.plan(read.requirements(),List.of(a,b),owner(first,1)).successful());
            assertEquals(0,grid.getConsume());
        } finally {
            buf.release();
        }
    }

    @Test void nativeRoutingTreatsUntaggedPortsAsWildcardAndHonorsExplicitTags() {
        var required = new GridRequirement(100,List.of("different_bus"));
        var tagged = new Terminal(3) {
            @Override public CapabilityView view() {
                return new CapabilityView() {
                    @Override public CapabilityType type() { return new CapabilityType(GridRequirement.ID); }
                    @Override public CapabilityDirections directions() { return CapabilityDirections.of(IOType.INPUT); }
                    @Override public List<String> tags() { return List.of("local_bus"); }
                };
            }
        };
        grid.add(tagged);
        assertFalse(planner.plan(List.of(required),List.of(tagged),owner(first,1)).successful());
        var matching = new GridRequirement(100,List.of("local_bus"));
        assertTrue(planner.plan(List.of(matching),List.of(tagged),owner(first,1)).successful());
        // CapabilityView.matchesTag() treats the default untagged view as unrestricted.
        assertTrue(start(planner.plan(List.of(required),List.of(tagged,a),owner(first,1))));
        assertEquals(0,tagged.getInputPower());
        assertEquals(100,a.getInputPower());
        first.releaseAll();
        assertEquals(0,grid.getConsume());
    }

    @Test void existingAnvilConsumersShareTheSupplyWithMmcr() {
        var load = new Terminal(3) {
            @Override public int getInputPower() { return 375; }
        };
        grid.add(load);
        assertEquals(625,grid.getRemaining());
        assertFalse(plan(first,1,626).successful());
        assertTrue(start(plan(first,1,625)));
        assertEquals(1000,grid.getConsume());
        first.onRecipeFinished();
        assertEquals(375,grid.getConsume());
        assertEquals(625,grid.getRemaining());
    }

    @Test void wakeupAcceptsTheNativeAvailabilityEventKey() {
        assertTrue(IPowerConsumer.class.isAssignableFrom(AnvilPort.class));
        var wake = GridRequirement.TYPE.handler().resourceWakeups(kw(500)).getFirst();
        assertTrue(wake.matcher().test(GridRequirement.ID));
        assertTrue(wake.matcher().test(new CapabilityType(GridRequirement.ID)));
        assertFalse(wake.matcher().test(net.minecraft.resources.ResourceLocation.parse("mmcr:energy")));
    }

    @Test void isolatedNetworksCannotBeAddedTogetherAndKeepTheirRunningOwner() {
        var other = new PowerGrid(null);
        var otherSupply = new Supply();
        otherSupply.kw=600;
        var c = new Terminal(3);
        other.add(otherSupply, c);
        var ports = List.<MachineCapability>of(a,b,c);
        assertFalse(planner.plan(List.of(kw(1001)),ports,owner(first,1)).successful());
        assertTrue(start(planner.plan(List.of(kw(700)),ports,owner(first,1))));
        assertEquals(700,grid.getConsume());
        assertTrue(start(planner.plan(List.of(kw(400)),ports,owner(second,1))));
        assertEquals(400,other.getConsume());
        first.onRecipeFinished();
        var tick = planner.planFixed(List.of(kw(400)),ports,owner(second,1),List.of(0));
        assertTrue(tick.successful());
        assertTrue(tick.plan().commitRuntime(()->{},()->true));
        assertEquals(0,grid.getConsume());
        assertEquals(400,other.getConsume());
        second.cancel();
        assertEquals(0,other.getConsume());
    }

    @Test void speculativePlansNeverDrawPower() {
        assertFalse(planner.plan(List.of(kw(1)), List.of(),owner(first,1)).successful());
        assertFalse(plan(first,1,1001).successful());
        assertTrue(planner.plan(List.of(kw(500)), List.of(a,b),new PlanningContext(1,0)).successful());
        for (int i=0;i<8;i++) assertTrue(plan(first, 4, 400).successful());
        assertEquals(0,grid.getConsume());
        assertEquals(0,a.flushes+b.flushes);
    }

    @Test void commitsOnceAndRechecksTwoHundredTicks() {
        var start = plan(first,64,500);
        assertTrue(start(start));
        assertEquals(2,start.plan().parallelism());
        assertEquals(1000,grid.getConsume());
        for(int i=0;i<200;i++) {
            var step = planner.planFixed(List.of(kw(500)),List.of(a,b),owner(first,2),List.of(0));
            assertTrue(step.successful(), "tick "+i);
            assertTrue(step.plan().commitRuntime(()->{},()->true));
        }
        assertEquals(1,a.flushes+b.flushes);
        assertFalse(plan(second,1,1).successful());
        first.onRecipeFinished();
        assertEquals(0,grid.getConsume());
        assertTrue(start(plan(second,1,1000)));
    }

    @Test void sameTickClaimsRecheckTheLiveNetwork() {
        var request1 = plan(first,1,600);
        var request2 = planner.plan(List.of(kw(500)),List.of(b),owner(second,1));
        assertTrue(request2.successful());
        assertTrue(start(request1));
        assertFalse(start(request2));
        assertEquals(600,grid.getConsume());
        assertTrue(start(plan(second,1,400)));
        first.cancel();
        assertEquals(400,grid.getConsume());
        second.releaseAll();
        assertEquals(0,grid.getConsume());
    }

    @Test void repeatedInputsAndTwoPortsShareOneBudget() {
        assertFalse(planner.plan(List.of(kw(600),kw(500)),List.of(a,b),owner(first,1)).successful());
        var combined = planner.plan(List.of(kw(400),kw(100)),List.of(a,b),owner(first,16));
        assertTrue(start(combined));
        assertEquals(2L,combined.plan().parallelism());
        assertEquals(1000,grid.getConsume());
        assertTrue(planner.planFixed(List.of(kw(400),kw(100)),List.of(a,b),owner(first,2),List.of(0,1)).successful());
        first.releaseAll();
        assertEquals(0,grid.getConsume());
    }

    @Test void overloadPausesAndResumesAtOriginalCount() {
        assertTrue(start(plan(first,2,400)));
        supply.kw=799;
        grid.flush();
        assertFalse(grid.isWorking());
        assertFalse(planner.planFixed(List.of(kw(400)),List.of(a,b),owner(first,2),List.of(0)).successful());
        first.releaseAll();
        assertEquals(0,grid.getConsume());
        assertFalse(planner.planFixed(List.of(kw(400)),List.of(a,b),owner(first,2),List.of(0)).successful());
        supply.kw=800;
        grid.flush();
        var resume=planner.planFixed(List.of(kw(400)),List.of(a,b),owner(first,2),List.of(0));
        assertTrue(resume.successful());
        assertTrue(resume.plan().commitRuntime(()->{},()->true));
        assertEquals(800,grid.getConsume());
        first.onRecipeFinished();
        assertEquals(0,grid.getConsume());
    }

    @Test void staleCommitCancellationAndRepeatedUnload() {
        var stale=plan(second,1,250);
        second.cancel();
        assertFalse(start(stale));
        assertTrue(start(plan(first,1,700)));
        a.clear();
        b.clear();
        assertEquals(0,grid.getConsume());
        first.releaseAll();
        first.cancel();
        a.clear();
        assertEquals(0,grid.getConsume());
        var old=plan(new LaneReservations(),1,200);
        a.setGrid(null);
        b.setGrid(null);
        assertFalse(start(old));
        assertFalse(plan(new LaneReservations(),1,100).successful());
    }

    @Test void asyncBudgetHasNoWorldReferencesOrLongOverflow() {
        var snapshot = new GridRequirement.Search(250,Map.of(1,1000));
        var budget = new CompatSearchValues.Budget();
        assertNotNull(snapshot.reserve(null,Long.MAX_VALUE,0,0,budget));
        assertNull(snapshot.reserve(null,3,0,0,budget));
        assertNotNull(snapshot.reserve(null,2,0,0,budget));
        assertNull(snapshot.reserve(null,1,0,0,budget));
        assertEquals(0,grid.getConsume());
        var plan = plan(first,Long.MAX_VALUE,1000);
        assertTrue(start(plan));
        assertEquals(1,plan.plan().parallelism());
    }
}
