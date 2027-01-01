package jiangchao;
public class CheckHUD{
 public static void main(String[]args)throws Exception{
  for(int g=1;g<4;g++){
   int n=Kit.MAX[g];
   String s="▌▌▌▌▌▌▌▌▌▌ 100 HP   "+Kit.NAMES[g]+" · 测试枪  ";
   String end="    红 1  /  蓝 3";
   assert !Kit.packet("100 HP");
   assert Kit.packet(s+n+"/"+n+end);
   assert Kit.ammo==n&&Kit.hp==100&&Kit.red==1&&Kit.blue==3&&Kit.ticks==0;
   assert Kit.packet(s+(n-1)+"/"+n+end)&&Kit.kick()>=0;
   assert Kit.fired>0;
   for(int i=Kit.DUR[g]-1;i>=1;i--){
     assert Kit.packet(s+(n-1)+"/"+n+"  装填 "+i+"t"+end);
     assert Kit.ticks==i&&Kit.total==Kit.DUR[g]&&Kit.progress()>=0&&Kit.progress()<=1;
   }
   assert Kit.packet(s+n+"/"+n+end)&&Kit.ammo==n&&Kit.ticks==0;
  }
  assert Kit.item(null)==0;
  Class.forName("jiangchao.View");
  System.out.println("HUD & mesh OK");
 }
}