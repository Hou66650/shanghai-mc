import net.minecraft.*;
public class NbtCheck{
 public static void main(String[] s)throws Exception{
  class_155.method_36208();class_2966.method_12851();
  for(String bb:new String[]{"center","fixed"}){
   var v=class_2522.method_10718("{billboard:\""+bb+"\"}").method_10580("billboard");
   System.out.println("BB "+class_8113.class_8114.field_42410.decode(class_2509.field_11560,v));
  }
  for(String q:new String[]{"{translation:[-0.067f,-0.062f,-0.24f],scale:[0.134f,0.125f,0.58f],left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f]}","[0.134f,0f,0f,-0.067f,0f,0.125f,0f,-0.062f,0f,0f,0.58f,-0.24f,0f,0f,0f,1.0f]"}){
   var n=class_2522.method_10718("{q:"+q+"}").method_10580("q");
   System.out.println(n);
   var d=class_4590.field_42533.decode(class_2509.field_11560,n);
   System.out.println(d);
   if(d.result().isPresent())System.out.println(d.result().get().getFirst().method_22936());
  }
  System.exit(0);
 }
}
