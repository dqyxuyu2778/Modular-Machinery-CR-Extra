package dev.mmcrextra.pattern;
import appeng.helpers.patternprovider.PatternProviderLogicHost;
import appeng.menu.*;
import appeng.menu.implementations.PatternProviderMenu;
import appeng.menu.slot.AppEngSlot;
import appeng.util.ConfigMenuInventory;
import cn.howxu.mmcr.compat.appliedenergistics2.loaded.storage.PatternReturnInventory;
import cn.howxu.mmcr.compat.appliedenergistics2.loaded.menu.PatternReturnSlot;
import cn.howxu.mmcr.compat.appliedenergistics2.loaded.tile.PatternInterfaceBlockEntity;
import cn.howxu.mmcr.internal.menu.InputIsolationMenuState;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
public final class ExtraPatternMenu extends PatternProviderMenu {
 public final PatternInterfaceBlockEntity host;
 public final ExtraPatternKind kind;
 public final InputIsolationMenuState isolation;
 public int page,queued;
 public ExtraPatternMenu(MenuType<? extends ExtraPatternMenu> type,int id,Inventory inv,PatternProviderLogicHost h){
  super(type,id,inv,h);host=(PatternInterfaceBlockEntity)h;kind=(ExtraPatternKind)host.kind();
  isolation=InputIsolationMenuState.forPort(host);addDataSlot(isolation.dataSlot());
  addDataSlot(new DataSlot(){public int get(){return page;}public void set(int v){page=v;applyPage();}});
  addDataSlot(new DataSlot(){public int get(){return ((BufferedHost)(Object)host).extraQueue().size();}public void set(int v){queued=v;}});
  applyPage();
 }
 public int pageSize(){return kind.slots()>9&&dev.mmcrextra.Integrations.has("extendedae")?36:9;}
 public int pages(){return Math.max(1,(kind.slots()+pageSize()-1)/pageSize());}
 private void applyPage(){var list=getSlots(SlotSemantics.ENCODED_PATTERN);for(int i=0;i<list.size();i++)if(list.get(i) instanceof AppEngSlot s)s.setActive(i/pageSize()==page);}
 @Override public boolean clickMenuButton(Player player,int id){
  if(!stillValid(player))return false;
  if(id==80&&kind.buffered()){((BufferedHost)(Object)host).extraQueue().requestRefund(host);return true;}
  if(id>=100&&id<100+pages()){page=id-100;applyPage();broadcastChanges();return true;}
  if(id==InputIsolationMenuState.ENABLE||id==InputIsolationMenuState.DISABLE)return isolation.handleClick(this,player,id);
  return super.clickMenuButton(player,id);
 }
 @Override protected Slot addSlot(Slot slot,SlotSemantic semantic){
  if(slot instanceof AppEngSlot a&&a.getInventory() instanceof ConfigMenuInventory w&&w.getDelegate() instanceof PatternReturnInventory)slot=new PatternReturnSlot(w,a.getSlotIndex());
  return super.addSlot(slot,semantic);
 }
}
