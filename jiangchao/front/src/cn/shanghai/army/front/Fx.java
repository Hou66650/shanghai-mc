package cn.shanghai.army.front;

import static cn.shanghai.army.front.Match.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particle.*;
import net.minecraft.sound.*;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3f;
import java.util.*;
import static java.lang.Math.*;

final class Fx {
 static final List<Cue> list=new ArrayList<>();
 static final DustParticleEffect red=new DustParticleEffect(new Vector3f(1f,.1f,.14f),1.4f),blue=new DustParticleEffect(new Vector3f(.07f,.74f,1),1.4f),hot=new DustParticleEffect(new Vector3f(1,.75f,.28f),1.1f);
 static int budget;
 static final DustParticleEffect mint=new DustParticleEffect(new Vector3f(.26f,1,.59f),1.36f),violet=new DustParticleEffect(new Vector3f(.75f,.28f,1f),1.6f);
 static void bolt(ClientWorld w,Vec3d p,int seed){
   Vec3d prev=p;
   for(int i=1;i<=17;i++){
    Vec3d tip=p.add(sin(i*1.85+seed)*2.4,2.1*i,cos(i*2.7+seed)*1.6);
    for(int j=0;j<6;j++)dot(w,(j%2==0?blue:ParticleTypes.END_ROD),prev.lerp(tip,j/6.),0,-.05,0);
    prev=tip;
   }
 }
 static void clear(){list.clear();}
 static void receive(String line){
  String[] a=line.split(",");double[] f=new double[8];for(int i=0;i<8;i++)f[i]=Double.parseDouble(a[i]);
  if(list.size()>=80)list.remove(0);
  list.add(new Cue((int)f[0],(int)f[1],new Vec3d(f[2]+14080.5,f[3],f[4]-2815.5),new Vec3d(f[5]+14080.5,f[6],f[7]-2815.5)));
 }
 static void tick(MinecraftClient c){
  if(c.world==null){clear();return;}budget=360;
  list.removeIf(q->q.step(c.world));
 }
 static void dot(ClientWorld w,ParticleEffect p,Vec3d a,double x,double y,double z){
  if(budget-->0)w.addParticle(p,true,a.x,a.y,a.z,x,y,z);
 }
 static void sound(ClientWorld w,Vec3d a,SoundEvent e,float vol,float pitch){
  w.playSound(a.x,a.y,a.z,e,SoundCategory.PLAYERS,vol,pitch,false);
 }
 static void ring(ClientWorld w,Vec3d p,double r,int n,ParticleEffect tint,boolean upright){
  for(int i=0;i<n;i++){double a=2*PI*i/n,b=cos(a),c=sin(a);dot(w,tint,p.add(upright?0:r*b,upright?r*b:0,r*c),0,.02,0);}
 }
 static void burst(ClientWorld w,Vec3d p,int size){
  dot(w,ParticleTypes.EXPLOSION,p,0,0,0);
  for(int i=0;i<size;i++){
   double a=random()*2*PI,r=random()*.62;
   dot(w,i%3==0?ParticleTypes.LAVA:i%3==1?ParticleTypes.ELECTRIC_SPARK:ParticleTypes.FLAME,p,cos(a)*r,random()*.5+.08,sin(a)*r);
   if(i%2==0)dot(w,ParticleTypes.CAMPFIRE_COSY_SMOKE,p.add(cos(a)*r*3,.4,sin(a)*r*3),cos(a)*.04,.14,sin(a)*.04);
  }
  sound(w,p,SoundEvents.ENTITY_GENERIC_EXPLODE,size>20?2.2f:1.05f,.64f+(float)random()*.35f);
 }
 static class Cue {
  int kind,side,age;Vec3d p,q;ParticleEffect tint;
  Cue(int k,int s,Vec3d p,Vec3d q){kind=k;side=s;this.p=p;this.q=q;tint=s==0?red:blue;}
  boolean step(ClientWorld w){
   int t=age++;
   if(kind==8){for(int i=0;i<8;i++)dot(w,ParticleTypes.CRIT,p,random()-.5,random()*.4,random()-.5);return true;}
   if(kind==13){
    if(t==0){
     w.playSound(p.x,p.y,p.z,SoundEvent.of(new net.minecraft.util.Identifier("jiangchao","shot1")),SoundCategory.PLAYERS,.9f,1.26f+(float)random()*.1f,false);
     dot(w,ParticleTypes.FLAME,p,0,0,0);
     for(int j=0;j<=24;j++)dot(w,j%2==0?hot:mint,p.lerp(q,j/24.),0,0,0);
     for(int j=0;j<6;j++)dot(w,ParticleTypes.ELECTRIC_SPARK,q,random()-.5,random()*.26,random()-.5);
    }return true;
   }
   if(kind==10){
    if(t==0)sound(w,q,SoundEvents.BLOCK_GLASS_BREAK,.56f,.7f);
    ring(w,q.add(0,-.8,0),1+t*.78,22,blue,false);
    for(int j=0;j<6;j++)dot(w,ParticleTypes.SNOWFLAKE,q,random()-.5,.27,random()-.5);return t>=6;
   }
   if(kind>=9&&kind!=11){
    var col=switch(kind){case 9,15->violet;case 14,19->mint;case 12,17,21->hot;case 22->red;default->blue;};
    if(t==0){
     if(kind==16||kind==22)sound(w,p,SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER,1.25f,1.12f);
     else if(kind==21)sound(w,p,SoundEvents.BLOCK_RESPAWN_ANCHOR_CHARGE,1.28f,1.35f);
     else sound(w,p,SoundEvents.BLOCK_BEACON_ACTIVATE,1.5f,kind==9?.55f:1.32f);
     if(kind==12||kind==15||kind==16||kind==22)burst(w,p,28);
    }
    if(kind==16){if(t%3==0)bolt(w,p,t);ring(w,p,t*1.3,38,blue,false);return t>10;}
    if(kind>=21){
     double rad=14+5*round(q.x-14080.5);
     ring(w,new Vec3d(p.x,13.22,p.z),kind==21?rad:rad*t/11,68,col,false);
     if(kind==22&&t%4==0)bolt(w,p,t);
     return t>=(kind==21?24:11);
    }
    if(kind==9||kind==12){if(t%5==0)bolt(w,p,t);
     ring(w,p.add(0,t*.32,0),3+sin(t*.3)*2.2,38,col,false);
     if(kind==12&&t%5==0)burst(w,p.add(sin(t)*3,random()*4,cos(t)*3),18);
     return t>=30;
    }
    double r=kind==15?t*1.6:kind==18?2.45:1.1+.5*sin(.34*t);
    ring(w,p.add(0,(t%14)*.16,0),r,25,col,false);
    for(int j=0;j<4;j++){double a=t*.3+j*1.57;dot(w,ParticleTypes.END_ROD,p.add(cos(a)*r,t*.11,sin(a)*r),0,.05,0);}
    if(kind==18)ring(w,p.add(0,1.25,0),r,26,col,true);
    if(kind==20||kind==17)for(int i=0;i<6;i++)dot(w,kind==20?ParticleTypes.CLOUD:ParticleTypes.FLAME,p,sin(i)*.35,.17,cos(i)*.35);
    return t>20;
   }
   if(kind==SPARK){
    int stage=(int)round(q.x-14080.5);
    if(stage==4){
     if(((int)q.y)%8<4)burst(w,p.add(random()*16-8,random()*13,random()*16-8),32);
     ring(w,p.add(0,-8,0),5+t*2,44,t%2==0?hot:tint,false);return t>7;
    }
    Vec3d a=p.add((side==0?12.6:-12.6),-3,random()*15-7);
    for(int i=0;i<stage*4;i++)dot(w,i%2==0?ParticleTypes.ELECTRIC_SPARK:ParticleTypes.CAMPFIRE_COSY_SMOKE,a.add(random(),0,random()),random()*.35-.18,.28,random()*.35-.18);
    if(stage>=2&&((int)(w.getTime()/8))%4==0)sound(w,p,SoundEvents.BLOCK_NOTE_BLOCK_BIT.value(),1.5f,stage==2?.8f:1.45f);
    if(stage>=3)for(int i=0;i<12;i++)dot(w,ParticleTypes.FLAME,a.add(0,-2,random()*2-1),0,random()*.17,0);
    return true;
   }
   if(kind==LAUNCH||kind==BLAST||kind==EMP){
    if(t==0){
     if(kind==BLAST)burst(w,p,30);
     else sound(w,p,kind==EMP?SoundEvents.ENTITY_WARDEN_SONIC_BOOM:SoundEvents.BLOCK_BEACON_ACTIVATE,kind==EMP?2.5f:.65f,kind==EMP?.8f:1.6f);
    }
    if(kind==EMP){
     var camera=MinecraftClient.getInstance().player;
     if(camera!=null){Vec3d mid=camera.getPos();ring(w,mid.add(0,.25,0),t*1.6,65,blue,false);
      if(t%2==0)ring(w,mid.add(0,2,0),t*1.45,50,ParticleTypes.ELECTRIC_SPARK,false);}
     return t>=19;
    }
    ring(w,p.add(0,.25,0),.2+t*(kind==BLAST?.9:.32),22,kind==BLAST?hot:tint,false);
    return t>=6;
   }
   boolean laser=kind==RAIL,heavy=kind==BURST||kind==11;
   int duration=kind==11?24:heavy?14:laser?2:3;
   if(t==0){
    sound(w,p,laser?SoundEvents.ENTITY_WARDEN_SONIC_BOOM:heavy?SoundEvents.ENTITY_FIREWORK_ROCKET_BLAST:SoundEvents.ENTITY_FIREWORK_ROCKET_SHOOT,heavy||laser?1.8f:.65f,heavy?.55f:laser?1.2f:1.85f);
    dot(w,ParticleTypes.FLASH,p,0,0,0);
   }
   if(t<=duration){
    int steps=laser?60:heavy?6:10;
    for(int i=0;i<steps;i++){
     double f=(t+i/(double)steps)/(duration+1);Vec3d a=p.lerp(q,f);
     if(heavy){a=a.add(0,4*f*(1-f)*min(kind==11?31:13,p.distanceTo(q)*.27),0);if(kind==11&&i==2)dot(w,ParticleTypes.FLAME,a,0,.02,0);if(i==0)dot(w,ParticleTypes.SMOKE,a,0,.02,0);}
     dot(w,i%3==0?hot:tint,a,0,0,0);
     if(laser){double angle=f*73;dot(w,ParticleTypes.END_ROD,a.add(.18*cos(angle),.18*sin(angle),.18*cos(angle)),0,0,0);}
    }
    return false;
   }
   int h=t-duration-1;
   if(h==0){
    if(heavy||laser)burst(w,q,laser?34:16);
    else {sound(w,q,SoundEvents.BLOCK_AMETHYST_BLOCK_HIT,.8f,.8f);for(int i=0;i<7;i++)dot(w,ParticleTypes.ELECTRIC_SPARK,q,random()-.5,random()*.42,random()-.5);}
   }
   if(heavy||laser)ring(w,q.add(side==0?-.6:.6,0,0),.45+h*.8,24,h%2==0?tint:hot,true);
   return h>=(heavy||laser?5:0);
  }
 }
}
