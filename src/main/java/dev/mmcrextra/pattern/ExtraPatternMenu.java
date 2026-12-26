package dev.mmcrextra.pattern;

import appeng.menu.SlotSemantics;
import appeng.menu.slot.AppEngSlot;
import cn.howxu.mmcr.compat.appliedenergistics2.loaded.menu.PatternInterfaceMenu;
import cn.howxu.mmcr.compat.appliedenergistics2.loaded.storage.HostedPatternInventory;
import cn.howxu.mmcr.compat.appliedenergistics2.loaded.tile.PatternInterfaceBlockEntity;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntSupplier;

/** Extra data only. MMCR owns its menu, return slots, button validation and input isolation. */
public final class ExtraPatternMenu {
    public interface Access { ExtraPatternMenu extra$pages(); }
    public static ExtraPatternMenu of(PatternInterfaceMenu menu) {
        return ((Access)(Object)menu).extra$pages();
    }
    public static final int PAGE = 100;
    private final PatternInterfaceBlockEntity host;
    private final ExtraPatternKind kind;
    private final List<? extends Slot> patterns;
    private final int pageSize;
    private int page;
    private long sampledAt = Long.MIN_VALUE;
    private int local, hosted, running, returning, unreadable;

    public ExtraPatternMenu(PatternInterfaceMenu menu, PatternInterfaceBlockEntity port,
                            ExtraPatternKind kind, Consumer<DataSlot> add) {
        this.host = port;
        this.kind = kind;
        this.patterns = menu.getSlots(SlotSemantics.ENCODED_PATTERN);
        this.pageSize = kind.slots() > 9 && dev.mmcrextra.Integrations.has("extendedae") ? 36 : 9;
        if (pages() > 1) {
            add.accept(new DataSlot() {
                public int get() { return page; }
                public void set(int value) { setPage(value); }
            });
            setPage(0);
        }
        if (kind.buffered()) {
            add.accept(counter(() -> local, v -> local = v));
            add.accept(counter(() -> hosted, v -> hosted = v));
            add.accept(counter(() -> running, v -> running = v));
            add.accept(counter(() -> returning, v -> returning = v));
            add.accept(counter(() -> unreadable, v -> unreadable = v));
        }
    }

    private DataSlot counter(IntSupplier get, java.util.function.IntConsumer set) {
        return new DataSlot() {
            public int get() {
                if (host.getLevel() instanceof net.minecraft.server.level.ServerLevel level
                        && level.getGameTime() != sampledAt) {
                    sampledAt = level.getGameTime();
                    readServer();
                }
                return Math.min(Short.MAX_VALUE, get.getAsInt());
            }
            public void set(int value) { set.accept(value); }
        };
    }
    private void readServer() {
        var queue = ((BufferedHost)(Object)host).extraQueue();
        local = queue.refunding() || queue.unreadable() ? 0 : queue.size();
        unreadable = queue.unreadable() ? 1 : 0;
        returning = queue.refunding() ? queue.size() : 0;
        hosted = 0;
        for (var group : host.hostedPatterns().groups()) {
            if (group.gate() == HostedPatternInventory.Gate.REFUND) returning++;
            else hosted++;
        }
        running = 0;
        for (var controller : host.hostedControllers())
            if (controller.isRuntimeActive() && controller.isPortUsedByActiveRecipe(host.getBlockPos())) running++;
    }
    public boolean setPage(int requested) {
        if (requested < 0 || requested >= pages()) return false;
        page = requested;
        for (int i=0; i<patterns.size(); ++i)
            if (patterns.get(i) instanceof AppEngSlot slot) slot.setActive(i / pageSize == page);
        return true;
    }
    public boolean hasLocalBalance() { return (local | hosted | returning | unreadable) != 0; }
    public boolean buffered() { return kind.buffered(); }
    public List<? extends Slot> patterns() { return patterns; }
    public int pages() { return Math.ceilDiv(kind.slots(), pageSize); }
    public int pageSize() { return pageSize; }
    public int page() { return page; }
    public int local() { return local; }
    public int hosted() { return hosted; }
    public int running() { return running; }
    public int returning() { return returning; }
    public boolean unreadable() { return unreadable != 0; }
}
