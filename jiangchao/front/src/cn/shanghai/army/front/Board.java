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
 static boolean sending;static int next;static String hit="";static long mark;
 static int[] v=new int[44];static List<int[]> jobs=List.of(),units=List.of();
 static boolean live;static int type,n=1,lane=1,mode,tab;static long until;static String note="";
 static final int W=0xffe6f3ff,DIM=0xff8ba6b8,T=0xff4de3c8,G=0xffffc15c,R=0xffff586b,L=0xff49adff,INK=0xff091320;
 static int color(int s){return s==0?R:L;}
 static String clock(int tick){return String.format("%02d:%02d",tick/600,tick/10%60);}
 static int[] parse(String s){String[] a=s.split(",");int[] n=new int[a.length];for(int i=0;i<a.length;i++)n[i]=Integer.parseInt(a[i]);return n;}
 static List<int[]> rows(String line){List<int[]> ls=new ArrayList<>();for(String s:line.split(";"))if(!s.isEmpty())ls.add(parse(s));return ls;}
 static void run(String s){var mc=MinecraftClient.getInstance();if(mc.player!=null)mc.player.networkHandler.sendChatCommand("jc3 "+s);}
 static void clear(){live=false;jobs=units=List.of();v=new int[44];until=0;Fx.clear();}
 static void receive(MinecraftClient mc,String line){
  if(line.startsWith("H")){hit=line.substring(1);mark=System.currentTimeMillis()+550;return;}
  if(line.startsWith("F")){Fx.receive(line.substring(1));return;}
  if(line.equals("Q")){clear();if(mc.currentScreen instanceof Panel)mc.setScreen(null);return;}
  if(line.equals("O")){mc.setScreen(new Panel());return;}
  if(line.startsWith("N")){note=line.substring(1);until=System.currentTimeMillis()+3000;return;}
  if(!line.startsWith("S"))return;
  String[] part=line.substring(1).split("\\|",-1);int[] prev=v;
  v=parse(part[0]);jobs=rows(part[1]);units=rows(part[2]);live=true;
  if((prev[4]<60&&v[4]>=60)||(v[3]<0&&prev[4]>=60))mc.setScreen(new Panel());
 }
 public void onInitializeClient(){
  var board=KeyBindingHelper.registerKeyBinding(new KeyBinding("江潮 · 指挥面板",GLFW.GLFW_KEY_B,"江潮战争"));
  var rail=KeyBindingHelper.registerKeyBinding(new KeyBinding("江潮 · 脉冲重炮",GLFW.GLFW_KEY_F8,"江潮战争"));
  String[] keys={"职业技能","首领技能","放置掩体","拆除设施","升级防御塔","建速射塔","建霜冻塔"};
  String[] acts={"skill","ult","build 0","build -2","build -1","build 1","build 2"};
  int[] codes={44,46,59,91,61,45,39};KeyBinding[] bind=new KeyBinding[7];
  for(int i=0;i<7;i++)bind[i]=KeyBindingHelper.registerKeyBinding(new KeyBinding("江潮 · "+keys[i],codes[i],"江潮战争"));
  ClientPlayNetworking.registerGlobalReceiver(Front.CHANNEL,(c,h,b,r)->{String text=b.readString();c.execute(()->receive(c,text));});
  ClientPlayConnectionEvents.DISCONNECT.register((h,c)->clear());
  ClientTickEvents.END_CLIENT_TICK.register(c->{
   if(c.player==null)return;
   while(board.wasPressed())if(c.currentScreen==null)c.setScreen(new Panel());
   while(rail.wasPressed())if(live&&c.currentScreen==null)run("rail");
   for(int i=0;i<7;i++)while(bind[i].wasPressed())if(live&&c.currentScreen==null)run(acts[i]);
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
   int cx=c.getWindow().getScaledWidth()/2;
   var m=d.getMatrices();m.push();m.translate(0,0,250);
   int half=Math.min(156,cx-6);
   d.fill(cx-half,3,cx+half,31,INK);
   for(int i=0;i<2;i++){
    int a=cx+(i-1)*half+5,hp=v[5+i*4],len=half-10;
    int tint=color(i);
    d.drawText(c.textRenderer,(i==0?"赤潮":"苍穹")+"   "+hp+" / 30000",a,8,tint,false);
    d.fill(a,21,a+len,26,0xff304152);
    int size=len*hp/MAX;
    d.fill(a+(i==0?len-size:0),21,a+(i==0?len:size),26,tint);
    for(int j=1;j<4;j++)d.fill(a+j*len/4,21,a+j*len/4+1,26,INK);
   }
   m.pop();
   int y=c.getWindow().getScaledHeight()-105;
   if(v[34]>0){
    int k=v[34]-1;
    d.fill(cx-87,32,cx+87,52,INK);
    d.drawCenteredTextWithShadow(c.textRenderer,BNAME[k]+"   "+v[35]+" / "+BOSS_HP[k],cx,35,G);
    d.fill(cx-82,46,cx-82+v[35]*164/BOSS_HP[k],49,0xffae79ff);
   }
   int net=v[37];
   d.drawText(c.textRenderer,"访客 "+(net==0?"--":net)+" ms",7,36,net>=180?R:T,true);
   if(v[40]>0)d.drawCenteredTextWithShadow(c.textRenderer,"复活倒计时  "+((v[40]+19)/20)+" 秒",cx,(y+105)/2-30,G);
   else if(mark>System.currentTimeMillis())d.drawCenteredTextWithShadow(c.textRenderer,hit,cx,(y+105)/2+16,G);
   d.fill(6,y-26,149,y,0xce0b1521);
   d.drawText(c.textRenderer,HERO[v[29]]+"  "+cd(v[32]),13,y-23,T,false);
   d.drawText(c.textRenderer,v[30]==0?"中央首领   "+(v[36]>0?clock(v[36]):"争夺中"):POWER[v[30]]+"   "+cd(v[33]),13,y-11,G,false);
   d.fill(6,y,149,y+45,0xe00b1521);d.fill(6,y,8,y+45,color(v[0]));
   d.drawText(c.textRenderer,(v[0]==0?"赤潮":"苍穹")+"  "+clock(v[1])+"   "+(v[2]==0?"等待对方":v[3]>=0?"已结束":"$ "+v[13]),13,y+5,G,false);
   d.drawText(c.textRenderer,"兵 "+v[15]+"/30   载具 "+v[16]+"/8   B 指挥",13,y+18,W,false);
   d.drawText(c.textRenderer,v[21]>0?"EMP 停机 "+(v[21]+9)/10+"s":"F8 重炮 "+cd(v[20])+"  |  哨塔 "+cd(v[19]),13,y+31,T,false);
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
  void line(int x,int y,int a,int b,int c){
   int steps=Math.max(Math.abs(x-a),Math.abs(y-b));for(int i=0;i<=steps;i++)box(x+(a-x)*i/steps,y+(b-y)*i/steps,2,2,c);
  }
  void radar(){
   box(14,62,234,158,0xff09141f);box(14,195,234,25,0xff0c293c);
   for(int i=20;i<248;i+=16)box(i,62,1,158,0x214496ae);
   for(int i=66;i<220;i+=16)box(14,i,234,1,0x214496ae);
   for(int r=-1;r<=1;r++){
    int y=141+r*48,c=lane==3||lane==r+1?0xff488f87:0xff344d62;
    line(46,141,92,y,c);line(92,y,170,y,c);line(170,y,216,141,c);
    label(LANES[r+1],106,y-12,DIM);
    int l=r+1;clicks.add(new Click(88,y-16,86,34,()->{if(type!=3)lane=l;}));
   }
   for(int s=0;s<2;s++){
    int x=s==0?46:216;box(x-11,122,22,39,color(s));box(x-10,123,20,37,INK);
    label(s==0?"西":"东",x-4,137,color(s));
   }
   int sweep=(int)(System.currentTimeMillis()/24%234);box(14+sweep,62,1,158,0x8849c1b2);
   for(int[] u:units){
    int x=131+u[2]*48/100,y=141+u[3]*43/100,k=u[1]==0?2:4;
    box(x-k/2,y-k/2,k,k,color(u[0]));if(u[1]>1)box(x-3,y,7,1,W);
    if(Math.abs(x-mx)+Math.abs(y-my)<5)label(TYPE[u[1]]+" "+u[4],20,67,W);
   }
   label("南港   /   深水航道",82,202,L);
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
   btn(262,97,113,23,"速射塔   $100",G,false,()->place(1));
   btn(381,97,114,23,"霜冻塔   $140",L,false,()->place(2));
   btn(262,127,113,23,"升级塔  $60起",T,false,()->place(-1));
   btn(381,127,114,23,"拆除回收   [",R,false,()->place(-2));
   btn(262,157,233,24,"放置掩体  $5    /    分号键",W,false,()->place(0));
   label("塔 "+v[39]+"/6      掩体 "+v[38]+"/48     最高 4 层",262,191,G);
   label("速射塔持续射击，霜冻塔范围减速",262,211,DIM);
   label("瞄准塔按等号升级  ·  60 / 120 / 180",262,229,DIM);
   label("瞄准己方塔或掩体按左方括号回收",262,246,DIM);
  }
  void place(int kind){run("build "+kind);close();}
  void heroes(){
   for(int i=0;i<4;i++){int j=i,x=262+i%2*119,y=73+i/2*41;
    btn(x,y,114,20,HERO[i],T,v[29]==i,()->run("role "+j));label(new String[]{"枪伤 +55% · 8.5 秒","减伤 75% · 10 秒","核心 +850 / 修塔","高速跳跃 · 10 秒"}[i],x,y+24,DIM);}
   btn(262,157,114,21,"逗号 · "+cd(v[32]),T,false,()->{run("skill");close();});
   btn(381,157,114,21,"句号 · "+cd(v[33]),G,false,()->{run("ult");close();});
   for(int i=1;i<=3;i++){int j=i;btn(262+(i-1)*79,185,75,18,POWER[i],(v[31]&(1<<(i-1)))!=0?G:DIM,v[30]==i,()->run("power "+j));}
   label(v[34]>0?BNAME[v[34]-1]+"   "+v[35]+" HP":v[36]>0?"下次刷新  "+clock(v[36]):"本局首领已全部登场",262,211,W);
   btn(262,229,233,26,"前往中央大道   /   "+cd(v[43]),L,false,()->{run("center");close();});
  }
  void science(){
   String[] detail={"部队减伤 20%","核心伤害 +25%","开放空中支援","开放南港舰队","哨塔伤害 210","全域停机 8 秒"};
   for(int i=0;i<6;i++){int j=i;boolean ok=(v[14]&(1<<i))!=0;int x=262+(i%2)*119,y=76+(i/2)*45;
    btn(x,y,114,21,TECH[i]+(ok?"  已研":"  $"+PRICE[i]),T,ok,()->run("tech "+j));label(detail[i],x+4,y+25,DIM);}
   btn(262,215,113,25,"岸防炮 / "+cd(v[19]),G,false,()->run("tower"));
   btn(381,215,114,25,"EMP / "+cd(v[18]),L,false,()->run("emp"));
   label("F8 手持模拟枪发射重炮   冷却 4 秒",263,248,DIM);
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
   label("江潮  /  风暴前线    04",14,14,W);label(live?clock(v[1])+"    "+(v[22]==1?"演练":v[2]==0?"等待另一方上线":"联合作战"):"联合指挥",185,14,T);
   btn(461,8,34,18,"×",DIM,false,this::close);
   if(!live){
    label("选择指挥部   /   守住己方核心，派遣部队摧毁对方核心",96,104,W);
    btn(100,133,146,32,"赤潮  /  西部基地",R,true,()->run("red"));btn(264,133,146,32,"苍穹  /  东部基地",L,true,()->run("blue"));
    label("限江潮战争存档  ·  快捷栏请留一个空位",133,190,DIM);
   }else if(v[3]>=0){
    label(v[3]==2?"双方核心同时失守":v[3]==v[0]?"任务完成   /   胜利":"核心失守   /   战败",195,58,G);
    label("作战时长    "+clock(v[1]),202,82,W);
    label("阵营",52,113,DIM);for(int j=0;j<4;j++)label(new String[]{"派遣","击毁","核心伤害","剩余耐久"}[j],126+84*j,113,DIM);
    for(int i=0;i<2;i++){int t=5+i*4,h=139+i*24;label(i==0?"赤潮":"苍穹",52,h,color(i));for(int j=0;j<4;j++)label(""+v[t+(j+1)%4],126+84*j,h,W);}
    if(v[4]>=60)btn(104,217,142,26,"重新开战",T,true,()->run("again"));
    btn(264,217,142,26,"返回上海站",G,false,()->run("leave"));
   }else{
    label(v[0]==0?"赤潮  /  西部":"苍穹  /  东部",14,44,color(v[0]));label("$ "+v[13]+"   +"+(10+v[23]*5)+"/s",96,44,G);label("兵 "+v[15]+"   载 "+v[16],184,44,W);
    for(int i=0;i<6;i++){int j=i;btn(262+i*39,41,37,22,new String[]{"出兵","科研","队列","升级","塔防","技能"}[i],T,tab==i,()->tab=j);}
    radar();if(tab==0)dispatch();if(tab==1)science();if(tab==2)queue();if(tab==3)upgrade();if(tab==4)defense();if(tab==5)heroes();
    if(v[2]==0&&v[0]==0)btn(303,274,98,20,"单人演练",G,false,()->run("solo"));
    btn(412,274,83,20,"返回上海",DIM,false,()->run("leave"));
   }
   label(until>System.currentTimeMillis()?note:"B 关闭    , 职业    . 首领    ; 掩体    F8 重炮",15,280,until>System.currentTimeMillis()?G:DIM);
   mat.pop();
  }
 }
}
