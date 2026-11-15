package dev.mmcrextra.client;
import dev.mmcrextra.pattern.*;
import appeng.client.gui.implementations.PatternProviderScreen;
import appeng.client.gui.style.StyleManager;
import appeng.client.gui.widgets.IconButton;
import appeng.client.gui.Icon;
import appeng.menu.SlotSemantics;
import cn.howxu.mmcr.compat.appliedenergistics2.loaded.client.InputIsolationButton;
import cn.howxu.mmcr.internal.menu.InputIsolationMenuState;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.network.chat.Component;
import java.util.List;
/** Uses the same AE2/EAE style documents and widgets as MMCR's native pattern interfaces. */
public final class ExtraPatternScreen extends PatternProviderScreen<ExtraPatternMenu> {
 private final InputIsolationButton isolationButton;
 private int isolationGestureButton=-1;
 public ExtraPatternScreen(ExtraPatternMenu menu,Inventory inventory,Component title){
  super(menu,inventory,title,StyleManager.loadStyleDoc(menu.pageSize()==36?"/screens/ex_pattern_provider.json":"/screens/pattern_provider.json"));
  setTextContent(TEXT_ID_DIALOG_TITLE,menu.host.getBlockState().getBlock().getName());
  if(menu.kind.buffered())addToLeftToolbar(new IconButton(b->send(80)){
   protected Icon getIcon(){return Icon.BACK;}
   public List<Component> getTooltipMessage(){return List.of(Component.translatable("gui.mmcr_extra.return_buffer"),Component.translatable("gui.mmcr_extra.queued",menu.queued));}
  });
  if(menu.pages()>1)addToLeftToolbar(new IconButton(b->send(100+(menu.page+1)%menu.pages())){
   protected Icon getIcon(){return Icon.S_CYCLE;}
   public List<Component> getTooltipMessage(){return List.of(Component.translatable("gui.mmcr_extra.pattern_page",menu.page+1,menu.pages()));}
  });
  isolationButton=new InputIsolationButton(enabled->send(enabled?InputIsolationMenuState.ENABLE:InputIsolationMenuState.DISABLE));
  addToLeftToolbar(isolationButton);isolationButton.updateState(menu.isolation);
 }
 private void send(int id){if(minecraft.gameMode!=null)minecraft.gameMode.handleInventoryButtonClick(menu.containerId,id);setFocused(null);}
 @Override protected void init(){isolationGestureButton=-1;super.init();}
 @Override public boolean mouseClicked(double x,double y,int button){isolationGestureButton=-1;boolean isolation=(button==0||button==1)&&isolationButton.isMouseOver(x,y);boolean handled=super.mouseClicked(x,y,button);if(isolation&&handled){isolationGestureButton=button;setFocused(null);setDragging(false);}return handled;}
 @Override public boolean mouseDragged(double x,double y,int button,double dx,double dy){return button==isolationGestureButton||super.mouseDragged(x,y,button,dx,dy);}
 @Override public boolean mouseReleased(double x,double y,int button){if(button==isolationGestureButton){isolationGestureButton=-1;return true;}return super.mouseReleased(x,y,button);}
 @Override protected void updateBeforeRender(){
  super.updateBeforeRender();isolationButton.updateState(menu.isolation);
  var slots=menu.getSlots(SlotSemantics.ENCODED_PATTERN);
  for(int i=0;i<slots.size();i++){var s=slots.get(i);((dev.mmcrextra.mixin.ExtraSlotPositionAccessor)(Object)s).extraX(8+(i%9)*18);((dev.mmcrextra.mixin.ExtraSlotPositionAccessor)(Object)s).extraY((menu.pageSize()==36?42:45)+(i%menu.pageSize()/9)*18);}
 }
 public static void register(net.neoforged.neoforge.client.event.RegisterMenuScreensEvent e){e.register(PatternExpansion.MENU.get(),ExtraPatternScreen::new);}
}
