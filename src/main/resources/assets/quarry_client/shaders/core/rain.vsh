#version 330
layout(std140) uniform Storm {
    mat4 View;
    vec4 Weather;
    vec4 Region;
    vec4 Aqua, Air, Field, Tree;
    vec4 Detail;
    mat4 ProjMat;
    vec4 Climate;
    vec4 Tiles[900];
    vec4 Studio;
    vec4 Frost;
    vec4 Ocean;
    vec4 Touch,Season26,Hydro;
    vec4 Marks[48];
};
flat out int shore;
out vec2 uv;
flat out int material;
out vec3 relative;
flat out vec4 controls;
flat out vec4 bounds;
flat out vec4 impacts;
flat out vec2 phase;
flat out float opacity;
flat out int layer;

vec3 hash(vec2 p){
    vec3 v=fract(vec3(p.xyx)*vec3(.1031,.1030,.0973));
    v+=dot(v,v.yzx+33.33);
    return fract((v.xxy+v.yzz)*v.zyx);
}
// Independent streams for acceptance, timing and speed. Never gate on the phase.
float stream(vec2 cell,uint salt){
    uint x=uint(cell.x)+4096u*uint(cell.y)+salt;
    x^=x>>16u; x*=0x7feb352du; x^=x>>15u; x*=0x846ca68bu; x^=x>>16u;
    return float(x>>8u)*(1./16777216.);
}
void main(){
    if(Tree.w<0.){
        int start=3*(gl_VertexID/6);
        int vertex=gl_VertexID%6;
        int corner=vertex<3?vertex:(vertex==3?0:vertex-2);
        uv=vec2(corner==1||corner==2?1.:0.,corner>=2?1.:0.);
        vec4 depth=Tiles[start+1];
        float side=Tiles[start].w;
        vec2 offset=side==0.?uv:(side==1.?vec2(uv.x,0.):vec2(0.,uv.x));
        relative=Tiles[start].xyz+vec3(.25*offset.x,depth[corner],.25*offset.y);
        layer=side==0.?6:7;
        impacts=Tiles[start+2];
        controls=depth;
        gl_Position=ProjMat*View*vec4(relative,1.);
        return;
    }
    if(gl_VertexID>=27000){
        int k=gl_VertexID-27000;
        vec2 screen=vec2(k==1?3.:-1.,k==2?3.:-1.);
        relative=transpose(mat3(View))*vec3(screen.x/ProjMat[0][0],screen.y/ProjMat[1][1],-1.);
        layer=5;
        gl_Position=vec4(screen,1.,1.);
        return;
    }
    int stride=Tree.w==6.?6:30;
    layer=(gl_VertexID%stride)/6;
    vec4 tile=Tiles[gl_VertexID/stride];
    shore=int(tile.w);
    material=shore>=6?2:shore;
    gl_Position=vec4(2.,2.,2.,1.);
    if(layer==0 && material==0)return;
    if((layer==1 || layer==2) && Weather.y<=0. && Detail.w<=0.)return;
    float dist=length(tile.xz+.5);
    opacity=1.-smoothstep(Region.z*.8,Region.z,dist);
    if(opacity<.001)return;
    if(layer>=3 && (dist>24. || material<3 || material==5))return;
    int ix=gl_VertexID%6;
    uv=vec2(ix==1 || ix==2 || ix==4?1.:0.,ix==2 || ix==4 || ix==5?1.:0.);
    vec2 cell=mod(floor(tile.xz+Region.xy+.5),4096.);
    vec3 a=hash(cell),b=hash(cell+vec2(31.7,7.1));
    impacts=.25+.5*vec4(a.xy,b.xy);
    vec2 seed=vec2(stream(cell,17u),stream(cell,23050769u));
    vec2 rate=vec2(stream(cell,50100733u),stream(cell,81111119u));
    vec2 enable=vec2(stream(cell,121000003u),stream(cell,150000011u));
    // Whole cycles over the 4096 second clock prevent a burst at wraparound.
    vec2 cycles=round((.91+.68*rate)*Climate.z*4096.);
    phase=fract(Weather.x*(cycles/4096.)+seed);
    if(enable.x>max(Weather.y,Detail.w))phase.x=-1.;
    if(enable.y>max(Weather.y,Detail.w))phase.y=-1.;
    controls=Weather;
    bounds=Region;
    if(layer==0){
        if(material==2 && fract(tile.w)>.01)phase.x=-3.-round(fract(tile.w)*32.-1.);
        float lift=Climate.w>0. && material!=2 && material!=5?.0016:.003;
        relative=tile.xyz+vec3(uv.x,lift+max(0.,length(tile.xz+uv)-6.)*.00012,uv.y);
        if(material==2 && Aqua.x>0.){
            vec2 worldXZ=relative.xz+Region.xy;
            float swell=sin(worldXZ.x*1.13+worldXZ.y*.52+Weather.x*1.9)
                       +.53*cos(worldXZ.y*1.76-Weather.x*1.4);
            relative.y+=Aqua.x*(.055+.031*swell);
        }
    }else if(layer<3){
        float p=layer==1?phase.x:phase.y;
        if(p<0.)return;
        vec2 center=tile.xz+(layer==1?impacts.xy:impacts.zw);
        vec2 across=normalize(vec2(-center.y,center.x)+vec2(.0001));
        float base=max(tile.y,-6.);
        if(Detail.w>0.){
            float flake=layer==1?seed.x:seed.y;
            float t=Weather.x;
            float h=fract(flake-t*(.056+.057*a.y)*Climate.z)*16.;
            float r=.063+.094*flake+.0018*dist;
            center+=vec2(.52*sin(t*.73+flake*47.),.33*cos(t+flake*32.))-Climate.xy*h*.23;
            if(Season26.w>0.){
                vec2 q=(cell+impacts.xy)*.69-Climate.xy*t*.71;
                float spin=t*1.39+sin(q.x)+cos(q.y*1.7)+flake*6.28;
                float vortex=(1.-smoothstep(.0,5.,h))*Season26.w;
                center+=vec2(sin(spin),cos(spin))*vortex*(.4+.67*flake);
                h+=.62*vortex*sin(spin*1.3)*smoothstep(0.,.82,h);
            }
            center+=across*(uv.x-.5)*r;
            relative=vec3(center.x,base+h+(uv.y-.5)*r,center.y);
            opacity*=smoothstep(4.,10.,dist)*smoothstep(.0,1.,h)*(1.-smoothstep(13.,16.,h));
        }else{
        float h=(1.-p)*15.;
        float rise=h+uv.y*(.42+.43*(layer==1?rate.x:rate.y)+.006*dist);
        vec2 xz=center-Climate.xy*rise+across*(uv.x-.5)*(.030+dist*.00165);
        relative=vec3(xz.x,base+rise,xz.y);
        opacity*=smoothstep(.22,1.4,length(xz))*(1.-smoothstep(11.,15.,h));
        }
    }else{
        opacity*=1.-smoothstep(15.,24.,dist);
        bool grass=material==3;
        if(grass&&Climate.w>.3)return;
        float strength=grass?(layer==3?Field.x:Field.z):(layer==3?Field.w:Tree.y);
        if(strength==0. || (layer==4 && a.z>(grass?.24:.35)))return;
        opacity*=strength;
        float wind=sin(Weather.x*2.2+dot(cell,vec2(.54,.34))+a.x);
        vec2 center=tile.xz+(layer==3?a.xy:b.xy)*.6+.2;
        float y=tile.y+uv.y*(layer==3?.19+.18*b.y:.42);
        float gust=sin(dot(cell,vec2(.13,.06))-Weather.x*1.45);
        center.x+=wind*.1*uv.y*uv.y;
        center+=Detail.z*Climate.xy*(.56+.24*gust)*uv.y*uv.y;
        if((Detail.z>1.5 || Frost.z>.5) && grass && abs(tile.y)<2.35){
            float nearby=1.-smoothstep(.15,1.25,length(center));
            center+=normalize(center+.0001)*nearby*.39*uv.y;
            y-=nearby*.17*uv.y;
        }
        if(grass&&Touch.y>0.){
            vec2 bend=vec2(0.);
            for(int j=0;j<24;j++){
                if(float(j)>=Hydro.x)break;
                vec4 mark=Marks[2*j],body=Marks[2*j+1];
                if(abs(mark.y-tile.y)>.38||body.z>.5)continue;
                vec2 d=tile.xz+(layer==3?a.xy:b.xy)*.6+.2-mark.xz;
                float amount=(1.-smoothstep(.06,.43+body.y,length(d)))*body.x;
                bend+=d/max(.13,length(d))*amount*exp(-3.5*mark.w)*cos(mark.w*6.4);
            }
            float magnitude=length(bend);
            float pressure=Touch.y*min(magnitude,1.)*uv.y;
            center+=bend/max(.001,magnitude)*.36*pressure;
            y-=.18*pressure;
        }
        float width=layer==3?.55:.25;
        if(!grass && layer==4){
            float age=fract(Weather.x*.25+a.y);
            center=tile.xz+.5+vec2(cos(a.x*6.28),sin(a.x*6.28))*(.6+age)+.16*wind;
            center+=Detail.z*Climate.xy*age*4.;
            y=tile.y+.18-age*4.+uv.y*.16;
            opacity*=sin(age*3.14159);
            width=.18;
        }
        relative=vec3(center.x,y,center.y);
        relative.xz+=normalize(vec2(-center.y,center.x)+.0001)*(uv.x-.5)*width;
    }
    gl_Position=ProjMat*View*vec4(relative,1.);
    if(layer==0)gl_Position.z-=min(.000025,gl_Position.w*.00000055);
}
