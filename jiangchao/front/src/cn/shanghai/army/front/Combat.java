package cn.shanghai.army.front;
import net.minecraft.block.*;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.*;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.*;
import net.minecraft.util.hit.*;
import net.minecraft.world.*;
import net.minecraft.text.Text;
import cn.shanghai.army.unit.*;
import java.util.*;
import java.nio.file.*;
import static cn.shanghai.army.front.Match.*;
import cn.shanghai.army.front.Match.Unit;
import static cn.shanghai.army.front.Front.X;
import static cn.shanghai.army.front.Front.Z;
import static java.lang.Math.*;

final class Combat {
 final Front f;
 final int[] held={-1,-1},nextShot={0,0},nextRole={0,0},tele={0,0};
 final Map<Long,Integer> painted=new HashMap<>();
 final Map<Integer,Integer> built=new HashMap<>();
 final Path journal;
 boolean dirty;int lastSave;int oldBoss;
 Combat(Front f){
  this.f=f;journal=f.server.getSavePath(net.minecraft.util.WorldSavePath.ROOT).resolve("jc4-placed.txt");
  try{if(Files.exists(journal))for(String t:Files.readAllLines(journal)){long k=Long.parseLong(t);BlockPos p=BlockPos.fromLong(k);if(in(p))painted.put(k,-1);}}catch(Exception e){Front.log.warn("Build record read failed",e);}
 }
 Match game(){return f.m;}
 boolean in(BlockPos p){return abs(p.getX()-X)<230&&abs(p.getZ()-Z)<130&&p.getY()>=13&&p.getY()<=24;}
 void save(){
  if(!dirty)return;
  try{Path tmp=journal.resolveSibling("jc4-placed.tmp");Files.write(tmp,painted.keySet().stream().map(Object::toString).toList());Files.move(tmp,journal,StandardCopyOption.REPLACE_EXISTING);dirty=false;lastSave=f.time;}
  catch(Exception e){Front.log.warn("Build journal write failed",e);}
 }
 void reset(){
  Arrays.fill(held,-1);Arrays.fill(nextShot,0);Arrays.fill(nextRole,0);Arrays.fill(tele,0);built.clear();painted.replaceAll((k,v)->-1);clean();save();oldBoss=0;
 }
 void clean(){
  for(var it=painted.entrySet().iterator();it.hasNext();){
   var e=it.next();if(e.getValue()!=-1)continue;
   BlockPos p=BlockPos.fromLong(e.getKey());if(!f.world.isChunkLoaded(p))continue;
   Block t=f.world.getBlockState(p).getBlock();
   if(t==Blocks.RED_CONCRETE||t==Blocks.BLUE_CONCRETE||t==Blocks.RED_STAINED_GLASS||t==Blocks.LIGHT_BLUE_STAINED_GLASS||t==Blocks.IRON_BLOCK||t==Blocks.SEA_LANTERN||t==Blocks.BLACK_CONCRETE||t==Blocks.CYAN_CONCRETE||t==Blocks.ORANGE_CONCRETE)
    f.world.setBlockState(p,Blocks.AIR.getDefaultState(),Block.NOTIFY_LISTENERS);
   it.remove();dirty=true;
  }
 }
 Map<BlockPos,Block> model(Build o){
  Map<BlockPos,Block> shape=new HashMap<>();BlockPos p=new BlockPos(X+o.x,o.y,Z+o.z);
  Block team=o.side==0?Blocks.RED_CONCRETE:Blocks.BLUE_CONCRETE;
  if(o.kind==0){shape.put(p,team);return shape;}
  int h=o.lv+2;
  for(int j=-1;j<=1;j++)for(int k=-1;k<=1;k++){
   shape.put(p.add(j,0,k),abs(j)+abs(k)==1?team:Blocks.BLACK_CONCRETE);
   if(abs(j)+abs(k)<=1)shape.put(p.add(j,h,k),abs(j)+abs(k)==1?team:Blocks.SEA_LANTERN);
  }
  for(int y=1;y<h;y++){shape.put(p.up(y),y==1?Blocks.IRON_BLOCK:Blocks.SEA_LANTERN);
   for(int k:new int[]{-1,1})shape.put(p.add(0,y,k),y%2==1?team:Blocks.BLACK_CONCRETE);}
  shape.put(p.up(h+1),o.kind==1?Blocks.ORANGE_CONCRETE:Blocks.CYAN_CONCRETE);
  int dir=o.side==0?1:-1;
  for(int k:new int[]{-1,1})shape.put(p.add(dir,h+1,k),o.kind==1?Blocks.IRON_BLOCK:Blocks.SEA_LANTERN);
  if(o.kind==2)shape.put(p.up(h+2),Blocks.SEA_LANTERN);
  return shape;
 }
 boolean free(Build o){
  for(var p:model(o).keySet()){
   if(!in(p)||!f.world.isChunkLoaded(p))return false;
   if(Objects.equals(painted.get(p.asLong()),o.id))continue;
   if(!f.world.getBlockState(p).isAir()||!f.world.getOtherEntities(null,new Box(p),e->e instanceof ServerPlayerEntity).isEmpty())return false;
  }
  return true;
 }
 void render(Build o){
  for(var entry:model(o).entrySet()){
   var p=entry.getKey();painted.put(p.asLong(),o.id);f.world.setBlockState(p,entry.getValue().getDefaultState(),Block.NOTIFY_LISTENERS);
  }
  built.put(o.id,o.lv);dirty=true;
 }
 String construct(ServerPlayerEntity p,int s,int kind){
  var ray=p.raycast(12,1,false);if(!(ray instanceof BlockHitResult hit)||ray.getType()==HitResult.Type.MISS)return "瞄准 12 格内的地面或己方掩体";
  BlockPos pos=hit.getBlockPos();Match m=game();Integer id=painted.get(pos.asLong());
  if(kind<0){
   for(Build o:m.builds)if(Objects.equals(id,o.id)){
    if(kind==-1&&o.kind>0&&o.lv<4){o.lv++;boolean ok=free(o);o.lv--;if(!ok)return "升级空间不足";}
    String msg=m.manage(s,o,kind==-2);
    if(o.hp>0&&o.side==s&&built.getOrDefault(o.id,0)!=o.lv)render(o);
    refresh();return msg;
   }
   return "瞄准自己的塔或掩体";
  }
  pos=pos.offset(hit.getSide());int x=pos.getX()-X,y=pos.getY(),z=pos.getZ()-Z;
  if(y<13||y>(kind==0?16:13)||abs(x)>153||abs(z)>119||!in(pos))return "仅限战区平地 · 掩体最高四层";
  if(abs(abs(x)-118)<4||abs(x)<14&&abs(z)<14||kind>0&&(s==0?x> -12:x<12))return "避开闸门、中心争夺区 · 塔限己方半场";
  if(!f.world.getBlockState(pos.down()).isSolidBlock(f.world,pos.down()))return "需要坚实地面支撑";
  if(kind>0)for(int i=-1;i<=1;i++)for(int j=-1;j<=1;j++)if(!f.world.getBlockState(pos.add(i,-1,j)).isSolidBlock(f.world,pos.add(i,-1,j)))return "需要 3×3 平地";
  var temp=new Build(m.buildSeq+1,s,kind,x,y,z);if(!free(temp))return "目标被占用，请留出空间";
  String msg=m.buy(s,kind,x,y,z);
  if(temp.id==m.buildSeq&&msg.startsWith("建造")){
   render(m.builds.get(m.builds.size()-1));f.cue(LAUNCH,s,x,y,z,0,0,0);
  }
  return msg;
 }
 void refresh(){
  var m=game();for(var it=m.builds.iterator();it.hasNext();){
   Build o=it.next();if(o.hp>0&&m.winner<0)continue;
   painted.replaceAll((k,v)->v==o.id?-1:v);built.remove(o.id);it.remove();f.cue(BLAST,o.side,o.x,o.y+.5,o.z,0,0,0);
  }
  if(dirty||f.time%40==0||painted.containsValue(-1))clean();
  if(dirty&&f.time-lastSave>=20)save();
 }
 int score(ServerPlayerEntity p,String name){
  var sb=f.server.getScoreboard();var obj=sb.getObjective(name);return obj==null?0:sb.getPlayerScore(p.getEntityName(),obj).getScore();
 }
 void put(ServerPlayerEntity p,String name,int v){
  var sb=f.server.getScoreboard();var obj=sb.getObjective(name);if(obj!=null)sb.getPlayerScore(p.getEntityName(),obj).setScore(v);
 }
 boolean gun(ServerPlayerEntity p){return p.getMainHandStack().hasNbt()&&p.getMainHandStack().getNbt().contains("JcDemo");}
 void hurt(ServerPlayerEntity p,int n,ServerPlayerEntity attacker){
  if(p==null||score(p,"jcDown")>0||score(p,"jcSafe")>0||f.side(p)<0)return;
  Base a=game().b[f.side(p)];
  if(a.shield>game().tick)n=max(1,n/4);
  int hp=score(p,"jcHP")-n;
  put(p,"jcHP",max(0,hp));put(p,"jcDirty",1);
  if(hp<=0)f.run(p,"function jc:down");
  else f.cue(8,f.side(p),p.getX()-X, p.getY()+1,p.getZ()-Z,0,0,0);
 }
 void input(ServerPlayerEntity p,int s){
  boolean fired=p.getCommandTags().contains("front_shot");if(fired)p.removeScoreboardTag("front_shot");
  if(!game().running||game().winner>=0||!gun(p)||score(p,"jcDown")>0){held[s]=-1;return;}
  int g=score(p,"jcGun");
  if(!fired&&g==4&&held[s]>=f.time&&score(p,"jcSwitch")==0&&score(p,"jcReload")==0&&score(p,"jcCD")==0&&score(p,"jcAmmo")>0){
   put(p,"jcAmmo",score(p,"jcAmmo")-1);put(p,"jcCD",2);put(p,"jcSafe",0);fired=true;
  }
  if(fired&&g>=1&&g<=4&&f.time>=nextShot[s]){
   nextShot[s]=f.time+(g==4?2:1);shoot(p,s,g);
  }
 }
 String shoot(ServerPlayerEntity p,int s,int g){
  Match m=game();Base a=m.b[s];boolean rail=g==5;
  if(rail){
   if(!gun(p))return "请先手持江潮模拟枪";
   if(a.rail>m.tick)return "重炮充能中";a.rail=m.tick+40;put(p,"jcSafe",0);
  }
  int enemy=1-s;
  Vec3d eye=p.getEyePos(),dir=p.getRotationVec(1);Vec3d aim=eye.add(dir.multiply(new int[]{0,67,87,122,76,110}[g]));
  var wall=f.world.raycast(new RaycastContext(eye,aim,RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,p));
  double distance=wall.getPos().distanceTo(eye);
  Unit victim=null;int kind=0;
  for(Unit u:m.units)if(u.side!=s&&u.hp>0){
   double r=foot(u.type)?.51:1.24,h=foot(u.type)?2:2.75;
   var box=new Box(X+.5+u.x-r,u.y,Z+.5+u.z-r,X+.5+u.x+r,u.y+h,Z+.5+u.z+r);
   double t=box.raycast(eye,aim).map(eye::distanceTo).orElse(1e6);
   if(t<distance){distance=t;victim=u;kind=1;}
  }
  ServerPlayerEntity foe=f.owners[enemy]==null?null:f.server.getPlayerManager().getPlayer(f.owners[enemy]);
  if(foe!=null&&f.side(foe)==enemy&&score(foe,"jcDown")==0){
   double t=foe.getBoundingBox().expand(.1).raycast(eye,aim).map(eye::distanceTo).orElse(1e6);
   if(t<distance){distance=t;kind=2;}
  }
  if(m.boss!=null){var b=m.boss;double r=b.stage==2?3.6:1.9;
   double t=new Box(X+b.x+.5-r,b.y,Z+b.z+.5-r,X+b.x+.5+r,b.y+r*2,Z+b.z+.5+r).raycast(eye,aim).map(eye::distanceTo).orElse(1e6);
   if(t<distance){distance=t;kind=3;}
  }
  aim=eye.add(dir.multiply(distance));
  int dmg=a.gun(new int[]{0,126,235,540,79,2250}[g],m.tick);
  int vx=(int)floor(aim.x)-X,vz=(int)floor(aim.z)-Z;
  String msg="";
  if(kind==1){m.hit(victim,!foot(victim.type)&&!rail?dmg*2:dmg,f::cue);msg=TYPE[victim.type]+"  "+max(0,victim.hp)+" HP";}
  if(kind==2){hurt(foe,a.gun(new int[]{0,24,36,72,11,87}[g],m.tick),p);msg="命中敌方指挥官";}
  if(kind==3){m.bossHit(s,dmg,f::cue);msg=m.boss==null?"已获得专属能量":"首领  "+m.boss.hp+" HP";}
  if(kind==0&&wall.getType()==HitResult.Type.BLOCK){
   BlockPos pos=wall.getBlockPos();Integer id=painted.get(pos.asLong());
   for(Build o:m.builds)if(o.side==enemy&&Objects.equals(o.id,id)){o.hp-=dmg;msg="防线  "+max(0,o.hp)+" HP";break;}
   int center=s==0?178:-178;
   if(abs(pos.getX()-X-center)<=12&&abs(pos.getZ()-Z)<=12&&pos.getY()>=13&&pos.getY()<=46){
    int n=a.gun(new int[]{0,28,55,140,14,460}[g],m.tick);
    m.core(s,n);msg="核心  -"+n;
   }
  }
  if(rail)for(Unit u:m.units)if(u.side!=s&&u.hp>0&&(kind!=1||u!=victim)){
   double d=aim.distanceTo(new Vec3d(X+u.x+.5,u.y+1,Z+u.z+.5));
   if(d<5&&m.obstacle(aim.x-X-.5,aim.y,aim.z-Z-.5,u.x,u.y+1,u.z,s)==null)m.hit(u,(int)(950-d*180),f::cue);
  }
  Vec3d from=eye.add(dir.multiply(.75)).add(0,-.16,0);
  f.cue(rail?RAIL:g==4?13:SHOT,s,from.x-X-.5,from.y,from.z-Z-.5,aim.x-X-.5,aim.y,aim.z-Z-.5);
  if(!msg.isEmpty()&&!rail)f.send(p,"H"+msg);return msg.isEmpty()?"重炮 · 冲击波":msg;
 }

