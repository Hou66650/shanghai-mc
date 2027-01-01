package jiangchao;
import java.io.*;
import net.minecraft.*;
import org.joml.Quaternionf;
import static java.lang.Math.*;

public final class View {
 private static final class_2960 MAT=new class_2960("jiangchao:textures/mat.png");
 private static final Face[][][] MESH=new Face[5][5][];
 private static class Face {
  int emission,r,g,b;
  float[] v=new float[12];
  float nx,ny,nz;
  Face(DataInputStream in)throws IOException{
   emission=in.readUnsignedByte();r=in.readUnsignedByte();g=in.readUnsignedByte();b=in.readUnsignedByte();
   for(int n=0;n<12;n++)v[n]=in.readFloat();
   float i=v[3]-v[0],j=v[4]-v[1],k=v[5]-v[2],x=v[6]-v[0],y=v[7]-v[1],z=v[8]-v[2];
   float a=j*z-k*y,bb=k*x-i*z,c=i*y-j*x,t=(float)sqrt(a*a+bb*bb+c*c);
   if(t<.00001f)throw new IOException("degenerate face");
   nx=a/t;ny=bb/t;nz=c/t;
  }
 }
 static {
  try(var in=new DataInputStream(new BufferedInputStream(View.class.getResourceAsStream("/arsenal.mesh")))){
    for(int g=1;g<=4;g++)for(int i=0;i<5;i++){
     Face[] p=MESH[g][i]=new Face[in.readInt()];
     for(int j=0;j<p.length;j++)p[j]=new Face(in);
    }
    if(in.read()!=-1)throw new IOException("mesh trailer");
    System.out.println("[JC-Optics] models loaded");
  }catch(IOException e){throw new ExceptionInInitializerError(e);}
 }
 static void draw(int g,int part,class_4587 s,class_4588 b,int light){
   var e=s.method_23760();var model=e.method_23761();var normals=e.method_23762();
   for(Face f:MESH[g][part]){
     int l=f.emission==0?light:15728880;
     for(int j=0;j<12;j+=3)b.method_22918(model,f.v[j],f.v[j+1],f.v[j+2]).method_1336(f.r,f.g,f.b,255)
       .method_22913(.5f,.5f).method_22922(class_4608.field_21444).method_22916(l)
       .method_23763(normals,f.nx,f.ny,f.nz).method_1344();
   }
 }
 static void size(class_4587 s,float k){s.method_22905(k,k,k);}
 static void rot(class_4587 s,float x,float y,float z){s.method_22907(new Quaternionf().rotateXYZ(x,y,z));}
 static float curve(float v){float a=max(0,min(1,v));return a*a*(3-2*a);}
 public static void hand(int g,boolean right,class_4587 s,class_4597 out,int light,float equip){
   float a=Kit.sight();
   if(a>.72f)return;
   float t=Kit.progress(),kick=Kit.kick(),sign=right?1:-1;
   float turn=t<0?0:curve(t*4.8f)*curve((1-t)*4.7f);
   float slide=t<0||Kit.total<=9?0:curve((t-.14f)*4.7f)*curve((.76f-t)*4.35f);
   float reach=t<0||Kit.total<=9?0:curve(t*7.3f)*curve((.92f-t)*6.8f);
   float bob=(float)sin(System.nanoTime()*2.75e-9)*.0022f;
   s.method_22903();
   try{
     var b=out.getBuffer(class_1921.method_23578(MAT));
     s.method_46416(sign*(.191f*(1-a)-turn*.08f),-.193f+bob+a*.102f+.022f*turn-equip*.26f+kick*.014f,-.435f+kick*.052f-.075f*turn);
     rot(s,.051f+.073f*kick+.136f*turn-.051f*a,sign*(.197f*(1-a)+turn*.31f),sign*(-.047f+.68f*turn));
     size(s,.0114f);
     if(!right)s.method_22905(-1,1,1);
     draw(g,0,s,b,light);
     s.method_22903();
     s.method_46416(-2.4f*slide,-18.8f*slide,2*slide);
     rot(s,.15f*slide,0,-.12f*slide);
     draw(g,1,s,b,light);
     s.method_46416(-.6f*reach,-4.8f*reach,9.9f*reach);
     draw(g,2,s,b,light);
     s.method_22909();
     draw(g,3,s,b,light);
     if(Kit.elapsed(Kit.fired)<.052)draw(g,4,s,b,15728880);
   }finally{s.method_22909();}
 }
 public static void item(int g,class_811 kind,class_4587 s,class_4597 out,int light){
   s.method_22903();
   try{
    if(kind==class_811.field_4317||kind==class_811.field_4319||kind==class_811.field_4318){
     size(s,(kind==class_811.field_4318?.68f:1f)/(g==3?80:g==2?66:60));
     rot(s,0,-1.38f,.39f);
     s.method_46416(0,1.35f,g==1?6:g==2?10:17);
    }else{
     s.method_46416(0,.09f,.05f);
     rot(s,1.16f,0,0);
     size(s,.0165f);
    }
    var b=out.getBuffer(class_1921.method_23578(MAT));
    draw(g,0,s,b,light);draw(g,1,s,b,light);
   }finally{s.method_22909();}
 }
}
