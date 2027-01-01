package jiangchao.mix;
import jiangchao.*;
import net.minecraft.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(value=class_310.class,remap=false)
abstract class Action {
 @Redirect(method="method_1508",at=@At(value="FIELD",target="Lnet/minecraft/class_315;field_1904:Lnet/minecraft/class_304;"))
 private class_304 jc$fire(class_315 o){return Kit.live()?o.field_1886:o.field_1904;}
 @Redirect(method="method_1508",at=@At(value="FIELD",target="Lnet/minecraft/class_315;field_1886:Lnet/minecraft/class_304;"))
 private class_304 jc$sight(class_315 o){return Kit.live()?o.field_1904:o.field_1886;}
 @Inject(method="method_1536",at=@At("HEAD"),cancellable=true)
 private void jc$stop(CallbackInfoReturnable<Boolean> r){if(Kit.live())r.setReturnValue(false);}
 @Inject(method="method_1590",at=@At("HEAD"),cancellable=true)
 private void jc$protect(boolean hit,CallbackInfo r){if(Kit.live())r.cancel();}
}
@Mixin(value=class_309.class,remap=false)
abstract class Keys {
 @Inject(method="method_1466",at=@At("HEAD"),cancellable=true)
 private void jc$key(long win,int key,int scan,int action,int mods,CallbackInfo ci){
   if(cn.shanghai.army.front.Board.battleKey(win,key,action,mods)){ci.cancel();return;}
   if(key==82&&action!=0&&mods==0&&Kit.live()){
     if(action==1)Kit.reload();
     ci.cancel();
   }
 }
}
@Mixin(value=class_757.class,remap=false)
abstract class Camera {
 @Inject(method="method_3196",at=@At("RETURN"),cancellable=true)
 private void jc$zoom(class_4184 cam,float d,boolean world,CallbackInfoReturnable<Double> r){
   if(world&&Kit.held()!=0&&r.getReturnValue()>1)r.setReturnValue(Kit.zoom(r.getReturnValue()));
 }
}
@Mixin(value=class_759.class,remap=false)
abstract class Hands {
 @Inject(method="method_3228",at=@At("HEAD"),cancellable=true)
 private void jc$draw(class_742 p,float d,float pitch,class_1268 hand,float swing,class_1799 stack,float equip,class_4587 s,class_4597 out,int light,CallbackInfo ci){
   if(hand==class_1268.field_5810&&Kit.held()!=0){ci.cancel();return;}
   int g=Kit.item(stack);
   if(g==0)return;
   View.hand(g,(hand==class_1268.field_5808)==(p.method_6068()==class_1306.field_6183),s,out,light,equip);
   ci.cancel();
 }
}
@Mixin(value=class_918.class,remap=false)
abstract class Items {
 @Inject(method="method_23179",at=@At("HEAD"),cancellable=true)
 private void jc$draw(class_1799 stack,class_811 kind,boolean left,class_4587 s,class_4597 out,int light,int overlay,class_1087 model,CallbackInfo ci){
   int g=Kit.item(stack);
   if(g==0)return;
   View.item(g,kind,s,out,light);
   ci.cancel();
 }
}
@Mixin(value=class_329.class,remap=false)
abstract class Hud {
 @Inject(method="method_1736",at=@At("HEAD"),cancellable=true)
 private void jc$crosshair(class_332 ctx,CallbackInfo ci){if(Kit.held()!=0)ci.cancel();}
 @Inject(method="method_1758",at=@At("HEAD"),cancellable=true)
 private void jc$server(class_2561 t,boolean color,CallbackInfo ci){
   if(t!=null&&Kit.held()!=0&&Kit.packet(t.getString()))ci.cancel();
 }
}
