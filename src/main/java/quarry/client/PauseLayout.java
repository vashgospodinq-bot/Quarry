package quarry.client;

/** Logical coordinates shared by drawing, keyboard focus and hit tests. */
record PauseLayout(boolean wide,float scale,float x,float y) {
    static final int HEIGHT=258;
    static final int[] ORDER={0,1,2,3,5,4,6};
    static PauseLayout fit(int w,int h){
        boolean wide=w>=400 && w>=h*1.18;
        int span=wide?472:226;
        float fit=Math.min((w-6F)/(span+18),(h-6F)/(HEIGHT+16));
        float s=Math.max(.01F,Math.min(fit,Math.max(.67f,Math.min(.812F,fit*.546F))));
        return new PauseLayout(wide,s,(w-span*s)/2,(h-HEIGHT*s)/2);
    }
    int left(int i){return i==6?(wide?307:147):i==4?116:0;}
    int top(int i){return switch(i){case 0->54;case 1->104;case 2->144;case 3->184;case 6->wide?4:2;default->226;};}
    int width(int i){return i==6?(wide?108:79):i>=4?110:226;}
    int height(int i){return i==6?23:i>=4?30:i==0?44:34;}
    int radius(int i){return i==0?12:i>=4?8:10;}
    int hit(double mx,double my){
        for(int i:ORDER)if(Petal.inside((mx-x)/scale-left(i),(my-y)/scale-top(i),width(i),height(i),radius(i)))return i;
        return -1;
    }
    int sx(int u){return Math.round(x+u*scale);}
    int sy(int v){return Math.round(y+v*scale);}
}
