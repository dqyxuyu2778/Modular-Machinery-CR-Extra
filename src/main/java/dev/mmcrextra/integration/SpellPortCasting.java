package dev.mmcrextra.integration;
import com.mojang.authlib.GameProfile;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.*;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.common.util.*;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
/** Uses Iron's actual server spell callbacks and continuous-cast cadence. */
public final class SpellPortCasting implements SpellControl {
 private final CorePortEntity port;
 private FakePlayer caster;
 private AbstractSpell active;
 private int level,remaining;
 public SpellPortCasting(CorePortEntity port){this.port=port;}
 public String spellId(){return active==null?"":active.getSpellId();}
 public int remaining(){return remaining;}
 public void restoreLock(int ticks){remaining=ticks;}
 public boolean canCast(ResourceLocation id,int level,boolean continuous){
  var spell=SpellRegistry.getSpell(id.toString());
  return remaining==0&&spell!=SpellRegistry.none()&&level>=1&&level<=spell.getMaxLevel()
      &&(spell.getCastType()==CastType.CONTINUOUS)==continuous
      &&(port.portKind==CorePortKind.CONTINUOUS_SPELL_OUTPUT)==continuous;
 }
 private FakePlayer caster(){
  var world=(ServerLevel)port.getLevel();
  if(caster==null){String identity=world.dimension().location()+"/"+port.getBlockPos();caster=FakePlayerFactory.get(world,new GameProfile(UUID.nameUUIDFromBytes(identity.getBytes(StandardCharsets.UTF_8)),"[EOTP Spell Port]"));}
  var pos=port.getBlockPos();var facing=port.facing();caster.setPos(pos.getX()+.5+facing.getStepX()*.65,pos.getY()-.65,pos.getZ()+.5+facing.getStepZ()*.65);caster.setYRot(facing.toYRot());caster.setXRot(0);caster.setYHeadRot(facing.toYRot());return caster;
 }
 public boolean start(ResourceLocation id,int spellLevel,boolean continuous){
  if(!canCast(id,spellLevel,continuous))return false;var entity=caster();var spell=SpellRegistry.getSpell(id.toString());var data=MagicData.getPlayerMagicData(entity);data.setServerPlayer(entity);data.getSyncedData();
  if(!spell.checkPreCastConditions(port.getLevel(),spellLevel,entity,data))return false;
  int duration=continuous?Math.clamp(spell.getEffectiveCastTime(spellLevel,entity),1,72000):1;
  data.initiateCast(spell,spellLevel,duration,CastSource.COMMAND,"mainhand");spell.onServerPreCast(port.getLevel(),spellLevel,entity,data);
  if(continuous){active=spell;level=spellLevel;remaining=duration;port.setChanged();}
  else {spell.castSpell(port.getLevel(),spellLevel,entity,CastSource.COMMAND,false);spell.onServerCastComplete(port.getLevel(),spellLevel,entity,data,false);}
  return true;
 }
 public void tick(){
  if(remaining<=0)return;remaining--;port.setChanged();
  if(active==null)return;var entity=caster();var data=MagicData.getPlayerMagicData(entity);data.setServerPlayer(entity);data.getSyncedData();data.handleCastDuration();
  if(data.isCasting())active.onServerCastTick(port.getLevel(),level,entity,data);
  if(remaining<=0){active.onServerCastComplete(port.getLevel(),level,entity,data,false);active=null;}
  else if((remaining+1)%10==0)active.castSpell(port.getLevel(),level,entity,CastSource.COMMAND,false);
 }
 public void cancel(){if(active!=null&&caster!=null&&port.getLevel()!=null){active.onServerCastComplete(port.getLevel(),level,caster,MagicData.getPlayerMagicData(caster),true);active=null;}}
}
