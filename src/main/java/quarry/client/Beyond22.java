package quarry.client;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import java.util.*;
import static java.lang.Math.*;

final class Beyond22 {
    static final String[][] MODULES={
        {"Visuals","wetprint","Wet Footsteps","Мокрые следы после выхода из воды"},
        {"Visuals","cascadefog","Waterfall Mist","Водяная пыль у подножия водопадов"},
        {"Visuals","glowgarden","Fireflies Garden","Светлячки у цветов и воды ночью"},
        {"Visuals","riverprism","Underwater Caustics","Блики на дне под водой"},
        {"Visuals","leafrest","Wind Leaves","Листья оседают под кронами"},
        {"Visuals","dawnveil","Morning Fog","Рассветная дымка в низинах"},
        {"Visuals","wearcrack","Armor Damage","Трещины на доспехах игроков и иконках HUD"},
        {"Visuals","shieldfall","Shield Fracture","Осколки при перезарядке щита"},
        {"Visuals","critbend","Critical Distortion","Линза на месте крита"},
        {"Visuals","goldform","Totem Resurrection","Золотой силуэт при срабатывании тотема"},
        {"Visuals","arrowwake","Arrow Wind","Вихри в кильватере стрел"},
        {"Visuals","pearlbend","Pearl Distortion","Преломление у летящей жемчужины"},
        {"Visuals","bowheat","Bow Tension","Жар по контуру натянутого лука"},
        {"Visuals","stonehit","Impact Surface","Сколы на поверхности от попадания стрел"},
        {"Interface","lookdiff","Settings Comparison","Зажми Alt в меню для сравнения стилей с исходными"},
        {"Interface","livewall","Dynamic Wallpaper","Световые волны следуют за мышью на главном экране"},
        {"Visuals","portalnight","Mirror Dimension","Ночное отражение в ближайшем портале"},
        {"Visuals","floraecho","Dream Forest","Биолюминесценция растений при приближении ночью"},
        {"Helper","orbitreview","Cinematic Replay","3D реконструкция последних 12 секунд · .orbitreview"}
    };
    static boolean alt(){
        long h=MinecraftClient.getInstance().getWindow().getHandle();
        return org.lwjgl.glfw.GLFW.glfwGetKey(h,342)==1||org.lwjgl.glfw.GLFW.glfwGetKey(h,346)==1;
    }
    static void wall(DrawContext g,int w,int h,int mx,int my,double time){
        if(!Config.get("livewall"))return;
        if(Config.setting("menustyle","motion")==3){time=0;mx=w/2;my=h/2;}
        for(int i=0;i<w;i+=2){
            double u=(double)i/w,dx=(i-mx)/(double)w;
            double f=.5+.5*sin(12*u+.51*time+sin(5*u-time*.33));
            int y=(int)(h*(.35+.18*f)+(my-h*.5)*.38*exp(-10*dx*dx));
            int c=Ui.lerp(0xff88efff,0xffff92de,(float)f)&0xffffff;
            g.fillGradient(i,0,i+2,y,c,(int)(35+32*f)<<24|c);
            g.fillGradient(i,y,i+2,y+h/4,(int)(35+32*f)<<24|c,c);
        }
        for(int i=0;i<86;i++){
            double x=Gfx.rnd(i,22)*w,y=Gfx.rnd(i,7)*h-time*(3+6*Gfx.rnd(i,6));
            y-=h*floor(y/h);
            double d=hypot(mx-x,my-y),a=exp(-d/90);
            int u=(int)(x+(x-mx)*a*.5),v=(int)(y+(y-my)*a*.5);
            Ui.rrect(g,u-2,v-2,5,5,2,((int)(14+53*a)<<24)|0x9fdfff);
            g.fill(u,v,u+1,v+1,((int)(127+90*sin(time+i))<<24)|0xffffff);
        }
    }
}
