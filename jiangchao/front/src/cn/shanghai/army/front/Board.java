package cn.shanghai.army.front;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.*;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
import java.util.*;
import static cn.shanghai.army.front.Match.*;

public final class Board implements ClientModInitializer {
 static List<int[]> forts=List.of();
 static int[] bossAt={0,0};
 public static boolean onField(){return live;}
 public static boolean panelOpen(){return MinecraftClient.getInstance().currentScreen instanceof Panel;}
 public static boolean battleKey(long window,int key,int action,int mods){
  if(!live||action==GLFW.GLFW_RELEASE)return false;
  var mc=MinecraftClient.getInstance();
  if(mc.player==null||mc.getWindow().getHandle()!=window||!mc.isWindowFocused()||
     GLFW.glfwGetKey(window,GLFW.GLFW_KEY_F3)==GLFW.GLFW_PRESS)return false;
  var binding=BattleKey.lookup(key,mods,v[3]<0,mc.currentScreen!=null||mc.getOverlay()!=null||mc.player.hasVehicle());
  if(binding==null)return false;
  if(action==GLFW.GLFW_PRESS)run(binding.command);
  return true;
 }
 static boolean sending;static int next;static String hit="";static long mark;
 static int[] v=new int[44];static List<int[]> jobs=List.of(),units=List.of();
 static boolean live;static int type,n=1,lane=1,mode,tab;static long until;static String note="";
 static final int W=0xffe6f3ff,DIM=0xff8ba6b8,T=0xff4de3c8,G=0xffffc15c,R=0xffff586b,L=0xff49adff,INK=0xff091320;
 static int color(int s){return s==0?R:L;}
 static String clock(int tick){return String.format("%02d:%02d",tick/600,tick/10%60);}
 static int[] parse(String s){String[] a=s.split(",");int[] n=new int[a.length];for(int i=0;i<a.length;i++)n[i]=Integer.parseInt(a[i]);return n;}
 static List<int[]> rows(String line){List<int[]> ls=new ArrayList<>();for(String s:line.split(";"))if(!s.isEmpty())ls.add(parse(s));return ls;}
 static void run(String s){var mc=MinecraftClient.getInstance();if(mc.player!=null)mc.player.networkHandler.sendChatCommand("jc3 "+s);}
 static void clear(){live=false;forts=jobs=units=List.of();FieldMap.prev.clear();bossAt=new int[]{0,0};mark=0;sending=false;next=0;v=new int[44];until=0;Fx.clear();}
 static void receive(MinecraftClient mc,String line){
  if(line.startsWith("H")){hit=line.substring(1);mark=System.currentTimeMillis()+550;return;}
  if(line.startsWith("F")){Fx.receive(line.substring(1));return;}
  if(line.equals("Q")){clear();if(mc.currentScreen instanceof Panel)mc.setScreen(null);return;}
  if(line.equals("O")){mc.setScreen(new Panel());return;}
  if(line.startsWith("N")){note=line.substring(1);until=System.currentTimeMillis()+3000;return;}
  if(!line.startsWith("S"))return;
  String[] part=line.substring(1).split("\\|",-1);int[] prev=v;
  v=parse(part[0]);jobs=rows(part[1]);
  var updated=rows(part[2]);FieldMap.sample(v[1]<prev[1]?List.of():units,updated);units=updated;
  bossAt=part.length>3&&!part[3].isEmpty()?parse(part[3]):new int[]{0,0};
  forts=part.length>4?rows(part[4]):List.of();live=true;
  if((prev[4]<60&&v[4]>=60)||(v[3]<0&&prev[4]>=60))mc.setScreen(new Panel());
 }
 public void onInitializeClient(){
  var board=KeyBindingHelper.registerKeyBinding(new KeyBinding("江潮 · 指挥面板",GLFW.GLFW_KEY_B,"江潮战争"));
  ClientPlayNetworking.registerGlobalReceiver(Front.CHANNEL,(c,h,b,r)->{String text=b.readString();c.execute(()->receive(c,text));});
  ClientPlayConnectionEvents.DISCONNECT.register((h,c)->clear());
  ClientTickEvents.END_CLIENT_TICK.register(c->{
   if(c.player==null)return;
   while(board.wasPressed())if(c.currentScreen==null)c.setScreen(new Panel());
   var item=c.player.getMainHandStack();
   boolean pressing=live&&c.currentScreen==null&&!c.player.isSneaking()&&item.hasNbt()&&item.getNbt().getInt("JcType")==4&&c.options.attackKey.isPressed();
   if(pressing!=sending||pressing&&--next<=0){
    if(ClientPlayNetworking.canSend(Front.CONTROL)){var buf=net.fabricmc.fabric.api.networking.v1.PacketByteBufs.create();buf.writeBoolean(pressing);ClientPlayNetworking.send(Front.CONTROL,buf);}
    sending=pressing;next=6;
   }
   Fx.tick(c);
  });
  net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STARTED.register(game->HudRenderCallback.EVENT.register((d,dt)->{
   var c=MinecraftClient.getInstance();if(!live||c.options.hudHidden||c.currentScreen instanceof Panel)return;
   int w=c.getWindow().getScaledWidth(),h=c.getWindow().getScaledHeight(),cx=w/2;
   int mw=FieldMap.width(w,h),mapLeft=w-mw-6;
   int half=Math.min(156,(mapLeft-12)/2),anchor=Math.min(cx,mapLeft-6-half);
   var m=d.getMatrices();m.push();m.translate(0,0,250);
   new FieldMap(d,mapLeft,21,mw,mw*71/100).paint(dt,true,false,0,0);
   d.fill(anchor-half,4,anchor+half,31,INK);
   for(int i=0;i<2;i++){
    int a=anchor+(i-1)*half+5,hp=v[5+i*4],len=half-10;
    int tint=color(i);
    String words=(i==0?"赤潮":"苍穹")+"   "+hp;
    if(c.textRenderer.getWidth(words+" / 30000")<len)words+=" / 30000";
    d.drawText(c.textRenderer,words,a,8,tint,false);
    d.fill(a,21,a+len,26,0xff304152);
    int size=len*hp/MAX;
    if(size>0)d.fill(a+(i==0?len-size:0),21,a+(i==0?len:size),26,tint);
    for(int j=1;j<4;j++)d.fill(a+j*len/4,21,a+j*len/4+1,26,INK);
   }
   int y=h-105;
   if(v[34]>0){
    int k=v[34]-1,bc=Math.min(cx,mapLeft-76);
    d.fill(bc-71,32,bc+71,52,INK);
    d.drawCenteredTextWithShadow(c.textRenderer,BNAME[k]+"  "+v[35]+" / "+BOSS_HP[k],bc,35,G);
    d.fill(bc-66,46,bc-66+v[35]*132/BOSS_HP[k],49,0xffae79ff);
   }
   m.pop();
   int net=v[37];
   d.drawText(c.textRenderer,"访客 "+(net==0?"--":net)+" ms",7,36,net>=180?R:T,true);
   if(v[40]>0)d.drawCenteredTextWithShadow(c.textRenderer,"复活倒计时  "+((v[40]+19)/20)+" 秒",cx,(y+105)/2-30,G);
   else if(mark>System.currentTimeMillis())d.drawCenteredTextWithShadow(c.textRenderer,hit,cx,(y+105)/2+16,G);
   d.fill(6,y-26,149,y,0xce0b1521);
   d.drawText(c.textRenderer,"C  "+HERO[v[29]]+"  "+cd(v[32]),13,y-23,T,false);
   d.drawText(c.textRenderer,v[30]==0?"I  中央首领  "+(v[34]>0?"争夺中":v[36]>0?clock(v[36]):"已结束"):"X  "+POWER[v[30]]+"   "+cd(v[33]),13,y-11,G,false);
   d.fill(6,y,149,y+45,0xe00b1521);d.fill(6,y,8,y+45,color(v[0]));
   d.drawText(c.textRenderer,(v[0]==0?"赤潮":"苍穹")+"  "+clock(v[1])+"   "+(v[2]==0?"等待对方":v[3]>=0?"已结束":"$ "+v[13]),13,y+5,G,false);
   d.drawText(c.textRenderer,"兵 "+v[15]+"/30   载具 "+v[16]+"/8   B 指挥",13,y+18,W,false);
   d.drawText(c.textRenderer,v[21]>0?"EMP 停机 "+(v[21]+9)/10+"s":"G 重炮 "+cd(v[20])+"  N 岸防 "+cd(v[19]),13,y+31,T,false);
   if(v[5+v[0]*4]<=7500&&v[3]<0)d.fill(0,0,c.getWindow().getScaledWidth(),3,0x99ff3038);
  }));
 }
 static String cd(int n){return n<=0?"就绪":(n+9)/10+"s";}
 static class Panel extends Screen {
  Panel(){super(Text.literal("江潮战争 · 联合指挥"));}
  final List<Click> clicks=new ArrayList<>();int mx,my;float scale;int left,top;
  record Click(int x,int y,int w,int h,Runnable r){boolean has(int a,int b){return a>=x&&a<x+w&&b>=y&&b<y+h;}}
  public boolean shouldPause(){return false;}
  public boolean keyPressed(int k,int sc,int mods){if(k==GLFW.GLFW_KEY_B){close();return true;}return super.keyPressed(k,sc,mods);}
  public boolean mouseClicked(double x,double y,int key){
   if(key==0)for(Click b:clicks)if(b.has((int)((x-left)/scale),(int)((y-top)/scale))){b.r.run();return true;}return false;
  }
  DrawContext d;
  void label(String s,int x,int y,int c){d.drawText(textRenderer,s,x,y,c,false);}
  void box(int x,int y,int w,int h,int col){d.fill(x,y,x+w,y+h,col);}
  void btn(int x,int y,int w,int h,String s,int col,boolean on,Runnable r){
   var b=new Click(x,y,w,h,r);clicks.add(b);boolean hover=b.has(mx,my);
   box(x,y,w,h,on?col:hover?0xff30495c:0xff192d40);box(x,y,2,h,col);
   label(s,x+(w-textRenderer.getWidth(s))/2,y+(h-8)/2,on?INK:hover?W:col);
  }
  void radar(float dt){
   var chart=new FieldMap(d,14,62,234,158);
   chart.paint(dt,false,true,mx,my);
   for(int l=0;l<3;l++){
    int j=l;
    clicks.add(new Click(79,chart.pz((l-1)*108)-18,103,36,()->{if(type!=3)lane=j;}));
   }
   for(int s=0;s<2;s++){int y=229+s*21,hp=v[5+4*s];
    label((s==0?"赤潮  ":"苍穹  ")+hp+" / 30000",16,y,color(s));
    box(118,y+2,126,5,0xff304152);box(118,y+2,hp*126/MAX,5,color(s));
   }
  }
  void dispatch(){
   for(int i=0;i<9;i++){int j=i;btn(262+79*(i%3),70+18*(i/3),76,16,TYPE[i]+" "+COST[i],T,type==i,()->{type=j;if(type==3)lane=2;});}
   label(HP[type]+"HP  "+SPEED[type]+"格/s  "+HIT[type]+"伤害/"+(PERIOD[type]/10f)+"s   "+PERK[type],262,128,DIM);
   label("每路数量     "+n,262,152,W);
   btn(348,146,26,19,"-",W,false,()->n=Math.max(1,n-1));btn(379,146,26,19,"+",W,false,()->n=Math.min(10,n+1));
   btn(410,146,40,19,"×5",W,false,()->n=5);btn(455,146,40,19,"×10",W,false,()->n=10);
   for(int i=0;i<4;i++){int j=i;btn(262+i*59,172,56,21,new String[]{"北线","中线","南线","全线"}[i],L,lane==i,()->lane=type==3?2:j);}
   for(int i=0;i<3;i++){int j=i;btn(262+i*79,200,75,20,new String[]{"立即出动","30 秒后","每 30 秒"}[i],G,mode==i,()->mode=j);}
   int total=n*(lane==3?3:1);
   btn(262,229,233,27,"签发出动令    × "+total+"     /     $"+(total*COST[type]),T,true,()->run("send "+type+" "+n+" "+lane+" "+mode));
  }
  void upgrade(){
   for(int i=0;i<6;i++){
    int j=i,x=262+i%2*119,y=76+i/2*46,l=v[23+i];
    btn(x,y,114,21,UPG[i]+" "+l+"  "+(l>=5?"MAX":"$"+BASECOST[i]*(1+l)),T,l>=5,()->run("up "+j));
    label(new String[]{"每秒 +5 经费","部队伤害 +12%","部队减伤 +6%","移动 +8%","玩家火力 +12%","职业冷却 -2 秒"}[i],x+4,y+25,DIM);
   }
   label("每项升至 5 级  ·  点击立即购买下一级",263,222,G);
   label("已研发的装备与等级加成可同时生效",263,242,W);
  }
  void defense(){
   label("准星选址 · 12 格内，炮塔限己方半场",263,78,W);
   btn(262,97,113,23,"Z 速射塔  $100",G,false,()->place(1));
   btn(381,97,114,23,"H 霜冻塔  $140",L,false,()->place(2));
   btn(262,127,113,23,"J 升级塔  $60起",T,false,()->place(-1));
   btn(381,127,114,23,"U 拆除回收",R,false,()->place(-2));
   btn(262,157,233,24,"V   放置掩体   $5",W,false,()->place(0));
   label("塔 "+v[39]+"/6      掩体 "+v[38]+"/48     最高 4 层",262,191,G);
   label("速射塔持续射击，霜冻塔范围减速",262,211,DIM);
   label("瞄准塔按 J 升级  ·  60 / 120 / 180",262,229,DIM);
   label("瞄准己方塔或掩体按 U 回收",262,246,DIM);
  }
  void place(int kind){run("build "+kind);close();}
  void heroes(){
   for(int i=0;i<4;i++){int j=i,x=262+i%2*119,y=73+i/2*41;
    btn(x,y,114,20,HERO[i],T,v[29]==i,()->run("role "+j));label(new String[]{"枪伤 +55% · 8.5 秒","减伤 75% · 10 秒","核心 +850 / 修塔","高速跳跃 · 10 秒"}[i],x,y+24,DIM);}
   btn(262,157,114,21,"C 职业  "+cd(v[32]),T,false,()->{run("skill");close();});
   btn(381,157,114,21,"X 首领  "+cd(v[33]),G,false,()->{run("ult");close();});
   for(int i=1;i<=3;i++){int j=i;btn(262+(i-1)*79,185,75,18,POWER[i],(v[31]&(1<<(i-1)))!=0?G:DIM,v[30]==i,()->run("power "+j));}
   label(v[34]>0?BNAME[v[34]-1]+"   "+v[35]+" HP":v[36]>0?"下次刷新  "+clock(v[36]):"本局首领已全部登场",262,211,W);
   btn(262,229,233,26,"I 前往中央大道   /   "+cd(v[43]),L,false,()->{run("center");close();});
  }
  void science(){
   String[] detail={"部队减伤 20%","核心伤害 +25%","开放空中支援","开放南港舰队","哨塔伤害 210","全域停机 8 秒"};
   for(int i=0;i<6;i++){int j=i;boolean ok=(v[14]&(1<<i))!=0;int x=262+(i%2)*119,y=76+(i/2)*45;
    btn(x,y,114,21,TECH[i]+(ok?"  已研":"  $"+PRICE[i]),T,ok,()->run("tech "+j));label(detail[i],x+4,y+25,DIM);}
   btn(262,215,113,25,"N 岸防炮 / "+cd(v[19]),G,false,()->run("tower"));
   btn(381,215,114,25,"M EMP / "+cd(v[18]),L,false,()->run("emp"));
   label("G 手持模拟枪发射重炮   冷却 4 秒",263,248,DIM);
  }
  void queue(){
   label("待出动 "+v[17]+"    定时计划 "+jobs.size()+" / 4",262,82,W);
   int i=0;for(var j:jobs){int index=i++,y=102+26*index;
    label(TYPE[j[0]]+" ×"+j[1]+"  "+LANES[j[2]]+"  "+(j[4]==2?"循环 ":"")+" "+cd(j[3]),262,y+5,W);
    btn(450,y,45,20,"取消",R,false,()->run("cancel "+index));}
   label("定时扣费，单次计划缺额时自动等待",262,211,DIM);
   btn(262,230,233,24,"停止计划  /  退还未出动经费",R,false,()->run("stop"));
  }
  public void render(DrawContext draw,int x,int y,float dt){
   d=draw;clicks.clear();scale=Math.min((width-6)/510f,(height-6)/304f);left=(int)((width-510*scale)/2);top=(int)((height-304*scale)/2);
   mx=(int)((x-left)/scale);my=(int)((y-top)/scale);
   box(0,0,width,height,0x80030c14);var mat=d.getMatrices();mat.push();mat.translate(left,top,0);mat.scale(scale,scale,1);
   box(0,0,510,304,0xfc0e1d2c);box(0,0,510,2,T);box(0,2,510,32,INK);
   label("江潮  /  风暴前线   4.1",14,14,W);label(live?clock(v[1])+"    "+(v[22]==1?"演练":v[2]==0?"等待另一方上线":"联合作战"):"联合指挥",185,14,T);
   btn(461,8,34,18,"×",DIM,false,this::close);
   if(!live){
    label("选择指挥部   /   守住己方核心，派遣部队摧毁对方核心",96,104,W);
    btn(100,133,146,32,"赤潮  /  西部基地",R,true,()->run("red"));btn(264,133,146,32,"苍穹  /  东部基地",L,true,()->run("blue"));
    label("限江潮战争存档  ·  快捷栏请留一个空位",133,190,DIM);
   }else if(v[3]>=0){
    new FieldMap(draw,387,38,107,70).paint(dt,false,false,0,0);
    label(v[3]==2?"双方核心同时失守":v[3]==v[0]?"任务完成   /   胜利":"核心失守   /   战败",195,58,G);
    label("作战时长    "+clock(v[1]),202,82,W);
    label("阵营",52,113,DIM);for(int j=0;j<4;j++)label(new String[]{"派遣","击毁","核心伤害","剩余耐久"}[j],126+84*j,113,DIM);
    for(int i=0;i<2;i++){int t=5+i*4,h=139+i*24;label(i==0?"赤潮":"苍穹",52,h,color(i));for(int j=0;j<4;j++)label(""+v[t+(j+1)%4],126+84*j,h,W);}
    if(v[4]>=60)btn(104,217,142,26,"重新开战",T,true,()->run("again"));
    btn(264,217,142,26,"返回上海站",G,false,()->run("leave"));
   }else{
    label(v[0]==0?"赤潮  /  西部":"苍穹  /  东部",14,44,color(v[0]));label("$ "+v[13]+"   +"+(10+v[23]*5)+"/s",96,44,G);label("兵 "+v[15]+"   载 "+v[16],184,44,W);
    for(int i=0;i<6;i++){int j=i;btn(262+i*39,41,37,22,new String[]{"出兵","科研","队列","升级","塔防","技能"}[i],T,tab==i,()->tab=j);}
    radar(dt);if(tab==0)dispatch();if(tab==1)science();if(tab==2)queue();if(tab==3)upgrade();if(tab==4)defense();if(tab==5)heroes();
    if(v[2]==0&&v[0]==0)btn(303,274,98,20,"单人演练",G,false,()->run("solo"));
    btn(412,274,83,20,"返回上海",DIM,false,()->run("leave"));
   }
   label(until>System.currentTimeMillis()?note:"B 关闭   C 职业   X 首领   G 重炮   V 掩体",15,280,until>System.currentTimeMillis()?G:DIM);
   mat.pop();
  }
 }
}
