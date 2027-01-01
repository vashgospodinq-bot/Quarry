package quarry.client;

import net.minecraft.client.gui.*;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;

final class CanvasText extends Screen {
    private static final String[] TOKENS={"{fps}","{hp}","{speed}","{xyz}","{name}","{combo}"};
    private final Screen parent;
    private final int slot;
    private TextFieldWidget field;
    private int x,y,w;
    private boolean error;

    CanvasText(Screen parent,int slot){
        super(Text.literal("HUD Canvas"));this.parent=parent;this.slot=slot;
    }

    @Override protected void init(){
        String initial=field==null?FieldKit.read("canvas."+slot):field.getText();
        if(field==null&&initial.isBlank()&&slot==1)initial="{fps} FPS  ·  {hp} HP";
        w=Math.min(width-32,330);x=(width-w)/2;y=(height-162)/2;
        field=new TextFieldWidget(textRenderer,x,y+28,w,22,Text.literal("Строка "+slot));
        field.setMaxLength(100);
        field.setText(initial.equals("-")?"":initial);
        addDrawableChild(field);setInitialFocus(field);
    }

    @Override public void renderBackground(DrawContext g,int x,int y,float dt){}
    private void key(DrawContext g,String label,int a,int b,int span,int mx,int my,boolean accent){
        boolean hover=mx>=a&&mx<a+span&&my>=b&&my<b+20;
        int ink=Look.accent(Config.uiAccent());
        Ui.rrect(g,a,b,span,20,6,Ui.lerp(0xff212435,ink,hover?.56f:accent?.36f:0));
        g.drawCenteredTextWithShadow(textRenderer,label,a+span/2,b+6,-1);
    }
    @Override public void render(DrawContext g,int mx,int my,float t){
        Ui.rrect(g,x-12,y-9,w+24,180,13,0xf70d0f1c);
        Ui.ring(g,x-12,y-9,w+24,180,13,0x55bda9ff);
        Ui.draw(g,textRenderer,"HUD Canvas   /   строка "+slot,x,y+7,-1,false);
        Ui.draw(g,textRenderer,field.getText().length()+" / 100",x+w-55,y+7,0xffb8bdd6,false);
        for(int i=0;i<6;i++)key(g,TOKENS[i],x+(i%3)*(w/3),y+57+24*(i/3),w/3-3,mx,my,false);
        String preview=Supernova.format(client,field.getText());
        if(preview.isBlank())preview="Строка скрыта";
        Ui.draw(g,textRenderer,error?"Ошибка сохранения":Ui.trim(textRenderer,preview,w),x,y+112,error?0xffff8888:0xffcebaff,false);
        key(g,"Отмена",x,y+135,w/3-3,mx,my,false);
        key(g,"Очистить",x+w/3,y+135,w/3-3,mx,my,false);
        key(g,"Готово",x+2*(w/3),y+135,w/3-3,mx,my,true);
        super.render(g,mx,my,t);
    }
    private void save(){
        String s=field.getText().strip();
        if(FieldKit.store("canvas."+slot,s.isEmpty()?"-":s))close();else error=true;
    }
    @Override public boolean mouseClicked(Click click,boolean twice){
        int u=(int)click.x()-x,v=(int)click.y()-y;
        if(click.button()==0&&u>=0&&u<3*(w/3)&&u%(w/3)<w/3-3){
            int i=u/(w/3);
            if(v>=57&&v<105&&(v-57)%24<20){
                String token=TOKENS[i+3*((v-57)/24)];
                if(field.getText().length()+token.length()<=100)field.write(token);
                setFocused(field);return true;
            }
            if(v>=135&&v<155){
                if(i==0)close();else if(i==1){field.setText("");setFocused(field);}else save();
                return true;
            }
        }
        return super.mouseClicked(click,twice);
    }
    @Override public boolean keyPressed(KeyInput input){
        if(input.key()==257||input.key()==335){save();return true;}
        return super.keyPressed(input);
    }
    @Override public boolean shouldPause(){return false;}
    @Override public void close(){client.setScreen(parent);}
}
