package quarry.client;
import java.util.*;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import static java.lang.Math.*;
import static quarry.client.Supernova.*;

final class NovaLab extends Screen {
    private final Screen parent;
    int page;
    float split;
    private int lastLab,lastFilm=10,point=-1;
    private boolean compareDrag;
    private static final String[][] LOOKS={
        {"Город","Макро","Диорама"},{"Эскиз","Холст","Масло"},{"Шёлк","Камень","Сталь"},
        {"Медь","Огонь","Янтарь"},{"Сакура","Лес","Океан"},{"Сумерки","Мёд","Сирень"}
    };
    private void group(){
        if(page<10){lastLab=page;page=lastFilm;}
        else{lastFilm=page;page=lastLab;split=0;}
    }
    private void movePoint(int my){
        int val=clamp(round((278-my)*100f/26),0,100);
        Config.setSettingQuiet(id(),options().get(point+2).key(),val);dirty=true;
    }
    private void compare(double cursor){
        split=clamp((float)cursor/Math.max(1,width),.01f,.99f);
    }
    private float scale;
    private int left,top,held=-1;
    private final Map<String,Integer> undo=new HashMap<>();
    private final boolean[] original=new boolean[ITEMS.length];
    private static final int W=342,H=330;
    private boolean dirty;
    private static final String[] PRESETS={"Лёд","Закат","Неон"};
    private static final int[][][] STYLES={
        {{78,41,32,73,25},{67,32,48,89,39},{48,12,83,55,65}},
        {{29,58,48,59,6,7},{79,56,63,54,13,14},{43,82,81,72,4,9}},
        {{3,85,18,48,32,70},{4,78,95,65,43,61},{2,90,61,84,64,97}},
        {{39,82,28,32,34},{85,45,56,51,75},{76,65,87,78,49}},
        null,
        {{2,55,73,78,36,48},{0,5,57,90,59,74},{4,77,91,76,52,67}},
        null,
        {{22,18,16,29},{36,43,48,52},{61,36,38,66}},
        {{69,39,66,54},{46,32,22,8},{82,52,41,79}},
        {{26,33,74},{57,45,92},{83,89,71}},
        {{58,46,35,50},{95,50,14,56},{78,54,27,43}},
        {{64,23,86,52},{88,57,71,58},{100,91,46,21}},
        {{28,22,92,48},{53,52,64,23},{81,36,42,14}},
        {{52,29,68,9},{88,57,46,16},{65,78,51,94}},
        {{100,94,15,40},{95,32,22,57},{100,57,17,49}},
        {{72,68,5,47},{62,4,13,58},{86,73,91,42}}
    };
    private boolean matches(int i){
        int[] set=STYLES[page][i];
        for(int j=0;j<set.length;j++)if(v(page,options().get(j).key())!=set[j])return false;
        return true;
    }
    NovaLab(Screen parent){
        super(Text.literal("Supernova"));this.parent=parent;
        for(int i=0;i<ITEMS.length;i++){
            String key=ITEMS[i][1];original[i]=Config.saved(key);
            for(var s:Config.SETTINGS.get(key))undo.put(key+"."+s.key(),Config.setting(key,s.key()));
        }
    }
    private String id(){return ITEMS[page][1];}
    private List<Config.Setting> options(){return Config.SETTINGS.get(id());}
    private int x(double px){return (int)floor((px-left)/scale);}
    private int y(double py){return (int)floor((py-top)/scale);}
    private void label(DrawContext g,String s,int x,int y,int c,float f){Ui.text(g,textRenderer,s,x,y,c,f,false,false);}
    private void button(DrawContext g,String s,int x,int y,int w,int h,int mx,int my,int ink,boolean chosen){
        boolean hot=mx>=x&&mx<x+w&&my>=y&&my<y+h;
        int bg=chosen?Ui.lerp(0xff171a31,ink,hot?.56f:.35f):hot?0xff2b3042:0xff191c2a;
        Ui.rrect(g,x,y,w,h,7,bg);
        if(hot||chosen)Ui.ring(g,x,y,w,h,7,(hot?0xaa000000:0x50000000)|(ink&0xffffff));
        float z=min(.91f,(w-9f)/max(1,Ui.w(textRenderer,s)));
        label(g,s,x+(w-round(Ui.w(textRenderer,s)*z))/2,y+h/2-4,hot||chosen?-1:0xffc2c6df,z);
    }
    @Override public void renderBackground(DrawContext g,int mx,int my,float t){}
    @Override public void render(DrawContext g,int px,int py,float dt){
        scale=max(.01f,min(1.18f,min((width-12f)/W,(height-16f)/H)));
        left=width-round(scale*W)-6;top=(height-round(scale*H))/2;
        int mx=x(px),my=y(py),ink=Look.accent(Config.uiAccent());
        var m=g.getMatrices();m.pushMatrix();m.translate(left,top);m.scale(scale,scale);
        Ui.rrect(g,-3,-2,W+6,H+6,20,0x51000000);
        Ui.rrect(g,0,0,W,H,17,0xf4090b14);Ui.ring(g,0,0,W,H,17,0x45ffffff);
        button(g,page<10?"Darkroom  ›":"‹  Supernova",9,9,96,24,mx,my,ink,true);
        label(g,ITEMS[page][2],119,16,-1,1.08f);
        button(g,on(page)?"Вкл":"Выкл",272,9,56,22,mx,my,ink,on(page));
        int start=page<10?0:10;
        for(int i=start;i<(start==0?10:ITEMS.length);i++){
            int row=47+24*(i-start);
            button(g,names[i],9,row,96,21,mx,my,ink,page==i);
            if(on(i))Ui.rrect(g,13,row+8,4,4,2,ink);
        }
        if(start==10){
            button(g,split>0?"Убрать грань":"До  /  после",9,199,96,23,mx,my,ink,split>0);
            label(g,"Тяни границу",14,229,0xffc4cde2,.8f);
            label(g,"слева от меню",14,241,0xffc4cde2,.8f);
            button(g,"Выкл все 6",9,263,96,21,mx,my,ink,false);
        }
        Ui.fill(g,111,43,112,288,0x22ffffff);
        int k=0;
        for(var s:options()){
            int y=44+k*29,val=v(page,s.key());
            label(g,s.label(),120,y,0xffd4d7e8,.85f);
            if(s.choices()!=null){
                button(g,"‹  "+s.choices()[val]+"  ›",120,y+10,208,16,mx,my,ink,false);
            }else{
                label(g,val+"%",294,y,ink,.81f);
                int end=122+round(2.03f*val);
                Ui.rrect(g,122,y+15,203,3,1,0xff292a41);
                if(end>122)Ui.rrect(g,122,y+15,end-122,3,1,ink);
                Ui.rrect(g,end-3,y+12,7,9,3,held==k?-1:Ui.lerp(ink,-1,.6f));
            }
            k++;
        }
        int panel=44+29*k+4;
        if(page==4){
            for(int u=0;u<204;u++){
                int dy=round(curve(u/203.)*26);
                Ui.gradV(g,121+u,279-dy,122+u,281,0x76000000|(ink&0xffffff),ink&0xffffff);
                g.fill(121+u,277-dy,122+u,279-dy,ink);
            }
            for(int j=0;j<4;j++){
                int x=121+round(j*203/3f),y=278-round(curve(j/3.)*26);
                Ui.rrect(g,x-3,y-3,7,7,3,point==j?ink:-1);
            }
        }else if(page==6){
            label(g,Ui.trim(textRenderer,line(client,v(6,"slot")+1),196),122,panel,-1,.94f);
            button(g,"Изменить строку",120,212,208,22,mx,my,ink,true);
            label(g,"{xyz}   {speed}   {combo}   {hp}",122,panel+53,0xffd1d5f0,.84f);
        }else{
            double time=Config.setting("menustyle","motion")==3?0:System.nanoTime()*1e-9;
            for(int u=0;u<204;u++){
                double q=u/204.,wave=.5+.5*sin(time*2+q*10+2*cos(5*q-time));
                int a=page==5||page==8||page==14?hue(page):page==15?java.awt.Color.HSBtoRGB(v(15,"dark")*.01f,.84f,1):Look.A[Look.id()];
                int b=Ui.lerp(a,page==15?java.awt.Color.HSBtoRGB(v(15,"bright")*.01f,.78f,1):Look.B[Look.id()],(float)(.5+.5*cos(q*PI)));
                int dy=(int)((257-panel)*(.24+.58*wave));
                Ui.gradV(g,121+u,258-dy,122+u,259,0x80000000|(b&0xffffff),b&0xffffff);
            }
            for(int i=0;i<3;i++)button(g,page<10?PRESETS[i]:LOOKS[page-10][i],120+70*i,265,66,20,mx,my,ink,matches(i));
        }
        button(g,"Назад",9,298,65,23,mx,my,ink,false);
        button(g,"Откат",79,298,66,23,mx,my,ink,false);
        button(g,page==7?"Снимок":page==4?"Проба":page==6?"HUD Editor":page==1?"Фильтры":"Сброс",150,298,83,23,mx,my,ink,false);
        button(g,"Сохранить",238,298,94,23,mx,my,ink,true);
        m.popMatrix();
    }
    private void slide(int mx){
        if(held<0)return;
        Config.setSettingQuiet(id(),options().get(held).key(),clamp(round((mx-122)/2.03f),0,100));dirty=true;
    }
    private void set(boolean reset){
        for(var s:options())Config.setSettingQuiet(id(),s.key(),reset?s.def():undo.get(id()+"."+s.key()));
        if(!reset&&Config.saved(id())!=original[page])Config.toggle(id());
        dirty=true;
    }
    @Override public boolean mouseClicked(Click c,boolean twice){
        int u=x(c.x()),r=y(c.y());held=-1;
        point=-1;compareDrag=false;
        if(page>=10&&split>0&&c.button()==0&&(u<0||r<0||r>=H)){
            compareDrag=true;compare(c.x());return true;
        }
        if(u<0||u>W||r<0||r>=H)return false;
        if(c.button()==0&&u>=9&&u<105){
            if(r>=9&&r<33){group();return true;}
            if(r>=47&&r<(page<10?287:191)){page=(page<10?0:10)+(r-47)/24;return true;}
            if(page>=10&&r>=199&&r<222){split=split>0?0:clamp(left*.5f/max(1,width),.03f,.5f);return true;}
            if(page>=10&&r>=263&&r<284){
                for(int j=10;j<16;j++)if(Config.saved(ITEMS[j][1]))Config.toggle(ITEMS[j][1]);
                split=0;dirty=true;return true;
            }
        }
        if(page==6&&c.button()==0&&u>=120&&u<328&&r>=212&&r<234){
            client.setScreen(new CanvasText(this,v(6,"slot")+1));return true;
        }
        if(page==4&&c.button()==0&&u>=117&&u<=331&&r>=248&&r<286){
            point=clamp(round((u-121)*3f/203),0,3);movePoint(r);return true;
        }
        if(c.button()==0&&u>=272&&u<=328&&r>=9&&r<=31){Config.toggle(id());return true;}
        if(u>=117&&u<=331&&r>=44&&r<44+options().size()*29){
            int n=(r-44)/29;var s=options().get(n);
            if(c.button()==1)Config.setSettingQuiet(id(),s.key(),s.def());
            else if(c.button()!=0)return false;
            else if(s.choices()!=null)Config.setSettingQuiet(id(),s.key(),floorMod(v(page,s.key())+(u<224?-1:1),s.choices().length));
            else {held=n;slide(u);}
            dirty=true;return true;
        }
        if(c.button()==0&&STYLES[page]!=null&&r>=265&&r<285&&u>=120&&u<330&&(u-120)%70<66){
            int[] values=STYLES[page][(u-120)/70];
            for(int i=0;i<values.length;i++)Config.setSettingQuiet(id(),options().get(i).key(),values[i]);
            if(!Config.saved(id()))Config.toggle(id());
            dirty=true;return true;
        }
        if(r<298||r>=321||c.button()!=0)return false;
        if(u>=9&&u<74)close();
        else if(u>=79&&u<145)set(false);
        else if(u>=150&&u<233){
            if(page==7){client.setScreen(null);Supernova.photo();}
            else if(page==4){if(!on(4))Config.toggle(id());NovaPhysics.finish(Living22.at(client.player).add(client.player.getRotationVec(1).multiply(4)));client.setScreen(null);}
            else if(page==6)client.setScreen(new StudioScreen(this,true));
            else if(page==1)client.setScreen(new PostFX(this));
            else set(true);
        }else if(u>=238&&u<332){Config.save();dirty=false;close();}
        return true;
    }
    @Override public boolean mouseDragged(Click c,double dx,double dy){if(compareDrag){compare(c.x());return true;}if(point>=0){movePoint(y(c.y()));return true;}if(held<0)return false;slide(x(c.x()));return true;}
    @Override public boolean mouseReleased(Click c){compareDrag=false;point=-1;held=-1;return super.mouseReleased(c);}
    @Override public void removed(){if(dirty){Config.save();dirty=false;}}
    @Override public void close(){client.setScreen(parent);}
    @Override public boolean shouldPause(){return false;}
}
