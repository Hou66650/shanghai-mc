package cn.shanghai.army.client;

import cn.shanghai.army.unit.ArmyUnit;
import cn.shanghai.army.unit.ArmyVehicleEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.*;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

import java.util.EnumSet;
import java.util.WeakHashMap;

/** Original modular training suits. Local +Z points forward. */
final class ArmyRenderer<T extends MobEntity & ArmyUnit> extends EntityRenderer<T> {
    private static final Identifier PAINT = new Identifier("shanghai_army", "textures/entity/paint.png");
    private static final int RUBBER=0x141C26, GRAPHITE=0x263442, STEEL=0x536878, TRIM=0x9BB1B8;
    private static final ModelPart.Cuboid CUBE = new ModelPart.Cuboid(0, 0, -8,-8,-8,16,16,16,
            0,0,0,false,64,32,EnumSet.allOf(Direction.class));
    private final WeakHashMap<T, Fold> animation = new WeakHashMap<>();

    ArmyRenderer(EntityRendererFactory.Context ctx) {
        super(ctx);
        shadowRadius = .46f;
    }

    @Override public Identifier getTexture(T unit) { return PAINT; }

    private static final class Fold {
        float amount, time;
        float sample(boolean empty, float now) {
            float move = Math.max(0, Math.min(1, (now - time) / 13f));
            time = now;
            amount = MathHelper.clamp(amount + (empty ? move : -move), 0, 1);
            return amount * amount * (3 - 2 * amount);
        }
    }

