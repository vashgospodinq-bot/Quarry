package quarry.client;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.metadata.ModMetadata;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import java.util.*;

final class ModIndex extends Screen {
    private final Screen parent;
    private final List<ModMetadata> all=FabricLoader.getInstance().getAllMods().stream().map(m->m.getMetadata())
        .sorted(Comparator.comparing(ModMetadata::getName,String.CASE_INSENSITIVE_ORDER)).toList();
    private List<ModMetadata> rows=all;
    private TextFieldWidget search;
    private int offset,x,y,w,count;
    ModIndex(Screen p){super(Text.literal("Моды"));parent=p;}
    @Override protected void init(){
        String old=search==null?"":search.getText();
        count=Math.max(1,Math.min(10,(height-105)/28));w=Math.min(width-36,378);
        x=(width-w)/2;y=(height-count*28-74)/2;
        search=new TextFieldWidget(textRenderer,x,y+26,w,20,Text.literal("Поиск"));
        search.setPlaceholder(Text.literal("Поиск по названию или id"));
        search.setChangedListener(q->{
            String key=q.strip().toLowerCase(Locale.ROOT);
            rows=all.stream().filter(m->(m.getName()+" "+m.getId()).toLowerCase(Locale.ROOT).contains(key)).toList();offset=0;
        });
        search.setText(old);addDrawableChild(search);setInitialFocus(search);
    }
    @Override public void renderBackground(DrawContext g,int mx,int my,float delta){}
    @Override public void render(DrawContext g,int mx,int my,float delta){
        Wallpaper.draw(g,width,height);
        Ui.rrect(g,x-10,y-5,w+20,83+28*count,14,0xf50c0e19);
        Ui.draw(g,textRenderer,"Моды  /  "+rows.size(),x,y+6,-1,true);
        Ui.draw(g,textRenderer,"×",x+w-14,y+6,-1,true);
        for(int i=0;i<count&&offset+i<rows.size();i++){
            var mod=rows.get(offset+i);int top=y+51+i*28;
            Ui.rrect(g,x,top,w,25,6,my>=top&&my<top+25?0x32c5adff:0x15ffffff);
            Ui.draw(g,textRenderer,Ui.trim(textRenderer,mod.getName(),w-109),x+6,top+3,-1,false);
            Ui.draw(g,textRenderer,Ui.trim(textRenderer,mod.getId(),w-18),x+6,top+14,0xffa8afc8,false);
            Ui.draw(g,textRenderer,Ui.trim(textRenderer,mod.getVersion().getFriendlyString(),89),x+w-96,top+4,0xffcebaff,false);
        }
        Ui.draw(g,textRenderer,rows.isEmpty()?"Ничего не найдено":(offset+1)+" – "+Math.min(rows.size(),offset+count)+"   /   "+rows.size(),x,y+55+count*28,0xffa9aec8,false);
        super.render(g,mx,my,delta);
    }
    @Override public boolean mouseClicked(Click c,boolean twice){
        if(c.button()==0&&c.x()>=x+w-22&&c.x()<x+w+5&&c.y()>=y&&c.y()<y+23){close();return true;}
        return super.mouseClicked(c,twice);
    }
    @Override public boolean mouseScrolled(double a,double b,double dx,double dy){
        offset=Math.clamp(offset-(int)Math.signum(dy)*2,0,Math.max(0,rows.size()-count));return true;
    }
    @Override public void close(){client.setScreen(parent);}
}
