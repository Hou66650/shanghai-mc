package cn.shanghai.army.front;
import java.util.*;
import static java.lang.Math.*;

/** One deterministic tick per 100 ms. No chunks, entities or path-finding needed by the simulator. */
public final class Match {
 static final int MAX=30000;
 static final int[] COST={100,500,650,750}, HP={1000,5000,2800,4500}, SPEED={4,7,16,9}, HIT={30,300,160,460}, PERIOD={10,20,18,30};
 static final String[] TYPE={"突击步兵","履带战车","云隼战机","江潮巡艇"}, LANES={"北 · 跑道","中 · 大道","南 · 码头","三路齐发"};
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
  int[] made=new int[4];
  List<Order> jobs=new ArrayList<>(),line=new ArrayList<>();
  boolean has(int bit){return (tech&(1<<bit))!=0;}
  void earn(int n){money=min(5000,money+n);}
 }
 static class Unit {
  int id,side,type,lane,hp,index,cd,slot;
  double x,y,z,heading;
  double[][] route;
  boolean arrived(){return index>=route.length;}
  Unit(int id,int s,int t,int l,int slot){
   this.id=id;side=s;type=t;lane=l;this.slot=slot;hp=HP[t];
   int sign=s==0?1:-1,r=l-1;
   double offset=(slot%5-2)*1.65+2.6, end=(slot%10-4.5)*2.12;
   double h=t==1?1.6:0;
   double xx=t==0?156+2*(slot/10):144+(slot/4)*4;
   if(t==1)end=(slot%4-1.5)*4;
   route=new double[][]{{-149,13,t==0?-12:12},{-137,13,t==0?-8:8},{-131,13,42*r+offset},{-112,13,42*r+offset},{-87,13,108*r+offset},{87,13,108*r+offset},{112,13,42*r+offset},{126,13,42*r+offset},{138,13,end},{xx,13,end}};
   if(t==2)route=new double[][]{{-209,14,38},{-180,39,58},{-100,49,108*r},{65,50,108*r},{130,46,50*r},{146+slot%4*4,38+slot/4*6,8*(slot%4-1.5)}};
   if(t==3)route=new double[][]{{-181,10,74},{-174,10,143},{-141,10,155+slot*5},{140,10,155+slot*5},{174+slot-4,10,139},{164+slot%4*9,10,76+slot/4*10}};
   for(double[] pt:route)pt[0]*=sign;
   x=route[0][0];y=route[0][1];z=route[0][2];index=1;heading=-90*sign;
  }
  void move(){
   if(arrived())return;
   double[] q=route[index];double dx=q[0]-x,dy=q[1]-y,dz=q[2]-z;
   double ratio=min(1,SPEED[type]*.1/max(.001,sqrt(dx*dx+dy*dy+dz*dz)));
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
  int c=0;for(Unit u:units)if(s==u.side&&(type==0)==(u.type==0))c++;
  if(pending)for(Order j:b[s].line)if((type==0)==(j.type==0))c+=j.n;
  return c;
 }
 String order(int s,int type,int n,int lane,int mode){
  if(type<0||type>3||n<1||n>10||lane<0||lane>3||mode<0||mode>2)return "指令无效";
  Base a=b[s];
  if(type>=2&&!a.has(type))return "请先研究对应机库或船坞";
  if(type==3&&lane!=2)return "舰艇仅走南侧深水航道";
  if(mode!=0){
   if(a.jobs.size()>=4)return "计划已满 · 最多四组";
   a.jobs.add(new Order(type,n,lane,tick+300,mode));return "已排入 30 秒计划 · 执行时扣费";
  }
  int total=n*(lane==3?3:1);
  if(count(s,type,true)+total>(type==0?30:8))return "超出兵力上限 · 步兵 30 / 载具合计 8";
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
  u.hp-=max(1,b[u.side].has(0)?amount*4/5:amount);
  if(u.hp<=0){
   Base a=b[1-u.side];a.kills++;a.earn(u.type==0?30:150);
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
  if(!running)return;if(winner!=-1){after++;return;}tick++;
  if(bot&&tick%200==1)order(1,tick%400==1?0:1,tick%400==1?3:1,(tick/200)%3,0);
  for(int s=0;s<2;s++){
   Base a=b[s];int sign=s==0?-1:1;
   if(tick%10==0)a.earn(10);
   for(Iterator<Order> it=a.jobs.iterator();it.hasNext();){
    Order j=it.next();if(j.due>tick)continue;
    String result=order(s,j.type,j.n,j.lane,0);
    if(j.repeat==2)j.due=tick+300;else if(!result.startsWith("已下令"))j.due=tick+50;else it.remove();
   }
   if(!a.line.isEmpty()&&tick%8==1){
    Order j=a.line.remove(0);boolean[] slots=new boolean[31];
    for(Unit u:units)if(u.side==s&&(j.type==0)==(u.type==0))slots[u.slot]=true;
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
   if(u.hp<=0||u.type>0&&b[u.side].freeze>tick)continue;
   if(!u.arrived()){u.move();continue;}
   if(--u.cd>0)continue;
   int s=u.side;Base target=b[1-s];u.cd=PERIOD[u.type];
   int dmg=min(target.hp,HIT[u.type]*(b[s].has(1)?125:100)/100);target.hp-=dmg;b[s].damage+=dmg;
   fx.cue(u.type==0?SHOT:BURST,s,u.x,u.y+1.4,u.z,s==0?166:-166,17+(u.id+tick)%11,u.z*.21%9);
  }
  units.removeIf(u->u.hp<=0);
  if(b[0].hp==0||b[1].hp==0)winner=b[0].hp==b[1].hp?2:b[0].hp==0?1:0;
 }
}
