package quarry.client;

import java.util.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.*;
import net.minecraft.text.Text;
import static quarry.client.SystemCore.*;
import quarry.client.SystemCore.Module;

final class SystemScreen extends Screen {
    private static final String[] tabs={"All","Combat","Movement","Player","Render","Visual","Particles","Client","Extras","Enabled","Favourites","Source","Friends","Configs"};
    private static int tab,scroll;
    private static final int SIDE=92;
    private static final int[] inks={0xff69dec9,0xff72b7ff,0xffbc98ff,0xffff957f,0xffe4c26e};
    private int gap;
    private String hint="";
    private final List<Module> rows=new ArrayList<>();

    private int confirm=-1;
    private String status="";
    private List<String> names(){return friends.stream().filter(s->s.toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT))).toList();}
    private String query="";
    private Module current;
    private Option listening;
    private boolean bind;
    private int x,y,w,h,cw,cols,visible,optionOffset;
    SystemScreen(){super(Text.literal("System"));filter();}
    static boolean shift(MinecraftClient mc){return org.lwjgl.glfw.GLFW.glfwGetKey(mc.getWindow().getHandle(),344)==1;}
    @Override public boolean shouldPause(){return false;}
    private void filter(){
        rows.clear();if(tab>=12)return;
        for(var m:all.values()){
            if(tab==11?m.live():!m.live())continue;
            if(tab==9&&!m.enabled || tab==10&&!m.favourite || tab>0&&tab<9&&!m.group.equals(tabs[tab]))continue;
            if((m.label+" "+m.id+" "+m.group+" "+description(m.id)).toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT)))rows.add(m);
        }
    }
    private int accent(){return on("theme")?ink("theme.accent"):inks[0];}
    private void label(DrawContext g,String t,int x,int y,int width,int color){
        g.drawTextWithShadow(textRenderer,textRenderer.trimToWidth(t,Math.max(1,width)),x,y,color);
    }
    private void limit(){
        if(cols<1)return;
        if(tab==12){scroll=Math.clamp(scroll,0,Math.max(0,names().size()-count()));return;}
        scroll=Math.clamp(scroll,0,Math.max(0,(rows.size()+cols-1)/cols-visible));
        if(current!=null)optionOffset=Math.clamp(optionOffset,0,Math.max(0,current.options.size()+2-count()));
    }
    private int count(){return Math.max(1,(h-66)/24);}
    private List<Option> opts(){return new ArrayList<>(current.options.values());}
    @Override public void renderBackground(DrawContext g,int mx,int my,float dt){}
    @Override public void render(DrawContext g,int mx,int my,float dt){
        w=Math.min(770,width-12);h=Math.min(420,height-12);gap=Math.clamp((h-34)/tabs.length,10,25);hint="";x=(width-w)/2;y=(height-h)/2;
        cols=Math.clamp((w-SIDE)/145,1,3);cw=(w-SIDE-12)/cols;visible=Math.max(1,(h-59)/43);
        limit();
        int tint=accent();
        g.fill(0,0,width,height,((int)(on("clickgui")?num("clickgui.dim")*2.55:on("theme")?num("theme.gui_dim")*2.55:145)<<24)|0x04070a);
        Ui.rrect(g,x,y,w,h,12,0xfe101117);
        Ui.rrect(g,x+4,y+4,SIDE-6,h-8,9,0xff171921);
        label(g,"SYSTEM",x+12,y+11,52,tint);label(g,"13.04",x+56,y+11,34,0xff969daf);
        for(int i=0;i<tabs.length;i++){
            int by=y+30+i*gap;
            if(tab==i)Ui.rrect(g,x+9,by,74,gap-1,4,0x38000000|(tint&0xffffff));
            label(g,tabs[i],x+15,by+(gap-9)/2,67,tab==i?tint:0xffbdc6d0);
        }
        int left=x+SIDE+6,body=w-SIDE-14;
        Ui.rrect(g,left,y+9,body-28,22,6,0xff202731);
        label(g,tab==13?"Профили System":tab==12?(query.isEmpty()?"Введи ник и нажми Enter":query+"_"):current!=null?"‹  "+current.label:query.isEmpty()?"Поиск в System   /   "+rows.size():query+"_",left+8,y+16,body-42,-1);
        label(g,"×",x+w-22,y+16,15,-1);
        if(tab>=12){
            List<String> names=names();
            for(int i=0;i<count();i++){
                int index=i+scroll,by=y+39+i*24;
                if(index>=(tab==12?names.size():4))break;
                Ui.rrect(g,left,by,body,21,5,0xff222930);
                if(tab==12){
                    String name=names.get(index);
                    boolean online=client.getNetworkHandler()!=null&&client.getNetworkHandler().getPlayerList().stream().anyMatch(e->e.getProfile().name().equalsIgnoreCase(name));
                    label(g,(online?"●  ":"○  ")+name,left+7,by+6,body-34,online?tint:-1);
                    label(g,"×",left+body-16,by+6,12,0xffff9f9f);
                }else{
                    label(g,"#"+(index+1),left+7,by+6,22,-1);
                    label(g,confirm==index?"Ещё раз":"Сохранить",left+30,by+6,body/2-30,tint);
                    label(g,profiles.containsKey(index)?"Применить":"Пусто",left+body/2+5,by+6,body/2-8,profiles.containsKey(index)?-1:0xff88919f);
                }
            }
            label(g,status.isEmpty()?(tab==12?"● На сервере    × Удалить":"Настройки, бинды и избранное System"):status,left,y+h-15,body,0xffb9c3d1);
            return;
        }
        if(current!=null){
            var settings=opts();
            for(int j=0;j<count();j++){
                int i=j+optionOffset,by=y+39+j*24;
                if(i>=settings.size()+2)break;
                String name,value;
                if(i==0){name=current.label;value=current.enabled?"ON":"OFF";}
                else if(i==1){name="Клавиша";value=bind?"Нажми клавишу":keyLabel(current.bind);}
                else{
                    Option o=settings.get(i-2);
                    name=o.key().replace('_',' ');value=listening==o?"Нажми клавишу":o.display();
                }
                Ui.rrect(g,left,by,body,21,5,0xff222930);
                label(g,name,left+7,by+6,body/2-7,-1);
                label(g,value,left+body/2+1,by+6,body/2-7,tint);
                if(i>1){
                    Option o=settings.get(i-2);
                    if(o.kind().equals("NUMBER")&&o.high()>o.low()){
                        int n=(int)((body-8)*(o.get()-o.low())/(o.high()-o.low()));
                        g.fill(left+4,by+19,left+4+n,by+20,tint);
                    }
                }
            }
        }else{
            for(int n=0;n<cols*visible&&n+scroll*cols<rows.size();n++){
                var m=rows.get(n+scroll*cols);
                int a=left+n%cols*cw,b=y+39+n/cols*43;
                boolean over=mx>=a&&mx<a+cw-5&&my>=b&&my<b+38;
                Ui.rrect(g,a,b,cw-5,38,7,Ui.lerp(0xff1c1f29,0xff303649,hover(m.id,over)));
                if(over)hint=description(m.id);
                if(m.enabled)Ui.rrect(g,a,b+9,2,20,1,tint);
                label(g,m.label,a+7,b+7,cw-40,m.enabled?tint:-1);
                label(g,!m.live()?"Нет реализации":m.group+"  ·  "+(m.bind==0?"ПКМ":keyLabel(m.bind)),a+7,b+22,cw-17,m.live()?0xff95a4b3:0xffdd9977);
                if(!m.live())continue;
                label(g,m.favourite?"★":"☆",a+cw-26,b+21,15,m.favourite?0xffffd378:0xff8891a2);
                float k=animation(m);
                Ui.rrect(g,a+cw-31,b+7,19,10,5,Ui.lerp(0xff394753,tint,k));
                Ui.rrect(g,a+cw-30+Math.round(9*k),b+8,8,8,4,-1);
            }
            if(rows.isEmpty())label(g,all.isEmpty()?"Нет пакета SystemSRC":"Нет совпадений",left,y+46,body,0xffccd2dd);
        }
        String footer=current==null?"ЛКМ · вкл    ПКМ · параметры    ☆ · избранное":"ЛКМ / ПКМ · изменить    Esc · назад";
        if(current!=null&&current.id.equals("mcf"))footer="Друзья · "+String.join(", ",friends);
        label(g,hint.isEmpty()?footer:hint,left,y+h-15,body,0xffadb3c2);
    }
    private void back(){bind=false;listening=null;current=null;optionOffset=0;filter();}
    private void change(Option o,int dir,double u){
        switch(o.kind()){
            case "BOOLEAN"->o.put(1-o.get());
            case "MODE"->o.put(Math.floorMod((int)o.get()+dir,o.labels().length));
            case "NUMBER"->{
                double step=o.step()>0?o.step():(o.high()-o.low()>=20?1:.05);
                double v=o.low()+Math.clamp(u,0,1)*(o.high()-o.low());
                o.put(dir<0?o.initial():o.low()+Math.round((v-o.low())/step)*step);
            }
            case "KEYBIND"->listening=o;
            case "COLOR","GRADIENT"->{
                int idx=0;
                for(int i=0;i<inks.length;i++)if(inks[i]==(int)o.get())idx=i;
                o.put(inks[Math.floorMod(idx+dir,inks.length)]);
            }
        }
        save();
    }
    @Override public boolean mouseClicked(Click click,boolean twice){
        int u=(int)click.x()-x,v=(int)click.y()-y,button=click.button();
        if(u<0||u>=w||v<0||v>=h||cols==0)return true;
        bind=false;listening=null;
        if(u<SIDE){
            if(gap==0)return true;int i=(v-30)/gap;
            if(v>=30&&i<tabs.length){tab=i;scroll=0;query="";confirm=-1;status="";back();}
        }else if(v<34){
            if(u>w-36)close();else if(current!=null)back();else{query="";filter();}
        }else if(v>=39&&u>=SIDE+6){
            if(tab>=12){
                int i=(v-39)/24,index=scroll+i,dx=u-SIDE-6,body=w-SIDE-14;
                if(button!=0||i>=count()||(v-39)%24>=21||dx>=body)return true;
                if(tab==12){
                    var list=names();
                    if(index<list.size()&&dx>=body-25){friends.remove(list.get(index));save();status="Удалено";}
                }else if(index<4&&dx>=28){
                    if(dx<body/2){
                        if(profiles.containsKey(index)&&confirm!=index){confirm=index;status="Подтверди замену профиля";return true;}
                        profiles.put(index,snapshot());save();status="Сохранено · #"+(index+1);
                    }else if(profiles.containsKey(index)){loadSlot(index);status="Применено · #"+(index+1);}
                    confirm=-1;
                }
                return true;
            }
            if(current!=null){
                int j=(v-39)/24,i=optionOffset+j;
                if((v-39)%24>=21||j>=count())return true;
                if(i==0)toggle(current);
                else if(i==1)bind=true;
                else if(i-2<current.options.size())change(opts().get(i-2),button==1?-1:1,(u-SIDE-10.)/(w-SIDE-22));
            }else{
                int col=(u-SIDE-6)/cw,row=(v-39)/43;
                int index=(scroll+row)*cols+col;
                if(col>=cols||row>=visible||index>=rows.size())return true;
                Module m=rows.get(index);
                if(!m.live())return true;
                int dx=(u-SIDE-6)%cw,dy=(v-39)%43;
                if(dx>=cw-5||dy>=38)return true;
                if(button==2||button==0&&dx>=cw-32&&dy>=18){m.favourite=!m.favourite;save();filter();}
                else if(button==1){current=m;optionOffset=0;}
                else if(button==0){toggle(m);filter();}
            }
        }
        return true;
    }
    @Override public boolean mouseScrolled(double x,double y,double dx,double dy){
        if(current==null)scroll-=Math.signum(dy);else optionOffset-=Math.signum(dy);
        limit();return true;
    }
    @Override public boolean charTyped(CharInput input){
        if(tab!=13&&current==null&&(tab==12||!shift(client))&&query.length()<40&&!Character.isISOControl(input.codepoint())){
            status="";query+=Character.toString(input.codepoint());scroll=0;filter();
        }
        return true;
    }
    @Override public boolean keyPressed(KeyInput k){
        int code=k.key();
        if(tab==12&&(code==257||code==335)){
            if(!query.matches("[A-Za-z0-9_]{1,16}"))status="Нужен игровой ник";
            else{status=friends.add(query)?"Добавлен · "+query:"Уже в списке";query="";scroll=0;save();}
            return true;
        }
        if(bind||listening!=null){
            if(code!=256&&code!=344&&code>=32){
                int key=code==259||code==261?0:code;
                if(bind){for(var other:all.values())if(other.bind==key)other.bind=0;current.bind=key;}
                else listening.put(key);
                save();
            }
            bind=false;listening=null;return true;
        }
        if(code==256&&current!=null){back();return true;}
        if(code==259&&!query.isEmpty()){query=query.substring(0,query.offsetByCodePoints(query.length(),-1));scroll=0;filter();return true;}
        return super.keyPressed(k);
    }
}
