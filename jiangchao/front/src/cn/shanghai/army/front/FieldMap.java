package cn.shanghai.army.front;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.MathHelper;
import java.util.*;
import static cn.shanghai.army.front.Board.*;
import static cn.shanghai.army.front.Match.*;

/** North-up view shared by HUD, route selector and debrief. Coordinates relative to Front.X/Z. */
final class FieldMap {
 static int width(int w,int h){return Math.max(96,Math.min(Math.min(180,w/4),h*2/3));}
 static final int[][] ROAD={{-151,0},{-133,42},{-112,42},{-87,108},{87,108},{112,42},{133,42},{151,0}};
 static final int[][] PORT={{-181,74},{-174,143},{-141,170},{141,170},{174,143},{181,74}};
 static final Map<Integer,int[]> prev=new HashMap<>();
 static long start;static int interval=250;
 static void sample(List<int[]> last,List<int[]> now){
  prev.clear();
  long current=System.nanoTime()/1000000;
  interval=(int)Math.max(75,Math.min(300,current-start));start=current;
  for(int[] u:last)if(u.length>5)prev.put(u[5],u);
  for(int[] u:now)if(u.length>5){
   int[] p=prev.get(u[5]);
   if(p!=null&&(p[0]!=u[0]||p[1]!=u[1]||Math.abs(p[2]-u[2])+Math.abs(p[3]-u[3])>26))prev.remove(u[5]);
  }
 }
 final DrawContext d;
 final MinecraftClient mc=MinecraftClient.getInstance();
 final int x,y,w,h;
 FieldMap(DrawContext d,int x,int y,int w,int h){this.d=d;this.x=x;this.y=y;this.w=w;this.h=h;}
 int px(double a){return x+5+(int)Math.round((Math.max(-250,Math.min(250,a))+250)*(w-11)/500.0);}
 int pz(double b){return y+5+(int)Math.round((Math.max(-150,Math.min(210,b))+150)*(h-11)/360.0);}
 void box(int a,int b,int width,int height,int c){d.fill(a,b,a+width,b+height,c);}
 void text(String str,int a,int b,int c){d.drawText(mc.textRenderer,str,a,b,c,false);}
 void path(int[][] xy,int mult,int c){
  for(int i=1;i<xy.length;i++){
   int a=px(xy[i-1][0]),b=pz(mult*xy[i-1][1]),dx=px(xy[i][0])-a,dz=pz(mult*xy[i][1])-b;
   if(dz==0){box(a,b,dx+1,2,c);continue;}
   int n=Math.max(Math.abs(dx),Math.abs(dz));
   for(int j=0;j<=n;j++)box(a+dx*j/n,b+dz*j/n,2,2,c);
  }
 }
 void diamond(int a,int b,int size,int c){for(int i=-size;i<=size;i++){int j=size-Math.abs(i);box(a-j,b+i,2*j+1,1,c);}}
 void core(int s){
  int a=px(s==0?-178:178),b=pz(0),ink=color(s);
  box(a-5,b-7,11,15,INK);box(a-4,b-6,9,13,ink);box(a-3,b-5,7,11,0xff132132);
  int n=9*v[5+s*4]/MAX;if(n>0)box(a-2,b+5-n,5,n,ink);
 }
 void me(float dt){
  var p=mc.player;if(p==null)return;
  int ax=px(MathHelper.lerp(dt,p.prevX,p.getX())-Front.X-.5);
  int az=pz(MathHelper.lerp(dt,p.prevZ,p.getZ())-Front.Z-.5);
  var ms=d.getMatrices();ms.push();ms.translate(ax+.5,az+.5,1);
  ms.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Z.rotationDegrees(p.getYaw(dt)+180f));
  box(-1,-5,2,2,INK);box(-2,-3,4,2,INK);box(-3,-1,6,2,INK);box(-4,1,8,3,INK);
  box(-1,-4,2,2,W);box(-2,-2,4,4,W);box(-3,0,6,3,W);box(-1,1,2,2,T);
  ms.pop();
 }
 void paint(float dt,boolean header,boolean panel,int mx,int my){
  int top=header?y-15:y;
  box(x-1,top-1,w+2,h+y-top+2,0xee091321);
  box(x,top,w,1,T);
  if(header){
   box(x+5,top+6,3,3,T);text(v[3]>=0?"终局":v[2]==0?"待命":"战场",x+12,top+4,W);
   String t=clock(v[1]);text(t,x+(w-mc.textRenderer.getWidth(t))/2+3,top+4,T);text("N",x+w-13,top+4,DIM);
  }
  box(x,y,w,h,0xff142539);
  int sea=pz(131);box(x,sea,w,y+h-sea,0xff0b354d);
  box(x,sea,w,1,0xff205775);
  for(int a=-200;a<=200;a+=50)box(px(a),y,1,h,0x333c617d);
  for(int b=-100;b<=200;b+=50)box(x,pz(b),w,1,0x333c617d);
  for(int i=y+1;i<y+h-2;i+=5)box(px(0),i,1,2,0x887da2bb);
  for(int s=0;s<2;s++){
   int a=px(s==0?-178:178),b=pz(0);
   box(a-9,b-12,19,25,s==0?0x553f1932:0x55205eb5);
  }
  for(int i=-1;i<=1;i++)path(ROAD,i,panel&&(lane==3||lane==i+1)?0xff438b88:0xff43617b);
  path(PORT,1,0xff187e9e);
  if(panel){
   for(int l=0;l<3;l++)text(LANES[l],px(-50),pz((l-1)*108)-12,lane==3||lane==l?T:DIM);
   text("南港",px(-21),pz(170)-10,L);
  }
  core(0);core(1);
  for(int[] b:forts){
   int a=px(b[2]),z=pz(b[3]);int c=color(b[0]);
   if(b[1]==0){box(a-1,z,3,1,c);continue;}
   box(a-2,z-2,5,5,c);box(a-1,z-1,3,3,INK);box(a,z,1,1,b[1]==1?G:T);
  }
  String tip=null;
  float alpha=Math.min(1f,(float)(System.nanoTime()/1000000-start)/interval);
  for(int[] u:units){
   int[] p=u.length>5?prev.get(u[5]):null;
   int a=px(p==null?u[2]:p[2]+alpha*(u[2]-p[2])),b=pz(p==null?u[3]:p[3]+alpha*(u[3]-p[3]));
   int c=color(u[0]);
   if(foot(u[1]))box(a-1,b-1,3,3,c);
   else {diamond(a,b,3,INK);diamond(a,b,2,c);if(u[1]==2)box(a-3,b,7,1,c);if(u[1]==3)box(a-2,b,5,1,W);}
   if(panel&&Math.abs(a-mx)+Math.abs(b-my)<6)tip=TYPE[u[1]]+"  "+u[4]+" HP";
  }
  if(v[34]>0){
   int a=px(bossAt[0]),b=pz(bossAt[1]);
   diamond(a,b,5+(int)(System.currentTimeMillis()/320%2),0x886539a5);
   diamond(a,b,4,0xffc392ff);diamond(a,b,2,INK);diamond(a,b,1,G);
  }
  me(dt);
  if(tip!=null){box(x+4,y+4,mc.textRenderer.getWidth(tip)+8,14,INK);text(tip,x+8,y+7,W);}
 }
}
