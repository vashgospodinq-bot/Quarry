package quarry.client;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import static java.lang.Math.*;

final class Recall extends Screen {
    private static final String[] presets={"minimal","premium","pvp","streamer","undo"};
    private final Screen parent;
    private final boolean history;
    private int offset,visible,x,y,count,selected=-1;
    private String status="";
    Recall(Screen parent,boolean history){super(Text.literal(history?"Config History":"HUD Presets"));this.parent=parent;this.history=history;}
    @Override public void close(){client.setScreen(parent);}
    @Override public boolean shouldPause(){return false;}
    @Override public void render(DrawContext g,int mx,int my,float delta){
        count=history?ConfigHistory.size():presets.length;
        visible=max(1,min(10,(height-84)/23));x=width/2-140;y=height/2-(visible*23+66)/2;
        offset=clamp(offset,0,max(0,count-visible));
        g.fill(0,0,width,height,0xbb090a13);
        Ui.rrect(g,x,y,280,visible*23+66,12,0xff181a2c);
        Ui.draw(g,textRenderer,getTitle().getString(),x+14,y+13,-1,false);
        if(count==0)Ui.draw(g,textRenderer,"История пока пуста",x+14,y+41,0xffb2bcde,false);
        for(int j=0;j<visible&&offset+j<count;j++){
            int i=j+offset,v=y+32+j*23;
            String label;
            if(history){
                var diff=Profiles.diff(ConfigHistory.get(i+1));
                label=(i+1)+"   "+(diff.isEmpty()?"Образ или палитра":diff.getFirst())+(diff.size()>1?"   +"+(diff.size()-1):"");
            }else label=presets[i];
            Ui.rrect(g,x+10,v,260,20,5,i==selected?Config.uiAccent():0xff2a2d44);
            Ui.draw(g,textRenderer,Ui.trim(textRenderer,label,242),x+18,v+6,-1,false);
        }
        Ui.draw(g,textRenderer,status.isEmpty()?"Esc  ·  Назад":status,x+14,y+visible*23+43,0xffc9c6ef,false);
    }
    @Override public boolean mouseScrolled(double x,double y,double dx,double dy){offset-=signum(dy);return true;}
    @Override public boolean mouseClicked(Click click,boolean twice){
        if(click.button()!=0||click.x()<x+10||click.x()>x+270||click.y()<y+32||click.y()>=y+32+visible*23)return false;
        int i=offset+(int)(click.y()-y-32)/23;
        if(i<0||i>=count)return false;
        if(selected!=i){selected=i;status="Нажми ещё раз, чтобы применить";return true;}
        try{
            if(history)BetaSystem.replace(ConfigHistory.get(i+1));else Config.preset(presets[i]);
            close();
        }catch(java.io.IOException ex){status="Не удалось записать конфиг";}
        return true;
    }
}
