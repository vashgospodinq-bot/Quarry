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
flat in int material;
flat in int shore;
in vec2 uv;
in vec3 relative;
flat in vec4 controls;
flat in vec4 bounds;
flat in vec4 impacts;
flat in vec2 phase;
flat in float opacity;
flat in int layer;
out vec4 fragColor;
float hash(vec2 v){
    vec3 p=fract(vec3(v.xyx)*.1031);
    p+=dot(p,p.yzx+33.33);
    return fract((p.x+p.y)*p.z);
}
float noise(vec2 p){
    vec2 i=floor(p),f=fract(p);
    f=f*f*(3.-2.*f);
    return mix(mix(hash(i),hash(i+vec2(1,0)),f.x),mix(hash(i+vec2(0,1)),hash(i+1.),f.x),f.y);
}
float wave(vec2 center,float age){
    float d=length(uv-center);
    float w=clamp(fwidth(d),.006,.033);
    float r=.247*sqrt(max(age,0.));
    float delta=d-r;
    float outer=1.-smoothstep(.002,w+.008,abs(delta));
    float inner=1.-smoothstep(.002,w+.005,abs(delta+.044));
    return step(0.,age)*(outer+.52*inner*smoothstep(.08,.2,age))*(1.-smoothstep(.12,.98,age));
}
float silk(vec2 p){
    return .58*noise(p)+.27*noise(p*2.13)+.15*noise(p*5.3);
}
float starDust(vec2 p){
    vec2 c=floor(p),d=fract(p)-.5;
    return smoothstep(.955,.995,hash(c))*exp(-dot(d,d)*55.);
}
vec3 spiral(vec2 p,float angle,vec3 tint){
    float c=cos(angle),s=sin(angle);
    p=mat2(c,s,-s,c)*p;p.y*=2.24;
    float r=length(p);
    float a=atan(p.y,p.x)+3.2*log(.034+r);
    float arms=pow(.5+.5*cos(2.*a),3.);
    float nebula=(.25+arms)*exp(-3.9*r)*(.48+silk(p*13.));
    return tint*nebula+vec3(1.,.84,.69)*exp(-31.*r);
}
vec4 astronomical(vec3 ray,float t,vec4 opts){
    vec3 col=vec3(0.);
    float a=t*.023,night=1.-smoothstep(.36,.95,Region.w);
    if(opts.x>0.){
        vec2 p=ray.xz/(1.+max(0.,ray.y));
        float cycle=fract(t/80.);
        float join=1.-smoothstep(.58,.84,cycle);
        float orbit=.31*(1.-smoothstep(.05,.66,cycle));
        float theta=6.2831853*(cycle+cycle*cycle);
        vec2 delta=orbit*vec2(cos(theta),sin(theta));
        vec2 base=(p-vec2(.32,-.14))*1.9;
        float fade=1.-smoothstep(.81,.99,cycle);
        vec3 pair=spiral(base+delta,.3+theta,vec3(.3,.48,1.))+spiral(base-delta,-.74-theta,vec3(1.,.34,.77));
        vec3 merged=spiral(base*.72,theta,vec3(1.,.68,.95));
        float shock=exp(-abs(length(base)-max(0.,cycle-.56)*2.4)*52.)*smoothstep(.54,.61,cycle)*join;
        col=mix(mix(merged,pair,join)+shock*vec3(.62,.79,1.),spiral(base+vec2(.31,0.),.3,vec3(.3,.48,1.))+spiral(base-vec2(.31,0.),-.74,vec3(1.,.34,.77)),1.-fade);
        col+=.54*starDust(p*236.);
        for(int i=0;i<3;i++){
            float ph=.092*t+2.0944*float(i);
            vec2 track=vec2(cos(ph),sin(ph));
            vec2 diff=p-vec2(.78,.47)*track;
            vec2 vel=normalize(vec2(-.78,.47)*track.yx);
            float age=clamp(-dot(diff,vel),0.,.09);
            col+=vec3(.69,.85,1.)*exp(-430.*length(diff+vel*age)-age*41.);
        }
        // Ring plane and front hemisphere in a common camera-facing basis.
        vec3 pole=normalize(vec3(.59,.52,-.83));
        if(dot(ray,pole)>.91 && night>0.){
            vec3 side=normalize(cross(pole,vec3(0.,1.,0.)));
            vec2 q=vec2(dot(ray,side),dot(ray,cross(side,pole)))*mat2(.94,.342,-.342,.94)/.126;
            float d=length(q);
            float radial=length(q*vec2(1.,3.42));
            float rim=exp(-11.*abs(d-1.));
            vec3 ice=vec3(.34,.57,1.);
            vec3 amber=vec3(1.,.58,.68);
            col+=ice*.43*rim;
            if(d<1.){
                vec3 n=vec3(q,sqrt(max(0.,1.-d*d)));
                float sun=max(0.,dot(n,normalize(vec3(-.86,.49,.19))));
                float bands=silk(vec2(q.x*1.8+t*.042,q.y*11.));
                vec3 gas=mix(ice,amber,smoothstep(.28,.73,bands+.08*sin(q.y*52.)));
                col=mix(col,gas*(.055+.98*sun)+rim*ice*.63,1.-smoothstep(.974,1.,d));
            }
            if(radial<2.35 && (q.y<0.||d>1.)){
                float dust=smoothstep(1.19,1.35,radial)*(1.-smoothstep(2.04,2.33,radial));
                dust*=smoothstep(.024,.069,abs(radial-1.81))*(.64+.21*sin(radial*80.)+.14*cos(radial*34.));
                col=mix(col,mix(amber,ice,smoothstep(1.5,2.,radial)),dust);
            }
        }
        col*=night*opts.x;
    }
    if(opts.y>0.){
        vec3 axis=normalize(vec3(-.42,.57,-.83)),right=normalize(cross(axis,vec3(0,1,0)));
        vec2 q=vec2(dot(ray,right),dot(ray,cross(right,axis)))*mat2(.96,-.28,.28,.96);
        float r=length(q);
        if(dot(ray,axis)>.7){
            vec2 warped=q*(1.-.0058/max(.002,r*r));
            float theta=atan(q.y,q.x);
            float disk=length(vec2(q.x,q.y*4.8));
            float arc=abs(r-.089-.032*sin(theta)*sin(theta));
            float hot=exp(-arc*145.)+.68*exp(-42.*abs(disk-.155));
            vec3 gas=mix(vec3(1.,.31,.12),vec3(.65,.34,1.),.5+.5*cos(theta-.6));
            gas*=.45+silk(vec2(42.*r,sin(theta*4.-t*.39)*.75));
            col+=gas*hot+vec3(.93,.87,1.)*exp(-590.*abs(r-.082))+.53*starDust(warped*280.)*(1.-smoothstep(.23,.45,r));
            float shadow=1.-smoothstep(.073,.08,r);
            col*=1.-shadow;
            return vec4(col,clamp(max(max(col.r,col.g),col.b)*1.8+shadow,0.,1.)*opts.y);
        }
    }
    return vec4(col,clamp(max(max(col.r,col.g),col.b)*1.4,0.,1.));
}
float cloudField25(vec3 q){
    float z=floor(q.z),f=fract(q.z);
    return mix(noise(q.xy+z*vec2(31.,53.)),noise(q.xy+(z+1.)*vec2(31.,53.)),f*f*(3.-2.*f));
}
float vapor25(vec2 x,float z){
    vec3 q=vec3(x,z*1.73);
    float mass=.61*cloudField25(q)+.27*cloudField25(q*2.13)+.12*cloudField25(q*5.16);
    return smoothstep(.31,.69,mass-.58*abs(z-.5));
}
vec4 skyLight(vec3 ray,float t){
    float h=max(0.,ray.y);
    vec2 p=ray.xz/(h+.22);
    float day=Region.w;
    float sunset=Air.w*exp(-h*5.)*(.65+.35*noise(p*1.2+.035*t));
    vec3 col=vec3(1.,.42,.26)*sunset;
    float alpha=.53*sunset;
    if(Air.z>0.){
        float band=exp(-9.*abs(dot(ray,normalize(vec3(.47,.35,-.7)))));
        float dust=silk(p*3.+.005*t);
        vec2 s=p*110.;
        float star=step(.985,hash(floor(s)))*(1.-smoothstep(.0,.23,length(fract(s)-.5)));
        float k=Air.z*(1.-.73*day)*(band*dust+star*(.8+.2*sin(t*2.+s.x)));
        col+=mix(vec3(.36,.18,.98),vec3(.8,.95,1.),clamp(star+dust*.45,0.,1.))*k;
        alpha+=k;
    }
    if(Air.y>0.){
        float u=dot(ray.xz,vec2(5.,3.));
        float arc=.39+.13*sin(u+t*.23)+.04*sin(3.*u-t*.32);
        float k=Air.y*exp(-abs(h-arc)*(h>arc?6.:32.))*(.48+.52*noise(vec2(u*14.,t*.51)));
        col+=mix(vec3(.08,1.,.68),vec3(.68,.22,1.),smoothstep(arc-.06,arc+.21,h))*k;
        alpha+=k;
    }
    if(Air.x>0.){
        float cloud=silk(p*2.2+vec2(.045*t,.009*t));
        float k=Air.x*smoothstep(.4,.74,cloud);
        col=mix(col,vec3(.76,.84,1.)*day*(.58+cloud*.6),k);
        alpha=mix(alpha,1.,k);
    }
    bool slab=Tiles[0].w==947. && Tiles[2].w>0.;
    float centre=slab?Tiles[1].w-Tiles[2].y:190.;
    float thickness=slab?Tiles[2].w:34.;
    float mask=smoothstep(-.05,.08,ray.y);
    if(Detail.x>0.){
        float dy=abs(ray.y)<.0001?.0001:ray.y;
        float t0=(centre-.5*thickness)/dy,t1=(centre+.5*thickness)/dy;
        float entry=max(0.,min(t0,t1)),exitAt=min(1600.,max(t0,t1));
        float stepLen=(exitAt-entry)/Detail.x;
        float trans=1.;
        vec3 cloudColor=vec3(0.);
        vec2 anchor=slab?Tiles[2].xz:vec2(0.);
        vec2 drift=t*(vec2(.008,.003)+Climate.xy*.019);
        float storm=slab?Tiles[1].y:0.;
        float shift=hash(floor(gl_FragCoord.xy))*.64+.18;
        for(int j=0;j<32;j++){
            if(float(j)>=Detail.x||trans<.012||stepLen<=0.)break;
            float travel=entry+(float(j)+shift)*stepLen;
            float z=.5+(travel*dy-centre)/max(1.,thickness);
            vec2 samplePos=(anchor+ray.xz*travel)*.013+drift;
            float density=vapor25(samplePos,z);
            if(density<.001)continue;
            float stepAlpha=1.-exp(-density*min(12.,stepLen)*(.114+.046*storm));
            float shadow=0.;
            for(int k=1;k<=4;k++){
                float d=float(k)*.085;
                shadow+=vapor25(samplePos+vec2(.72,.24)*d,z+d);
            }
            float light=exp(-shadow*.61);
            vec3 lit=mix(vec3(.27,.34,.53),vec3(1.,.95,.87),.19+.43*z+.36*light);
            lit*=day*(1.-.44*storm)+.065;
            lit+=vec3(1.,.73,.57)*light*pow(1.-density,3.)*day*.46;
            cloudColor+=trans*stepAlpha*lit;
            trans*=1.-stepAlpha;
        }
        col=col*trans+cloudColor;
        alpha=1.-(1.-alpha)*trans;
        mask=max(mask,1.-trans);
    }
    return vec4(col/max(.25,alpha),clamp(alpha,0.,.87)*mask);
}
vec4 ocean(vec2 p,vec3 eye,float t){
    vec2 v=p*2.8+vec2(.5*t,-.27*t);
    float n=noise(v)+.48*noise(v*2.6+.8*t);
    vec2 drift=p-Climate.xy*t*.65;
    vec2 swell=vec2(.83,.55)*cos(dot(drift,vec2(1.23,.81))-t*1.47)
             +vec2(-.36,.61)*cos(dot(drift,vec2(-1.91,3.23))-t*2.3);
    vec2 slope=.067*swell+.31*vec2(noise(v+vec2(.17,0.))-noise(v),noise(v+vec2(0.,.17))-noise(v));
    float swell23=sin(dot(drift,vec2(.74,.43))-1.8*t+.62*noise(.56*p));
    vec2 chop=vec2(.9,.39)*swell23+.54*vec2(-.67,.74)*sin(dot(drift,vec2(-1.2,1.6))-2.38*t);
    slope+=Ocean.x*chop*.27;
    vec3 normal=normalize(vec3(slope.x,1.,slope.y));
    vec3 r=reflect(eye,normal);
    float fresnel=pow(1.-clamp(dot(-eye,normal),0.,1.),3.);
    vec3 color=vec3(0.);
    float alpha=0.;
    if(Aqua.x>0.){
        vec3 reflection=mix(vec3(.21,.43,.8),vec3(.98,.83,.86),silk(r.xz*6.+.04*t));
        if(shore>=6){
            vec3 bank=shore==6?vec3(.15,.35,.22):vec3(.41,.37,.34);
            reflection=mix(reflection,bank,.69+.18*n);
        }
        color=mix(vec3(.02,.64,.68),reflection,.2+.75*fresnel)*Region.w*Aqua.x*.62;
        alpha=Aqua.x*.62;
    }
    if(phase.x< -2.){
        int mask=int(-phase.x-3.+.1);
        float edge=1.;
        if((mask&1)!=0)edge=min(edge,uv.x);
        if((mask&2)!=0)edge=min(edge,1.-uv.x);
        if((mask&4)!=0)edge=min(edge,uv.y);
        if((mask&8)!=0)edge=min(edge,1.-uv.y);
        float shoreWave=.16+.086*sin(t*2.24+n*3.);
        float foam=(1.-smoothstep(.02,.078,abs(edge-shoreWave)))*smoothstep(.21,.78,n);
        float shelf=1.-smoothstep(0.,.79,edge);
        vec3 sea=mix(vec3(.018,.17,.31),vec3(.14,.82,.79),.29+.61*shelf);
        vec3 cloud=mix(vec3(.31,.49,.8),vec3(.98,.88,.93),silk(r.xz*4.1+.024*t));
        float moon=pow(max(0.,dot(r,normalize(vec3(-.72,.4,-.54)))),19.)*(1.-Region.w);
        sea=mix(sea,cloud,.6*fresnel)*Region.w+vec3(.55,.71,1.)*moon*n;
        sea+=foam*vec3(.83,1.,.98);
        color+=.48*sea;
        alpha+=.48+.19*foam;
    }
    if(Ocean.w>.5){
        float crest=smoothstep(.71,1.18,length(chop))*smoothstep(.37,.91,n);
        float bubbles=smoothstep(.47,.76,noise(p*32.+slope*6.-t*.63));
        float froth=Ocean.y*crest*(.43+.57*bubbles);
        float flash=pow(max(0.,dot(r,normalize(vec3(.63,.38,.69)))),64.);
        color+=vec3(.83,.98,1.)*froth*.64+vec3(1.,.86,.64)*flash*Ocean.z*Region.w;
        alpha+=.36*froth+.16*Ocean.x;
    }
    float path=pow(max(0.,dot(r,normalize(vec3(.63,.38,.69)))),24.);
    float gold=Aqua.y*path*smoothstep(.66,1.15,n)*Region.w;
    float lace=Aqua.z*(1.-smoothstep(.01,.13,abs(sin(v.x+n*6.)+cos(v.y-n*5.))))*.54;
    vec2 s=p*5.;
    float lights=Aqua.w*(1.-.84*Region.w)*step(.78,hash(floor(s)))*(.58+.42*sin(t*2.+floor(s.x)));
    lights*=1.-smoothstep(.01,.32,length(fract(s)-.5+.15*sin(t+floor(s))));
    color+=vec3(1.,.86,.58)*gold+vec3(.42,.94,1.)*lace+vec3(.03,1.,.91)*lights;
    alpha+=gold+lace+lights;
    return vec4(color/max(alpha,.001),min(.92,alpha));
}
vec4 plant(float t){
    vec2 q=uv-.5;
    if(layer==3){
        float k=fract(uv.x*5.);
        float blade=abs(k-.5+.24*sin(floor(uv.x*5.)*4.+uv.y*2.));
        float edge=material==3?.24*(1.-uv.y):.47*sqrt(max(0.,1.-4.*q.y*q.y));
        float a=1.-smoothstep(edge,edge+.07,blade);
        return vec4(mix(vec3(.12,.29,.07),vec3(.71,.87,.31),uv.y)*Region.w,a*.86);
    }
    if(material==4){
        float turn=t*2.+impacts.y*20.;
        vec2 l=mat2(cos(turn),sin(turn),-sin(turn),cos(turn))*q;
        return vec4(vec3(1.,.57,.12)*Region.w,1.-smoothstep(.39,.46,length(l*vec2(1.,2.))));
    }
    vec2 d=(uv-vec2(.5,.72))*vec2(1.,1.68);
    float edge=.31+.095*cos(5.*atan(d.y,d.x));
    float petals=1.-smoothstep(edge-.03,edge,length(d));
    vec3 bloom=mix(vec3(.97,.5,.75),vec3(1.,.95,.81),step(.5,impacts.x));
    if(length(d)<.12)bloom=vec3(1.,.7,.1);
    float stem=(1.-smoothstep(.015,.051,abs(q.x)))*step(uv.y,.72);
    return vec4(mix(vec3(.17,.51,.1),bloom,petals)*Region.w,max(stem,petals));
}
// Solstice: all frequencies anchored to the landscape, never screen coordinates.
bool fx(float bits,int i){return (int(bits)&(1<<i))!=0;}
mat2 turn(float a){float c=cos(a),s=sin(a);return mat2(c,s,-s,c);}
float disc(float d,float r,float aa){return 1.-smoothstep(r-aa,r+aa,d);}
float band12(float d,float width){return exp(-abs(d)/width);}
vec3 cells12(vec2 p){
    vec2 i=floor(p),f=fract(p);
    float d=4.,second=4.,id=0.;
    for(int y=-1;y<=1;y++)for(int x=-1;x<=1;x++){
        vec2 q=vec2(x,y),r=q+.15+.7*vec2(hash(i+q),hash(i+q+31.))-f;
        float a=dot(r,r);
        if(a<d){second=d;d=a;id=hash(i+q+9.);}
        else second=min(a,second);
    }
    return vec3(sqrt(d),sqrt(second)-sqrt(d),id);
}
vec3 powder(vec2 p,float sun,float crease){
    float m=Studio.x,t=Weather.x;
    float px=max(.0001,max(length(dFdx(p)),length(dFdy(p))));
    float fine=1.-smoothstep(.004,.027,px),mid=1.-smoothstep(.03,.15,px);
    vec2 q=turn(.54)*p;
    float bank=silk(q*vec2(.8,1.3)),grain=noise(p*83.)-.5;
    // Wind-carved snow with a soft base below the fine surface crystals.
    vec2 flow=turn(-.31)*q;
    float roll=flow.y*6.4+3.7*bank+.76*sin(1.9*flow.x)+.34*noise(q*5.);
    float ripples=pow(.5+.5*cos(roll),3.);
    float crust=noise(p*26.)*.62+noise(p*52.)*.38;
    float h=.023*silk(q*3.3)+.0016*noise(q*18.)*mid;
    h+=Frost.x*(.029*ripples+.027*bank+.0032*crust*mid+.00065*grain*fine);
    if(fx(m,0))h+=.026*pow(.5+.5*cos(16.*q.y+10.*bank+2.*sin(2.1*q.x)),3.);
    if(fx(m,1))h+=.098*smoothstep(.16,.89,bank);
    if(fx(m,2))h+=fine*.004*(grain+noise(p*137.))+.006*noise(41.*q)*mid;
    if(fx(m,9))h-=.047*mid*disc(cells12(p*3.4+.23*bank).x,.32,.23);
    vec2 dx=dFdx(p),dy=dFdy(p);
    float det=dx.x*dy.y-dy.x*dx.y;
    vec2 slope=vec2(dFdx(h)*dy.y-dFdy(h)*dx.y,dFdy(h)*dx.x-dFdx(h)*dy.x);
    slope/=abs(det)>.000000001?det:1.;
    vec3 normal=normalize(vec3(-slope.x,1.,-slope.y));
    float light=dot(normal,normalize(vec3(.66,.84,.35)));
    float shade=clamp(.34+.53*light+.16*(bank-.5)-crease,.03,.98);
    vec3 color=mix(vec3(.61,.74,.89),vec3(1.,.995,.976),shade);
    vec3 pale=mix(vec3(.47,.63,.84),vec3(1.,.985,.964),smoothstep(.12,.98,shade));
    float back=pow(max(0.,dot(normalize(relative+.0001),vec3(.74,-.31,.59))),4.);
    pale+=vec3(.069,.089,.11)*back*(.4+.6*bank);
    pale+=vec3(.036,.052,.083)*(crust-.5)*mid;
    pale*=1.-.18*crease;
    float dusk25=1.-smoothstep(.0,.34,abs(sun-.64));
    pale+=vec3(.085,.027,.012)*dusk25*shade;
    pale=mix(pale,vec3(.35,.45,.67),smoothstep(.04,.31,crease)*.48);
    color=mix(color,pale,Frost.x*.86);
    vec2 facets=p*18.;
    vec2 id21=floor(facets);
    float seed21=hash(id21);
    vec2 delta=fract(facets)-.16-.68*vec2(seed21,hash(id21+4.));
    float flick=pow(.5+.5*cos(seed21*176.+dot(normalize(relative+.001),vec3(15.,7.,11.))+t*.43),22.);
    float gleam=exp(-dot(delta,delta)*130.)+.29*exp(-min(abs(delta.x),abs(delta.y))*67.-length(delta)*9.);
    color+=Frost.y*vec3(.39,.48,.6)*fine*flick*gleam*step(.56,seed21);
    if(fx(m,5))color=mix(color,vec3(.29,.52,.76),.42*clamp(crease*2.+.5-light,0.,1.));
    if(fx(m,3)){
        vec2 id=floor(p*26.);
        float k=hash(id);
        vec2 g=fract(p*26.)-.5;
        float beam=pow(max(0.,cos(42.*k+dot(normalize(relative+.0001),vec3(8.,1.,12.))+t*.71)),18.);
        color+=vec3(.18,.19,.21)*step(.76,k)*beam*exp(-dot(g,g)*48.)*fine*sun;
    }
    if(fx(m,4)||fx(m,11)){
        vec2 tile=p*2.3,id=floor(tile);
        vec2 v=turn(hash(id)*6.28)*(fract(tile)-.5);
        float r=length(v),a=atan(v.y,v.x+.00001);
        if(fx(m,4)){
            float stem=abs(v.x+.035*sin(7.*v.y));
            float rib=abs(fract((v.y-.73*stem)*12.)-.5);
            float fern=max(disc(stem,.009,.007),disc(rib,.085,.08)*disc(stem,.173-.24*abs(v.y),.028));
            color+=.103*fern*disc(r,.39,.07)*step(.68,hash(id))*fine;
        }
        if(fx(m,11)){
            vec2 b=r*vec2(cos(mod(a+.524,1.047)-.524),sin(mod(a+.524,1.047)-.524));
            float twig=min(abs(b.y),abs(abs(b.y)-.68*mod(b.x,.082)));
            color=mix(color,vec3(.98,1.,1.),.75*disc(twig,.008,.006)*disc(r,.3,.05)*step(hash(id),.25)*fine);
        }
    }
    if(fx(m,6)){
        vec2 adv=q-vec2(t*.86,t*.06);
        float dust=smoothstep(.54,.86,silk(adv*vec2(1.,18.)+bank*2.));
        color=mix(color,vec3(.96,.98,1.),dust*.56*mid);
    }
    if(fx(m,7))color*=mix(vec3(1.),vec3(1.12,.93,.9),band12(sun-.64,.11)*shade);
    if(fx(m,8)){
        float glaze=smoothstep(.6,.79,silk(p*1.9));
        float sheen=pow(1.-abs(normalize(relative+.0001).y),3.);
        color=mix(color,vec3(.49,.72,.88)+.31*sheen,glaze*.71);
    }
    if(fx(m,10))color-=vec3(.2,.13,.06)*mid*band12(cells12(p*1.9+.1*noise(p*12.)).y,.032);
    return clamp(color,.0,.99)*mix(vec3(.32,.42,.6),vec3(1.),smoothstep(.12,1.,sun));
}
vec4 over12(vec4 base,vec3 rgb,float a){
    a=clamp(a,0.,1.);
    float alpha=base.a*(1.-a)+a;
    return vec4((base.rgb*base.a*(1.-a)+rgb*a)/max(.00001,alpha),alpha);
}
vec4 sky12(vec4 col,vec3 r,float t){
    float m=Studio.y;
    if(m<.5||r.y<=0.)return col;
    float theta=Tiles[1].x;
    vec3 sun=vec3(cos(theta),sin(theta),0.);
    float day=smoothstep(-.1,.15,sun.y),night=1.-day;
    float up=smoothstep(0.,.035,r.y),h=r.y;
    vec2 p=r.xz/(h+.13);
    float a=acos(clamp(dot(sun,r),-1.,1.));
    float dusk=exp(-abs(sun.y)*4.);
    vec3 pink=vec3(1.,.57,.66),gold=vec3(1.,.86,.58),blue=vec3(.51,.77,1.);
    if(fx(m,0)){
        vec3 halo=exp(-abs(vec3(a)-vec3(.372,.384,.399))*57.);
        col=over12(col,halo+.19,day*up*band12(a-.385,.054)*band12(h-sun.y,.063));
    }
    if(fx(m,1))col=over12(col,blue+.18,night*up*(.58*band12(3.14159-a-.384,.014)+.12*band12(3.14159-a-.4,.08)));
    if(fx(m,2))col=over12(col,gold,up*dusk*max(0.,r.x*sun.x)*exp(-abs(r.z)*45.-abs(h-sun.y)*4.));
    if(fx(m,3))col=over12(col,pink,up*dusk*max(0.,-r.x*sun.x)*.84*band12(h-.16,.098));
    if(fx(m,4)){
        float ridges=pow(.5+.5*cos(p.y*39.+15.*silk(p*2.+t*.014)),2.);
        col=over12(col,blue,night*up*exp(-h*2.)*ridges*smoothstep(.28,.69,silk(p*2.-.012*t)));
    }
    if(fx(m,5)){
        float n=silk(p*1.6+vec2(.025*t,.4));
        col=over12(col,.78+.22*cos(33.*n+vec3(1.,3.,5.)),up*day*.56*band12(n-.61,.088));
    }
    if(fx(m,6)){
        vec2 v=turn(.4)*p;
        float plume=silk(v*vec2(1.2,13.)+vec2(.05*t,2.5*sin(v.x)));
        col=over12(col,vec3(.93,.96,1.),up*day*.65*smoothstep(.43,.81,plume));
    }
    if(fx(m,7))col=over12(col,gold,.51*up*night*max(0.,sun.x*r.x)*exp(-h*3.-abs(r.z-.38*h)*9.));
    if(fx(m,8)){
        vec2 v=turn(.41)*(p-vec2(.67+.38*sin(t*.04),-.64));
        float plume=exp(-abs(v.x)*3.)*smoothstep(-.02,.07,v.x);
        float tail=band12(v.y,.018)*plume+band12(v.y-.23*v.x*v.x,.047)*plume;
        col=over12(col,mix(blue,gold,smoothstep(.02,.16,v.y)),night*up*(.8*tail+exp(-length(v)*44.)));
    }
    if(fx(m,9)){
        float d=3.14159-a;
        vec3 arc=.62+.38*cos(76.*(d-.73)+vec3(0.,2.,4.));
        col=over12(col,arc,day*up*(.59*band12(d-.73,.035)+.24*band12(d-.89,.03)));
    }
    return col;
}
vec4 pond12(vec4 c,vec2 p,float t){
    float m=Studio.z;
    if(m<.5)return c;
    float aa=clamp(length(fwidth(p)),.002,.06);
    float light=.34+.66*Region.w;
    vec2 water=p+.024*vec2(sin(6.*p.y+t),cos(4.*p.x-t));
    if(fx(m,8)){
        float n=silk(water*.46+vec2(.05*t,.71*noise(water*.7-t*.04)));
        c=over12(c,light*mix(vec3(.03,.17,.32),vec3(.10,.59,.58),smoothstep(.24,.67,n)),.45);
    }
    if(fx(m,6)){
        vec2 grid=turn(-.28)*water*vec2(.71,.45);
        float seed=hash(floor(grid));
        vec2 q=fract(grid)-.5;
        for(int i=-1;i<=1;i++){
            float k=float(i);
            float x=q.x-.13*k-.09*sin(5.*q.y+t+seed*15.)-.14*seed;
            float len=.26+.15*seed-.09*abs(k);
            float width=.034*sqrt(max(0.,1.-q.y*q.y/(len*len)));
            float mask=disc(abs(x),width,.009)*disc(abs(q.y),len,.022);
            vec3 kelp=mix(vec3(.025,.19,.21),vec3(.24,.6,.37),.4+q.y+.22*sin(73.*x));
            c=over12(c,kelp*light,.69*step(.65,seed)*mask);
        }
    }
    if(fx(m,0)){
        vec2 s=water/4.,id=floor(s);
        float k=hash(id),a=t*.34+29.*k;
        vec2 q=turn(-a-1.57)*(4.*(fract(s)-.5)-1.13*vec2(cos(a),sin(a)));
        q.y+=.08*sin(q.x*6.+4.*t)*smoothstep(.0,.56,-q.x);
        float body=length(q*vec2(2.6,7.8));
        float tail=max(abs(q.y)+.51*q.x+.14,abs(q.x+.43)-.14);
        float fins=length(vec2(q.x+.04,abs(q.y)-.13)*vec2(8.,14.));
        vec3 fish=mix(vec3(.98,.93,.82),vec3(.97,.24,.04),smoothstep(.45,.59,noise(q*11.+k*74.)));
        fish*=1.-.9*disc(length(vec2(q.x-.26,abs(q.y)-.062)),.025,.01);
        c=over12(c,fish*light,step(.3,k)*max(.46*max(disc(tail,0.,aa),disc(fins,1.,aa*6.)),.86*disc(body,1.,aa*5.)));
    }
    if(fx(m,5)){
        vec2 grid=(turn(.42)*water+vec2(0.,t*.22))/4.;
        vec2 q=(fract(grid)-.5)*4.+hash(floor(grid))-.5;
        float r=length(q),a=atan(q.y,q.x+.00001);
        float bell=band12(r-.26-.03*sin(2.*t),.02)+.23*disc(r,.25,.06);
        float arms=band12(r-.114-.032*cos(4.*a),.015);
        float silkTail=pow(.5+.5*sin(93.*q.x+sin(9.*q.y+t)),6.)*disc(abs(q.x),.19,.02)*disc(abs(q.y-.51),.31,.06);
        c=over12(c,vec3(.7,.79,1.),step(.58,hash(floor(grid)))*(.9-.47*Region.w)*(bell+arms+.48*silkTail));
    }
    if(fx(m,7)){
        float edge=silk(water*1.7-t*.08);
        c=over12(c,vec3(.88,.97,1.)*light,smoothstep(.59,.74,edge)*(.26+.65*disc(cells12(water*14.).y,.12,.11)));
    }
    if(fx(m,4)){
        vec2 u=water*3.;float k=hash(floor(u)),age=fract(t*.39+k*13.);
        float r=length(fract(u)-.5);
        c=over12(c,vec3(.81,.98,1.),step(.91,k)*(1.-age)*band12(r-.39*sqrt(age),.046));
    }
    if(fx(m,3)){
        vec2 u=turn(.65)*(p-vec2(.19,.095)*t)/2.6;
        float k=hash(floor(u));
        vec2 v=turn(k*33.+.36*sin(t))*(fract(u)-.5+.48*(vec2(k,hash(floor(u)+2.))-.5));
        float r=length(v),a=abs(atan(v.x,v.y+.00001));
        float branch=abs(mod(a+.396,.792)-.396);
        float blade=.122*pow(max(0.,1.-2.52*branch),1.24);
        float shape=.028+.16*blade+(.018+blade*.62)*disc(a,1.91,.18)+.007*sin(41.*a);
        float stem=disc(abs(v.x),.004,.002)*disc(abs(v.y+.048),.045,.006);
        vec3 leaf=mix(vec3(1.,.68,.10),vec3(.83,.12,.04),clamp(k*.64+4.*r,0.,1.));
        leaf+=.19*band12(branch,.045);
        c=over12(c,light*leaf,step(.68,k)*max(stem,disc(r,shape,aa*.32)));
    }
    if(fx(m,1)||fx(m,2)){
        vec2 u=turn(.31)*p/2.15;float k=hash(floor(u));
        vec2 q=turn(29.*k)*(fract(u)-.5+.35*(vec2(hash(floor(u)+12.),hash(floor(u)+91.))-.5))*(1.+.43*sin(k*55.)*.53+.26)+.013*sin(t+17.*k);
        float r=length(q),a=atan(q.y,q.x+.00001);
        if(fx(m,1)){
            float leaf=disc(r,.27+.015*sin(7.*a),aa)*smoothstep(.04,.14,abs(a));
            vec3 green=mix(vec3(.025,.21,.15),vec3(.54,.79,.32),.45+q.y+.08*noise(q*54.)+.13*pow(.5+.5*cos(a*18.+r),17.));
            c=over12(c,green*light,step(.64,k)*leaf);
        }
        if(fx(m,2)){
            for(int i=0;i<3;i++){
                float ring=float(i),r0=(.156-.036*ring)*(1.-.36*abs(sin(4.*a+ring*1.58)));
                c=over12(c,light*mix(vec3(1.,.48,.69),vec3(1.,.96,.93),clamp(r/r0,0.,1.)),step(.82,k)*disc(r,r0,.005+aa*.32));
            }
            c=over12(c,light*vec3(1.,.73,.16),step(.82,k)*disc(r,.024,.007));
        }
    }
    return c;
}
vec3 magma12(vec3 c,vec2 p,float t){
    float m=Studio.w;
    if(m<.5)return c;
    vec2 q=p+.19*vec2(noise(p+t*.28),noise(p-t*.21));
    vec3 hot=vec3(1.,.8,.19),ash=vec3(.11,.06,.09);
    vec3 cell=cells12(q*1.8+.05*t);
    if(fx(m,3)){
        vec2 v=mod(q,3.)-1.5;
        float r=length(v);
        float swirl=.5+.5*cos(19.*r+3.*atan(v.y,v.x+.0001)+2.*t);
        c=mix(c,hot,swirl*disc(r,1.,.37)*.72);
    }
    if(fx(m,0))c=mix(c,ash+.14*cell.z,smoothstep(.04,.18,cell.y)*.88);
    if(fx(m,1))c=mix(c,hot,band12(cells12(q*3.+.27*noise(p*5.)).y,.04));
    if(fx(m,2)){
        float age=fract(.62*t+cell.z*5.);
        float rim=band12(cell.x-.36*age,.056);
        c=mix(c,hot,step(.53,cell.z)*disc(cell.x,.34,.15)*(rim*.62+.34*age)*(1.-smoothstep(.77,1.,age)));
    }
    if(fx(m,4))c=mix(c,ash,.92*smoothstep(.67,.84,noise(q*19.+t*.45)));
    if(fx(m,5)){
        vec2 v=fract(q*.79)-.5;
        float a=atan(v.y,v.x+.0001),r=length(v);
        float shard=disc(r,.16+.093*cos(a*7.+.4*sin(t)),.015);
        c=mix(c,vec3(.15,.09,.26)+.097*sin(floor(a*7.)*4.),shard);
    }
    if(fx(m,6))c=mix(c,vec3(1.,.87,.46),.66*smoothstep(.51,.78,silk(p*2.+noise(p*3.+t*.43)-vec2(.4,.14)*t)));
    return c;
}
vec4 weatherLight(vec3 ray,vec4 sky,vec4 env,vec4 place,float t){
    float day=Region.w;
    vec3 sun=normalize(vec3(cos(env.x),sin(env.x),0.));
    float angle=clamp(dot(sun,ray),-1.,1.);
    float radius=length(ray-sun);
    float horizon=exp(-abs(ray.y)*6.);
    float haze=horizon*(.05+.27*pow(max(0.,angle),4.));
    vec3 air=mix(vec3(.41,.61,1.),vec3(1.,.52,.27),horizon*(.52+.4*angle));
    float corona=exp(-abs(radius-.132)*57.)*(.2+.85*noise(ray.yz*71.+t*.21));
    float flare=pow(max(angle,0.),16.)*.18+corona;
    vec3 c=sky.rgb*sky.a+air*haze*day+vec3(1.,.64,.24)*flare*day;
    float a=sky.a+haze*day+flare*day;
    float thunder=env.z*pow(max(0.,sin(t*1.17+cos(t*3.1))),52.);
    vec2 proj=ray.xz/max(.08,ray.y+.14);
    float clouds=silk(proj*1.86+Climate.xy*t*.05);
    c+=thunder*smoothstep(.41,.83,clouds)*vec3(.73,.72,1.);
    a+=thunder*.61;
    if(env.y>0.){
        float curtains=pow(noise(vec2(atan(ray.z,ray.x)*16.,t*.14)),3.)*env.y*horizon;
        c+=vec3(.43,.53,.71)*curtains;
        a+=curtains*.92;
    }
    float dist=abs(place.y-env.w);
    if(dist<20.){
        float fog=(1.-smoothstep(2.,20.,dist))*smoothstep(.31,.67,silk(place.xz*.016+ray.xz*.41+t*.016));
        c=mix(c,vec3(.86,.9,.98)*day,fog*.62);
        a+=fog*.72;
    }
    return vec4(c/max(.28,a),min(.98,a));
}
// Each contact stores a camera-relative origin and its normalized age.
// The second vec4 carries impact speed, footprint radius and surface kind.
float wake26(bool water){
    if(Touch.x<=0.||Hydro.x<.5)return 0.;
    float value=0.;
    for(int j=0;j<24;j++){
        if(float(j)>=Hydro.x)break;
        vec4 point=Marks[2*j],body=Marks[2*j+1];
        vec3 offset=relative-point.xyz;
        if(abs(offset.y)>(water?1.12:.25)||(!water&&body.z>.5))continue;
        float age=point.w;
        float d=length(offset.xz);
        float radius=body.y*.42+(water?2.75:1.13)*age*(1.4-.4*age);
        float width=.043+age*.046;
        float front=exp(-pow(abs(d-radius)/width,2.));
        float echo=exp(-pow(abs(d-radius+.175)/width,2.))*smoothstep(.06,.26,age);
        value+=(front+.49*echo)*body.x*(1.-smoothstep(.04,1.,age));
    }
    return clamp(value*Touch.x,0.,1.);
}
float crown26(vec2 center,float phase26){
    if(phase26<0.||phase26>.24)return 0.;
    float a=phase26/.24;
    vec2 q=uv-center;
    float radius=.04+.14*a;
    float d=length(q);
    float angle=atan(q.y,q.x+.00001);
    float lobes=pow(.5+.5*cos(8.*angle+center.x*73.),5.);
    float arch=4.*a*(1.-a);
    float arc=radius+lobes*.034*arch;
    return (1.-smoothstep(.007,.024,abs(d-arc)))*arch*(.28+.72*lobes);
}
vec4 front26(vec3 ray,vec4 sky,float t){
    float h=max(0.,ray.y);
    vec2 dir=normalize(Climate.xy+vec2(.021,.008));
    vec2 world=Tiles[2].xz/260.;
    vec2 at=world+ray.xz/(h+.15);
    float along=dot(at,dir);
    float curl=silk(at*1.26-t*.024*dir);
    float shelf=sin(along*.76-t*.115+curl*1.42);
    float edge=smoothstep(-.39,.26,shelf);
    float deck=smoothstep(.15,.78,curl+.36*edge-.18*h);
    float rim=exp(-abs(shelf+.14)*7.)*(.3+curl);
    vec3 storm=mix(vec3(.09,.125,.21),vec3(.46,.52,.66),curl*.8)*(1.-.48*edge);
    storm+=vec3(.43,.47,.56)*rim;
    float a=clamp((deck*.62+edge*.48+rim*.35)*Touch.z*smoothstep(-.04,.08,ray.y),0.,.95);
    float opacity=a+(1.-a)*sky.a;
    return vec4((sky.rgb*sky.a*(1.-a)+storm*a*Region.w)/max(opacity,.001),opacity);
}

