package cn.shanghai.army.front;

import java.util.HashMap;
import java.util.Map;

/** Bindings are scoped to a live match. No global key registrations for city actions. */
enum BattleKey {
 HERO('C',"职业","skill"), BOSS('X',"首领","ult"), RAIL('G',"重炮","rail"),
 WALL('V',"掩体","build 0"), QUICK('Z',"速射塔","build 1"), ICE('H',"霜冻塔","build 2"),
 LEVEL('J',"升级","build -1"), SELL('U',"回收","build -2"),
 COAST('N',"岸防炮","tower"), PULSE('M',"EMP","emp"), CENTER('I',"中央大道","center");
 final char letter;
 final String title,command;
 BattleKey(char key,String label,String cmd){letter=key;title=label;command=cmd;}
 String hint(){return letter+" "+title;}
 private static final Map<Integer,BattleKey> keys=new HashMap<>();
 static {
  for(BattleKey k:values())if(keys.put((int)k.letter,k)!=null)throw new IllegalStateException("Duplicate battle key");
 }
 static BattleKey lookup(int code,int mods,boolean active,boolean inMenu){
  // Permit crouch and Caps/Num Lock, preserve Ctrl/Alt/Super and debug chords.
  if(!active||inMenu||(mods&14)!=0)return null;
  return keys.get(code);
 }
 static String legend(){return "B 指挥  ·  "+HERO.hint()+"  ·  "+BOSS.hint()+"  ·  "+RAIL.hint()+"  ·  "+WALL.hint();}
}
