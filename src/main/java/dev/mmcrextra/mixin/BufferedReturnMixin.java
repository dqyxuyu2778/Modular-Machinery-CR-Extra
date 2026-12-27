package dev.mmcrextra.mixin;

import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.GenericStack;
import appeng.api.storage.MEStorage;
import cn.howxu.mmcr.compat.appliedenergistics2.loaded.storage.PatternReturnInventory;
import cn.howxu.mmcr.compat.appliedenergistics2.loaded.tile.PatternInterfaceBlockEntity;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.mmcrextra.pattern.BufferedHost;
import dev.mmcrextra.pattern.RefundCarrier;
import java.util.function.Consumer;
import org.spongepowered.asm.mixin.Mixin;

/** Only MMCR's own inventory. Do not instrument ordinary AE providers or unrelated grids. */
@Mixin(value = PatternReturnInventory.class, remap = false)
public abstract class BufferedReturnMixin {
    @WrapMethod(method = "injectIntoNetwork(Lappeng/api/storage/MEStorage;Lappeng/api/networking/security/IActionSource;Ljava/util/function/Consumer;)Z",
            require = 1, allow = 1)
    private boolean extra$carryReturns(MEStorage storage, IActionSource source, Consumer<GenericStack> callback,
                                       Operation<Boolean> original) {
        // AE wraps the machine in a lambda. The actual port owns the actionable node.
        var machine = source == null ? null : source.machine().orElse(null);
        var node = machine == null ? null : machine.getActionableNode();
        if (node == null || !(node.getOwner() instanceof PatternInterfaceBlockEntity host)
                || host.getLogic().getReturnInv() != (Object) this) {
            return original.call(storage, source, callback);
        }
        var scope = ((BufferedHost) (Object) host).mmcrExtra$refundScope();
        if (scope == null) return original.call(storage, source, callback);
        if (!scope.enter(RefundCarrier.Path.RETURN_SLOTS)) return false;
        try {
            return original.call(storage, source, callback);
        } finally {
            scope.leave(RefundCarrier.Path.RETURN_SLOTS, host);
        }
    }
}
