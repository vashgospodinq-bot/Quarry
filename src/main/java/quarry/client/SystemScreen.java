package quarry.client;

import java.util.*;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.*;
import net.minecraft.text.Text;

/** Native Minecraft implementation of the System sidebar, search and module grid. */
final class SystemScreen extends Screen {
    private static final String[] tabs={"All","Visual","Render","Combat","Movement","Player","Client","Enabled","Eclipse"};
    private int tab,offset;
    private final Map<String,Smooth> switches=new HashMap<>();
    private String query="";
    private final List<String[]> rows=new ArrayList<>();
    private int x,y,w,h,cols,visible;
    private static final int SIDE=90;
    SystemScreen(){super(Text.literal("System · Quarry"));filter();}
    private Screen parent;
    SystemScreen(Screen parent){this();this.parent=parent;tab=8;offset=0;filter();}
    @Override public void close(){client.setScreen(parent);}
    @Override public boolean shouldPause(){return false;}
    private static int group(String[] f){
        String id=f[1];
        if(id.matches(".*(pvp|combat|hit|attack|kill|target|weapon|combo|dps|totem).*"))return 3;
        if(id.matches(".*(sprint|jump|walk|step|elytra|speed|fly|trail|move).*"))return 4;
        if(f[0].equals("Interface"))return 6;
        if(f[0].equals("Helper"))return 5;
        if(id.matches(".*(sky|rain|fog|shadow|shader|water|liquid|glow|sun|world|light|cloud).*"))return 2;
        return 1;
    }
    private void filter(){
        rows.clear();
        if(tab==8){
            for(int i=0;i<EclipseIndex.all.length;i++){
                String[] entry=EclipseIndex.all[i];
                String title=entry[0],hint=EclipseIndex.hint(i);
                if((title+" "+hint+" "+entry[1]).toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT)))
                    rows.add(new String[]{Integer.toString(i),entry[1],title,hint});
            }
            return;
        }
        for(var f:Config.FEATURES){
            if(tab!=0 && !(tab==7?Config.get(f[1]):tab==group(f)))continue;
            if((f[1]+" "+f[2]+" "+f[3]).toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT)))rows.add(f);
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
        Ui.text(g,textRenderer,"SYSTEM",x+14,y+15,-1,1.2F,true,false);
        for(int i=0;i<tabs.length;i++){
            int by=y+38+i*20;
            if(i==tab)Ui.themeBand(g,x+9,by,SIDE-20,18,6,Config.theme(),.72F);
            Ui.draw(g,textRenderer,tabs[i],x+16,by+5,i==tab?-1:0xffadb1c6,false);
        }
        Ui.rrect(g,x+SIDE+6,y+8,w-SIDE-45,23,6,0xff222532);
        Ui.draw(g,textRenderer,Ui.trim(textRenderer,query.isBlank()?"Поиск   /   "+rows.size():query+"▏",w-SIDE-66),x+SIDE+13,y+15,-1,false);
        Ui.draw(g,textRenderer,"×",x+w-23,y+15,-1,false);
        for(int n=0;n<cols*visible && n+offset*cols<rows.size();n++){
            var f=rows.get(n+offset*cols);
            boolean on=tab==8?EclipseIndex.active(Integer.parseInt(f[0])):Config.get(f[1]);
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
        if(u<SIDE){
            int next=(v-38)/20;
            if(next<tabs.length){tab=next;offset=0;filter();}
            return true;
        }
        int cw=(w-SIDE-12)/cols;
        if(u<SIDE+6||u>=SIDE+6+cw*cols||v>=38+visible*45)return true;
        int pos=(offset+(v-38)/45)*cols+(u-SIDE-6)/cw;
        if(pos<rows.size()){
            var f=rows.get(pos);
            if(tab==8){EclipseIndex.open(Integer.parseInt(f[0]),c.button()==1,this);filter();return true;}
            if(c.button()==1)client.setScreen(MenuScreen.edit(f[1]));
            else if(c.button()==0){Config.toggle(f[1]);MenuAudio.play("tap");filter();}
        }
        return true;
    }
    @Override public boolean mouseScrolled(double x,double y,double dx,double dy){offset-=Math.signum(dy);limit();return true;}
    @Override public boolean charTyped(CharInput in){
        if(query.length()<40&&!Character.isISOControl(in.codepoint()) && !shift(client)){
            query+=Character.toString(in.codepoint());offset=0;filter();
        }
        return true;
    }
    static boolean shift(net.minecraft.client.MinecraftClient mc){
        return org.lwjgl.glfw.GLFW.glfwGetKey(mc.getWindow().getHandle(),344)==1;
    }
    @Override public boolean keyPressed(KeyInput in){
        if(in.key()==259&&!query.isEmpty()){query=query.substring(0,query.offsetByCodePoints(query.length(),-1));offset=0;filter();return true;}
        return super.keyPressed(in);
    }
}
