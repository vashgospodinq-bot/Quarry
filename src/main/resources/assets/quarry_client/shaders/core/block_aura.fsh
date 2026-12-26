#version 330
layout(std140) uniform AuraData {
    mat4 inv, vp;
    vec4 screen, origin, mode, style, control, fillColor, reservedA, reservedB;
    vec4 palette[7];
    vec4 bounds[48];
};
out vec4 fragColor;
const float TAU=6.283185307;
float t=0., density=1.;
int quality=1;
float hash(vec3 p){
    p=fract(p*.1031);p+=dot(p,p.yzx+33.33);return fract((p.x+p.y)*p.z);
}
float h(vec2 p){return hash(vec3(p,7.));}
float noise(vec3 p){
    vec3 i=floor(p),u=fract(p);u=u*u*(3.-2.*u);
    vec3 x=vec3(1,0,0),y=x.zxy,z=x.yzx;
    return mix(mix(mix(hash(i),hash(i+x),u.x),mix(hash(i+y),hash(i+x+y),u.x),u.y),
               mix(mix(hash(i+z),hash(i+x+z),u.x),mix(hash(i+y+z),hash(i+x+y+z),u.x),u.y),u.z);
}
float fbm(vec3 p){
    float f=0.,a=.55,n=0.;
    for(int i=0;i<5;i++){
        if(i>=quality+2)break;
        f+=a*noise(p);n+=a;
        p=p.yzx*2.08+vec3(3.1,1.7,7.8);a*=.47;
    }
    return f/n;
}
vec3 ramp(float k){
    if(mode.y==1.||mode.x==5.)return .58+.42*cos(TAU*(k+.05*t+vec3(0,.66,.33)));
    float f=fract(k)*mode.z;
    int i=int(f);
    return mix(palette[i].rgb,palette[(i+1)%int(mode.z)].rgb,smoothstep(.0,1.,fract(f)));
}
float bright(vec3 c){return smoothstep(.0,.28,max(c.r,max(c.g,c.b)));}
float stroke(float d,float w,float aa){return 1.-smoothstep(w,w+aa,abs(d));}
float stars(vec2 uv,float k,float aa){
    vec2 p=uv*k,c=floor(p);float r=h(c);
    vec2 q=abs(fract(p)-.19-.62*vec2(h(c+4.7),h(c+9.2)));
    float tw=.65+.35*sin(t*(.9+r*3.)+r*74.);
    float size=.013+.046*pow(r,5.);
    float a=max(.001,aa*k);
    float point=stroke(length(q),size,a)*min(1.,size*2./a);
    float rays=exp(-min(q.x,q.y)*95.-length(q)*9.)*step(.76,r);
    return tw*(point+1.5*rays+exp(-length(q)*17.)*.5)*step(.32,r);
}
float web(vec2 uv,float aa){
    vec2 p=uv-.5+vec2(.018,-.04);
    float r=length(p),a=atan(p.y,p.x);
    float count=floor(9.+density*7.);
    float k=(a+.07*sin(3.*a)+.035*sin(7.*a)+.08*r)*count/TAU;
    float f=fract(k);
    float strand=min(f,1.-f)*r*TAU/count;
    float d=r*(1.+.095*sin(3.*a)+.06*sin(5.*a)+.086*4.*f*(1.-f));
    float rings=6.+density*5.;
    float arc=abs(fract(d*rings+.5)-.5)/rings;
    float dist=min(strand,arc);
    return (.8*stroke(dist,.0008,aa)+.23*exp(-dist*140.))*(.85+.85*pow(.5+.5*cos(35.*d-3.*t+sin(a)),6.));
}
float hexes(vec2 p,float aa){
    float zoom=4.+density*3.;
    p*=zoom;
    vec2 cell=vec2(1.,1.73205);
    vec2 a=mod(p,cell)-cell*.5,b=mod(p+cell*.5,cell)-cell*.5;
    vec2 g=dot(a,a)<dot(b,b)?a:b;
    float spark=pow(.5+.5*cos(dot(p-g,vec2(.87,.61))-.9*t+2.*h(floor((p-g)*2.+.5))),5.);
    vec2 v=abs(g);
    float d=.5-max(dot(v,vec2(.5,.866025)),v.x);
    return (.68+.66*spark)*stroke(d,.006,aa*zoom)+.22*exp(-d*14.)+.15*spark;
}
float circuit(vec2 uv,float aa){
    float z=4.+density*3.;
    vec2 p=uv*z,i=floor(p),q=fract(p)-.5;
    float r=h(i);
    if(r<.5)q=q.yx;
    float a=min(length(q-vec2(clamp(q.x,-.5,.0),0)),length(q-vec2(0,clamp(q.y,0.,.5))));
    if(r>.74)a=abs(q.y);
    float node=stroke(length(q)-.106,.012,aa*z)*step(.52,r);
    float pulse=pow(.5+.5*cos(t*3.+dot(p,vec2(-2.,2.))),10.);
    return max(node,stroke(a,.009,z*aa)*(.55+1.35*pulse))+.45*exp(-length(q)*13.);
}
vec3 material(int m,vec3 pos,vec2 face,float aa,vec3 c,out float mask){
    vec3 p=(pos-.5)*control.y;
    vec2 uv=(face-.5)*control.y+.5;
    float energy=bright(c);
    float glow=0.; mask=1.;
    if(m==1)return ramp(.25+.025*t);
    if(m==6){
        vec2 v=uv-.5;
        float r=length(v),angle=atan(v.y,v.x+.000001);
        float arm=pow(.5+.5*cos(3.*angle+17.*r-t+1.5*noise(p*6.)),4.);
        float disk=exp(-4.4*r)*(.35+arm*2.4);
        float core=exp(-16.*r),st=stars(uv,18.+density*5.,aa);
        mask=clamp(.1+disk+core+st,0.,1.);
        return .11*c+ramp(r-.08*t)*disk+energy*(core+st);
    }
    if(m==2||m==7||m==17||m==19){
        // A single continuous volume, sampled on each face in block space.
        vec3 q=p*(1.28+.24*density)+vec3(.055,-.036,.048)*t;
        vec3 w=vec3(fbm(q+.09*t),fbm(q.yzx+4.7-.05*t),noise(q.zxy+1.3));
        float n=fbm(q+1.25*(w-.5));
        float phase=4.9*n+dot(q,vec3(.48,.26,.38))+.08*t;
        float band=.5+.5*sin(TAU*phase*.53);
        float highlight=pow(band,6.);
        if(m==17)return mix(.12*c,c*1.35,pow(1.-abs(n*2.-1.),5.))+vec3(1.,.32,.015)*energy*pow(1.-abs(n*2.-1.),20.);
        if(m==19)return c*(.42+.65*n)+energy*vec3(.72,.91,1.)*pow(1.-abs(sin(phase*9.+t)),4.);
        if(m==7)return mix(c,ramp(n+.1*t),band)*(.6+.5*band)+energy*.58*highlight;
        vec3 base=ramp(.48*band+.14*n+.07*sin(q.x+t*.4));
        return mix(base*1.09,vec3(1.,.95,1.),energy*(.78*highlight+.14*band));
    }
    if(m==3)glow=web(uv,aa);
    else if(m==12)glow=stars(uv,10.+density*5.,aa)+.44*stars(uv+5.,24.+density*6.,aa);
    else if(m==14)glow=hexes(uv,aa);
    else if(m==15)glow=circuit(uv,aa);
    else if(m==13||m==24||m==4){
        vec3 q=p*(1.8+density*.45)+vec3(.03,.04,-.025)*t;
        float a=fbm(q),b=fbm(q*2.+a*1.8);
        if(m==24)return c*(.05+1.32*pow(1.-abs(b*2.-1.),14.));
        if(m==4)return c*(.2+1.2*pow(.5+.5*sin(q.y*6.+a*9.+t),3.));
        float cloud=smoothstep(.22,.78,a*.5+b*.5);
        float st=stars(uv,17.,aa)+.45*stars(uv+4.,36.,aa);
        mask=clamp(.12+cloud+st,0.,1.);
        return mix(c,ramp(b+.12*t),.45)*(.16+1.13*cloud)+energy*(.46*pow(cloud,4.)+st);
    }else if(m==8)return c*(.7+.3*cos(t*2.8));
    else if(m==9)glow=.34+.5*step(.52,fract(p.y*35.+t))+.6*pow(.5+.5*sin(5.*p.y-t),10.);
    else if(m==10){
        vec2 f=fract(uv*5.);
        float d=min(min(f.x,f.y),abs(f.x+f.y-1.));
        glow=.38+.33*sin(floor(uv.x*5.)+floor(uv.y*5.)*3.+t)+stroke(d,.013,aa*5.);
    }else if(m==11){
        vec2 cell=floor(uv*vec2(22.,33.));
        glow=step(.42,h(cell))*exp(-fract(uv.y+.35*t+h(vec2(cell.x,1.)))*5.)*2.;
    }else if(m==16){
        vec2 q=uv-.5;float r=length(q);
        float swirl=sin(4.*atan(q.y,q.x)+18.*r-2.*t);
        return c*smoothstep(.11,.16,r)*(.37+.29*swirl+1.2*exp(-abs(r-.17)*48.));
    }else if(m==18){
        for(int i=0;i<3;i++){
            float x=.5+.46*(fbm(vec3(uv.y*4.,floor(t*6.),1.))-.5);
            if(i>0)x+=(float(i)*2.-3.)*max(0.,uv.y-.3)*.51+.05*noise(vec3(uv.y*23.,t,float(i)));
            glow+=exp(-abs(uv.x-x)*76.);
        }
    }else if(m==20)glow=noise(floor(vec3(uv*64.,t*8.)));
    else if(m==21){
        vec2 q=uv-.5;
        for(int i=0;i<4;i++){q=fract(q*1.7+.5)-.5;glow+=.42*exp(-abs(length(q)-.25-.1*sin(t+float(i)))*34.);}
    }else if(m==22){
        float y=.5+.54*sin(2.7*t);
        float d=abs(pos.y-y);
        float core=1.-smoothstep(.021,.04+aa,d);
        float halo=exp(-d*10.);
        float after=exp(-d*6.)*step(0.,(y-pos.y)*cos(2.7*t));
        mask=clamp(.12+core+.87*halo+.48*after,0.,1.);
        return c*(.15+1.45*halo+.77*after)+vec3(.8,.94,1.)*core;
    }
    else if(m==23)glow=.15+pow(.5+.5*cos(length(uv-.5)*39.-4.*t),6.);
    else return c;
    mask=clamp(.08+glow,0.,1.);
    return c*(.31+glow)+energy*.38*pow(clamp(glow,0.,1.),3.);
}
vec2 faceUV(vec3 p,vec3 n){
    return n.x>.5?p.zy:n.y>.5?p.xz:p.xy;
}
float edgeDist(vec3 p,vec3 lo,vec3 hi){
    vec3 e=min(abs(p-lo),abs(hi-p));
    return max(min(e.x,e.y),min(max(e.x,e.y),e.z));
}
void main(){
    t=screen.w;density=control.z/12.;quality=int(mode.w);
    vec4 hpos=inv*vec4(gl_FragCoord.xy/screen.xy*2.-1.,.5,1.);
    vec3 d=normalize(hpos.xyz/hpos.w);
    vec3 rd=1./mix(d,vec3(.000001),lessThan(abs(d),vec3(.000001)));
    vec3 ro=-origin.xyz,lo=vec3(0),hi=vec3(1),normal=vec3(0);
    float front=1e6,back=0.,fringe=1e6,nearT=1e6;
    for(int i=0;i<24;i++){
        if(i>=int(origin.w))break;
        vec3 a=bounds[i*2].xyz,b=bounds[i*2+1].xyz;
        vec3 v=(a-ro)*rd,w=(b-ro)*rd;
        vec3 q=min(v,w),z=max(v,w);
        float f=max(max(q.x,q.y),q.z),r=min(min(z.x,z.y),z.z);
        if(r<.01)continue;
        if(f<=r&&f>.01&&f<front){
            front=f;back=r;lo=a;hi=b;
            normal=step(vec3(f),q);
        }else if(f>r&&style.w>0.){
            float u=clamp(dot((a+b)*.5-ro,d),r,f);
            vec3 p=ro+d*u;
            float dist=length(p-clamp(p,a,b))/max(.00001,u*screen.z);
            if(dist<fringe){fringe=dist;nearT=u;}
        }
    }
    bool outside=front>1e5;
    if(outside&&(fringe>17.||style.w<=0.))discard;
    float hit=outside?nearT:front;
    vec4 clip=vp*vec4(d*max(.01,hit-.003),1.);
    gl_FragDepth=clamp(.5+.5*clip.z/clip.w,0.,1.);
    vec3 pos=ro+d*hit;
    float px=max(.00001,hit*screen.z);
    float dist=outside?fringe:edgeDist(pos,lo,hi)/px;
    float rear=outside?1e5:edgeDist(ro+d*back,lo,hi)/max(.00001,back*screen.z);
    float width=style.z;
    float core=outside?0.:max(stroke(dist,width,.95),.68*stroke(rear,width*.55,.95));
    float halo=(exp(-dist*.34)+.14*exp(-dist*.115))*style.w;
    vec3 c=ramp(dot(pos,vec3(.37,.24,-.29))+.12+.025*t);
    float mask=1.;vec3 fill=vec3(0);
    if(!outside&&style.x>0.){
        fill=material(int(mode.x),pos,faceUV(pos,normal),min(.12,px*control.y/max(.12,dot(abs(d),normal))),c,mask);
        if(fillColor.w>.5)fill=fillColor.rgb*max(.15,dot(fill,vec3(.33)));
    }
    float a=outside?0.:style.x*mix(mask,1.,step(.999,style.x));
    float lineAlpha=clamp(core+.65*halo,0.,1.)*style.y;
    float alpha=lineAlpha+a*(1.-lineAlpha);
    if(alpha<.002)discard;
    vec3 line=mix(c,vec3(1),bright(c)*.55*core)+c*.34*halo;
    fragColor=vec4(control.x*(line*lineAlpha+fill*a*(1.-lineAlpha))/alpha,alpha*control.w);
}
