package quarry.client;

import java.util.*;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.*;
import net.minecraft.text.Text;

/** Native Minecraft implementation of the System sidebar, search and module grid. */
final class EclipseScreen extends Screen {
    private int offset;
    private final Map<String,Smooth> switches=new HashMap<>();
    private String query="";
    private final List<String[]> rows=new ArrayList<>();
    private int x,y,w,h,cols,visible;
    private static final int SIDE=90;
    private final Screen parent;
    EclipseScreen(Screen parent){super(Text.literal("Quarry · Eclipse"));this.parent=parent;filter();}
    @Override public void close(){client.setScreen(parent);}
    @Override public boolean shouldPause(){return false;}
    private void filter(){
        rows.clear();
        for(int i=0;i<EclipseIndex.all.length;i++){
            String[] entry=EclipseIndex.all[i];
            String title=entry[0],hint=EclipseIndex.hint(i);
            if((title+" "+hint+" "+entry[1]).toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT)))
                rows.add(new String[]{Integer.toString(i),entry[1],title,hint});
        }
    }
    private void limit(){if(cols==0)return;offset=Math.clamp(offset,0,Math.max(0,(rows.size()+cols-1)/cols-visible));}
    @Override public void render(DrawContext g,int mx,int my,float delta){
        w=Math.min(680,width-16);h=Math.min(404,height-16);x=(width-w)/2;y=(height-h)/2;
        cols=Math.clamp((w-SIDE)/172,1,3);visible=Math.max(1,(h-52)/45);limit();
        int cw=(w-SIDE-12)/cols;
        g.fill(0,0,width,height,0x99040712);
        Ui.rrect(g,x,y,w,h,13,0xfa10111a);
        Ui.rrect(g,x+4,y+4,SIDE-6,h-8,10,0xff191a26);
        Ui.text(g,textRenderer,"ECLIPSE",x+14,y+15,-1,1.2F,true,false);
        Ui.draw(g,textRenderer,"41  /  Quarry",x+13,y+40,Config.uiAccent(),false);
        Ui.draw(g,textRenderer,"‹ Назад",x+13,y+65,-1,false);
        Ui.rrect(g,x+SIDE+6,y+8,w-SIDE-45,23,6,0xff222532);
        Ui.draw(g,textRenderer,Ui.trim(textRenderer,query.isBlank()?"Поиск   /   "+rows.size():query+"▏",w-SIDE-66),x+SIDE+13,y+15,-1,false);
        Ui.draw(g,textRenderer,"×",x+w-23,y+15,-1,false);
        for(int n=0;n<cols*visible && n+offset*cols<rows.size();n++){
            var f=rows.get(n+offset*cols);
            boolean on=EclipseIndex.active(Integer.parseInt(f[0]));
            int bx=x+SIDE+6+n%cols*cw,by=y+38+n/cols*45;
            boolean hover=mx>=bx&&mx<bx+cw-5&&my>=by&&my<by+40;
            Ui.rrect(g,bx,by,cw-5,40,8,hover?0xff313344:on?0xff29263e:0xff1a1d29);
            if(on)Ui.ring(g,bx,by,cw-5,40,8,0x85000000|(Config.uiAccent()&0xffffff));
            Ui.draw(g,textRenderer,Ui.trim(textRenderer,f[2],cw-44),bx+8,by+7,-1,false);
            Ui.draw(g,textRenderer,Ui.trim(textRenderer,f[3],cw-20),bx+8,by+23,0xffa8afc9,false);
            if(f[1].startsWith("@")){Ui.draw(g,textRenderer,"›",bx+cw-22,by+7,Config.uiAccent(),false);continue;}
            float reveal=switches.computeIfAbsent(f[1]+"/"+f[2],key->new Smooth()).to(on?1:0,18);
            Ui.rrect(g,bx+cw-30,by+6,18,10,5,Ui.lerp(0xff44485d,Config.uiAccent(),reveal));
            Ui.rrect(g,bx+cw-29+Math.round(reveal*8),by+7,8,8,4,-1);
        }
        int total=(rows.size()+cols-1)/cols;
        if(total>visible){
            int length=visible*45-5,thumb=Math.max(12,length*visible/total);
            Ui.rrect(g,x+w-6,y+38,2,length,1,0x22ffffff);
            Ui.rrect(g,x+w-6,y+38+(length-thumb)*offset/(total-visible),2,thumb,1,Config.uiAccent());
        }
        if(rows.isEmpty())Ui.draw(g,textRenderer,"Нет совпадений",x+SIDE+12,y+48,0xffc8c8dc,false);
        Ui.text(g,textRenderer,"ЛКМ · выбрать     ПКМ · настройки",x+SIDE+8,y+h-12,0xffacb1c9,.85F,false,false);
    }
    @Override public boolean mouseClicked(Click c,boolean twice){
        int u=(int)c.x()-x,v=(int)c.y()-y;
        if(u<0||u>=w||v<0||v>=h)return false;
        if(u>w-34&&v<32){close();return true;}
        if(v<38)return true;
        if(u<SIDE){if(v>=56&&v<84)close();return true;}
        int cw=(w-SIDE-12)/cols;
        if(u<SIDE+6||u>=SIDE+6+cw*cols||v>=38+visible*45)return true;
        int pos=(offset+(v-38)/45)*cols+(u-SIDE-6)/cw;
        if(pos<rows.size()){
            var f=rows.get(pos);
            EclipseIndex.open(Integer.parseInt(f[0]),c.button()==1,this);filter();
        }
        return true;
    }
    @Override public boolean mouseScrolled(double x,double y,double dx,double dy){offset-=Math.signum(dy);limit();return true;}
    @Override public boolean charTyped(CharInput in){
        if(query.length()<40&&!Character.isISOControl(in.codepoint()) ){
            query+=Character.toString(in.codepoint());offset=0;filter();
        }
        return true;
    }
    private static boolean shift(net.minecraft.client.MinecraftClient mc){
        return org.lwjgl.glfw.GLFW.glfwGetKey(mc.getWindow().getHandle(),344)==1;
    }
    @Override public boolean keyPressed(KeyInput in){
        if(in.key()==259&&!query.isEmpty()){query=query.substring(0,query.offsetByCodePoints(query.length(),-1));offset=0;filter();return true;}
        return super.keyPressed(in);
    }
}