void main(){
    float t=Weather.x;
    if(layer==6||layer==7){
        vec4 bary=vec4(1.-max(uv.x,uv.y),max(0.,uv.x-uv.y),min(uv.x,uv.y),max(0.,uv.y-uv.x));
        float alpha=dot(bary,impacts);
        float dip=max(0.,.095*alpha-dot(bary,controls));
        vec3 coat=powder(relative.xz+Region.xy,Region.w,min(.29,dip*2.5));
        if(layer==7){
            coat*=mix(vec3(.63,.72,.84),vec3(.92,.95,.98),uv.y);
        }
        fragColor=vec4(coat,alpha);
        return;
    }
    if(layer==5){
        vec3 ray=normalize(relative);
        fragColor=skyLight(ray,t);
        if(Tiles[0].w==947. && Tiles[0].z>0. && ray.y>-.12)
            fragColor=weatherLight(ray,fragColor,Tiles[1],Tiles[2],t);
        if(Tiles[0].w==947. && (Tiles[0].x+Tiles[0].y)>0. && ray.y>0.){
            vec4 art=astronomical(ray,t,Tiles[0]);
            float a=art.a*smoothstep(0.,.19,ray.y);
            float total=a+fragColor.a*(1.-a);
            fragColor=vec4((art.rgb*a+fragColor.rgb*fragColor.a*(1.-a))/max(.001,total),total);
        }
        fragColor=sky12(fragColor,ray,t);
        if(Touch.z>0.&&Hydro.z>.5&&ray.y>-.04)fragColor=front26(ray,fragColor,t);
        return;
    }
    if(layer>=3){fragColor=plant(t);fragColor.a*=opacity;return;}
    if(layer!=0){
        if(Detail.w>0.){
            vec2 v=uv-.5;
            float d=length(v);
            float spin=impacts.z*43.+t*(.5+impacts.y);
            float angle=atan(v.y,v.x+.00001)+spin;
            float arm=abs(mod(angle+.523599,1.047198)-.523599);
            vec2 local=d*vec2(cos(arm),sin(arm));
            float branch=min(local.y,abs(local.y-abs(local.x-.246)*.72)+max(.24-local.x,0.));
            float aa=clamp(fwidth(d),.013,.2);
            float fork=abs(local.y-.72*(local.x-.105))+max(.105-local.x,0.)+max(0.,local.x-.207);
            branch=min(branch,fork);
            float core=(1.-smoothstep(.008,.02+aa,branch))*(1.-smoothstep(.34,.484,d));
            float mist=1.-smoothstep(.02,.49,d);
            float alpha=mix(.95*mist,.38*mist+.78*core,1.-smoothstep(.07,.17,aa));
            fragColor=vec4(mix(vec3(.67,.81,1.),vec3(1.),core),opacity*alpha);
            return;
        }
        float light=exp(-22.*pow(abs(uv.x-.5),2.))*smoothstep(0.,.095,uv.y)*pow(max(0.,1.-uv.y),.87);
        fragColor=vec4(.68,.85,1.,opacity*light*.91);
        return;
    }
    vec2 p=relative.xz+bounds.xy;
    if(material==5){
        vec2 warp=vec2(noise(p*1.5+t*.19),noise(p*2.-t*.24));
        float stone=silk(2.1*p+warp*1.36);
        float fissure=1.-smoothstep(.008,.103,abs(stone-.52));
        vec3 magma=mix(vec3(.29,.035,.009),vec3(1.,.29,.018),stone);
        magma+=vec3(.98,.49,.08)*pow(fissure,1.8);
        fragColor=vec4(magma12(magma,p,t),.90*opacity);return;
    }
    float rings=controls.w*(wave(impacts.xy,phase.x)+wave(impacts.zw,phase.y));
    if(Season26.z>0.&&Weather.y>0.)rings+=Season26.z*(crown26(impacts.xy,phase.x)+crown26(impacts.zw,phase.y));
    if(material==2){
        float wake=wake26(true);
        rings+=wake;
        if(Hydro.w>.5&&Touch.x>0.&&Weather.y<=0.){
            fragColor=vec4(.78,.93,1.,opacity*min(.81,wake*.74));return;
        }
        fragColor=pond12(ocean(p,normalize(relative),t),p,t);
        fragColor.rgb=mix(fragColor.rgb,vec3(.75,.94,1.),min(1.,rings));
        fragColor.a=opacity*min(.96,fragColor.a+rings*.71);
        return;
    }
    float shade=Tree.z*smoothstep(.39,.73,silk(p*.074-t*(.025+Climate.xy*.17)))*.34;
    float highlight=0.;
    if(material==3 && Field.y>0.){
        vec2 dew=p*9.;
        highlight=Field.y*step(.84,hash(floor(dew)))*pow(.5+.5*sin(dot(floor(dew),vec2(37.,18.))+t*3.),6.)*(1.-smoothstep(.03,.24,length(fract(dew)-.5)));
    }
    if(material==4)highlight=Tree.x*smoothstep(.52,.9,silk(p*3.+.43*t))*.66;
    vec3 sun=vec3(1.,.95,.57)*Region.w;
    float freeze26=0.;
    vec3 snow26=vec3(0.);
    if(Climate.w>0.){
        vec2 dune=p+vec2(.28,-.21)*noise(p*.8);
        float drift=.5+.5*sin(dot(dune,vec2(2.,4.))+3.5*noise(p*.65));
        float cover=smoothstep(.0,.57,Climate.w);
        vec3 frost=powder(p,Region.w,.06*(1.-drift));
        if(Hydro.y>.003&&Season26.x>0.&&material!=4){
            float bank=silk(p*.52+vec2(.7,.23))*.75+.25*drift;
            freeze26=smoothstep(.0,.18,Climate.w)*smoothstep(.4,.79,bank+Climate.w-.44);
            snow26=frost;
        }else{
        fragColor=vec4(frost,opacity*cover*.993);
        return;
        }
    }
    if((Weather.z==0. && Hydro.y<=.003)||material==4){
        fragColor=vec4(mix(vec3(.04,.07,.16),sun,highlight/max(.001,shade+highlight)),opacity*min(1.,shade+highlight));
        return;
    }
    float wet=max(abs(controls.z),Hydro.y);
    if(Touch.w>0.){
        float soil=silk(p*.62+vec2(.31,.73));
        float absorb=material==3?.85:.13;
        float dry=Hydro.z>.5?.22:.54;
        wet=clamp(wet*(1.+Touch.w*(.19-absorb*dry+.28*(soil-.5))),0.,1.);
    }
    vec2 ground=p;
    if(controls.z<0.){
        p*=.285;
        p+=.16*vec2(silk(p*1.23),silk(p*1.17+17.));
    }
    float basin=.68*noise(p*1.27)+.25*noise(p*3.21)+.07*noise(p*11.);
    if(controls.z<0.)basin+=.041;
    float edge=basin-(.686-.335*wet);
    float puddle=smoothstep(-.033,.034,edge);
    rings+=wake26(false)*puddle;
    float lip=1.-smoothstep(.002,.039,abs(edge));
    vec3 eye=normalize(relative);
    float fresnel=pow(1.-clamp(-eye.y,0.,1.),3.);
    vec2 ripple=vec2(dFdx(rings),dFdy(rings))*.34;
    ripple+=.016*vec2(sin(ground.y*15.+t*3.),cos(ground.x*17.+t*2.));
    vec2 flow=.027*Climate.xy*t;
    float cloud=silk(eye.xz/(.15+abs(eye.y))*2.1+ground*.012+vec2(controls.x*.028,0.)+ripple-flow);
    float grain=noise(ground*27.);
    float glint=smoothstep(.84,.99,dot(normalize(vec3(.5,-.47,.76)),eye)+.056*(grain-.5));
    vec3 sky=mix(vec3(.14,.25,.42),vec3(.69,.85,.98),cloud)*bounds.w;
    vec3 film=mix(vec3(.032,.055,.08),sky,.19+.58*fresnel+.17*grain);
    vec3 result=mix(film,sky*(.57+.66*fresnel)+vec3(.36,.39,.43)*glint,puddle);
    result+=vec3(.46,.66,.87)*rings*mix(.14,.77,puddle);
    result+=lip*(.08+.19*fresnel)*sky;
    float spec=pow(max(0.,dot(reflect(eye,vec3(0.,1.,0.)),normalize(vec3(.52,.34,.77)))),28.);
    result+=puddle*(spec*vec3(.82,.73,.58)+.09*vec3(.24,.43,.74));
    float alpha=wet*(.22+.19*fresnel+.41*puddle+.56*rings);
    vec3 wetColor=mix(result*(1.-shade),sun,highlight);
    float wetAlpha=min(.94,alpha+shade+highlight);
    fragColor=vec4(mix(wetColor,snow26,freeze26),opacity*mix(wetAlpha,.993,freeze26));
}
