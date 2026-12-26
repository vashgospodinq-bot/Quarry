package quarry.client;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

final class LabScreen extends Screen {
    private static String pending;
    private final Screen parent;
    private final String mode;
    private final List<String[]> layers=new ArrayList<>();
    private final Map<String,Boolean> changes=new HashMap<>();
    private final int[] pixels=new int[121];
    private static final int[] colors={0,0xffffffff,0xffa2f6ca,0xffff809f,0xff8fdfff,0xfffff19d,0xffaa85ff};
    private int ink=1,page;
    private boolean compare,forgeSaved;
    private static final String[] PARAMS={"shape","r","speed","count","tone"};
    private final int[] baseline=new int[PARAMS.length];
    private void forgePanel(DrawContext g){
        int y=height-128;
        LiquidUI.panel(g,6,y-5,137,126,10,0xdc101528);
        label(g,"Quarry Studio",10,y+1,127,-1);
        String[] v={new String[]{"Helix","Bloom","Wave","Crown"}[Config.setting("fxforge","shape")],
           "Радиус "+Config.setting("fxforge","r")+"%","Скорость "+Config.setting("fxforge","speed")+"%",
           "Лучи "+Config.setting("fxforge","count"),new String[]{"Theme","Ice","Fire","Violet"}[Config.setting("fxforge","tone")]};
        for(int i=0;i<PARAMS.length;i++){
            int row=y+16+21*i;
            button(g,"−",10,row,18,false);label(g,v[i],29,row+5,87,-1);button(g,"+",117,row,20,true);
        }
    }
    private final ArrayDeque<int[]> undo=new ArrayDeque<>();
    private void remember(){
        if(undo.size()==24)undo.removeFirst();
        undo.addLast(pixels.clone());
    }
    @Override public boolean keyPressed(net.minecraft.client.input.KeyInput key){
        if(mode.equals("aim")&&key.key()==90&&(key.modifiers()&2)!=0){
            if(!undo.isEmpty())System.arraycopy(undo.removeLast(),0,pixels,0,121);
            return true;
        }
        return super.keyPressed(key);
    }
    @Override public boolean mouseDragged(Click click,double dx,double dy){
        if(!mode.equals("aim"))return false;
        int x=(int)click.x()-width/2+55,y=(int)click.y()-height/2+77;
        if(x>=0&&x<110&&y>=0&&y<110)pixels[y/10*11+x/10]=click.button()==1?0:ink;
        return true;
    }
    private int attempts,best=99999,total;
    private long when;
    private boolean signal;
    private String feedback="Нажми, когда круг станет зелёным";
    private static Map<String,Boolean> draft=Map.of();
    static String vibe(String[] args){
        String preset=args.length==0?"":args[0].toLowerCase(Locale.ROOT);
        String keys=switch(preset){
            case "polar" -> "polarveil dustlane volfog planetary";
            case "storm" -> "rain branchstorm wetworld lensrain cloudshade";
            case "reef" -> "glasswater waterlace sunpaths underlens moonplankton";
            case "dawn" -> "dynsun shafts morningdew woodlights meadowwind";
            case "tempest" -> "rain branchstorm wetcoat wetworld dynamicwind volclouds";
            case "solstice" -> "yearcycle frostcoat crystalsnow polarveil dustlane";
            case "monarch" -> "holodiadem runearms orbitpet";
            case "duelist" -> "gravityhit comboprism shieldglass totemwings";
            case "afterglow" -> "woodlights fireflies volfog morningdew";
            case "deepsea" -> "glasswater waterlace reflections moonplankton reef";
            case "eclipse" -> "nebula dustlane planetary volclouds";
            case "zephyr" -> "meadowwind dynamicwind cloudshade shafts";
            case "dragon" -> "dragonflight enderrift impactcracks";
            case "singularity" -> "gravityhit refracthit voidslash enderrift";
            case "ember" -> "lavashader heatwave liquidfire bloomfx";
            default -> "";
        };
        if(keys.isEmpty())return ".vibe polar / storm / reef / dawn / ember / tempest / solstice / monarch / duelist / afterglow / deepsea / eclipse / zephyr / dragon / singularity";
        var map=new HashMap<String,Boolean>();
        for(String id:keys.split(" "))map.put(id,true);
        request("studio");draft=Map.copyOf(map);return "Предпросмотр · "+preset+" · Esc для отмены";
    }
    static void request(String mode){draft=Map.of();pending=mode;}
    static void tick(MinecraftClient mc){
        if(pending==null)return;
        String key=pending;pending=null;
        if(mc.player!=null){
            var lab=new LabScreen(null,key);
            mc.setScreen(lab);
            if(!draft.isEmpty()){lab.changes.putAll(draft);StudioScreen.preview=draft;}
        }
        draft=Map.of();
    }
    LabScreen(Screen parent,String mode){
        super(Text.literal("Quarry Studio"));
        this.parent=parent;this.mode=mode;
        for(int i=0;i<PARAMS.length;i++)baseline[i]=Config.setting("fxforge",PARAMS[i]);
        if(mode.equals("react")){arm();return;}
        if(mode.equals("aim")){
            for(int i=0;i<121;i++)pixels[i]=pixel(i);
            return;
        }
        boolean hud=mode.equals("buildhud");
        for(String[] f:Config.FEATURES){
            String id=f[1];
            boolean widget=id.startsWith("hud_")||Set.of("foodmeter","liquidlife","xpflow","liquidchat","scorestyle","hotbarplus","barmagnify","island","hitbearing").contains(id);
            if(hud?widget:ShaderShelf.group(id)!=0||id.startsWith("nova"))layers.add(f);
        }
        layers.sort(Comparator.comparingInt(ShaderShelf::order));
        StudioScreen.preview=Map.of();
    }
    private static int pixel(int i){
        int x=Math.abs(i%11-5),y=Math.abs(i/11-5);
        return Config.inks.getOrDefault("aim_"+i,((x==0||y==0)&&x+y<5&&x+y!=1)?1:0);
    }
    static void reticle(DrawContext g,MinecraftClient mc){
        if(mc.player==null||mc.player.isSpectator()||mc.currentScreen!=null||!mc.options.getPerspective().isFirstPerson())return;
        int size=Config.setting("reticlelab","size");
        int x=(g.getScaledWindowWidth()-11*size)/2,y=(g.getScaledWindowHeight()-11*size)/2;
        for(int i=0;i<121;i++){
            int col=pixel(i);if(col<=0||col>=colors.length)continue;
            int u=x+i%11*size,v=y+i/11*size;
            g.fill(u,v,u+size,v+size,colors[col]);
        }
    }
    private void arm(){signal=false;when=System.nanoTime()+ThreadLocalRandom.current().nextLong(950,3100)*1_000_000L;}
    @Override public boolean shouldPause(){return false;}
    @Override public void renderBackground(DrawContext g,int x,int y,float d){}
    @Override public void close(){client.setScreen(parent);}
    @Override public void removed(){
        StudioScreen.preview=null;
        if(mode.equals("studio")&&!forgeSaved)for(int i=0;i<PARAMS.length;i++)Config.setSettingQuiet("fxforge",PARAMS[i],baseline[i]);
    }
    private void label(DrawContext g,String s,int x,int y,int w,int c){
        String line=Ui.trim(textRenderer,s,w-4);
        Ui.draw(g,textRenderer,line,x+(w-Ui.w(textRenderer,line))/2,y,c,false);
    }
    private void button(DrawContext g,String s,int x,int y,int w,boolean on){
        if(on)Ui.themeBand(g,x,y,w,19,6,Config.theme(),.86F);
        else LiquidUI.surface(g,x,y,w,19,6,0xed252b42);
        label(g,s,x,y+5,w,-1);
    }
    private int rows(){return Math.clamp((height-84)/22,3,10);}
    private int pages(){return Math.max(1,(layers.size()+rows()-1)/rows());}
    @Override public void render(DrawContext g,int mx,int my,float delta){
        if(mode.equals("react")){
            int x=width/2,y=height/2;
            LiquidUI.panel(g,x-135,y-91,270,182,14,0xf2111527);
            label(g,"REACTION   /   "+attempts+" из 5",x-130,y-76,260,Config.uiAccent());
            boolean ready=System.nanoTime()>=when;
            if(ready&&!signal){signal=true;when=System.nanoTime();}
            int color=attempts==5?Config.uiAccent():ready?0xff59f7aa:0xffec648c;
            Ui.rrect(g,x-37,y-46,74,74,37,(color&0xffffff)|0x30000000);
            Ui.rrect(g,x-28,y-37,56,56,28,color);
            label(g,attempts==5?"Ещё":ready?"ЖМИ":"Жди",x-40,y-13,80,0xff101525);
            label(g,feedback,x-130,y+39,260,-1);
            label(g,attempts==5?"ЛКМ  ·  ещё 5 попыток":"ЛКМ  ·  ответ     Esc  ·  выйти",x-130,y+65,260,0xffadb6d1);
            return;
        }
        if(mode.equals("aim")){
            int x=width/2-91,y=height/2-102;
            LiquidUI.panel(g,x,y,182,204,12,0xf512162a);
            label(g,"ПКМ ластик  ·  Ctrl+Z",x,y+9,182,-1);
            for(int i=0;i<121;i++){
                int u=x+36+i%11*10,v=y+25+i/11*10;
                Ui.rrect(g,u,v,9,9,2,pixels[i]==0?0xff2c334a:colors[pixels[i]]);
            }
            for(int i=1;i<=6;i++){
                Ui.rrect(g,x+21+(i-1)*24,y+145,17,17,8,colors[i]);
                if(i==ink)Ui.ring(g,x+19+(i-1)*24,y+143,21,21,10,-1);
            }
            button(g,"Очистить",x+9,y+175,74,false);button(g,"Применить",x+88,y+175,85,true);
            return;
        }
        boolean before=org.lwjgl.glfw.GLFW.glfwGetKey(client.getWindow().getHandle(),32)==1;
        if(before!=compare){compare=before;StudioScreen.preview=compare?Map.of():Map.copyOf(changes);}
        LiquidUI.panel(g,6,6,133,19,6,0xe3121628);
        label(g,compare?"До изменений":"Пробел · сравнить",6,11,133,-1);
        if(mode.equals("studio")&&width>=310&&height>=160)forgePanel(g);
        int x=width-157,y=12;
        page=Math.min(page,pages()-1);
        LiquidUI.panel(g,x-6,y-5,156,rows()*22+67,11,0xee101528);
        label(g,mode.equals("buildhud")?"HUD Constructor":"Visual Studio",x,y+3,144,-1);
        for(int i=0;i<rows();i++){
            int k=page*rows()+i;if(k>=layers.size())break;
            String[] f=layers.get(k);
            button(g,f[2],x,y+18+i*22,144,Config.get(f[1]));
        }
        int bottom=y+18+rows()*22;
        button(g,"‹",x,bottom,31,false);label(g,(page+1)+" / "+pages(),x+32,bottom+5,80,-1);button(g,"›",x+113,bottom,31,false);
        button(g,"Отмена",x,bottom+22,65,false);button(g,mode.equals("buildhud")?"Двигать":"Сохранить",x+68,bottom+22,76,true);
    }
    @Override public boolean mouseScrolled(double x,double y,double dx,double dy){
        page=Math.clamp(page-(int)Math.signum(dy),0,pages()-1);return true;
    }
    @Override public boolean mouseClicked(Click click,boolean twice){
        int x=(int)click.x(),y=(int)click.y();
        if(mode.equals("react")){
            if(click.button()!=0)return true;
            if(attempts==5){attempts=total=0;best=99999;feedback="Следи за кругом";}
            else if(!signal)feedback="Слишком рано · попробуй снова";
            else{
                int ms=(int)((System.nanoTime()-when)/1_000_000);
                best=Math.min(best,ms);total+=ms;attempts++;
                feedback=ms+" мс · среднее "+total/attempts+" · рекорд "+best;
            }
            arm();return true;
        }
        if(mode.equals("aim")){
            x-=width/2-91;y-=height/2-102;
            if(x>=36&&x<146&&y>=25&&y<135){remember();pixels[(y-25)/10*11+(x-36)/10]=click.button()==1?0:ink;}
            if(x>=21&&x<165&&y>=143&&y<164)ink=1+(x-21)/24;
            if(y>=175&&y<194){
                if(x>=9&&x<83){remember();Arrays.fill(pixels,0);}
                if(x>=88&&x<173&&Arrays.stream(pixels).anyMatch(n->n>0)){
                    for(int i=0;i<121;i++)Config.inks.put("aim_"+i,pixels[i]);
                    Config.applyLayers(Map.of("reticlelab",true));close();
                }
            }
            return true;
        }
        if(mode.equals("studio")&&!compare&&width>=310&&height>=160&&x>=10&&x<137&&y>=height-112&&y<height-7){
            int i=(y-height+112)/21;
            if(x<28||x>=117){
                int v=Config.setting("fxforge",PARAMS[i])+(x<28?-1:1)*(i==1||i==2?5:1);
                Config.setSettingQuiet("fxforge",PARAMS[i],i==0||i==4?Math.floorMod(v,4):i==1?Math.clamp(v,25,350):i==2?Math.clamp(v,0,300):Math.clamp(v,1,8));
                changes.put("fxforge",true);StudioScreen.preview=Map.copyOf(changes);
            }
            return true;
        }
        x-=width-157;y-=30;
        if(x<0||x>=144||y<0)return true;
        if(y<rows()*22){
            int k=page*rows()+y/22;
            if(!compare&&k<layers.size()&&y%22<19){
                String id=layers.get(k)[1];boolean on=!Config.get(id);
                if(on)for(String group:new String[]{"galaxyhand liquidglass prismforge","dynamicsky skyfx"}){
                    var ids=List.of(group.split(" "));
                    if(ids.contains(id))for(String other:ids)changes.put(other,false);
                }
                changes.put(id,on);StudioScreen.preview=Map.copyOf(changes);
            }
        }else if(y<rows()*22+19){
            if(x<31||x>=113)page=Math.floorMod(page+(x<31?-1:1),pages());
        }else if(y>=rows()*22+22&&y<rows()*22+41){
            if(x<65)close();
            else if(x>=68){
                StudioScreen.preview=null;
                if(mode.equals("buildhud")){
                    var screen=new StudioScreen(parent,true);
                    client.setScreen(screen);
                    screen.stage(changes);
                }else{forgeSaved=true;Config.applyLayers(changes);close();}
            }
        }
        return true;
    }
}
