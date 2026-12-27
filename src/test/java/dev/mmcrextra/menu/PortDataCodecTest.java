package dev.mmcrextra.menu;

import io.netty.buffer.Unpooled;
import java.util.List;
import java.util.Map;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.connection.ConnectionType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PortDataCodecTest {
    @BeforeAll static void init() {
        if (net.neoforged.fml.loading.LoadingModList.get() == null)
            net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test void readingsPreserveMenuIdentityAndComponents() {
        var data = new PortData(257, List.of(Component.translatable("testing.energy", "12"),
                Component.literal("port").withColor(0x2881AA)));
        assertEquals("mmcr_extra:port_readings", data.type().id().toString());
        var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY, ConnectionType.NEOFORGE);
        try {
            PortData.CODEC.encode(buf, data);
            assertEquals(data, PortData.CODEC.decode(buf));
            assertEquals(0, buf.readableBytes());
        } finally {
            buf.release();
        }
    }

    @Test void rejectInvalidLengthsBeforeReadingComponents() {
        for (int length : new int[] {-1, 16386, Integer.MAX_VALUE}) {
            var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY, ConnectionType.NEOFORGE);
            try {
                buf.writeVarInt(5);
                buf.writeVarInt(length);
                assertThrows(IllegalArgumentException.class, () -> PortData.CODEC.decode(buf));
            } finally {
                buf.release();
            }
        }
    }
}
