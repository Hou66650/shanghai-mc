package cn.shanghai.army.front;

import cn.shanghai.army.unit.*;
import static cn.shanghai.army.front.Match.*;
import static net.minecraft.server.command.CommandManager.*;
import java.util.*;
import java.nio.file.*;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.boss.*;
import net.minecraft.block.*;
import net.minecraft.text.Text;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import cn.shanghai.army.front.Match.Unit;
import net.minecraft.world.RaycastContext;
import net.minecraft.util.hit.HitResult;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.*;
import com.mojang.brigadier.arguments.StringArgumentType;
import org.slf4j.LoggerFactory;

public final class Front implements ModInitializer {
 static final Identifier CHANNEL=new Identifier("shanghai_army","front3");
 static final int X=14080,Z=-2816;
 static Front active;
 static final org.slf4j.Logger log=LoggerFactory.getLogger("JC3");
 MinecraftServer server;ServerWorld world;
 Match m=new Match();
 final UUID[] owners=new UUID[2];
 final boolean[] ready=new boolean[2];
 final Map<Integer,MobEntity> bodies=new HashMap<>();
 final Map<UUID,Integer> age=new HashMap<>(),last=new HashMap<>();
 final ServerBossBar[] bars=new ServerBossBar[2];
 final int[][] gates={{-1,-1,-1},{-1,-1,-1}};
 int time,fxCount;boolean first,qa;int[] damageStage={-1,-1};
 public void onInitialize(){
  ServerLifecycleEvents.SERVER_STARTED.register(s->{
   Path folder=s.getSavePath(WorldSavePath.ROOT);
   if(!Files.isRegularFile(folder.resolve("jc3.enabled")))return;
   server=s;world=s.getOverworld();active=this;time=0;age.clear();last.clear();first=true;
   qa=Files.exists(folder.resolve("jc3.qa"));
   for(int i=0;i<2;i++)bars[i]=new ServerBossBar(Text.literal("江潮"),i==0?BossBar.Color.RED:BossBar.Color.BLUE,BossBar.Style.NOTCHED_10);
   reset();log.info("FRONT ready. QA={}",qa);
  });
  ServerLifecycleEvents.SERVER_STOPPING.register(s->{if(active==this){clear();for(ServerBossBar bar:bars)bar.clearPlayers();active=null;}});
  ServerTickEvents.END_SERVER_TICK.register(s->{if(active==this)update();});
  ServerPlayConnectionEvents.DISCONNECT.register((handler,s)->{if(active==this){age.remove(handler.player.getUuid());last.remove(handler.player.getUuid());for(var bar:bars)bar.removePlayer(handler.player);}});
  ServerEntityEvents.ENTITY_LOAD.register((e,w)->{if(e.getCommandTags().contains("jc3unit")&&!bodies.containsValue(e))e.discard();});
  CommandRegistrationCallback.EVENT.register((d,a,env)->d.register(literal("jc3")
   .executes(c->act(c.getSource().getPlayerOrThrow(),"panel"))
   .then(argument("action",StringArgumentType.greedyString()).executes(c->act(c.getSource().getPlayerOrThrow(),StringArgumentType.getString(c,"action"))))));
  UseBlockCallback.EVENT.register((player,w,hand,hit)->{
   if(active==this&&player instanceof ServerPlayerEntity p&&side(p)>=0&&w.getBlockState(hit.getBlockPos()).isOf(Blocks.LODESTONE)){
    send(p,"O");return ActionResult.SUCCESS;
   }return ActionResult.PASS;
  });
 }
 void clear(){for(var e:bodies.values())e.discard();bodies.clear();}
 void reset(){
  clear();m=new Match();Arrays.fill(ready,false);Arrays.fill(owners,null);Arrays.fill(damageStage,-1);
  for(int[] g:gates)Arrays.fill(g,-1);
 }
 int side(ServerPlayerEntity p){
  if(!p.getCommandTags().contains("jc3")||p.getScoreboardTeam()==null)return -1;
  return switch(p.getScoreboardTeam().getName()){case "jcR"->0;case "jcB"->1;default->-1;};
 }
 void run(ServerPlayerEntity p,String cmd){server.getCommandManager().executeWithPrefix(p.getCommandSource().withLevel(2).withSilent(),cmd);}
 void send(ServerPlayerEntity p,String line){
  if(!ServerPlayNetworking.canSend(p,CHANNEL))return;
  PacketByteBuf buf=PacketByteBufs.create();buf.writeString(line);ServerPlayNetworking.send(p,CHANNEL,buf);
 }
 void tell(ServerPlayerEntity p,String msg){p.sendMessage(Text.literal("§6[江潮] §f"+msg),false);send(p,"N"+msg);}
 void join(ServerPlayerEntity p,int s){
  if(p.getWorld()!=world||p.hasVehicle()||p.isSpectator()){tell(p,"请在主世界下车后再加入");return;}
  if(owners[s]!=null&&!owners[s].equals(p.getUuid())){tell(p,"该指挥位已有人，请选另一队");return;}
  if(p.getCommandTags().contains("jc_here"))run(p,"function jc:release");
  if(p.getScoreboardTeam()!=null){tell(p,"请先退出原队伍");return;}
  p.addCommandTag("jc3");run(p,"scoreboard players set @s jc "+(31+s));run(p,"function jc:cmd");
  if(side(p)!=s){p.removeScoreboardTag("jc3");tell(p,"请留出一个空快捷栏，再按 B 加入");return;}
  owners[s]=p.getUuid();ready[s]=true;
  for(var bar:bars){bar.setVisible(false);bar.addPlayer(p);}
  log.info("Commander {} joined side {} at {}",p.getName().getString(),s,p.getBlockPos());
  tell(p,"B 出兵与科研  ·  F8 对准敌军发射重炮  ·  右击出生点磁石打开战术图");
  if(ready[0]&&ready[1]){if(m.bot){m=new Match();clear();}m.running=true;m.bot=false;}
  state(p,s);
 }
 void replay(){
  var people=new LinkedHashMap<ServerPlayerEntity,Integer>();
  for(var p:server.getPlayerManager().getPlayerList())if(side(p)>=0)people.put(p,side(p));
  reset();people.forEach(this::join);
 }
 int act(ServerPlayerEntity p,String msg){
  if(active!=this){p.sendMessage(Text.literal("请先进入江潮双城前线存档"),false);return 0;}
  if(last.getOrDefault(p.getUuid(),-1)==time)return 0;last.put(p.getUuid(),time);
  String[] a=msg.trim().split(" ");int s=side(p);
  if(a[0].equals("panel")){send(p,"O");return 1;}
  if(s<0){if(msg.equals("red")||msg.equals("blue"))join(p,msg.equals("red")?0:1);return 1;}
  if(msg.equals("leave")){
   run(p,"function jc:leave");ready[s]=false;owners[s]=null;send(p,"Q");
   for(var bar:bars)bar.removePlayer(p);
   if(!ready[1-s])reset();else m.running=false;return 1;
  }
  if(m.winner>=0){if(msg.equals("again")&&m.after>=60)replay();return 1;}
  if(msg.equals("solo")&&!ready[1-s]&&s==0){m.running=true;m.bot=true;return 1;}
  if(!m.running){tell(p,"等待双方指挥官到位");return 0;}
  var base=m.b[s];String result="指令无效";
  try{
   switch(a[0]){
    case "send" -> {if(a.length==5)result=m.order(s,Integer.parseInt(a[1]),Integer.parseInt(a[2]),Integer.parseInt(a[3]),Integer.parseInt(a[4]));}
    case "tech" -> result=m.tech(s,Integer.parseInt(a[1]));
    case "emp" -> result=m.pulse(s,this::cue);
    case "tower" -> result=m.fire(s,this::cue);
    case "rail" -> result=rail(p,s);
    case "cancel" -> {int n=Integer.parseInt(a[1]);if(n>=0&&n<base.jobs.size()){base.jobs.remove(n);result="计划已取消";}}
    case "stop" -> {base.jobs.clear();for(Order j:base.line)base.earn(COST[j.type]);base.line.clear();result="计划和待出动队列已清空，未出动经费已退回";}
    case "home" -> {if(Math.abs(p.getX()-X)>240||Math.abs(p.getZ()-Z)>150)run(p,"function jc:spawn");result="仅在离开作战区时返回";}
   }
  }catch(NumberFormatException|ArrayIndexOutOfBoundsException ex){return 0;}
  tell(p,result);state(p,s);return 1;
 }
 String rail(ServerPlayerEntity p,int s){
  Base a=m.b[s];if(a.rail>m.tick)return "重炮充能中";
  if(!p.getMainHandStack().hasNbt()||!p.getMainHandStack().getNbt().contains("JcDemo"))return "请先手持江潮模拟枪";
  var board=server.getScoreboard();var obj=board.getObjective("jcDown");
  if(obj!=null&&board.getPlayerScore(p.getEntityName(),obj).getScore()>0)return "等待重生";
  Vec3d eye=p.getEyePos(),dir=p.getRotationVec(1);Vec3d aim=eye.add(dir.multiply(110));
  var block=world.raycast(new RaycastContext(eye,aim,RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,p));
  double distance=block.getPos().distanceTo(eye);Unit victim=null;
  for(Unit u:m.units)if(u.side!=s&&u.hp>0){
   Vec3d delta=new Vec3d(X+.5+u.x,u.y+1.28,Z+.5+u.z).subtract(eye);
   double along=delta.dotProduct(dir);if(along<0||along>=distance||delta.subtract(dir.multiply(along)).length()> (u.type==0?1.25:2.6))continue;
   distance=along;victim=u;
  }
  aim=eye.add(dir.multiply(distance));a.rail=m.tick+40;
  cue(RAIL,s,eye.x-X,eye.y-.18,eye.z-Z,aim.x-X,aim.y,aim.z-Z);
  for(Unit u:m.units)if(u.side!=s&&u.hp>0){
   double d=aim.distanceTo(new Vec3d(X+u.x+.5,u.y+1,Z+u.z+.5));
   if(u==victim||d<5)m.hit(u,u==victim?2250:Math.max(0,1100-(int)(d*215)),this::cue);
  }
  return victim==null?"重炮 · 冲击波":"重炮命中 "+TYPE[victim.type]+" · "+Math.max(0,victim.hp)+" HP";
 }
 void cue(int kind,int s,double x,double y,double z,double a,double b,double c){
  if(++fxCount>30&&kind<EMP)return;
  String line="F"+kind+","+s+","+x+","+y+","+z+","+a+","+b+","+c;
  for(var p:server.getPlayerManager().getPlayerList())if(side(p)>=0&&(kind==EMP||kind==SPARK||p.squaredDistanceTo(x+X,y,z+Z)<22500||p.squaredDistanceTo(a+X,b,c+Z)<22500))send(p,line);
 }
 void state(ServerPlayerEntity p,int s){
  Base a=m.b[s];
  StringBuilder line=new StringBuilder("S").append(s).append(',').append(m.tick).append(',').append(m.running?1:0).append(',').append(m.winner).append(',').append(m.after);
  for(Base v:m.b)line.append(',').append(v.hp).append(',').append(v.sent).append(',').append(v.kills).append(',').append(v.damage);
  for(int n:new int[]{a.money,a.tech,m.count(s,0,false),m.count(s,1,false),a.line.size(),Math.max(0,a.emp-m.tick),Math.max(0,a.turret-m.tick),Math.max(0,a.rail-m.tick),Math.max(0,a.freeze-m.tick),m.bot?1:0})line.append(',').append(n);
  for(int n:a.made)line.append(',').append(n);
  line.append('|');
  for(Order j:a.jobs)line.append(j.type+","+j.n+","+j.lane+","+Math.max(0,j.due-m.tick)+","+j.repeat+";");
  line.append('|');
  for(Unit u:m.units)if(u.hp>0)line.append(u.side+","+u.type+","+Math.round(u.x)+","+Math.round(u.z)+","+u.hp+";");
  send(p,line.toString());
 }

