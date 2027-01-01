package cn.shanghai.army.front;
import java.util.*;
import static java.lang.Math.*;

/** One deterministic tick per 100 ms. No chunks, entities or path-finding needed by the simulator. */
public final class Match {
 static final int MAX=30000;
 static boolean foot(int t){return t==0||t>=4;}
 static boolean ground(int t){return t!=2&&t!=3;}
 static final String[] UPG={"经济","部队火力","部队装甲","行军","枪械威力","技能冷却"},HERO={"先锋 · 超载","守护 · 力场","工程 · 修复","游侠 · 疾跑"},POWER={"无","能量虹吸","星核震爆","雷霆之力"};
 static final int[] BASECOST={100,120,100,80,120,80};
 static final String[] PERK={"齐射","爆破","俯冲","舰炮","长射程","冲锋","硬甲","连射","破障"};
 static final int[] TIMES={1200,6000,12000},BOSS_HP={8000,16000,32000};
 static final String[] BNAME={"晶能守卫","日蚀巨像","风暴龙王"};
 static class Boss {
  int stage,hp,spawn;double x,y,z;
  Boss(int stage,int tick){this.stage=stage;hp=BOSS_HP[stage];spawn=tick;y=stage==2?23:14;}
  void fly(int tick){double a=(tick-spawn)*.031;x=sin(a)*(stage==2?15:4);z=cos(a)*6;y=(stage==2?22:14)+1.4*sin(a*2);}
 }
 Boss boss;int events;int[] victors={-1,-1,-1};
 static final class Build {
  int id,side,kind,x,y,z,hp,lv=1,next;
  Build(int id,int s,int kind,int x,int y,int z){this.id=id;this.side=s;this.kind=kind;this.x=x;this.y=y;this.z=z;hp=maxHp();}
  int maxHp(){return kind==0?800:1500+500*lv;}
  int price(){return kind==0?5:kind==1?100:140;}
  int upgrade(){return 60*lv;}
  boolean holds(double xx,double yy,double zz){double rad=kind==0?.52:1.52;return abs(xx-x)<=rad&&abs(zz-z)<=rad&&yy>=y&&yy<y+(kind==0?1:4+lv);}
 }
 List<Build> builds=new ArrayList<>();
 int buildSeq;
 int owned(int s,boolean cover){int c=0;for(Build b:builds)if(b.hp>0&&b.side==s&&(b.kind==0)==cover)c++;return c;}
 String buy(int s,int kind,int x,int y,int z){
  if(kind<0||kind>2||owned(s,kind==0)>=(kind==0?48:6))return "已达上限 · 掩体48 / 塔6";
  Build o=new Build(++buildSeq,s,kind,x,y,z);if(b[s].money<o.price())return "经费不足";
  b[s].money-=o.price();builds.add(o);return "建造成功 · -"+o.price();
 }
 String manage(int s,Build o,boolean sell){
  if(o==null||!builds.contains(o)||o.side!=s||o.hp<=0)return "请瞄准本方设施";
  if(sell){int pay=o.kind==0?3:o.price()/2+15*o.lv*(o.lv-1);o.hp=0;b[s].earn(pay);return "拆除返还 "+pay;}
  if(o.kind==0||o.lv>=4)return "无法继续升级";
  if(b[s].money<o.upgrade())return "经费不足";
  b[s].money-=o.upgrade();o.lv++;o.hp=o.maxHp();return "塔已升级到 Lv."+o.lv;
 }
 Build obstacle(double x,double y,double z,double X,double Y,double Z,int side){
  Build best=null;double near=2;
  for(Build o:builds)if(o.hp>0&&o.side!=side){
   double r=o.kind==0?.53:1.51,lo=0,hi=1;
   double dx=X-x,dy=Y-y,dz=Z-z;
   if(abs(dx)<1e-6)dx=.000001;if(abs(dy)<1e-6)dy=.000001;if(abs(dz)<1e-6)dz=.000001;
   double a=(o.x-r-x)/dx,d=(o.x+r-x)/dx;lo=max(lo,min(a,d));hi=min(hi,max(a,d));
   a=(o.z-r-z)/dz;d=(o.z+r-z)/dz;lo=max(lo,min(a,d));hi=min(hi,max(a,d));
   a=(o.y-y)/dy;d=(o.y+(o.kind==0?1:4+o.lv)-y)/dy;lo=max(lo,min(a,d));hi=min(hi,max(a,d));
   if(lo<=hi&&lo<near){near=lo;best=o;}
  }return best;
 }
 String improve(int s,int i){
  Base a=b[s];if(i<0||i>=6||a.level[i]>=5)return "已达满级";
  int c=BASECOST[i]*(1+a.level[i]);if(a.money<c)return "经费不足";
  a.money-=c;a.level[i]++;return UPG[i]+" Lv."+a.level[i];
 }
 void core(int s,int dmg){int n=min(b[1-s].hp,max(0,dmg));b[1-s].hp-=n;b[s].damage+=n;}
 void bossHit(int s,int dmg,FX fx){
  if(boss==null||winner!=-1||dmg<=0)return;
  boss.hp-=dmg;if(boss.hp>0)return;
  int tier=boss.stage;victors[tier]=s;b[s].powers|=1<<tier;b[s].power=tier+1;b[s].earn(300*(tier+1));
  fx.cue(12,s,boss.x,boss.y+2,boss.z,tier,0,0);boss=null;
 }
 void advanceEvents(FX fx){
  if(events<3&&tick>=TIMES[events]){boss=new Boss(events++,tick);fx.cue(9,0,0,boss.y,0,boss.stage,0,0);}
  if(boss!=null)boss.fly(tick);
  for(Build o:builds)if(o.hp>0&&o.kind!=0&&tick>=o.next){
   int s=o.side;Unit t=closest(s,o.x,o.y+3,o.z,(o.kind==1?25:30)+o.lv*4);
   if(t==null)continue;
   o.next=tick+(o.kind==1?9:20)-o.lv;
   int dmg=o.kind==1?54+32*o.lv:110+58*o.lv;
   Build wall=obstacle(o.x,o.y+3+o.lv,o.z,t.x,t.y+1,t.z,s);
   if(wall!=null){wall.hp-=dmg;fx.cue(TOWER,s,o.x,o.y+4,o.z,wall.x,wall.y+.6,wall.z);continue;}
   fx.cue(o.kind==1?TOWER:10,s,o.x,o.y+3+o.lv,o.z,t.x,t.y+1,t.z);hit(t,dmg,fx);
   if(o.kind==2)for(Unit u:units)if(u.side!=s&&hypot(u.x-t.x,u.z-t.z)<6)u.slow=tick+18;
  }
 }

