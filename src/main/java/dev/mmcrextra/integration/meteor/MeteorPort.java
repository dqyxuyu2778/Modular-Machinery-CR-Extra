package dev.mmcrextra.integration.meteor;
import dev.mmcrextra.integration.*;import net.minecraft.core.*;import net.minecraft.core.registries.BuiltInRegistries;import net.minecraft.nbt.CompoundTag;import net.minecraft.resources.ResourceLocation;import net.minecraft.server.level.ServerLevel;import net.minecraft.world.item.ItemStack;import net.minecraft.world.level.block.state.BlockState;import java.util.UUID;
import com.breakinblocks.neovitae.common.entity.projectile.EntityMeteor;import com.breakinblocks.neovitae.common.recipe.meteor.*;
/** Native meteor entity, recipe and landing check; no implicit LP/EV cost. */
public final class MeteorPort extends CorePortEntity {
 private UUID pending;private ResourceLocation queued;private long lastLaunch;
 public MeteorPort(BlockPos p,BlockState s,CorePortKind k){super(p,s,k);}
 public ItemStack catalyst(ResourceLocation item){return BuiltInRegistries.ITEM.containsKey(item)?new ItemStack(BuiltInRegistries.ITEM.get(item)):ItemStack.EMPTY;}
 public MeteorRecipe recipe(ResourceLocation item){return level==null?null:MeteorRecipeHelper.findRecipe(level,catalyst(item));}
 private boolean falling(){return pending!=null&&level instanceof ServerLevel s&&s.getEntity(pending)!=null&&s.getEntity(pending).isAlive();}
 private BlockPos landing(MeteorRecipe recipe){return worldPosition.above(1+recipe.getMaxRadius());}
 public boolean canAccept(ResourceLocation item){var r=recipe(item);return level instanceof ServerLevel&&queued==null&&!falling()&&r!=null&&landing(r).getY()+r.getMaxRadius()<level.getMaxBuildHeight()&&r.isLandingAreaClear(level,landing(r),0.1);}
 public boolean enqueue(ResourceLocation item){if(!canAccept(item))return false;queued=item;changed();return true;}
 @Override public void tickCore(){super.tickCore();if(!(level instanceof ServerLevel s)||queued==null||falling())return;var r=recipe(queued);if(r==null||!r.isLandingAreaClear(level,landing(r),0.1))return;var meteor=new EntityMeteor(level,worldPosition.getX()+.5,level.getMaxBuildHeight()+10,worldPosition.getZ()+.5);meteor.setDeltaMovement(0,-.1,0);meteor.setContainedStack(catalyst(queued));meteor.setTargetY(landing(r).getY());meteor.setOresOnly(false);if(s.addFreshEntity(meteor)){pending=meteor.getUUID();queued=null;lastLaunch=s.getGameTime();changed();}}
 @Override public long storedAmount(){return queued!=null||falling()?1:0;}
 @Override public String details(){return queued!=null?"queued":falling()?"falling":"ready";}
 @Override protected void saveAdditional(CompoundTag t,HolderLookup.Provider p){super.saveAdditional(t,p);if(pending!=null)t.putUUID("MeteorEntity",pending);if(queued!=null)t.putString("QueuedMeteor",queued.toString());t.putLong("LastMeteorLaunch",lastLaunch);}
 @Override protected void loadAdditional(CompoundTag t,HolderLookup.Provider p){super.loadAdditional(t,p);pending=t.hasUUID("MeteorEntity")?t.getUUID("MeteorEntity"):null;queued=t.contains("QueuedMeteor")?ResourceLocation.tryParse(t.getString("QueuedMeteor")):null;lastLaunch=t.getLong("LastMeteorLaunch");}
}
