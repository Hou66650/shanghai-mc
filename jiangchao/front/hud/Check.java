import net.minecraft.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
public class Check{
 public static void main(String[] args)throws Exception{
  class_155.method_36208();class_2966.method_12851();
  var m=class_2170.class.getDeclaredMethod("method_46732",class_7225.class_7874.class);
  m.setAccessible(true);
  class_7157 ctx=(class_7157)m.invoke(null,class_7887.method_46817());
  var disp=new class_2170(class_2170.class_5364.field_25419,ctx).method_9235();
  var src=new class_2168(null,class_243.field_1353,new class_241(0,0),null,2,"JC",class_2561.method_43470("JC"),null,null);
  disp.register(class_2170.method_9247("sh_army").then(class_2170.method_9247("status").executes(c->1)).then(class_2170.method_9247("spawn").then(class_2170.method_9247("vehicle").executes(c->1))));int count=0,bad=0;
  if(args.length>0)try(ZipFile z=new ZipFile(args[0])){
   var it=z.entries();while(it.hasMoreElements()){
    var e=it.nextElement();String k=e.getName();
    if(!k.endsWith(".mcfunction"))continue;
    List<String> lines=new String(z.getInputStream(e).readAllBytes(),java.nio.charset.StandardCharsets.UTF_8).replace("shanghai_army:unmanned_vehicle","minecraft:iron_golem").lines().toList();
    try{class_2158.method_9195(new class_2960("jc:test"),disp,src,lines);count++;}
    catch(Exception x){if(bad++<9)System.err.println(k+" "+x);}
   }
  }
  System.err.println("PARSE OK="+count+" BAD="+bad);
  System.exit(bad==0?0:1);
 }
}