 static final int[] COST={100,500,650,750,240,80,180,160,150}, HP={1000,5000,2800,4500,850,550,2100,1150,1350}, SPEED={4,7,16,9,3,9,2,5,6}, HIT={30,300,160,460,130,17,50,16,43}, PERIOD={10,20,18,30,29,8,13,4,11};
 static final String[] TYPE={"突击步兵","履带战车","云隼战机","江潮巡艇","导弹兵","疾行斥候","重盾兵","机枪兵","破障兵"}, LANES={"北 · 跑道","中 · 大道","南 · 码头","三路齐发"};
 static final String[] TECH={"复合装甲","火控增幅","空军机库","巡艇船坞","双联哨塔","脉冲阵列"};
 static final int[] PRICE={350,450,500,500,400,350};
 static final int LAUNCH=0,SHOT=1,BLAST=2,EMP=3,TOWER=4,BURST=5,RAIL=6,SPARK=7;
 interface FX { void cue(int kind,int side,double x,double y,double z,double X,double Y,double Z); }
 static class Order {
  int type,n,lane,due,repeat;
  Order(int t,int n,int l,int d,int r){type=t;this.n=n;lane=l;due=d;repeat=r;}
 }
 static class Base {
  int hp=MAX,money=1500,tech,kills,sent,emp,rail,turret,freeze,damage;
  int[] made=new int[9],level=new int[6];
  int role,skill,power,powers,ult,buff,shield;
  int income(){return 10+5*level[0];}
  int gun(int n,int t){return n*(100+12*level[4]+(role==0&&buff>t?55:0))/100;}
  List<Order> jobs=new ArrayList<>(),line=new ArrayList<>();
  boolean has(int bit){return (tech&(1<<bit))!=0;}
  void earn(int n){money=min(5000,money+n);}
 }
 static class Unit {
  int id,side,type,lane,hp,index,cd,slot,slow;
  double x,y,z,heading;
  double[][] route;
  boolean arrived(){return index>=route.length;}
  Unit(int id,int s,int t,int l,int slot){
   this.id=id;side=s;type=t;lane=l;this.slot=slot;hp=HP[t];
   int sign=s==0?1:-1,r=l-1;boolean f=foot(t);
   double offset=(slot%5-2)*1.65+2.6, end=(slot%10-4.5)*2.12;
   double h=t==1?1.6:0;
   double xx=f?156+2*(slot/10):144+(slot/4)*4;
   if(t==1)end=(slot%4-1.5)*4;
   route=new double[][]{{-149,13,f?-12:12},{-137,13,f?-8:8},{-131,13,42*r+offset},{-112,13,42*r+offset},{-87,13,108*r+offset},{87,13,108*r+offset},{112,13,42*r+offset},{126,13,42*r+offset},{138,13,end},{xx,13,end}};
   if(t==4)route=new double[][]{route[0],route[1],route[2],route[3],route[4],{80,13,r*108+offset},{96,13,r*84+offset},{98+slot/10*2,13,r*72+end}};
   if(t==2)route=new double[][]{{-209,14,38},{-180,39,58},{-100,49,108*r},{65,50,108*r},{130,46,50*r},{146+slot%4*4,38+slot/4*6,8*(slot%4-1.5)}};
   if(t==3)route=new double[][]{{-181,10,74},{-174,10,143},{-141,10,155+slot*5},{140,10,155+slot*5},{174+slot-4,10,139},{164+slot%4*9,10,76+slot/4*10}};
   for(double[] pt:route)pt[0]*=sign;
   x=route[0][0];y=route[0][1];z=route[0][2];index=1;heading=-90*sign;
  }
  void move(double boost){
   if(arrived())return;
   double[] q=route[index];double dx=q[0]-x,dy=q[1]-y,dz=q[2]-z;
   double ratio=min(1,SPEED[type]*.1*boost/max(.001,sqrt(dx*dx+dy*dy+dz*dz)));
   x+=dx*ratio;y+=dy*ratio;z+=dz*ratio;heading=-toDegrees(atan2(dx,dz));
   if(ratio==1)index++;
   if(arrived())heading=-toDegrees(atan2((side==0?166:-166)-x,-z));
  }
 }
 Base[] b={new Base(),new Base()};
 List<Unit> units=new ArrayList<>();
 int tick,seq,winner=-1,after;
 boolean running,bot;
 int count(int s,int type,boolean pending){
  int c=0;for(Unit u:units)if(s==u.side&&foot(type)==foot(u.type))c++;
  if(pending)for(Order j:b[s].line)if(foot(type)==foot(j.type))c+=j.n;
  return c;
 }
 String order(int s,int type,int n,int lane,int mode){
  if(type<0||type>8||n<1||n>10||lane<0||lane>3||mode<0||mode>2)return "指令无效";
  Base a=b[s];
  if((type==2||type==3)&&!a.has(type))return "请先研究对应机库或船坞";
  if(type==3&&lane!=2)return "舰艇仅走南侧深水航道";
  if(mode!=0){
   if(a.jobs.size()>=4)return "计划已满 · 最多四组";
   a.jobs.add(new Order(type,n,lane,tick+300,mode));return "已排入 30 秒计划 · 执行时扣费";
  }
  int total=n*(lane==3?3:1);
  if(count(s,type,true)+total>(foot(type)?30:8))return "超出兵力上限 · 步兵 30 / 载具合计 8";
  if(a.money<total*COST[type])return "经费不足";
  a.money-=total*COST[type];
  for(int i=0;i<total;i++)a.line.add(new Order(type,1,lane==3?i%3:lane,0,0));
  return "已下令 · "+TYPE[type]+" × "+total;
 }
 String tech(int s,int i){
  Base a=b[s];if(i<0||i>=6||a.has(i))return "已研究或无效";
  if(a.money<PRICE[i])return "经费不足";
  a.money-=PRICE[i];a.tech|=1<<i;return TECH[i]+" 已启用";
 }
 void hit(Unit u,int amount,FX fx){
  if(u.hp<=0||winner!=-1||amount<=0)return;
  u.hp-=max(1,amount*(100-(b[u.side].has(0)?15:0)-6*b[u.side].level[2]-(u.type==6?12:0))/100);
  if(u.hp<=0){
   Base a=b[1-u.side];a.kills++;a.earn(foot(u.type)?30:150);
   fx.cue(BLAST,u.side,u.x,u.y+1,u.z,0,0,0);
  }
 }
 Unit closest(int s,double x,double y,double z,double radius){
  Unit best=null;double d=radius*radius;
  for(Unit u:units)if(u.side!=s&&u.hp>0){double a=pow(u.x-x,2)+pow(u.y-y,2)+pow(u.z-z,2);if(a<d){d=a;best=u;}}
  return best;
 }
 String pulse(int s,FX fx){
  Base a=b[s];if(!a.has(5))return "先研究脉冲阵列";
  if(a.emp>tick)return "阵列充能中";
  a.emp=tick+450;b[1-s].freeze=tick+80;
  fx.cue(EMP,s,s==0?-156:156,16,0,0,0,0);return "电磁脉冲 · 敌载具停机 8 秒";
 }
 String fire(int s,FX fx){
  Base a=b[s];if(a.turret>tick)return "岸防炮装填中";
  int x=s==0?-123:123;Unit t=closest(s,x,22,0,132);if(t==null)return "防区内没有目标";
  a.turret=tick+80;fx.cue(RAIL,s,x,23,0,t.x,t.y+1,t.z);
  for(Unit u:units)if(u.side!=s&&hypot(u.x-t.x,u.z-t.z)<9&&abs(u.y-t.y)<9)hit(u,u==t?1900:710,fx);
  return "岸防炮已开火";
 }
 void step(FX fx){
  if(!running)return;if(winner!=-1){after++;return;}tick++;advanceEvents(fx);
  if(bot&&tick%200==1)order(1,tick%400==1?0:1,tick%400==1?3:1,(tick/200)%3,0);
  for(int s=0;s<2;s++){
   Base a=b[s];int sign=s==0?-1:1;
   if(tick%10==0)a.earn(a.income());
   for(Iterator<Order> it=a.jobs.iterator();it.hasNext();){
    Order j=it.next();if(j.due>tick)continue;
    String result=order(s,j.type,j.n,j.lane,0);
    if(j.repeat==2)j.due=tick+300;else if(!result.startsWith("已下令"))j.due=tick+50;else it.remove();
   }
   if(!a.line.isEmpty()&&tick%8==1){
    Order j=a.line.remove(0);boolean[] slots=new boolean[31];
    for(Unit u:units)if(u.side==s&&foot(j.type)==foot(u.type))slots[u.slot]=true;
    int slot=0;while(slots[slot])slot++;
    Unit u=new Unit(++seq,s,j.type,j.lane,slot);units.add(u);
    a.sent++;a.made[j.type]++;fx.cue(LAUNCH,s,u.x,u.y,u.z,0,0,0);
   }
   if(tick%20==0)for(int r:new int[]{-1,1}){
    Unit t=closest(s,120*sign,22,24*r,48);if(t==null)continue;
    fx.cue(TOWER,s,120*sign,22,24*r,t.x,t.y+1,t.z);hit(t,a.has(4)?210:75,fx);
   }
  }
  for(Unit u:units){
   if(u.hp<=0||!foot(u.type)&&b[u.side].freeze>tick)continue;
   if(!u.arrived()){
    if(ground(u.type)){
     Build wall=obstacle(u.x,u.y+.3,u.z,u.route[u.index][0],u.y+.3,u.route[u.index][2],u.side);
     if(wall==null)wall=obstacle(u.x,u.y+1.35,u.z,u.route[u.index][0],u.y+1.35,u.route[u.index][2],u.side);
     if(wall!=null&&hypot(u.x-wall.x,u.z-wall.z)<4){
      if(--u.cd<=0){u.cd=10;wall.hp-=u.type==8?900:u.type==1?360:105;fx.cue(SHOT,u.side,u.x,u.y+1,u.z,wall.x,wall.y+.5,wall.z);}continue;
     }
    }
    u.move((1+.08*b[u.side].level[3])*(u.slow>tick?.42:1));continue;
   }
   if(--u.cd>0)continue;
   int s=u.side;Base target=b[1-s];u.cd=PERIOD[u.type];
   int dmg=HIT[u.type]*(100+(b[s].has(1)?25:0)+b[s].level[1]*12)/100;
   Build wall=obstacle(u.x,u.y+1.25,u.z,s==0?166:-166,16,u.z*.21%9,s);
   if(wall!=null){wall.hp-=dmg*(u.type==8?12:3);fx.cue(SHOT,s,u.x,u.y+1,u.z,wall.x,wall.y+.5,wall.z);continue;}
   core(s,dmg);
   fx.cue(u.type==4?11:foot(u.type)?SHOT:BURST,s,u.x,u.y+1.4,u.z,s==0?166:-166,17+(u.id+tick)%11,u.z*.21%9);
  }
  units.removeIf(u->u.hp<=0);
  if(b[0].hp==0||b[1].hp==0)winner=b[0].hp==b[1].hp?2:b[0].hp==0?1:0;
 }
}
