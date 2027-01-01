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
   boolean laser=kind==RAIL,heavy=kind==BURST;
   int duration=heavy?14:laser?2:3;
   if(t==0){
    sound(w,p,laser?SoundEvents.ENTITY_WARDEN_SONIC_BOOM:heavy?SoundEvents.ENTITY_FIREWORK_ROCKET_BLAST:SoundEvents.ENTITY_FIREWORK_ROCKET_SHOOT,heavy||laser?1.8f:.65f,heavy?.55f:laser?1.2f:1.85f);
    dot(w,ParticleTypes.FLASH,p,0,0,0);
   }
   if(t<=duration){
    int steps=laser?60:heavy?6:10;
    for(int i=0;i<steps;i++){
     double f=(t+i/(double)steps)/(duration+1);Vec3d a=p.lerp(q,f);
     if(heavy){a=a.add(0,4*f*(1-f)*min(13,p.distanceTo(q)*.2),0);if(i==0)dot(w,ParticleTypes.SMOKE,a,0,.02,0);}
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
