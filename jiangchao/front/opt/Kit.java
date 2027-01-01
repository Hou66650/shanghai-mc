package jiangchao;
import java.util.regex.*;
import net.minecraft.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import com.mojang.blaze3d.systems.RenderSystem;
import static java.lang.Math.*;

public final class Kit implements ClientModInitializer {
 static final String[] NAMES={"","赤电","蓝脉","白隼","疾风"};
 static final int[] MAX={0,24,12,5,100}, DUR={0,32,39,52,54}, COLOR={0,0xffff9655,0xff50eff7,0xffebf4ff,0xff89ff80};
 static final double[] OPT={1,1.5,2.5,5,1.35};
 static final Pattern STATUS=Pattern.compile("(\\d+) HP\\s+(赤电|蓝脉|白隼|疾风).*?\\s(\\d+)/(\\d+)(?:\\s+装填 (\\d+)t)?\\s+红 (\\d+)\\s+/\\s+蓝 (\\d+)");
 static final class_2960[] LENS=new class_2960[5];
 static int last=0,hp,ammo,red,blue,ticks,total,delay;
 static long changed,fired,stamp,frame;
 static float aim;
 static boolean zoomLogged,shotLogged,loadLogged,wasHeld;
 public void onInitializeClient(){
   for(int i=1;i<=4;i++)LENS[i]=new class_2960("jiangchao:textures/optic"+i+".png");
   ClientTickEvents.END_CLIENT_TICK.register(Kit::tick);
   HudRenderCallback.EVENT.register(Kit::draw);
   System.out.println("[JC-Optics] 4.1 ready / four optics / synced reload");
 }
 public static int item(class_1799 item){
   if(item==null||item.method_7960())return 0;
   var n=item.method_7969();
   return n!=null&&n.method_10577("JcDemo")?max(1,min(4,n.method_10550("JcType"))):0;
 }
 public static int held(){
   var c=class_310.method_1551();
   return c==null||c.field_1724==null?0:item(c.field_1724.method_6047());
 }
 public static boolean live(){
   var c=class_310.method_1551();
   return c!=null&&c.field_1755==null&&held()!=0;
 }
 public static void reload(){
   if(!live()||delay>0||ticks>0)return;
   int g=held();
   if(g==last&&fresh()&&ammo==MAX[g])return;
   class_310.method_1551().field_1724.field_3944.method_45730("trigger jc set 5");
   delay=9;
 }
 static float elapsed(long n){return (System.nanoTime()-n)*1e-9f;}
 static boolean fresh(){return last>0&&elapsed(stamp)<1.3f;}
 public static boolean packet(String message){
   Matcher m=STATUS.matcher(message);
   if(!m.find())return false;
   int g=m.group(2).equals("赤电")?1:m.group(2).equals("蓝脉")?2:m.group(2).equals("疾风")?4:3;
   int next=Integer.parseInt(m.group(3)),reload=m.group(5)==null?0:Integer.parseInt(m.group(5));
   boolean same=g==last&&fresh();
   if(same&&next<ammo&&ticks==0&&(reload==0||next==0)){
     fired=System.nanoTime();
     if(!shotLogged){System.out.println("[JC-Optics] shot acknowledged g="+g+" remaining="+next);shotLogged=true;}
   }
   if(reload>0&&(!same||ticks==0||reload>ticks)){
     total=reload<=9?9:DUR[g];
     if(total>9&&!loadLogged){System.out.println("[JC-Optics] reloading g="+g+" ticks="+reload);loadLogged=true;}
   }
   if(g!=last)System.out.println("[JC-Optics] equipped "+g);
   if(ticks>0&&reload==0)System.out.println("[JC-Optics] ready g="+g+" ammo="+next);
   if(reload!=ticks)changed=System.nanoTime();
   stamp=System.nanoTime();last=g;ammo=next;ticks=reload;hp=Integer.parseInt(m.group(1));
   red=Integer.parseInt(m.group(6));blue=Integer.parseInt(m.group(7));
   return true;
 }
 static void tick(class_310 c){
   if(delay>0)delay--;
   int g=held();
   if(g==0){
     if(wasHeld){last=0;ticks=0;aim=0;frame=0;fired=0;}
     wasHeld=false;return;
   }
   wasHeld=true;
   if(!fresh())ticks=0;
 }
 public static float sight(){
   var c=class_310.method_1551();
   long now=System.nanoTime();
   float dt=min(.075f,max(0,(now-frame)*1e-9f));
   frame=now;
   if(!live()||!c.field_1690.method_31044().method_31034()){aim=0;return 0;}
   if(ticks==0&&c.field_1690.field_1904.method_1434())aim=min(1,aim+dt*6.4f);
   else aim=max(0,aim-dt*8.2f);
   if(aim>.99f&&!zoomLogged){System.out.println("[JC-Optics] sight engaged x"+OPT[held()]);zoomLogged=true;}
   return aim*aim*(3-2*aim);
 }
 public static double zoom(double deg){
   int g=held();if(g==0)return deg;
   float a=sight();double f=1+(OPT[g]-1)*a;
   return toDegrees(atan(tan(toRadians(deg/2))/f))*2+kick()*.76;
 }
 static float kick(){
   float t=elapsed(fired);
   return t>.25f?0:(float)(min(1,t*45)*exp(-t*15)*(1+last*.25));
 }
 static float progress(){
   if(ticks<=0||total<=0||!fresh())return -1;
   return min(1,max(0,1-(ticks-min(1,elapsed(changed)*20))/total));
 }
 static void draw(class_332 ctx,float d){
   var c=class_310.method_1551();int g=held();
   if(g==0||c.field_1690.field_1842||cn.shanghai.army.front.Board.panelOpen())return;
   int w=ctx.method_51421(),h=ctx.method_51443(),x=w/2,y=h/2,col=COLOR[g];
   float a=sight();int black=0xff060a0e;
   if(a>.72f){
     int size=2*(int)(min(w,h)*(.467f+.03f*(1-a)));
     int l=x-size/2,t=y-size/2;
     ctx.method_25294(0,0,l,h,black);ctx.method_25294(l+size,0,w,h,black);
     ctx.method_25294(l,0,l+size,t,black);ctx.method_25294(l,t+size,l+size,h,black);
     RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
     ctx.method_25290(LENS[g],l,t,0,0,size,size,size,size);
     RenderSystem.disableBlend();
     ctx.method_51433(c.field_1772,"×"+OPT[g],7,8,col,true);
   }else if(ticks==0&&c.field_1690.method_31044().method_31034()){
     int r=4+round(6*kick());
     for(int q:new int[]{-1,1}){
       ctx.method_25294(x+q*r,y,x+q*(r+4),y+1,0xf5ffffff);
       ctx.method_25294(x,y+q*r,x+1,y+q*(r+4),0xf5ffffff);
     }
     ctx.method_25294(x-1,y-1,x+1,y+1,col);
   }
   if(!fresh())return;
   int bottom=h-34;
   ctx.method_25294(5,bottom-6,78,bottom+15,0xb00b1319);
   ctx.method_51433(c.field_1772,hp+" HP",10,bottom-3,0xfff5fbff,true);
   ctx.method_25294(10,bottom+9,73,bottom+12,0xff45515b);
   ctx.method_25294(10,bottom+9,10+63*min(100,hp)/100,bottom+12,hp>30?0xff4fe4af:0xffff684c);
   ctx.method_25294(w-81,bottom-6,w-5,bottom+15,0xb00b1319);
   ctx.method_51433(c.field_1772,NAMES[g]+"  "+ammo+" / "+MAX[g],w-76,bottom-3,ammo==0?0xffffac55:col,true);
   ctx.method_25294(w-76,bottom+9,w-10,bottom+12,0xff45515b);
   ctx.method_25294(w-76,bottom+9,w-76+66*min(ammo,MAX[g])/MAX[g],bottom+12,col);
   if(!cn.shanghai.army.front.Board.onField()){
     ctx.method_25294(x-40,4,x+40,19,0xaf0a1017);
   ctx.method_25300(c.field_1772,"红 "+red+"   ·   蓝 "+blue,x,7,0xfff8faff);
   }
   float p=progress();
   if(p>=0){
     ctx.method_25300(c.field_1772,total<=9?"切换中":"换弹  "+((ticks+1)/2)*.1f+"s",x,y+25,0xffffd994);
     ctx.method_25294(x-36,y+37,x+36,y+39,0xb525303a);
     ctx.method_25294(x-36,y+37,x-36+round(p*72),y+39,col);
   }else if(a<.30&&w>=365&&!cn.shanghai.army.front.Board.onField()){
     ctx.method_25300(c.field_1772,"左键 开火   右键 开镜   R 换弹   潜行＋左键 切枪",x,h-48,0xffebf3f6);
   }
 }
}
