package quarry.client;

import java.nio.ByteBuffer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.*;
import net.minecraft.network.packet.s2c.play.EntityStatusS2CPacket;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.RotationAxis;
import org.lwjgl.glfw.GLFW;
import static java.lang.Math.*;
import static quarry.client.Gfx.*;

public final class Armory {
    private static Object player;
    private static Item held;
    private static long swap,shield,totem;
    private static float yaw,pitch,swayX,swayY,inspect;
    static void tick(MinecraftClient mc){
        var p=mc.player;
        if(p!=player){
            player=p;shield=totem=swap=0;inspect=swayX=swayY=0;held=null;
            if(p!=null){yaw=p.getYaw();pitch=p.getPitch();}
        }
        if(p==null)return;
        if(held!=p.getMainHandStack().getItem()){held=p.getMainHandStack().getItem();swap=System.nanoTime();}
        swayX+=.27F*(clamp((float)IEEEremainder(p.getYaw()-yaw,360),-16F,16F)-swayX);
        swayY+=.27F*(clamp(p.getPitch()-pitch,-16F,16F)-swayY);
        yaw=p.getYaw();pitch=p.getPitch();
        boolean key=(Config.get("inspectitem")||Config.get("itemstage"))&&mc.currentScreen==null&&mc.isWindowFocused()&&!p.isUsingItem()&&
            GLFW.glfwGetKey(mc.getWindow().getHandle(),GLFW.GLFW_KEY_I)==GLFW.GLFW_PRESS;
        inspect+=.32F*((key?1:0)-inspect);
    }
    public static void motion(AbstractClientPlayerEntity p,Hand hand,MatrixStack m,ItemStack stack,float pt,float swing){
        boolean main=hand==Hand.MAIN_HAND;
        if(stack.isOf(Items.BOW))m.translate((float)PulseGear.vibration(),0F,0F);
        float side=(main==(p.getMainArm()==Arm.RIGHT))?1:-1;
        if(Config.get("gripphysics")){
            float bob=(float)(min(.044,p.getVelocity().horizontalLengthSquared()*.83)*sin((p.age+pt)*.72));
            m.translate(-swayX*.005F,bob+swayY*.003F,0);
        }
        boolean eating=p.isUsingItem()&&hand==p.getActiveHand()&&stack.contains(net.minecraft.component.DataComponentTypes.FOOD)&&Config.get("foodmotion");
        if(!eating&&(!main||stack.isEmpty()||inspect<.002F&&(!Config.get("swingedit")||swing<=0)))return;
        float wave=(float)sin(PI*swing);
        m.translate(.56F*side,-.52F,-.72F);
        if(main&&inspect>.002F){
            m.translate(-.27F*inspect*side,.19F*inspect,.06F*inspect);
            m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side*inspect*(float)(Config.get("itemstage")?87*sin((p.age+pt)*.115):-63+12*sin((p.age+pt)*.14))));
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-34*side*inspect));
        }
        if(main&&swing>0&&Config.get("swingedit")){
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side*wave*Config.setting("swingedit","roll")));
            m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side*wave*Config.setting("swingedit","yaw")));
            m.translate(0,0,-.01F*wave*Config.setting("swingedit","reach"));
        }
        if(eating){
            float bite=(float)sin((p.getItemUseTime()+pt)*1.36);
            m.translate(-side*.036F,.074F*bite,-.04F);
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side*(10+8*bite)));
        }
        m.translate(-.56F*side,.52F,.72F);
    }
    static boolean dissolving(){return Config.get("dissolve")&&age(swap)<.73;}
    static int flags(boolean visible){
        var mc=MinecraftClient.getInstance();
        if(mc.player==null)return 0;
        var stack=mc.player.getMainHandStack();
        int bits=0;
        if(stack.isIn(ItemTags.SWORDS)){
            if(Config.get("bladeaura"))bits|=1;
            if(Config.get("arcsword"))bits|=4;
        }
        if(stack.isEmpty()&&Config.get("glovepulse"))bits|=2;
        if(Config.get("gearfx")&&mc.player.isUsingItem()&&mc.player.getActiveItem().isOf(Items.POTION))bits|=64;
        if(visible&&Config.get("mercury"))bits|=8;
        if(visible&&dissolving())bits|=16;
        if(Config.get("handjewels")&&Outfit.local().wrist()>0)bits|=32;
        return bits;
    }
    static void write(ByteBuffer buf,int bits){
        var o=Outfit.local();int k=o.wrist();
        int c=o.color(7,Yule.DYE[max(0,k-1)]);
        var p=MinecraftClient.getInstance().player;
        if((bits&64)!=0&&p!=null){
            var potion=p.getActiveItem().get(net.minecraft.component.DataComponentTypes.POTION_CONTENTS);
            if(potion!=null)c=potion.getColor();
        }
        buf.putFloat(bits).putFloat((System.nanoTime()%1000000000000L)*1e-9F).putFloat((float)max(0,1-age(swap)/.73)).putFloat((bits&64)!=0&&p!=null?min(1f,p.getItemUseTime()/32f):0);
        buf.putFloat((c>>16&255)/255F).putFloat((c>>8&255)/255F).putFloat((c&255)/255F).putFloat(k);
    }
    private static double age(long at){return at==0?99:(System.nanoTime()-at)*1e-9;}
    public static void status(EntityStatusS2CPacket packet){
        var mc=MinecraftClient.getInstance();
        if(mc.world==null||mc.player==null||packet.getEntity(mc.world)!=mc.player)return;
        if(packet.getStatus()==29){MotionPack.shield();PulseGear.block();}
        if(packet.getStatus()==29||packet.getStatus()==30)NovaPhysics.burst(Living22.at(mc.player).add(0,1.35,0).add(mc.player.getRotationVec(1)),false);
        if(packet.getStatus()>=49&&packet.getStatus()<=52)NovaPhysics.burst(Living22.at(mc.player).add(0,1.73-(packet.getStatus()-49)*.48,0),true);
        if(packet.getStatus()==29||packet.getStatus()==30)shield=System.nanoTime();
        if(packet.getStatus()==30 && Config.get("shieldglass"))BeyondFx.burst(mc.player,5);
        if(packet.getStatus()==35 && Config.get("totemwings"))BeyondFx.burst(mc.player,6);
        if(packet.getStatus()==35){totem=System.nanoTime();FieldLife.sanctuary();Ledger.event(2);}
    }
    static void trail(MinecraftClient mc,double x,double y,double z,float pt,boolean third){
        NovaPhysics.chain(mc,third);
        if(!Config.get("trailv2")&&!(Supernova.f(2,"trail")>0&&mc.player.getMainHandStack().isIn(net.minecraft.registry.tag.ItemTags.SWORDS)))return;
        var p=mc.player;float swing=p.getHandSwingProgress(pt);
        if(swing<=0||p.getMainHandStack().isEmpty())return;
        double side=p.getMainArm()==Arm.RIGHT?1:-1,yaw=toRadians(p.getYaw(pt));
        for(int j=0;j<2;j++){
            double X=0,Y=0,Z=0;
            int n=Config.budget(26);
            for(int i=0;i<=n;i++){
                double f=(double)i/n,u=max(0,swing-.49*f),a=.19+u*2.75,r=side*cos(a)*(.68+j*.064),h=sin(a)*.46-.22-j*.046;
                double xx=fx*1.17+rx*r+ux*h,yy=fy*1.17+uy*h,zz=fz*1.17+rz*r+uz*h;
                if(third){
                    double b=yaw+PI/2+side*(a-1.56);
                    xx=x+cos(b)*(1.29+.09*j);yy=y+1.54-u*.68+j*.08;zz=z+sin(b)*(1.29+.09*j);
                }
                float alpha=(float)((1-f)*sin(PI*swing))*(Config.get("trailv2")?1:Supernova.f(2,"trail"));
                if(i>0){
                    int ink=Ui.lerp(Config.accent(),Config.accent2(),(float)f);
                    line(X,Y,Z,xx,yy,zz,.071,.052,ink,alpha,.74F*alpha);
                    line(X,Y,Z,xx,yy,zz,.014,.008,0xfffaff,alpha,alpha);
                }
                X=xx;Y=yy;Z=zz;
            }
        }
    }
    static void hud(DrawContext g,MinecraftClient mc,int w,int h){
        var p=mc.player;
        if(p==null||!mc.options.getPerspective().isFirstPerson())return;
        int x=w/2,y=h/2;
        if(Config.get("killblade")&&p.getMainHandStack().isIn(ItemTags.SWORDS)){
            int left=p.getMainArm()==Arm.RIGHT?w*3/4:w/4-46;
            LiquidUI.panel(g,left,h*3/4,52,17,6,0xca101126);
            Ui.draw(g,mc.textRenderer,"K  /  "+Report.kills,left+7,h*3/4+5,Config.uiAccent(),false);
        }
        if(Config.get("bowfocus")&&p.isUsingItem()&&p.getActiveItem().isOf(Items.BOW)){
            float f=min(1,p.getItemUseTime()/20F);
            Ui.rrect(g,x-26,y+23,52,5,2,0xb3050617);
            Ui.themeBand(g,x-25,y+24,round(50*f),3,1,Config.theme(),1);
            if(f>=1)Ui.ring(g,x-28,y+21,56,9,4,0xff96ffcb);
        }
        if(Config.get("shieldburst")&&age(shield)<.6){
            double f=age(shield)/.6;
            int r=18+(int)(42*sqrt(f));
            Ui.ring(g,x-r,y-r,2*r,2*r,r,(int)(210*(1-f))<<24|0x8beaff);
        }
        if(Config.get("eclipsetotem")&&age(totem)<1.7){
            double f=age(totem)/1.7;
            int a=(int)(sin(PI*f)*195),r=(int)(min(w,h)*(.08+.14*f));
            g.fillGradient(0,0,w,h,(a/2<<24)|0x0d0032,(a/4<<24)|0x912059);
            for(int i=6;i>=1;i--){
                int d=r+i*2;
                Ui.ring(g,x-d,y-d,d*2,d*2,d,(a/i<<24)|0xffc676);
            }
            Ui.rrect(g,x-r,y-r,r*2,r*2,r,(a<<24)|0x150d2b);
        }
        if(Config.get("totemedit")&&age(totem)<1.6){
            double f=age(totem)/1.6;
            for(int i=0;i<24;i++){
                double a=i*TAU/24+f*Config.setting("totemedit","spin")*.14;
                double r=12+sin(f*PI)*Config.setting("totemedit","size")*(i%2==0?1:.73);
                int col=(int)(245*sin(PI*f))<<24|(Gfx.color("totemedit",i/24.)&0xffffff);
                Ui.rrect(g,x+(int)(cos(a)*r)-2,y+(int)(sin(a)*r)-2,4,4,2,col);
            }
        }
    }
}
