package dev.mmcrextra.menu;
import net.minecraft.network.chat.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import java.util.*;
public record PortData(int menuId,List<Component> lines) implements CustomPacketPayload {
 public static final Type<PortData> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("mmcr_extra","port_readings"));
 public Type<PortData> type(){return TYPE;}
 public static final StreamCodec<RegistryFriendlyByteBuf,PortData> CODEC=new StreamCodec<>(){
  public PortData decode(RegistryFriendlyByteBuf b){int id=b.readVarInt(),n=b.readVarInt();if(n<0||n>16385)throw new IllegalArgumentException("Invalid readings");var lines=new ArrayList<Component>();for(int i=0;i<n;i++)lines.add(ComponentSerialization.STREAM_CODEC.decode(b));return new PortData(id,List.copyOf(lines));}
  public void encode(RegistryFriendlyByteBuf b,PortData p){b.writeVarInt(p.menuId);b.writeVarInt(p.lines.size());for(var line:p.lines)ComponentSerialization.STREAM_CODEC.encode(b,line);}
 };
 public static void register(RegisterPayloadHandlersEvent e){e.registrar("1").playToClient(TYPE,CODEC,(p,c)->c.enqueueWork(()->{if(c.player().containerMenu instanceof PortMenu menu&&menu.containerId==p.menuId)menu.lines=p.lines;}));}
}
