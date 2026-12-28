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
    if(Detail.x>0. && abs(ray.y)>.025 && centre*sign(ray.y)>-.5*thickness){
        float trans=1.;
        vec3 cloudColor=vec3(0.);
        for(int j=0;j<8;j++){
            if(float(j)>=Detail.x || trans<.04)break;
            float z=(float(j)+.5)/Detail.x;
            if(ray.y<0.)z=1.-z;
            float travel=(centre+thickness*(z-.5))/ray.y;
            if(travel<0.)continue;
            vec2 anchor=slab?Tiles[2].xz:vec2(0.);
            vec2 samplePos=(anchor+ray.xz*travel)*.008+vec2(t*.019,t*.004);
            float density=smoothstep(.37,.72,silk(samplePos*2.6)-.63*abs(z-.5));
            float stepAlpha=1.-exp(-density*5./Detail.x);
            vec3 lit=mix(vec3(.35,.41,.63),vec3(1.,.94,.88),z)*(day+.12);
            cloudColor+=trans*stepAlpha*lit;
            trans*=1.-stepAlpha;
        }
        col=col*trans+cloudColor;
        alpha=1.-(1.-alpha)*trans;
    }
    float mask=Detail.x>0.&&centre<0.?smoothstep(.025,.12,abs(ray.y)):smoothstep(-.05,.08,ray.y);
    return vec4(col/max(.25,alpha),clamp(alpha,0.,.87)*mask);
}
vec4 ocean(vec2 p,vec3 eye,float t){
    vec2 v=p*2.8+vec2(.5*t,-.27*t);
    float n=noise(v)+.48*noise(v*2.6+.8*t);
    vec2 drift=p-Climate.xy*t*.65;
    vec2 swell=vec2(.83,.55)*cos(dot(drift,vec2(1.23,.81))-t*1.47)
             +vec2(-.36,.61)*cos(dot(drift,vec2(-1.91,3.23))-t*2.3);
    vec2 slope=.067*swell+.31*vec2(noise(v+vec2(.17,0.))-noise(v),noise(v+vec2(0.,.17))-noise(v));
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
// Wind-carved snow. All microdetail is sampled in world space.
vec3 powder(vec2 p,float sun,float crease){
    float pixel=max(length(dFdx(p)),length(dFdy(p)));
    float fine=1.-smoothstep(.006,.027,pixel);
    vec2 flow=mat2(.8,-.6,.6,.8)*p;
    float folds=noise(flow*vec2(.87,1.84));
    float ribbons=noise(vec2(flow.x*2.,flow.y*9.+3.*folds));
    float grains=noise(p*63.)-.5;
    float facets=noise(p*19.+.78*ribbons)-.5;
    float light=.58+.38*(folds-.5)+.26*(ribbons-.5)+.21*facets+.25*grains*fine;
    vec3 ice=mix(vec3(.59,.71,.91),vec3(1.08,1.045,1.),clamp(light-crease,0.,1.));
    ice*=mix(vec3(.36,.46,.71),vec3(1.),smoothstep(.12,1.,sun));
    vec2 cell=p*13.,id=floor(cell);
    vec2 d=fract(cell)-.22-.56*vec2(hash(id+43.),hash(id+17.));
    float phase=hash(id+9.);
    float blink=pow(max(0.,sin(Weather.x*1.83+phase*56.)),9.);
    float seed=smoothstep(.82,.98,phase)*blink;
    float dust=exp(-dot(d,d)*90.);
    float rays=exp(-min(abs(d.x),abs(d.y))*44.-length(d)*7.);
    return ice+vec3(.78,.92,1.)*(dust+.65*rays)*seed*sun*fine;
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
void main(){
    float t=Weather.x;
    if(layer==6){
        vec4 bary=vec4(1.-max(uv.x,uv.y),max(0.,uv.x-uv.y),min(uv.x,uv.y),max(0.,uv.y-uv.x));
        float alpha=dot(bary,impacts);
        float dip=max(0.,.095*alpha-dot(bary,controls));
        vec3 coat=powder(relative.xz+Region.xy,Region.w,min(.29,dip*2.5));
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
            float core=(1.-smoothstep(.008,.02+aa,branch))*(1.-smoothstep(.34,.484,d));
            float mist=1.-smoothstep(.02,.49,d);
            float alpha=mix(.95*mist,.38*mist+.78*core,1.-smoothstep(.07,.17,aa));
            fragColor=vec4(mix(vec3(.67,.81,1.),vec3(1.),core),opacity*alpha);
            return;
        }
        float light=(1.-smoothstep(.04,.5,abs(uv.x-.5)))*pow(max(0.,1.-uv.y),1.4);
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
        fragColor=vec4(magma,.86*opacity);return;
    }
    float rings=controls.w*(wave(impacts.xy,phase.x)+wave(impacts.zw,phase.y));
    if(material==2){
        fragColor=ocean(p,normalize(relative),t);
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
    if(Climate.w>0. && Weather.z==0.){
        vec2 dune=p+vec2(.28,-.21)*noise(p*.8);
        float drift=.5+.5*sin(dot(dune,vec2(2.,4.))+3.5*noise(p*.65));
        float cover=smoothstep(.12,.72,Climate.w+.45*noise(p*1.6)-.24+.14*(drift-.5));
        vec3 frost=powder(p,Region.w,.06*(1.-drift));
        fragColor=vec4(frost,opacity*cover*.94);
        return;
    }
    if(Weather.z==0. || material==4){
        fragColor=vec4(mix(vec3(.04,.07,.16),sun,highlight/max(.001,shade+highlight)),opacity*min(1.,shade+highlight));
        return;
    }
    float wet=abs(controls.z);
    if(controls.z<0.)p*=.43;
    float basin=.68*noise(p*1.27)+.25*noise(p*3.21)+.07*noise(p*11.);
    if(controls.z<0.)basin+=.056;
    float edge=basin-(.686-.335*wet);
    float puddle=smoothstep(-.033,.034,edge);
    float lip=1.-smoothstep(.002,.039,abs(edge));
    vec3 eye=normalize(relative);
    float fresnel=pow(1.-clamp(-eye.y,0.,1.),3.);
    vec2 ripple=vec2(dFdx(rings),dFdy(rings))*.16;
    vec2 flow=.027*Climate.xy*t;
    float cloud=noise(eye.xz*6.+p*.13+vec2(controls.x*.052,0.)+ripple-flow);
    float grain=noise(p*27.);
    float glint=smoothstep(.84,.99,dot(normalize(vec3(.5,-.47,.76)),eye)+.056*(grain-.5));
    vec3 sky=mix(vec3(.14,.25,.42),vec3(.69,.85,.98),cloud)*bounds.w;
    vec3 film=mix(vec3(.032,.055,.08),sky,.19+.58*fresnel+.17*grain);
    vec3 result=mix(film,sky*(.57+.66*fresnel)+vec3(.36,.39,.43)*glint,puddle);
    result+=vec3(.56,.79,1.)*rings*mix(.25,1.,puddle);
    result+=lip*(.08+.19*fresnel)*sky;
    float spec=pow(max(0.,dot(reflect(eye,vec3(0.,1.,0.)),normalize(vec3(.52,.34,.77)))),28.);
    result+=puddle*(spec*vec3(.82,.73,.58)+.09*vec3(.24,.43,.74));
    float alpha=wet*(.22+.19*fresnel+.41*puddle+.56*rings);
    fragColor=vec4(mix(result*(1.-shade),sun,highlight),opacity*min(.94,alpha+shade+highlight));
}