    @Override
    public void render(T unit, float yaw, float dt, MatrixStack stack, VertexConsumerProvider buffers, int light) {
        var player = MinecraftClient.getInstance().player;
        boolean own = player != null && player.getUuid().equals(unit.armyOwnerId());
        int accent = own ? 0x23DCCA : 0xFF873D;
        int paint = own ? 0x365867 : 0x704C42;
        String tag=unit.hasCustomName()?unit.getCustomName().getString():"";
        int kind=tag.startsWith("JC3:")&&tag.length()==7?tag.charAt(6)-'0':-1;
        if(kind>=0){accent=tag.charAt(4)=='0'?0xff3b48:0x32c8ff;paint=tag.charAt(4)=='0'?0x843639:0x2e5582;}
        int boss=tag.startsWith("BOSS")&&tag.length()==5?tag.charAt(4)-48:-1;
        if(boss>=0&&boss<3){accent=new int[]{0x5dffca,0xffb848,0x72defc}[boss];paint=new int[]{0x206766,0x864625,0x37316c}[boss];}
        if (unit.hurtTime > 0) paint = 0xB64441;
        float body = MathHelper.lerpAngleDegrees(dt, unit.prevBodyYaw, unit.bodyYaw);
        float head = MathHelper.lerpAngleDegrees(dt, unit.prevHeadYaw, unit.headYaw);
        float look = MathHelper.clamp(MathHelper.wrapDegrees(body - head), -74, 74);
        float walk = MathHelper.sin(unit.limbAnimator.getPos(dt)*.72f) * Math.min(1,unit.limbAnimator.getSpeed(dt)*2);
        stack.push();
        try {
            stack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-body));
            var model = new Draw(stack, buffers.getBuffer(RenderLayer.getEntityCutoutNoCull(PAINT)), light, paint, accent);
            if(boss>=0) model.sentinel(boss,unit.age+dt); else if(kind==2||kind==3) model.craft(kind==2,unit.age+dt); else if (unit instanceof ArmyVehicleEntity) {
                float fold = animation.computeIfAbsent(unit, k -> new Fold()).sample(unit.emptyMagazine(), unit.age+dt);
                model.vehicle(walk, look, fold);
            } else {
                model.gear(kind,unit.age+dt);model.scout(walk, look, unit.getPitch(dt), unit.emptyMagazine(), unit.getHandSwingProgress(dt));
            }
        } finally {
            stack.pop();
        }
        if(kind>=0&&kind<9){
            int max=new int[]{1000,5000,2800,4500,850,550,2100,1150,1350}[kind];
            int fill=(int)Math.ceil(unit.getHealth()*10/max);
            String text=(tag.charAt(4)=='0'?"§c":"§b")+new String[]{"步兵","履带","云隼","巡艇","导弹兵","疾行斥候","重盾兵","机枪兵","破障兵"}[kind]+" "+"▮".repeat(Math.max(0,Math.min(10,fill)))+"§8"+"▮".repeat(Math.max(0,10-fill))+" §f"+(int)unit.getHealth();
            stack.push();stack.translate(0,kind==3?.84:.18,0);
            if(dispatcher.getSquaredDistanceToCamera(unit)<64*64)renderLabelIfPresent(unit,net.minecraft.text.Text.literal(text),stack,buffers,15728880);
            stack.pop();
            var w=unit.getWorld();long t=w.getTime();
            if(trails.getOrDefault(unit,-1L)!=t&&unit.getPos().squaredDistanceTo(new net.minecraft.util.math.Vec3d(unit.prevX,unit.prevY,unit.prevZ))>.00001){
                trails.put(unit,t);
                if(kind>0&&kind<=3&&t%2==0){
                    double dx=Math.sin(Math.toRadians(body)),dz=-Math.cos(Math.toRadians(body));
                    for(int a:new int[]{-1,1})w.addParticle(kind==3?net.minecraft.particle.ParticleTypes.SPLASH:kind==2?net.minecraft.particle.ParticleTypes.CLOUD:net.minecraft.particle.ParticleTypes.SMOKE,
                     unit.getX()+dx*(kind==1?1:2.9)+a*dz*.6,unit.getY()+(kind==3?.09:kind==2?1.1:.4),unit.getZ()+dz*(kind==1?1:2.9)-a*dx*.6,dx*.07,.025,dz*.07);
                }
            }
        }else if(boss<0) super.render(unit, yaw, dt, stack, buffers, light);
    }

    private final WeakHashMap<T,Long> trails=new WeakHashMap<>();
    private record Draw(MatrixStack s, VertexConsumer v, int light, int paint, int accent) {
        void box(int color, double x, double y, double z, double w, double h, double length) {
            if (Math.min(w,Math.min(h,length)) < .002) return;
            s.push();
            s.translate(x,y,z);
            s.scale((float)w,(float)h,(float)length);
            CUBE.renderCuboid(s.peek(),v, color==accent ? 15728880 : light,OverlayTexture.DEFAULT_UV,
                    ((color>>16)&255)/255f, ((color>>8)&255)/255f,(color&255)/255f,1);
            s.pop();
        }
        void gear(int kind,float t){
            switch(kind){
                case 4->{
                    box(GRAPHITE,-.36,1.52,.04,.3,.32,1.36);
                    box(STEEL,-.36,1.53,.66,.39,.39,.16);
                    box(accent,-.36,1.53,.77,.29,.29,.08);
                    box(RUBBER,-.36,1.51,-.64,.36,.36,.13);
                    box(TRIM,-.19,1.97,-.2,.33,.07,.22);
                }
                case 5->{
                    for(int a:new int[]{-1,1}){
                        box(accent,a*.32,1.23,-.3,.09,.13,.46);
                        box(GRAPHITE,a*.28,1.34,-.37,.08,.18,.6);
                    }
                    box(accent,0,1.89,.22,.43,.086,.1);
                }
                case 6->{
                    box(GRAPHITE,-.28,.99,.58,.92,1.49,.13);
                    for(int a:new int[]{-1,1})box(STEEL,-.28+a*.42,.99,.66,.09,1.53,.11);
                    box(accent,-.28,1.37,.68,.76,.08,.06);
                    box(accent,-.28,.83,.68,.12,.48,.06);
                }
                case 7->{box(STEEL,.24,1.29,.75,.26,.2,1.42);box(GRAPHITE,.28,1.06,.72,.36,.31,.37);
                    for(int i=0;i<5;i++)box(0xdfb040,.45,1.32-i*.09,.53,.12,.065,.09);}
                case 8->{box(0xffa33a,.28,1.4,.78,.28,.28,.57);box(STEEL,.28,1.4,1.12,.31,.3,.24);box(accent,0,1.8,.29,.32,.12,.09);}
            }
        }
        void sentinel(int kind,float t){
            double beat=Math.sin(t*.13);s.push();
            s.translate(0,kind==2?3:1.9,0);
            if(kind<2){
                box(GRAPHITE,0,0,0,2.27,2.27,2.27);
                for(int side:new int[]{-1,1}){
                    box(accent,0,0,side*1.14,1.8,.46,.11);
                    box(STEEL,0,side*1.13,0,2.42,.31,2.42);
                    box(accent,side*1.14,0,0,.11,.46,1.8);
                    for(int i=0;i<8;i++){
                        s.push();s.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(i*45+t*side*2.4f));
                        s.translate(1.97,.78*side+beat*.19,0);
                        s.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-side*28));
                        box(paint,0,0,0,.47,1.21,.59);box(accent,0,.56*side,0,.34,.24,.42);
                        s.pop();
                    }
                }
            }else{
                for(int j=0;j<7;j++){
                    box(paint,0,.15*Math.cos(t*.21+j*.4),2.1-j*.84,2.6-j*.16,1.98-j*.1,1);
                    box(accent,0,.89,2.1-j*.84,.5,.35,.43);
                }
                box(GRAPHITE,0,1.15,3.07,2.49,1.9,2.03);box(paint,0,.93,4.1,1.79,1.07,1.32);
                box(accent,0,.53,4.29,1.71,.13,1.07);
                for(int sign:new int[]{-1,1}){
                    box(accent,sign*1.01,1.48,4.08,.51,.29,.23);
                    for(int i=0;i<5;i++)box(TRIM,sign*(.88+.17*i),2.1+i*.3,2.61-i*.25,.45-i*.06,.55,.59);
                    for(int j:new int[]{-1,1}){
                        box(GRAPHITE,sign*1.1,-.96,1.6*j,.69,1.84,.78);
                        for(int k=0;k<3;k++)box(TRIM,sign*(.79+k*.27),-1.86,1.6*j+.31,.16,.3,.66);
                    }
                    s.push();s.translate(sign*.84,0,0);
                    s.multiply(RotationAxis.POSITIVE_Z.rotationDegrees((float)(sign*(18+beat*27))));
                    for(int i=0;i<12;i++){
                        double x=sign*(.36+i*.68);
                        box(0x314686,x,.34+i*.11,.27-i*.33,.74,.16,5.3-i*.38);
                        box(STEEL,x,.47+i*.11,2.9-i*.52,.76,.32,.4);
                        box(accent,x,.53+i*.11,2.98-i*.52,.68,.075,.36);
                        if(i%3==0)box(GRAPHITE,x,.43+i*.11,.3-i*.33,.18,.19,5.6-i*.38);
                    }
                    s.pop();
                }
                for(int j=0;j<12;j++){
                    double x=Math.sin(t*.106+j*.34)*j*.23;
                    box(paint,x,0,-3-j*.51,1.36-j*.098,1.29-j*.09,.74);box(accent,x,.6-j*.04,-3-j*.51,.2,.3,.4);
                }
            }
            s.pop();
        }
        void craft(boolean jet,float tick) {
            if(jet){
                box(GRAPHITE,0,1.1,0,1.02,.72,4.7);
                box(paint,0,1.45,.3,.89,.38,3.1);
                box(STEEL,0,1.19,2.48,.68,.48,.86);
                box(TRIM,0,1.25,3.06,.32,.28,.67);
                box(0x256485,0,1.75,1,.68,.43,1.48);
                for(int a:new int[]{-1,1}){
                    for(int i=0;i<6;i++)box(i==5?accent:paint,a*(.6+i*.36),1.05,.22-i*.24,.42,.15,2.55-i*.29);
                    box(GRAPHITE,a*.59,1.08,-1.67,.49,.55,1.85);
                    box(accent,a*.59,1.08,-2.72,.34,.34,.48+.2*Math.sin(tick*.6));
                    box(paint,a*.62,1.69,-2,.16,1.1,.66);
                    box(accent,a*.62,2.18,-2,.18,.1,.69);
                    box(STEEL,a*1.32,.84,-.4,.22,.21,1.66);
                }
            }else{
                box(RUBBER,0,.1,0,2.1,.67,5.8);box(paint,0,.55,0,2.35,.52,5.45);
                box(STEEL,0,.82,0,2.44,.1,5.59);
                box(paint,0,1.28,-.6,1.69,.89,2.3);
                box(0x246987,0,1.76,-.57,1.67,.37,2.01);
                box(STEEL,0,2,-.6,1.82,.13,2.23);
                box(GRAPHITE,0,2.6,-1,.13,1.25,.13);box(accent,0,3.24,-1,.3,.2,.31);
                box(GRAPHITE,0,1.07,1.71,.99,.53,.99);box(STEEL,0,1.39,2.32,.18,.17,1.74);
                for(int a:new int[]{-1,1}){
                    box(accent,a*1.18,.54,0,.04,.12,5.38);
                    for(int i=-2;i<=2;i++)box(TRIM,a*1.13,1,i,.06,.41,.05);
                    box(TRIM,a*1.13,1.22,0,.06,.06,4.8);
                }
            }
        }
        void scout(float walk, float look, float pitch, boolean empty, float swing) {
            for(int side=-1;side<=1;side+=2) {
                s.push();
                s.translate(.141*side,.78,0);
                s.multiply(RotationAxis.POSITIVE_X.rotation(.58f*side*walk));
                box(GRAPHITE,0,-.31,0,.236,.64,.25);
                box(paint,0,-.39,.123,.212,.205,.071);
                box(RUBBER,0,-.67,.037,.253,.22,.338);
                box(STEEL,0,-.617,.196,.23,.076,.047);
                s.pop();
            }
            box(GRAPHITE,0,1.066,0,.541,.71,.346);
            box(RUBBER,0,.819,0,.575,.12,.385);
            box(paint,0,1.22,.13,.56,.35,.178);
            box( accent,0,1.28,.225,.235,.045,.025);
            box(STEEL,0,1.12,-.221,.422,.47,.19);
            box(GRAPHITE,.172,1.426,-.226,.034,.31,.034);
            for(int i=-1;i<=1;i++) box(STEEL,.15*i,.966,.191,.13,.18,.109);
            s.push();
            s.translate(0,1.635,0);
            s.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(look));
            s.multiply(RotationAxis.POSITIVE_X.rotationDegrees(MathHelper.clamp(pitch,-42,42)));
            box(GRAPHITE,0,-.026,0,.428,.415,.424);
            box(paint,0,.128,0,.513,.2,.52);
            box(STEEL,0,.224,0,.389,.057,.388);
            box(RUBBER,0,.009,.22,.488,.161,.09);
            box(accent,0,.013,.27,.385,.066,.024);
            box(STEEL,0,-.145,.21,.225,.114,.082);
            for(int i=-1;i<=1;i++) box(RUBBER,i*.05,-.145,.255,.022,.063,.022);
            s.pop();
            for(int side=-1;side<=1;side+=2) {
                s.push();
                s.translate(.343*side,1.31,0);
                s.multiply(RotationAxis.POSITIVE_X.rotation((empty ? -.32f : -.94f)
                        -MathHelper.sin(swing*(float)Math.PI)*1.2f));
                box(GRAPHITE,0,-.257,0,.205,.497,.218);
                box(paint,0,-.054,0,.256,.255,.282);
                box(accent,.123*side,-.068,0,.021,.046,.201);
                box(RUBBER,0,-.527,0,.207,.19,.22);
                s.pop();
            }
            if(!empty) {
                box(GRAPHITE,-.184,1.084,.459,.176,.165,.58);
                box(STEEL,-.184,1.083,.791,.123,.11,.185);
                box(accent,-.184,1.083,.879,.125,.111,.039);
                box(RUBBER,-.184,1.193,.394,.102,.084,.167);
            }
        }
        void vehicle(float walk, float look, float fold) {
            for(int side=-1;side<=1;side+=2) {
                s.push();
                s.translate((.546-.205*fold)*side, .272+.732*fold,0);
                s.multiply(RotationAxis.POSITIVE_X.rotation(.47f*side*walk*fold));
                box(RUBBER,0,0,0,.323,.5,1.789-1.41*fold);
                for(int i=-3;i<=3;i++) {
                    double z=i*(.241-.203*fold);
                    box(STEEL,.162*side,0,z,.04,.321,.174-.146*fold);
                    box(GRAPHITE,.184*side,0,z,.017,.176,.106-.085*fold);
                }
                if (fold>.01) {
                    box(STEEL,0,-.463*fold,0,.303,.74*fold,.326);
                    box(paint,0,-.453*fold,.174,.326,.33*fold,.118);
                    box(GRAPHITE,0,-.86*fold,.079,.405,.263*fold,.535);
                }
                s.pop();
            }
            s.push();
            s.translate(0, .92*fold,0);
            box(GRAPHITE,0,.404,0,.919,.435,1.723-.88*fold);
            box(paint,0,.617,0,1.365,.268,1.642-.92*fold);
            box(STEEL,0,.771,-.153,1.053,.106,1.09-.46*fold);
            for(int side=-1;side<=1;side+=2) {
                box(RUBBER,.49*side,.617,.837-.46*fold,.251,.147,.089);
                box(accent,.49*side,.623,.883-.46*fold,.187,.071,.029);
                box(GRAPHITE,.656*side,.614,0,.099,.187,.904-.48*fold);
                if(fold>.01) {
                    box(paint,.744*side,.845,0,.352*fold,.406,.53);
                    box(STEEL,.769*side,.501,.011,.231*fold,.521,.255);
                    box(GRAPHITE,.769*side,.265,.11,.314*fold,.35,.344);
                    box(accent,.769*side,.315,.292,.221*fold,.068,.034);
                }
            }
            s.translate(0,.831+.167*fold,.023);
            s.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(look));
            box(RUBBER,0,.057,0,.82,.168,.728);
            box(paint,0,.25,0,.976-.252*fold,.326+.197*fold,.923-.252*fold);
            box(STEEL,0,.445+.109*fold,-.057,.688,.105,.601);
            box(GRAPHITE,0,.53+.18*fold,.078,.461,.156,.333);
            box(accent,0,.542+.18*fold,.253,.356,.072,.032);
            if(fold<.995) {
                s.translate(0,.237,.327);
                s.scale(1,1,1-fold);
                box(GRAPHITE,0,0,.363,.237,.231,.834);
                box(STEEL,0,0,.903,.154,.14,.512);
                box(RUBBER,0,0,1.194,.216,.212,.235);
                box(accent,0,0,1.134,.224,.219,.043);
            }
            s.pop();
        }
    }
}
