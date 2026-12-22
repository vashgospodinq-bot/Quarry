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
    private static final String[] russian={"Все","Бой","Движение","Игрок","Рендер","Визуал","Частицы","Клиент","Ещё","Активные","Избранное","Не перенесены","Друзья","Конфиги"};
    private static final int[] nav={71,122,160,198,236,274,309,347,485,521,-1,-1,397,435};
    private static final String[] icons={"9","0","1","2","3","4","","G","E","C","","","P","I"};
    private static final int[] inks={0xffa38ffa,0xff5cd6bd,0xff78baff,0xfff88ba1,0xffeba44c,0xffffffff};
    private static final int WHITE=0xfff4f5f8, MUTED=0xffa2a4ad, EDGE=0xff323339;
    private static final int[] offsets=new int[tabs.length];
    private static final Map<String,Integer> inner=new HashMap<>();
    private static boolean ru;
    private static int tab;
    private final List<Module> rows=new ArrayList<>();
    private final long opened=System.nanoTime();
    private long switched=opened;
    private int confirm=-1, mx,my;
    private float scale,ox,oy,scroll;
    private String query="",status="",hint="";
    private Module binding;
    private Option listening,drag;
    private int track;
    private DrawContext ctx;
    SystemScreen(){super(Text.literal("System"));filter();scroll=offsets[tab];}
    static boolean shift(MinecraftClient mc){return org.lwjgl.glfw.GLFW.glfwGetKey(mc.getWindow().getHandle(),344)==1;}
    @Override public boolean shouldPause(){return false;}
    private String name(int i){return ru?russian[i]:tabs[i];}
    private int accent(){return on("theme")?ink("theme.accent"):WHITE;}
    private List<String> names(){return friends.stream().filter(s->s.toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT))).toList();}
    private void filter(){
        rows.clear();
        if(tab<12)for(var m:all.values()){
            if(tab==11?m.live():!m.live())continue;
            if(tab==9&&!m.enabled || tab==10&&!m.favourite || tab>0&&tab<9&&!m.group.equals(tabs[tab]))continue;
            if((m.label+" "+m.id+" "+m.group+" "+description(m.id)).toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT)))rows.add(m);
        }
        limit();
    }
    private int maxScroll(){
        int h=tab==13?0:tab==12?((names().size()+2)/3)*80:((rows.size()+2)/3)*212;
        return Math.max(0,h-530);
    }
    private void limit(){offsets[tab]=Math.clamp(offsets[tab],0,maxScroll());}
    private void clearInputs(){binding=null;listening=null;if(drag!=null){drag=null;save();}}
    private void page(int i){
        clearInputs();if(!query.isEmpty())offsets[tab]=0;
        tab=i;confirm=-1;status=query="";filter();scroll=offsets[i];switched=System.nanoTime();
    }
    private void box(int x,int y,int w,int h,int r,int c){Ui.rrect(ctx,x,y,w,h,r,c);}
    private void text(String s,int x,int y,int size,int space,int color){
        if(!SystemFont.available())ctx.drawTextWithShadow(textRenderer,textRenderer.trimToWidth(s,space),x,y,color);
        else SystemFont.write(ctx,size>=16?1:0,s,x,y,size,space,color);
    }
    private void icon(String s,int x,int y,int size,int c){SystemFont.write(ctx,2,s,x,y,size,size+2,c);}
    private boolean over(int x,int y,int w,int h){return mx>=x&&my>=y&&mx<x+w&&my<y+h;}
    private void pointer(double x,double y){mx=(int)Math.floor((x-ox)/scale);my=(int)Math.floor((y-oy)/scale);}
    private int top(){return 70-Math.round(scroll);}
    @Override public void renderBackground(DrawContext g,int x,int y,float dt){}
    @Override public void render(DrawContext g,int mouseX,int mouseY,float dt){
        ctx=g;
        long now=System.nanoTime();
        float entry=(float)Math.pow(Math.max(0,1-(now-opened)/180000000.),3);
        scale=Math.min(width/1920f,(height-8)/600f)*(1-.05f*entry);
        if(scale<=0)return;
        ox=(width-1100*scale)/2;oy=(height-600*scale)/2+10*entry*scale;
        pointer(mouseX,mouseY);
        scroll+=(offsets[tab]-scroll)*Math.clamp(.33f*dt,.19f,1f);
        if(Math.abs(offsets[tab]-scroll)<.3f)scroll=offsets[tab];
        int dim=(int)(on("clickgui")?num("clickgui.dim")*2.55:on("theme")?num("theme.gui_dim")*2.55:90);
        g.fill(0,0,width,height,(dim<<24)|0x050608);
        var mat=g.getMatrices();mat.pushMatrix();mat.translate(ox,oy);mat.scale(scale,scale);
        try{
            box(0,0,1100,600,10,0xff101012);
            Ui.ring(g,0,0,1100,600,10,0xff3b3c40);
            g.fill(200,1,201,599,EDGE);g.fill(1,60,1099,61,EDGE);
            sidebar();header();hint="";
            g.enableScissor(206,63,1094,596);
            try{
                if(tab==12)friendsPage();
                else if(tab==13)profilesPage();
                else grid(now);
            }finally{g.disableScissor();}
            int max=maxScroll();
            if(max>0){
                int thumb=Math.max(24,520*520/(520+max));
                box(1093,70+Math.round((520-thumb)*Math.clamp(scroll/max,0f,1f)),3,thumb,1,0x90ffffff);
            }
            if(!hint.isBlank()&&drag==null){
                int w=Math.min(610,22+(int)SystemFont.write(null,0,hint,0,0,14,610,-1));
                int left=Math.clamp(mx+9,2,1098-w),y=my>550?my-36:my+19;
                box(left,y,w,29,6,0xfa303036);text(hint,left+9,y+7,14,w-16,WHITE);
            }
        }finally{mat.popMatrix();ctx=null;}
    }
    private void sidebar(){
        box(10,10,180,40,7,0xff202124);
        if(client.player!=null)net.minecraft.client.gui.PlayerSkinDrawer.draw(ctx,client.player.getSkinTextures(),15,15,30);
        text(client.player!=null?client.player.getName().getString():"System",53,14,14,131,WHITE);
        text(client.isIntegratedServerRunning()?"Singleplayer":"Multiplayer",53,31,13,131,MUTED);
        for(int i=0;i<nav.length;i++){
            int y=nav[i];if(y<0)continue;
            int x=i==6?48:15,w=190-x;
            if(i==6){ctx.fill(28,305,29,325,EDGE);ctx.fill(28,324,43,325,EDGE);}
            if(tab==i||over(x,y,w,30))box(x,y,w,30,7,tab==i?0xff303136:0xff202125);
            int c=tab==i?accent():0xffc2c4c9;
            icon(icons[i],x+7,y+5,19,c);
            text(name(i),x+(i==6?7:35),y+7,16,w-36,c);
        }
        box(15,555,47,30,7,0xff242529);text(ru?"RU":"EN",28,562,15,35,WHITE);
        text(name(11),70,562,13,124,tab==11?accent():MUTED);
    }
    private void header(){
        box(210,15,775,30,7,0xff1c1d20);
        icon("F",219,21,17,MUTED);
        String title=tab==12?(ru?"Добавить друга · Enter":"Add friend · Enter"):tab==13?name(13):name(tab)+"   /   "+(ru?"Поиск":"Search");
        text(query.isEmpty()?title:query+"|",249,22,16,668,query.isEmpty()?MUTED:WHITE);
        if(tab<12)text(""+rows.size(),937,23,14,38,MUTED);
        int[] pick={13,12,10};
        for(int i=0;i<3;i++){
            int x=990+i*35;boolean hot=over(x,15,30,30);
            box(x,15,30,30,7,hot||tab==pick[i]?0xff3a3a40:0xff202125);
            if(i==2)star(x+15,30,tab==10?accent():MUTED);
            else icon(i==0?"I":"P",x+6,20,19,WHITE);
        }
    }
    private void star(int x,int y,int c){
        for(int i=0;i<10;i++){
            double a=i*Math.PI/5-Math.PI/2, b=a+Math.PI/5;
            int r=i%2==0?9:4,t=13-r;
            int x1=(int)Math.round(r*Math.cos(a)),y1=(int)Math.round(r*Math.sin(a));
            int x2=(int)Math.round(t*Math.cos(b)),y2=(int)Math.round(t*Math.sin(b));
            for(int j=0;j<8;j++){
                int u=x+x1+(x2-x1)*j/8,v=y+y1+(y2-y1)*j/8;
                ctx.fill(u,v,u+2,v+2,c);
            }
        }
    }
    private void grid(long now){
        if(rows.isEmpty())text(all.isEmpty()?"System package missing":ru?"Список пуст":"Nothing here",522,300,17,460,MUTED);
        for(int n=0;n<rows.size();n++){
            int x=211+n%3*296,y=top()+n/3*212;
            if(y+201<63||y>=596)continue;
            Module m=rows.get(n);
            float phase=(float)Math.clamp((now-switched)/150000000.-(n%3)*.08,0,1);
            float k=1-(float)Math.pow(1-phase,3);
            var mat=ctx.getMatrices();mat.pushMatrix();
            mat.translate(x+143f,y+100f+12*(1-k));mat.scale(.92f+.08f*k,.92f+.08f*k);mat.translate(-143f,-100f);
            try{card(m,x,y);}finally{mat.popMatrix();}
        }
    }
    private void card(Module m,int x,int y){
        boolean hot=my>=63&&my<596&&over(x,y,286,201);
        int shade=Ui.lerp(0xff191a1d,0xff202126,hover(m.id,hot));
        box(0,0,286,201,8,shade);
        Ui.ring(ctx,0,0,286,201,8,m.enabled?0xff56585e:EDGE);
        ctx.fill(1,40,285,41,EDGE);
        text(m.label,12,11,17,195,m.enabled?accent():WHITE);
        if(hot&&my<y+40&&mx<x+211)hint=description(m.id);
        if(!m.live()){text(ru?"Не перенесено":"Not ported",12,59,15,252,0xffd7aa86);return;}
        float k=animation(m);
        box(211,5,30,30,7,Ui.lerp(0xff2c2d32,accent(),k));
        icon("C",217,11,18,Ui.lerp(0xff8d9098,0xff131415,k));
        box(246,5,30,30,7,0xff292a2f);star(261,20,m.favourite?0xffffcc61:0xff95979e);
        int start=inner.getOrDefault(m.id,0);
        for(int j=0;j<5;j++){
            int i=start+j,yy=51+j*28;
            if(i>m.options.size())break;
            if(i==0){
                text(ru?"Клавиша":"Key bind",12,yy+2,15,148,MUTED);
                box(179,yy,93,21,5,0xff2d2e33);
                text(binding==m?"...":m.bind==0?(ru?"Нет":"None"):keyLabel(m.bind),188,yy+3,14,79,WHITE);
            }else option(new ArrayList<>(m.options.values()).get(i-1),yy);
        }
        if(m.options.size()>4){
            int h=140*5/(m.options.size()+1);
            box(279,50+start*(140-h)/(m.options.size()-4),2,h,1,0xff75777f);
        }
        if(m.options.isEmpty())text(ru?"Нет дополнительных настроек":"No additional settings",26,114,14,245,0xff8c8d98);
    }
    private void option(Option o,int y){
        String title=o.key().replace('_',' ');
        text(Character.toUpperCase(title.charAt(0))+title.substring(1),12,y+2,14,145,MUTED);
        switch(o.kind()){
            case "BOOLEAN" -> {
                boolean yes=o.get()!=0;
                box(232,y,40,20,10,yes?accent():0xff414247);
                box(yes?254:234,y+2,16,16,8,yes?0xff202125:WHITE);
            }
            case "NUMBER" -> {
                box(158,y+9,70,4,2,0xff414247);
                int z=(int)Math.round(70*(o.get()-o.low())/Math.max(1e-6,o.high()-o.low()));
                box(158,y+9,Math.max(1,z),4,2,accent());box(153+z,y+6,10,10,5,WHITE);
                text(o.display().replaceFirst("[.]00$",""),235,y+4,12,41,WHITE);
            }
            case "COLOR","GRADIENT" -> box(229,y+1,43,18,6,(int)o.get()|0xff000000);
            default -> {box(163,y,109,21,5,0xff303137);text(listening==o?"...":o.display(),172,y+3,14,94,WHITE);}
        }
    }
    private void friendsPage(){
        List<String> list=names();
        if(list.isEmpty())text(status.isEmpty()?(ru?"Введи ник и нажми Enter":"Type a name and press Enter"):status,450,300,17,535,MUTED);
        for(int i=0;i<list.size();i++){
            int x=211+i%3*296,y=top()+i/3*80;
            if(y+69<63||y>595)continue;
            String n=list.get(i);
            var entry=client.getNetworkHandler()==null?null:client.getNetworkHandler().getPlayerList().stream().filter(e->e.getProfile().name().equalsIgnoreCase(n)).findFirst().orElse(null);
            box(x,y,286,69,8,0xff202126);
            if(entry==null)icon("P",x+12,y+15,38,MUTED);
            else net.minecraft.client.gui.PlayerSkinDrawer.draw(ctx,entry.getSkinTextures(),x+12,y+14,40);
            text(n,x+62,y+12,16,183,WHITE);
            text(entry==null?"Offline":"Online   "+entry.getLatency()+" ms",x+62,y+37,14,173,entry==null?MUTED:0xff77e8b4);
            text("×",x+254,y+23,21,25,WHITE);
        }
    }
    private void profilesPage(){
        for(int i=0;i<4;i++){
            int x=211+i%2*444,y=70+i/2*180;
            box(x,y,434,168,8,0xff1d1e22);icon("I",x+16,y+15,25,WHITE);
            text("System   /   0"+(i+1),x+55,y+18,18,330,WHITE);
            boolean used=profiles.containsKey(i);
            text(used?(ru?"Локальный профиль":"Local profile"):(ru?"Свободно":"Empty"),x+19,y+59,15,390,MUTED);
            box(x+16,y+108,195,42,7,0xff303136);box(x+222,y+108,195,42,7,used?accent():EDGE);
            text(confirm==i?(ru?"Подтвердить":"Confirm"):ru?"Сохранить":"Save",x+39,y+121,16,162,WHITE);
            text(ru?"Применить":"Load",x+244,y+121,16,160,used?0xff101114:MUTED);
        }
        text(status,228,453,16,750,MUTED);
    }
    private int index(){
        int a=mx-211,b=my-top();
        if(a<0||a>=878||a%296>=286||b<0||b%212>=201||my<63||my>=596)return -1;
        int i=b/212*3+a/296;
        return i<rows.size()?i:-1;
    }
    private void adjust(){
        double step=drag.step()>0?drag.step():.01;
        double f=Math.clamp((mx-track)/70.,0,1);
        drag.put(drag.low()+Math.round(f*(drag.high()-drag.low())/step)*step);
    }
    @Override public boolean mouseClicked(Click click,boolean twice){
        if(scale<=0)return true;
        pointer(click.x(),click.y());clearInputs();
        int b=click.button();
        if(!over(0,0,1100,600))return true;
        if(mx<200){
            if(over(15,555,47,30))ru=!ru;
            else if(over(70,555,125,30))page(11);
            else for(int i=0;i<nav.length;i++)if(nav[i]>=0&&over(i==6?48:15,nav[i],i==6?142:175,30)){page(i);break;}
            return true;
        }
        if(my<63){
            if(over(210,15,775,30)){query="";filter();}
            for(int i=0;i<3;i++)if(over(990+i*35,15,30,30))page(new int[]{13,12,10}[i]);
            return true;
        }
        if(tab==12){
            var list=names();
            for(int i=0;i<list.size();i++)if(over(211+i%3*296+245,top()+i/3*80+16,36,36)){
                friends.remove(list.get(i));save();limit();break;
            }
        }else if(tab==13){
            for(int i=0;i<4;i++){
                int x=211+i%2*444,y=70+i/2*180;
                if(over(x+16,y+108,195,42)){
                    if(profiles.containsKey(i)&&confirm!=i){confirm=i;return true;}
                    profiles.put(i,snapshot());save();status=(ru?"Сохранено · ":"Saved · ")+(i+1);confirm=-1;
                }else if(over(x+222,y+108,195,42)&&profiles.containsKey(i)){
                    loadSlot(i);status=(ru?"Применено · ":"Loaded · ")+(i+1);confirm=-1;
                }
            }
        }else{
            int i=index();if(i<0)return true;
            Module m=rows.get(i);if(!m.live())return true;
            int x=211+i%3*296,u=mx-x,v=my-top()-i/3*212;
            if(v<41){
                if(u>=246){m.favourite=!m.favourite;save();filter();}
                else if(b==1||b==2){binding=m;inner.put(m.id,0);}
                else{toggle(m);filter();}
            }else if(v>=51&&v<191&&(v-51)%28<23){
                int j=(v-51)/28+inner.getOrDefault(m.id,0);
                if(j==0)binding=m;
                else if(j<=m.options.size()){
                    var o=new ArrayList<>(m.options.values()).get(j-1);
                    switch(o.kind()){
                        case "BOOLEAN" -> o.put(1-o.get());
                        case "NUMBER" -> {if(b==1)o.put(o.initial());else if(u>=150){drag=o;track=x+158;adjust();}}
                        case "KEYBIND" -> listening=o;
                        case "MODE" -> o.put(Math.floorMod((int)o.get()+(b==1?-1:1),o.labels().length));
                        case "COLOR","GRADIENT" -> {
                            int c=0;for(int k=0;k<inks.length;k++)if((int)o.get()==inks[k])c=k;
                            o.put(inks[Math.floorMod(c+(b==1?-1:1),inks.length)]);
                        }
                    }
                    if(drag==null)save();
                }
            }
        }
        return true;
    }
    @Override public boolean mouseDragged(Click c,double dx,double dy){
        if(drag!=null){pointer(c.x(),c.y());adjust();}return true;
    }
    @Override public boolean mouseReleased(Click c){if(drag!=null){drag=null;save();}return true;}
    @Override public void removed(){clearInputs();super.removed();}
    @Override public boolean mouseScrolled(double x,double y,double dx,double dy){
        if(scale<=0)return true;
        pointer(x,y);int i=index(),d=-(int)Math.signum(dy);
        if(i>=0&&my-top()-i/3*212>=41){
            Module m=rows.get(i);int from=inner.getOrDefault(m.id,0);
            int to=Math.clamp(from+d,0,Math.max(0,m.options.size()-4));
            if(from!=to){inner.put(m.id,to);return true;}
        }
        offsets[tab]+=d*103;limit();return true;
    }
    private void search(){offsets[tab]=0;scroll=0;filter();}
    @Override public boolean charTyped(CharInput input){
        if(tab!=13&&binding==null&&listening==null&&(tab==12||!shift(client))&&query.length()<40&&!Character.isISOControl(input.codepoint())){
            status="";query+=Character.toString(input.codepoint());search();
        }
        return true;
    }
    @Override public boolean keyPressed(KeyInput k){
        int code=k.key();
        if(tab==12&&(code==257||code==335)){
            if(!query.matches("[A-Za-z0-9_]{1,16}"))status="Нужен игровой ник";
            else{friends.add(query);query="";search();save();}
            return true;
        }
        if(binding!=null||listening!=null){
            if(code!=256&&code!=344&&code>=32&&code<=348){
                int key=code==259||code==261?0:code;
                if(binding!=null){for(var m:all.values())if(m.bind==key)m.bind=0;binding.bind=key;}
                else listening.put(key);
                save();
            }
            clearInputs();return true;
        }
        if(code==259&&!query.isEmpty()){query=query.substring(0,query.offsetByCodePoints(query.length(),-1));search();return true;}
        return super.keyPressed(k);
    }
}
