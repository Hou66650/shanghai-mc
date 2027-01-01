package cn.shanghai.army.front;
import java.util.*;
public class TestKeys {
 public static void main(String[] args) {
  Set<String> actions=new HashSet<>();
  for(BattleKey k:BattleKey.values()){
   int key=k.letter;
   if(key<'A'||key>'Z'||"WASDQETPFRB".indexOf(key)!=-1||!actions.add(k.command)
     ||BattleKey.lookup(key,0,true,false)!=k||BattleKey.lookup(key,1,true,false)!=k
     ||BattleKey.lookup(key,0,false,false)!=null||BattleKey.lookup(key,0,true,true)!=null
     ||BattleKey.lookup(key,2,true,false)!=null||BattleKey.lookup(key,4,true,false)!=null)
    throw new AssertionError(k);
   System.out.println(k.letter+" -> "+k.command);
  }
  if(!actions.equals(Set.of("rail","skill","ult","build 0","build -2","build -1","build 1","build 2","tower","emp","center")))throw new AssertionError();
  for(int old:new int[]{44,46,59,91,61,45,39,297})if(BattleKey.lookup(old,0,true,false)!=null)throw new AssertionError();
  System.out.println("PASS 11 letters, no old shortcuts, menu, outside battle, Ctrl/Alt, Shift");
 }
}