 void sync(){
  Set<Integer> keep=new HashSet<>();
  for(Unit u:m.units){
   if(u.hp<=0)continue;
   double x=X+u.x+.5,z=Z+u.z+.5;
   if(!world.isChunkLoaded(new BlockPos((int)x,13,(int)Math.floor(z)))||world.getClosestPlayer(x,u.y,z,86,false)==null)continue;
   var e=bodies.get(u.id);
   if(e==null||e.isRemoved()){
    e=u.type==0?new ArmySoldierEntity(ModEntities.ARMY_SOLDIER,world):new ArmyVehicleEntity(ModEntities.ARMY_VEHICLE,world);
    ((ArmyUnit)e).armyOwnerId(owners[u.side]!=null?owners[u.side]:new UUID(651,u.side+1));
    ((ArmyUnit)e).armyMode(ArmyMode.HOLD);
    e.setAiDisabled(true);e.setNoGravity(true);e.setPersistent();e.setSilent(true);e.addCommandTag("jc3unit");
    e.setCustomName(Text.literal("JC3:"+u.side+":"+u.type));e.setCustomNameVisible(false);
    e.refreshPositionAndAngles(x,u.y,z,(float)u.heading,0);e.setHealth(u.hp);
    bodies.put(u.id,e);
    if(!world.spawnEntity(e)){bodies.remove(u.id);continue;}
   }
   keep.add(u.id);
   e.noClip=true;e.setVelocity(Vec3d.ZERO);e.setBodyYaw((float)u.heading);e.setHeadYaw((float)u.heading);
   e.refreshPositionAndAngles(x,u.y,z,(float)u.heading,0);e.setHealth(u.hp);
  }
  bodies.entrySet().removeIf(entry->{if(keep.contains(entry.getKey()))return false;entry.getValue().discard();return true;});
 }
 void ingest(){
  for(Unit u:m.units){
   MobEntity e=bodies.get(u.id);if(e==null||u.hp<=0)continue;
   if(e.isDead()||e.getHealth()<=0)m.hit(u,u.hp*2,this::cue);
   else if(!e.isRemoved()&&e.getHealth()<u.hp)m.hit(u,u.hp-(int)e.getHealth(),this::cue);
  }
 }
 void set(int x,int y,int z,Block b){
  BlockPos pos=new BlockPos(x+X,y,z+Z);
  if(world.isChunkLoaded(pos)&&!world.getBlockState(pos).isOf(b))world.setBlockState(pos,b.getDefaultState(),Block.NOTIFY_LISTENERS);
 }
 void structures(int s){
  int sign=s==0?-1:1;
  for(int l=0;l<3;l++){
   int gx=118*sign,gz=(l-1)*42;
   if(!world.isChunkLoaded(new BlockPos(X+gx,13,Z+gz-10))||!world.isChunkLoaded(new BlockPos(X+gx,13,Z+gz+10))){gates[s][l]=-1;continue;}
   boolean open=world.getClosestPlayer(X+gx,15,Z+gz,22,false)!=null;
   for(Unit u:m.units)if(u.type<2&&u.lane==l&&Math.abs(u.x-gx)<25)open=true;
   int h=gates[s][l],to=open?6:0;if(h==to)continue;
   h=h<0?to:h+Integer.signum(to-h);gates[s][l]=h;
   for(int y=0;y<6;y++)for(int j=-10;j<=10;j++)set(gx,13+y,gz+j,y<h?Blocks.AIR:y==h?Blocks.YELLOW_CONCRETE:s==0?Blocks.RED_STAINED_GLASS:Blocks.BLUE_STAINED_GLASS);
  }
  int x=178*sign,hp=m.b[s].hp;int stage=hp==0?4:hp<=7500?3:hp<=15000?2:hp<=22500?1:0;
  if(stage>0&&m.after<65&&time%8==0)cue(SPARK,s,x,22,0,stage,m.after,hp);
  if(!world.isChunkLoaded(new BlockPos(X+x-12,20,Z-12))||!world.isChunkLoaded(new BlockPos(X+x+12,20,Z+12))){damageStage[s]=-1;return;}
  int phase=stage==4?4+Math.min(5,m.after/10):stage;
  if(m.after>=100)phase=0;
  if(phase==damageStage[s])return;
  damageStage[s]=phase;
  Block stripe=s==0?Blocks.RED_CONCRETE:Blocks.BLUE_CONCRETE;
  for(int i=-4;i<=4;i++)for(int y=15;y<=20;y++){
   Block panel=Math.abs(i)==4||y==15||y==20?Blocks.SEA_LANTERN:s==0?Blocks.RED_STAINED_GLASS:Blocks.LIGHT_BLUE_STAINED_GLASS;
   if(phase>0&&(i+4+y)%5<phase)panel=phase>=4?Blocks.BLACKSTONE:Blocks.MAGMA_BLOCK;
   set(166*sign,y,i,panel);
  }
  for(int y=32;y<=46;y++){
   int r=Math.max(0,38-y);Block mat=y>38?y==46?Blocks.SHROOMLIGHT:Blocks.IRON_BLOCK:y%2==0?Blocks.SEA_LANTERN:stripe;
   for(int i=-r;i<=r;i++)for(int j=-r;j<=r;j++)set(x+i,y,j,phase>=4&&y>46-(phase-4)*3?Blocks.AIR:mat);
  }
  if(phase>=4)cue(BLAST,s,x,46-(phase-4)*3,0,0,0,0);
 }
 void update(){
  time++;fxCount=0;
  for(var p:server.getPlayerManager().getPlayerList()){
   int ageTicks=age.merge(p.getUuid(),1,Integer::sum);
   if(ageTicks==55){
    UUID id=p.getUuid();int s=id.equals(owners[0])?0:id.equals(owners[1])?1:-1;
    if(s<0&&first&&owners[0]==null){s=0;first=false;}
    else if(s<0&&ready[0]&&owners[1]==null&&m.winner<0)s=1;
    if(s>=0&&ServerPlayNetworking.canSend(p,CHANNEL))join(p,s);
   }
   int s=side(p);if(s<0){
    for(var bar:bars)bar.removePlayer(p);
    for(int i=0;i<2;i++)if(ageTicks>56&&p.getUuid().equals(owners[i])){owners[i]=null;ready[i]=false;m.running=false;send(p,"Q");}
   }else if(time%10==0){
    state(p,s);
    if(Math.abs(p.getX()-X)>248||p.getZ()-Z< -145||p.getZ()-Z>210||p.getY()<4)run(p,"function jc:spawn");
   }
  }
  if(time%2!=0)return;
  if(!ready[0]&&!ready[1]){if(time%40==0)for(int i=0;i<2;i++)structures(i);return;}
  if(m.winner<0&&!m.bot)m.running=ready[0]&&ready[1]&&online(0)&&online(1);
  ingest();
  if(qa&&m.tick==0&&!m.running&&ready[0]){
   m.running=true;m.bot=true;
   m.order(0,0,3,3,0);m.order(0,1,1,1,0);
   log.info("QA opening salvo");
  }
  if(qa&&m.tick==90){m.b[0].money=5000;m.tech(0,2);m.tech(0,3);m.order(0,2,1,0,0);m.order(0,3,1,2,0);}
  m.step(this::cue);
  if(m.winner>=0){clear();m.units.clear();}else sync();
  if(!qa&&time%600==0)log.info("Front game tick={} ready={} live={} hp={}/{}",m.tick,m.running,m.units.size(),m.b[0].hp,m.b[1].hp);if(qa&&time%100==0)log.info("QA tick={} live={} bodies={} hp={}/{} winner={}",m.tick,m.units.size(),bodies.size(),m.b[0].hp,m.b[1].hp,m.winner);
  for(int s=0;s<2;s++){
   if(time%4==0)structures(s);
   if(time%10==0){
    var bar=bars[s];bar.setPercent(m.b[s].hp/30000f);
    bar.setName(Text.literal((s==0?"赤潮 · 西部核心    ":"苍穹 · 东部核心    ")+m.b[s].hp+" / 30000"));
   }
  }
  if(m.winner>=0&&m.after==1)log.info("Finished side={} time={}",m.winner,m.tick);
 }
 boolean online(int s){if(owners[s]==null)return false;var p=server.getPlayerManager().getPlayer(owners[s]);return p!=null&&side(p)==s;}
}