 String ability(ServerPlayerEntity p,int s,boolean ult){
  Match m=game();Base a=m.b[s];int t=m.tick;
  if((ult?a.ult:a.skill)>t)return "技能冷却中";
  double x=p.getX()-X-.5,y=p.getY(),z=p.getZ()-Z-.5;
  if(ult){
   if(a.power==0)return "击败中央首领可获得能力";
   a.ult=t+(45-3*a.level[5])*10;
   if(a.power==1){a.earn(240);a.hp=min(MAX,a.hp+1300);put(p,"jcHP",100);put(p,"jcDirty",1);}
   if(a.power==2){
    for(Unit u:m.units)if(u.side!=s&&hypot(u.x-x,u.z-z)<60)m.hit(u,1800,f::cue);
    for(Build o:m.builds)if(o.side!=s&&hypot(o.x-x,o.z-z)<48)o.hp-=1400;
   }
   if(a.power==3){
    for(Unit u:m.units)if(u.side!=s){m.hit(u,2400,f::cue);f.cue(16,s,u.x,u.y,u.z,0,0,0);}
    m.core(s,2000);f.cue(16,s,s==0?166:-166,22,0,0,0,0);
   }
   f.cue(13+a.power,s,x,y,z,0,0,0);return POWER[a.power]+" 已释放";
  }
  a.skill=t+(24-2*a.level[5])*10;
  switch(a.role){
   case 0->a.buff=t+85;
   case 1->a.shield=t+105;
   case 2->{a.hp=min(MAX,a.hp+850);for(Build o:m.builds)if(o.hp>0&&o.side==s)o.hp=min(o.maxHp(),o.hp+1000);}
   case 3->{p.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED,200,3,false,false));p.addStatusEffect(new StatusEffectInstance(StatusEffects.JUMP_BOOST,200,1,false,false));}
  }
  f.cue(17+a.role,s,x,y,z,0,0,0);return HERO[a.role]+" 已释放";
 }
 void tick(){
  Match m=game();refresh();
  var b=m.boss;
  if(m.winner>=0||b==null){
   if(oldBoss!=0&&m.winner<0){
    int s=m.victors[oldBoss-1];if(s>=0)broadcast((s==0?"赤潮":"苍穹")+" 夺得 "+POWER[oldBoss]);}
   oldBoss=0;return;
  }
  if(!m.running)return;
  if(oldBoss!=b.stage+1){oldBoss=b.stage+1;broadcast(BNAME[b.stage]+" 已在中央大道出现 · 瞄准射击争夺技能");}
  int r=(m.tick-b.spawn)%75;
  if(r==50)f.cue(21,1,b.x,b.y,b.z,b.stage,0,0);
  if(r==0&&m.tick>b.spawn){
   f.cue(22,1,b.x,13,b.z,b.stage,0,0);
   for(var player:f.server.getPlayerManager().getPlayerList())if(f.side(player)>=0&&hypot(player.getX()-X-b.x,player.getZ()-Z-b.z)<14+b.stage*5)hurt(player,15+b.stage*10,null);
  }
 }
 void broadcast(String msg){for(var p:f.server.getPlayerManager().getPlayerList())if(f.side(p)>=0)f.tell(p,msg);}
 String action(ServerPlayerEntity p,int s,String[] a){
  if(score(p,"jcDown")>0)return "正在重生";
  Match m=game();Base b=m.b[s];
  switch(a[0]){
   case "up":return m.improve(s,Integer.parseInt(a[1]));
   case "role":{
    int r=Integer.parseInt(a[1]);if(r<0||r>3||nextRole[s]>m.tick)return "切换职业后需等待 30 秒";
    nextRole[s]=m.tick+300;b.role=r;b.buff=b.shield=0;return HERO[r];
   }
   case "power":{int r=Integer.parseInt(a[1]);if(r>=1&&r<=3&&(b.powers&(1<<(r-1)))!=0){b.power=r;return POWER[r];}return "尚未获得该技能";}
   case "skill":return ability(p,s,false);
   case "ult":return ability(p,s,true);
   case "build":return construct(p,s,Integer.parseInt(a[1]));
   case "center":{
    if(m.tick<tele[s])return "机动冷却中";if(p.hasVehicle())return "请先下车";
    int x=s==0?-37:37;tele[s]=m.tick+450;
    for(int i=0;i<12;i++)if(f.world.isAir(new BlockPos(X+x,13,Z+i))&&f.world.isAir(new BlockPos(X+x,14,Z+i))){
     p.teleport(f.world,X+x+.5,13,Z+i+.5,s==0?-90:90,0);return "抵达中央大道";}
    return "着陆点受阻";
   }
  }return "指令无效";
 }
}
