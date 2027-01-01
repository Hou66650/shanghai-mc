package cn.shanghai.army.front;
import static cn.shanghai.army.front.Match.*;
public class TestFront{
 static int[] fx=new int[24];static FX effects=(k,s,x,y,z,a,b,c)->fx[k]++;
 static void test(boolean ok){if(!ok)throw new AssertionError();}
 static void advance(Match m,int ticks){for(int i=0;i<ticks;i++)m.step(effects);}
 public static void main(String[] args){
  Match m=new Match();m.running=true;
  test(m.b[0].money==1500);advance(m,10);test(m.b[0].money==1510);
  m.order(0,0,2,3,2);advance(m,289);test(m.b[0].sent==0);advance(m,65);
  test(m.b[0].sent==6);advance(m,300);test(m.b[0].sent==12);
  m.b[0].jobs.clear();int bal=m.b[1].money;m.hit(m.units.get(0),1500,effects);test(m.b[1].money==bal+30&&m.b[1].kills==1);
  m=new Match();m.running=true;
  for(int s=0;s<2;s++){
   for(int n=0;n<6;n++)m.tech(s,n);
   m.b[s].money=5000;m.order(s,0,10,3,0);test(m.count(s,0,true)==30);
   m.b[s].money=5000;m.order(s,1,8,0,0);test(m.count(s,1,true)==8);
   m.order(s,0,1,0,0);m.order(s,1,1,1,0);test(m.b[s].line.size()==38);
  }
  advance(m,320);test(m.units.size()==76);System.out.println("Full pool 76, income, scheduled orders, caps OK");
  for(int t=0;t<4;t++)for(int s=0;s<2;s++){
   m=new Match();m.running=true;m.b[s].money=5000;
   if(t>1){m.order(s,t,1,2,0);test(m.b[s].line.isEmpty());m.tech(s,t);}
   m.order(s,t,t==0?10:4,2,0);if(t==0)m.order(s,0,5,1,0);advance(m,48);test(!m.units.isEmpty());
   if(t>0){
    m.tech(1-s,5);double x=m.units.get(0).x;m.pulse(1-s,effects);advance(m,60);test(m.units.get(0).x==x);advance(m,30);test(m.units.get(0).x!=x);
   }
   advance(m,3500);test(m.winner==s&&m.b[1-s].hp==0&&m.b[s].hp==MAX);
   System.out.println(TYPE[t]+" team "+s+" wins after "+m.tick+" ticks");
  }
  m=new Match();m.running=true;
  for(int i=0;i<6;i++){
   for(int j=1;j<=5;j++){m.b[0].money=5000;m.improve(0,i);test(m.b[0].level[i]==j);}
   test(m.improve(0,i).contains("满级"));
  }
  m.b[0].money=0;advance(m,10);test(m.b[0].money==35);
  m.b[0].money=5000;
  m.buy(0,1,-105,13,6);Build o=m.builds.get(0);
  for(int j=2;j<=4;j++){m.manage(0,o,false);test(o.lv==j);}
  test(m.manage(1,o,true).contains("本方"));test(m.manage(0,o,true).contains("返还"));
  m.buy(0,0,-90,13,0);
  test(m.obstacle(0,13.4,0,-162,13.4,0,1)!=null);
  test(m.obstacle(0,15,0,-162,15,0,1)==null);
  for(int i=0;i<3;i++){
   advance(m,TIMES[i]-m.tick-1);test(m.boss==null);m.step(effects);test(m.boss.stage==i);
   m.bossHit(0,500,effects);m.bossHit(1,40000,effects);test(m.boss==null&&m.b[1].power==i+1&&m.b[0].power==0);
  }
  test(m.b[1].powers==7);
  for(int t=4;t<=8;t++){
   m=new Match();m.running=true;m.b[0].money=5000;
   m.order(0,t,10,1,0);m.order(0,t,10,1,0);advance(m,2950);test(m.b[1].hp<MAX);
   System.out.println("unit "+t+" hp "+m.b[1].hp+" time "+m.tick);
  }
  m=new Match();m.running=true;
  m.order(0,1,1,1,0);m.buy(1,0,50,13,-1);advance(m,390);System.out.println("cover test x "+m.units.get(0).x+" hp "+m.builds.get(0).hp);
  test(m.builds.get(0).hp<=0);
  System.out.println("economy, towers, walls, 9 units, three bosses, rewards PASS");
 }
}
