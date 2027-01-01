#version 330
uniform sampler2D HandDepth;
uniform sampler2D Scene;
uniform sampler2D Atlas;
layout(std140) uniform GlowSettings {
    vec4 tint;
    vec4 effect;   // radius, bloom, pulse, outline
    vec4 material; // mode, time, opacity, prism
    vec4 palette;
    vec4 extra;
    vec4 jewel;
    vec4 lake;
    ivec4 maskRows[6];
    vec4 immersion;
    vec4 lamps[20];
    vec4 waveCells[144];
    vec4 artA,artB,solar,eyeLight;
    vec4 focusFX[4];
    vec4 finishFX[12];
    vec4 vesper[6];
    vec4 live,critical,orb22,portal22;
    vec4 mini24,ink24,detail24,red24,chroma24,duo24,proof24;
    vec4 novaAir,novaGrade,novaLens,novaTime;
    vec4 observatory,optics;
};
out vec4 fragColor;

const vec2 rays[8] = vec2[8](
    vec2(1,0), vec2(-1,0), vec2(0,1), vec2(0,-1),
    vec2(.707,.707), vec2(-.707,.707), vec2(.707,-.707), vec2(-.707,-.707)
);

float coverage(vec2 uv) {
    return 1.0 - step(.999999, textureLod(HandDepth, uv, 0.0).r);
}

float hash(vec2 p) {
    vec3 q = fract(p.xyx * vec3(.1031,.11369,.13787));
    q += dot(q, q.yzx + 19.19);
    return fract((q.x + q.y)*q.z);
}

float noise(vec2 p) {
    vec2 f = fract(p);
    vec2 i = floor(p);
    f = f*f*(3.0-2.0*f);
    return mix(mix(hash(i),hash(i+vec2(1,0)),f.x),
               mix(hash(i+vec2(0,1)),hash(i+1.0),f.x),f.y);
}

vec3 galaxy(vec2 p, float time) {
    vec2 q = p*6.0 + vec2(.12,-.07)*time;
    q += vec2(noise(q),noise(q+4.7))*.95;
    float gas = noise(q)*.63 + noise(q*2.13)*.27 + noise(q*5.5)*.10;
    vec3 sky = mix(vec3(.027,.018,.125),palette.rgb,smoothstep(.23,.84,gas));
    sky += vec3(.23,.58,.8)*exp(-abs(gas-.57)*19.0);
    for (int layer=0; layer<2; ++layer) {
        vec2 cell = p*(layer==0 ? 64.0 : 127.0) + time*vec2(.6,.25)*(float(layer)+1.0);
        float rnd = hash(floor(cell));
        vec2 d = abs(fract(cell)-(.22+.56*vec2(rnd,hash(floor(cell)+3.0))));
        float glitter = .64+.36*cos(time*2.0+45.0*rnd);
        float point = exp(-dot(d,d)*110.0);
        if (rnd>.976) point += exp(-min(d.x,d.y)*42.0-length(d)*6.0);
        sky += vec3(.86,.95,1)*step(.78,rnd)*point*glitter*1.6;
    }
    return sky;
}

vec3 crystal(vec2 p, float time) {
    vec2 q = mat2(1.0,.48,-.37,1.0)*p*11.0;
    vec2 cell = floor(q);
    vec2 f = fract(q);
    if (hash(cell)>.5) f.x = 1.0-f.x;
    float facet = hash(cell + step(f.x,f.y)*7.7);
    float seam = min(abs(f.x-f.y)*.707, min(min(f.x,1.0-f.x),min(f.y,1.0-f.y)));
    float shine = pow(.5+.5*cos(9.0*p.x-6.0*p.y+time*2.4+facet*1.8),10.0);
    vec3 gem = mix(.26*palette.rgb, mix(palette.rgb,vec3(.74,1,1),.42),facet);
    return gem + (.06+.4*shine)*exp(-seam*52.0) + shine*vec3(.49,.42,.64);
}

vec3 glass(vec2 uv, vec2 p, vec2 px, float time) {
    vec2 flow = vec2(sin(p.y*18.0+time)+cos(p.x*11.0-time*.7),
                     cos(p.x*14.0-time)+sin(p.y*9.0+time*.9));
    vec2 normal = vec2(coverage(uv-vec2(px.x,0))-coverage(uv+vec2(px.x,0)),
                       coverage(uv-vec2(0,px.y))-coverage(uv+vec2(0,px.y)));
    vec2 offset = .006*flow-.016*normal;
    vec3 refraction = vec3(textureLod(Scene,uv+offset*1.12,0.0).r,
                           textureLod(Scene,uv+offset,0.0).g,
                           textureLod(Scene,uv+offset*.88,0.0).b);
    float glint = pow(.5+.5*sin(dot(p,vec2(8,-5))+time+flow.x*.18),16.0);
    return mix(refraction,palette.rgb,.13)+.16*glint+.48*length(normal);
}

// The material lives inside the depth silhouette. Coordinates are aspect-correct.
vec3 forge(vec2 p,vec2 uv,vec2 px,float t,int style){
    vec3 ink=palette.rgb;
    vec3 mist=mix(ink,vec3(.88,.97,1.),.72);
    float n=noise(p*6.+vec2(t*.23,-t*.4));
    vec3 c=ink*.09;
    if(style==4){
        vec2 q=p+vec2(.06*sin(t+p.y*8.),n*.11);
        for(int i=0;i<3;i++){
            float k=float(i);
            float arc=q.y+.13*sin(q.x*6.+t*.62+k)+.035*cos(q.x*15.-t+k)-.13*k+.35;
            vec3 band=mix(ink,vec3(.13,.99,.95),.5+.5*sin(q.x*6.+k+t*.6));
            c+=band*(.46*exp(-abs(arc)*12.)+.56*exp(-abs(arc)*115.));
            c+=mist*.26*exp(-abs(arc+.018)*215.);
        }
    }else if(style==5){
        vec2 q=p*6.+vec2(.26*t,-.45*t);
        q+=vec2(n,noise(q+.2*t))*1.3;
        float fissure=abs(noise(q)+.24*noise(q*3.)-.62);
        c+=ink*.29*noise(q*4.)+vec3(1.,.12,.024)*exp(-fissure*11.);
        c+=vec3(1.,.79,.21)*exp(-fissure*49.);
    }else if(style==6){
        vec2 q=vec2(p.x*8.,p.y*2.-t);
        q.x+=1.35*n+.38*sin(p.y*21.-t*3.);
        float f=noise(q)+.24*noise(q*2.8);
        c+=mix(ink,vec3(.1,.96,1.),smoothstep(.3,.86,f))*smoothstep(.28,.87,f);
        c+=mist*.85*exp(-abs(f-.66)*29.);
    }else if(style==7){
        vec2 q=vec2(abs(p.x)-.46,p.y+.24);
        q=mat2(.94,-.342,.342,.94)*q;
        float r=length(q);
        float angle=atan(q.y,q.x);
        float orbit=length(q*vec2(1.,3.4));
        float dust=.66+.34*sin(7.*angle+19.*r-2.*t);
        c+=ink*exp(-abs(r-.105)*16.);
        c+=mist*exp(-abs(r-.102)*210.);
        c*=smoothstep(.086,.1,r);
        c+=mix(ink,vec3(1.,.63,.35),dust)*exp(-abs(orbit-.19)*29.)*dust*(q.y<0.?1.4:smoothstep(.08,.13,r));
    }else{
        c+=mix(ink,vec3(1.,.26,.51),.72)*(.17+.49*n);
        for(int i=0;i<2;i++){
            float k=float(i);
            vec2 q=p*(8.+k*5.)+vec2(.55*t+.29*sin(p.y*12.+t),t*(.71+k*.26));
            float a=hash(floor(q));
            vec2 d=fract(q)-.5;
            float angle=t*(.8+a)+a*22.;
            d=mat2(cos(angle),sin(angle),-sin(angle),cos(angle))*d;
            d.x*=1.45+.44*sin(t*2.+a*6.);
            float petal=length(d)+.18*abs(d.y)+.11*exp(-abs(d.x)*27.)*step(0.,d.y);
            c=mix(c,mix(vec3(1.,.4,.65),vec3(1.,.98,1.),clamp(.53+d.y*1.6,0.,1.)),step(.57,a)*(1.-smoothstep(.24,.29,petal)));
        }
    }
    vec2 cell=p*85.;
    float star=hash(floor(cell));
    vec2 d=abs(fract(cell)-.5);
    c+=mist*step(.964,star)*(.5+.5*sin(t*3.+star*430.))*exp(-min(d.x,d.y)*32.-length(d)*5.);
    float edge=0.;
    for(int i=0;i<4;i++)edge+=1.-coverage(uv+px*rays[i]*2.);
    return c+mist*min(1.,edge)*(.62+.27*sin(p.y*14.+t*2.));
}

vec3 sampleScene(vec2 p){ return textureLod(Scene,clamp(p,.001,.999),0.).rgb; }
float zAt(vec2 p){return .05/max(.00004,1.-textureLod(HandDepth,clamp(p,.001,.999),0.).r);}
vec3 fromDepth(vec2 uv,vec2 proj){return vec3((uv-.5)*proj,1.)*zAt(uv);}
float waterHeight(ivec2 cell){
    if(any(lessThan(cell,ivec2(0)))||any(greaterThanEqual(cell,ivec2(24))))return 0.;
    int i=cell.y*24+cell.x;
    return waveCells[i/4][i%4];
}
// Ray basis in Minecraft coordinates. Camera-space +Z points forward.
mat3 afterBasis(){
    float a=cos(jewel.y), b=sin(jewel.y), c=cos(jewel.z), d=sin(jewel.z);
    return mat3(vec3(-a,0.,-b),vec3(-b*d,c,a*d),vec3(-b*c,-d,a*c));
}
float cirrus(vec2 p){
    float f=0.,w=.53;
    for(int j=0;j<6;j++){
        f+=w*noise(p);
        p=mat2(1.65,1.23,-1.23,1.65)*p+vec2(3.7,7.4);
        w*=.48;
    }
    return f;
}
vec3 spiral(vec3 ray,float t){
    vec3 axis=normalize(vec3(.48,.52,.71));
    float forward=dot(ray,axis);
    if(forward<.68)return vec3(0.);
    vec3 side=normalize(cross(axis,vec3(0.,1.,0.)));
    vec2 q=vec2(dot(ray,side),dot(ray,cross(side,axis)))/forward;
    q=mat2(.90,-.436,.436,.90)*q*vec2(1.5,3.45);
    float r=length(q);
    float haze=cirrus(q*9.);
    float theta=atan(q.y,q.x+.00001)+3.4*log(.16+r)+.87*haze-.013*t;
    float arms=pow(.5+.5*cos(3.*theta),3.);
    float v=cirrus(q*27.+haze*2.8);
    float veil=(1.-smoothstep(.16,1.,r))*(.22+.78*arms)*(.42+v*1.3);
    vec3 plume=mix(vec3(.15,.25,.85),vec3(.87,.32,.74),haze);
    vec3 light=veil*plume*(.48+v)+vec3(1.,.81,.57)*(1.23*exp(-r*14.)+.27*exp(-r*4.));
    vec2 cell=q*146.;
    float seed=hash(floor(cell));
    vec2 center=fract(cell)-.5;
    float star=exp(-28.*dot(center,center))*smoothstep(.89,1.,seed);
    return light+vec3(.71,.84,1.)*star*(1.+.36*sin(t*2.+seed*79.))*veil*4.;
}
vec3 weatherSky(vec3 rgb,vec3 dir,float z,float t){
    float sky=smoothstep(760.,1200.,z);
    float daylight=solar.y;
    float amber=artA.x*(1.-smoothstep(.04,.43,abs(daylight)))*(1.-.68*solar.w);
    if(amber>0.){
        float horizon=exp(-abs(dir.y-.018)*4.5);
        float sun=max(0.,dot(dir,vec3(solar.xy,0.)));
        vec3 ember=mix(vec3(.29,.094,.37),vec3(1.,.41,.13),horizon);
        ember+=vec3(1.,.64,.27)*pow(sun,18.)*.64+vec3(.66,.19,.16)*pow(sun,4.)*.32;
        float air=.34*eyeLight.w*(1.-exp(-z*.023))*horizon;
        rgb=mix(rgb,ember,amber*mix(air,.55+.35*horizon,sky));
    }
    if(sky<=0.)return rgb;
    float night=1.-smoothstep(-.44,.02,daylight);
    if(artA.y*night>0.)rgb+=sky*artA.y*night*(1.-solar.w*.94)*spiral(dir,t);
    if(artA.z*solar.w>0.&&dir.y>.005){
        vec3 cloud=vec3(0.);
        float transmit=1.;
        vec3 skyLight=mix(vec3(.085,.086,.18),vec3(.48,.57,.69),1.-night);
        float burst=pow(max(0.,sin(t*.63)*cos(t*1.12)),8.);
        for(int i=0;i<16;i++){
            float h=float(i)/15.;
            vec2 point=(eyeLight.xz+dir.xz*(44.+h*19.)/max(.045,dir.y))*.019+vec2(.056,-.018)*t;
            float n=cirrus(point+vec2(h*.56,0.));
            float density=smoothstep(.24,.68,n)*sin(3.14159*h)*.43;
            vec3 lit=skyLight*(.22+.88*h+.22*noise(point*7.));
            lit+=vec3(.56,.52,1.)*burst*pow(n,3.)*6.;
            cloud+=transmit*density*lit;
            transmit*=1.-density;
        }
        rgb=mix(rgb,cloud+transmit*rgb,artA.z*solar.w*sky*smoothstep(.005,.19,dir.y));
    }
    return rgb;
}
vec3 stableNormal(vec2 uv,vec2 px,vec2 proj,vec3 pos){
    vec2 a=vec2(px.x,0.),b=vec2(0.,px.y);
    vec3 l=pos-fromDepth(uv-a,proj),r=fromDepth(uv+a,proj)-pos;
    vec3 d=pos-fromDepth(uv-b,proj),u=fromDepth(uv+b,proj)-pos;
    vec3 n=cross(abs(l.z)<abs(r.z)?l:r,abs(d.z)<abs(u.z)?d:u);
    return -n/max(1e-10,length(n));
}
vec3 afterglow(vec3 rgb,vec2 uv,float z,vec2 proj,vec2 px,float t){
    mat3 basis=afterBasis();
    vec3 ray=vec3((uv-.5)*proj,1.);
    vec3 dir=normalize(basis*ray);
    if(solar.z>.5&&artA.x+artA.y+artA.z>0.)rgb=weatherSky(rgb,dir,z,t);
    if(z<70.&&artA.w+artB.x+artB.z>0.){
        vec3 pos=ray*z,n=stableNormal(uv,px,proj,pos);
        if(artA.w>0.){
            vec3 bounce=vec3(0.);
            float weight=0.;
            for(int i=0;i<36;i++){
                float f=(float(i)+.5)/36.;
                float a=float(i)*2.399963;
                vec2 at=uv+vec2(cos(a),sin(a))*(.08+2.85*f*f)/(max(.6,z)*proj);
                if(any(greaterThan(abs(at-.5),vec2(.498))))continue;
                vec3 delta=fromDepth(at,proj)-pos;
                float dist=length(delta);
                if(dist>=3.5||dist<.025)continue;
                float facing=max(0.,dot(n,delta/dist));
                float w=(.1+.9*facing)/(1.+dist*dist);
                vec3 src=sampleScene(at);
                float peak=max(max(src.r,src.g),src.b);
                bounce+=src*src*w*smoothstep(.27,.96,peak);
                weight+=w;
            }
            rgb+=artA.w*(1.-clamp(rgb,0.,1.))*bounce*1.45/(2.+weight);
        }
        if(artB.x>0.&&solar.z>.5&&solar.y>.015){
            vec3 sun=transpose(basis)*vec3(solar.xy,0.);
            float occlusion=0.;
            for(int tap=0;tap<5;tap++){
                float shade=0.;
                vec3 light=normalize(sun+vec3(rays[tap]*.032,0.));
                for(int i=1;i<=48;i++){
                    float d=1.6*(float(i)+float(tap)*.2)/49.;
                    vec3 q=pos+n*(.032+.0017*z)+light*d;
                    if(q.z<=.05)break;
                    vec2 at=.5+q.xy/(q.z*proj);
                    if(any(greaterThan(abs(at-.5),vec2(.499))))break;
                    float dz=q.z-zAt(at);
                    float hit=smoothstep(.022,.10,dz)*(1.-smoothstep(.26,.74,dz));
                    shade=max(shade,hit*pow(1.-d*.59,1.4));
                }
                occlusion+=shade*.2;
            }
            rgb*=1.-vec3(.58,.51,.39)*occlusion*artB.x*smoothstep(0.,.35,dot(n,sun))*(1.-.78*solar.w)*eyeLight.w;
        }
        if(artB.z>0.&&z<25.){
            vec3 rel=basis*pos;
            vec3 world=rel+eyeLight.xyz;
            float shade=1.-smoothstep(.17,.62,max(rgb.r,max(rgb.g,rgb.b)));
            float neutral=1.-smoothstep(.04,.19,max(rgb.r,max(rgb.g,rgb.b))-min(rgb.r,min(rgb.g,rgb.b)));
            vec2 rock=vec2(world.x+.42*world.z,world.y-.59*world.z+.19*world.x);
            float field=cirrus(rock*.64);
            float vein=abs(field-.51);
            float glow=exp(-59.*vein)+.25*exp(-15.*vein);
            float spark=pow(.5+.5*sin(rock.y*2.9+rock.x+2.*t+field*8.),4.);
            vec3 gem=mix(vec3(.33,.09,1.),vec3(.04,.94,.99),.5+.5*sin(rock.x+t*.42));
            rgb+=gem*glow*(.38+.76*spark)*artB.z*shade*neutral*(1.-smoothstep(9.,25.,z))*(1.-.96*eyeLight.w);
        }
    }
    if(artB.y>0.){
        vec3 streak=vec3(0.);
        for(int j=-24;j<=24;j++){
            if(j==0)continue;
            float f=float(j)/24.;
            vec2 at=uv+vec2(f*abs(f)*.27*px.x/px.y,0.);
            if(abs(at.x-.5)>.499)continue;
            vec3 src=sampleScene(at);
            float lum=dot(src,vec3(.25,.62,.13));
            float contrast=lum-dot(sampleScene(at+vec2(0.,9.*px.y))+sampleScene(at-vec2(0.,9.*px.y)),vec3(.125,.31,.065));
            streak+=src*smoothstep(.73,.99,lum)*smoothstep(.04,.3,contrast)*exp(-abs(f)*2.)*(.71+.29*cos(f*12.+vec3(1.,3.,5.)));
        }
        rgb+=vec3(.52,.77,1.)*artB.y*streak*.095;
    }
    if(artB.w>0.&&z<1200.){
        float heat=0.;
        for(int i=0;i<16;i++){
            float f=float(i)/16.;
            vec2 at=uv-vec2(.006*sin(float(i)*2.4),f*.105);
            if(at.y<0.)continue;
            vec3 src=sampleScene(at);
            float hot=smoothstep(.7,1.,src.r)*smoothstep(.26,.58,src.r-src.b)*smoothstep(.14,.39,src.g);
            heat+=hot*(1.-f)*smoothstep(-.25,.1,z-zAt(at)+.21)*.16;
        }
        heat=min(1.,heat)*artB.w;
        vec2 shift=vec2(noise(uv*vec2(62.,21.)-vec2(0.,t*2.1))-.5,sin(uv.x*56.+t*3.)*.28)*.016*heat;
        rgb+=sampleScene(uv+shift)-sampleScene(uv);
        rgb+=vec3(.57,.16,.029)*heat*(1.-clamp(rgb,0.,1.));
    }
    return rgb;
}

// Projected accents are measured in world units and clipped against scene depth.
mat2 spinFX(float a){float c=cos(a),s=sin(a);return mat2(c,s,-s,c);}
float filament(float d,float w){
    float q=abs(d)/max(.0001,w);
    return exp(-q*1.65)+.24*exp(-q*.32);
}
float sparkle(vec2 q,float s){
    q=abs(q)/s;
    return exp(-3.*length(q))+.7*exp(-min(q.x,q.y)*17.-max(q.x,q.y)*1.9);
}
float facets(vec2 p,float n){
    float a=6.2831853/n;
    return length(p)*cos(mod(atan(p.y,p.x+.000001)+.5*a,a)-.5*a);
}
float visibilityFX(vec4 loc,float z,vec2 proj){
    vec2 center=.5+loc.xy/(loc.z*proj);
    float front=loc.z-.44*loc.w;
    if(any(greaterThan(abs(center-.5),vec2(.5))))return 0.;
    return smoothstep(front-.14,front+.07,z)*smoothstep(front-.14,front+.07,zAt(center));
}
vec3 targetLight(vec3 rgb,vec2 uv,float z,vec2 proj){
    vec4 loc=focusFX[0];
    if(loc.w<=0.)return rgb;
    vec2 q=(uv-.5)*proj*loc.z-loc.xy;
    vec4 motion=focusFX[3];
    float w=motion.x,h=loc.w,hit=motion.y,t=motion.z;
    float scale=max(.42,.44*h+.37*w)*(1.+.07*hit);
    vec2 p=q/scale;
    float d=length(p);
    if(d>2.2)return rgb;
    float alpha=focusFX[2].w*visibilityFX(loc,z,proj);
    if(alpha<=0.)return rgb;
    int m=int(focusFX[1].w);
    float a=atan(p.y,p.x+.00001),k=float(m);
    vec3 ink=mix(focusFX[1].rgb,focusFX[2].rgb,.5+.5*sin(2.*a-t*2.));
    vec3 pearl=mix(ink,vec3(1.),.63);
    float path=0.,shine=0.;
    
    float amp=.86+.14*sin(t*3.+k);
    if(m==21||m==32){
        // Retain the silhouette from the posed mesh. No screen-space band in midair.
        float surface=1.-smoothstep(w*.83,w*1.48,abs(z-loc.z));
        float mask=surface*(1.-smoothstep(w,w*1.36,abs(q.x)))*(1.-smoothstep(.47,.53,abs(q.y)/h));
        float lum=max(rgb.r,max(rgb.g,rgb.b));
        float lit=smoothstep(.6,.98,lum);
        for(int j=0;j<8;j++){
            vec2 at=uv+rays[j]*min(.009,.051/(loc.z*proj.y));
            vec3 tex=sampleScene(at);
            float same=1.-smoothstep(.03,.16,abs(zAt(at)-z));
            lit+=.095*same*smoothstep(.62,.98,max(tex.r,max(tex.g,tex.b)));
        }
        shine=mask*min(1.,lit);
        path=m==32?mask*pow(.5+.5*cos(q.y*115.-t*6.),6.):.42*shine;
    }else if(m==5||m==6||m==38||m==39){
        float v=q.y/h+.5;
        float side=abs(q.x)/(w+.075);
        float e=filament(side-1.12,.14)*(1.-smoothstep(.41,.53,abs(v-.5)));
        if(m==5)e*=smoothstep(.1,.6,.5+.5*sin(42.*v-5.*t));
        if(m==39)e*=.35+.65*noise(vec2(v*11.,floor(t*14.)));
        path=e*(m==38?.65:.4);
        shine=e*exp(-17.*abs(v-.5-.42*sin(t*(m==6?1.7:2.5))));
    }else if(m==1||m==2||m==42){
        float angle=t*(m==1?.75:-.45);
        vec2 b=abs(spinFX(-angle)*p);
        if(m==42){
            // Pendulum corners already have a rotating mesh. Follow their emitted light.
            float l=max(rgb.r,max(rgb.g,rgb.b));
            shine=smoothstep(.74,.99,l)*smoothstep(.21,.38,d)*(1.-smoothstep(.7,.91,d));
            path=.2*shine;
        }else{
            float span=m==1?.82:1.05;
            path=filament(b.x+b.y-span,.021)*smoothstep(.1,.55,max(b.x,b.y));
            shine=sparkle(vec2(max(b.x,b.y)-span,min(b.x,b.y)),.115);
        }
    }else if(m==3||m==11||m==13||m==28){
        vec2 crown=vec2(q.x,q.y-h*.51)/scale;
        if(m==28){
            crown.x=abs(crown.x);
            path=filament(crown.y+.78-.45*crown.x-.12*sin(6.*crown.x-t),.055)*smoothstep(.24,.67,crown.x)*(1.-smoothstep(.83,1.45,crown.x));
        }else{
            crown.y-=m==13?.43:.19;
            if(m==11)crown.y-=.13*cos(crown.x*18.+t);
            float r=length(crown*vec2(1.,m==13?1.:3.5));
            path=filament(r-(m==13?.37:.61),.043);
            shine=path*pow(.5+.5*cos(crown.x*9.-t*3.),4.);
        }
    }else if(m==23||m==26||m==34||m==37||m==41){
        vec2 seal=p;
        if(m==34||m==37||m==41)seal.y=(q.y+h*.46)*3.7/scale;
        float r=length(seal),theta=atan(seal.y,seal.x+.00001)-t*.47;
        float count=m==23?60.:m==26?8.:m==41?12.:m==37?20.:6.;
        float glyph=pow(.5+.5*cos(theta*count),7.);
        path=filament(r-.98,.022)*(.19+.81*glyph);
        shine=filament(r-1.045,.032)*glyph;
        if(m==37){path*=.4;shine*=.35;}
    }else if(m==8||m==18||m==20||m==22||m==25||m==31||m==36){
        float blades=m==8?3.:m==18?7.:m==20?4.:m==22?6.:m==25?9.:m==31?5.:8.;
        float sector=6.2831853/blades;
        float phase=a+t*(m==20||m==25?.57:-.81);
        vec2 v=spinFX(mod(phase+.5*sector,sector)-.5*sector)*vec2(d,0.)-vec2(.94+.075*sin(phase*blades+t),0.);
        shine=sparkle(v,.093);
        path=filament(v.y,.02)*exp(-abs(v.x)*8.);
        if(m==36||m==31)path+=filament(abs(v.x)+abs(v.y)*1.7-.12,.017);
    }else if(m==10||m==14||m==24||m==27||m==30||m==33||m==40){
        float turns=m==10?4.:m==24?2.5:m==27?6.:m==33?3.:m==40?5.:1.7;
        float band=p.x-.78*sin(p.y*turns+t*1.6);
        float envelope=1.-smoothstep(.72,1.12,abs(p.y));
        path=filament(band,m==33?.14:.032)*envelope;
        if(m==40||m==10)path+=filament(band-2.*p.x,.03)*envelope;
        if(m==14||m==30)path*=.4+.6*cos(p.y*36.+t*4.);
        if(m==30)ink=mix(ink,vec3(1.,.64,.12),.68);
        shine=path*pow(.5+.5*sin(p.y*11.-t*4.),3.);
    }else if(m==9||m==15||m==19||m==35){
        vec2 disc=spinFX(m==15?.38:-.32)*p;
        disc.y*=m==15?4.:m==19?2.4:1.;
        float l=length(disc);
        float flame=noise(disc*7.+t*.6);
        path=filament(l-.98-(m==35?.16*flame:0.),.042)*(.34+.66*flame);
        shine=path*pow(.5+.5*sin(a*(m==9?2.:5.)-t*3.),2.);
        if(m==19)rgb*=1.-.08*alpha*motion.w*exp(-d*d*1.7);
    }else{
        // Ghosts, orbs, serpent, butterflies, dragon and rose petals.
        float count=m==0?3.:m==4?5.:m==7?2.:m==12?1.:m==16?6.:m==17?4.:7.;
        float turn=a-t*(m==7?-1.22:m==17?1.66:1.14);
        float orbit=.88+.12*cos(turn*count+t);
        if(m==17)orbit+=.15*sin(a*2.+t*4.);
        if(m==29)orbit=.83+.19*cos(turn*5.);
        float trail=pow(.5+.5*cos(turn*count),m==16?12.:3.);
        path=filament(d-orbit,m==0||m==7?.079:.034)*trail;
        shine=path*trail;
        if(m==12||m==17)path+=filament(d-orbit-.09,.023)*trail;
    }
    float response=hit*filament(d-.78-.32*(1.-hit),.055);
    if(m==21||m==32)response*=shine;
    vec3 color=ink*(max(0.,path)*.49*amp)+pearl*shine*.57;
    return rgb+(1.-clamp(rgb,0.,1.))*alpha*(motion.w*color+response*pearl*.55);
}
vec3 finalLight(vec3 rgb,vec2 uv,float z,vec2 proj,int i){
    vec4 loc=finishFX[i],tone=finishFX[i+1],params=finishFX[i+2];
    if(loc.w<=0.)return rgb;
    vec2 q=(uv-.5)*proj*loc.z-loc.xy;
    float scale=.67*loc.w;
    vec2 p=q/scale;
    float r=length(p);
    if(r>3.7)return rgb;
    float visible=visibilityFX(loc,z,proj);
    if(visible<=0.)return rgb;
    int m=int(tone.w);
    float t=params.x,dt=t-params.y;
    float before=smoothstep(-min(params.y,.85),0.,dt)*(1.-smoothstep(0.,.18,dt));
    float life=max(0.,dt)/1.6;
    float fade=1.-smoothstep(.13,1.,life);
    float strike=exp(-abs(dt)*9.);
    float u=1.-pow(max(0.,1.-life),3.);
    float a=atan(p.y,p.x+.000001);
    vec3 ink=tone.rgb;
    float energy=max(ink.r,max(ink.g,ink.b));
    vec3 hot=mix(ink,vec3(energy),.77);
    float radius=.12+2.4*u;
    float wave=filament(r-radius,.052)*fade*step(0.,dt);
    vec2 n=p/max(.002,r);
    vec2 offset=n*(wave*.073+strike*.043*exp(-r*2.));
    float light=0.,core=0.;
    vec2 b=spinFX(t*.8)*p;
    float streak=exp(-abs(p.y)*32.-abs(p.x)*1.68);
    if(m==3||m==13||m==31||m==43){
        float pull=before*(1.-smoothstep(.25,1.86,r));
        float angle=a+3.8*r-t*(m==31?2.:5.);
        offset-=p*pull*.26;
        float iris=.13+.55*before;
        float accretion=filament(r-iris,.055);
        float rays=pow(.5+.5*cos(angle*(m==31?7.:3.)),4.);
        light=before*(accretion+1.4*rays*exp(-abs(r-iris)*3.2));
        core=accretion*before*.48+streak*strike;
        if(m==3||m==43)rgb*=1.-.84*visible*before*(1.-smoothstep(.04,iris,r));
        if(m==13)light+=filament((abs(b.x)+abs(b.y))-iris,.038)*before;
        if(m==31)ink=mix(ink,vec3(.02,.81,.66)*energy,.63);
    }else if(m==1||m==5||m==11||m==15||m==18||m==27||m==36){
        float lift=dt*1.45;
        float width=m==15?.62:m==18?.24:.13;
        float drift=sin(p.y*4.-t*5.)*(m==15?0.:.16);
        float beam=exp(-abs(p.x-drift)/width)*smoothstep(-1.,-.32,p.y)*(1.-smoothstep(1.4,3.1,p.y));
        float ray=filament(abs(p.x)-.23-.09*sin(p.y*5.-t*4.),.022);
        light=beam*(.45+.27*sin(19.*p.x+t*2.))*(before+fade*step(0.,dt));
        core=(ray*.52+beam)*exp(-abs(p.y-lift)*2.3)*fade;
        if(m==18||m==27){
            float wing=abs(p.x);
            light+=filament(p.y-.64*wing+.24*sin(wing*5.)+.13,.089)*exp(-wing)*fade*smoothstep(0.,.35,wing);
        }
        if(m==11)light+=filament(abs(p.x)-.37-.14*cos(p.y*7.+t*4.),.036)*exp(-abs(p.y-lift)*1.6)*fade;
        if(m==5)light+=filament(abs(p.x)-.58,.027)*exp(-abs(p.y-lift))*fade;
        if(m==11||m==36)offset+=vec2(drift,.19)*beam*before;
        if(m==15)ink=mix(ink,vec3(.11,1.,.8)*energy,.6);
    }else if(m==4||m==20||m==21||m==33||m==39||m==42){
        vec2 slash=spinFX(m==39?.91:m==42?t*2.:m==21?.21:0.)*p;
        float line=slash.x;
        if(m==4||m==20)line+=.41*(cirrus(vec2(slash.y*3.,floor(t*12.)))-.5);
        if(m==20)line+=.21*sin(slash.y*8.+t*4.);
        float v=(1.-smoothstep(1.,2.8,abs(slash.y)))*(before+strike);
        light=filament(line,.078)*v;
        core=filament(line,.019)*v+strike*streak;
        offset.x+=sign(line)*exp(-abs(line)*5.)*.045*strike;
        if(m==39)rgb*=1.-.62*strike*visible*exp(-r*r);
        if(m==33)ink=mix(ink,vec3(1.,.75,.25)*energy,.61);
    }else if(m==7||m==8||m==12||m==40){
        float petals=m==7?3.:m==8?8.:m==12?4.:6.;
        float bloom=pow(abs(cos(petals*.5*a-t*.8)),.65);
        float edge=.16+u*(.88+.74*bloom);
        light=(filament(r-edge,.076)+.47*filament(r-edge*.61,.05))*fade*step(0.,dt);
        core=light*bloom+strike*streak;
        if(m==7)ink=mix(ink,vec3(1.,.39,.065)*energy,.68);
        if(m==8)ink=mix(ink,vec3(1.,.15,.36)*energy,.62);
    }else if(m==9||m==22||m==34||m==35||m==38||m==41){
        vec2 cell=m==41?floor(p*13.)/13.:p;
        float sides=m==22?11.:m==34?9.:m==38?6.:m==35?5.:8.;
        float crack=abs(sin(atan(cell.y,cell.x+.00001)*sides*.5+.67*noise(cell*7.)));
        float extent=1.-smoothstep(radius*.42,radius+.3,r);
        float shatter=extent*fade*step(0.,dt);
        offset+=shatter*(hash(floor(cell*7.))-.5)*.14;
        light=exp(-crack*17.)*shatter;
        core=filament(facets(b,sides)-radius*.7,.042)*shatter;
        if(m==38)ink=mix(ink,(.57+.4*cos(vec3(0.,2.,4.)+a*2.))*energy,.72);
    }else if(m==10||m==23||m==24||m==30||m==37){
        float divs=m==23?8.:m==24?3.:m==30?4.:12.;
        float teeth=pow(.5+.5*cos(divs*(a+t*.51)),12.);
        float seal=m==23||m==30?facets(b,4.):r;
        light=filament(seal-.88-.15*teeth,.042)*(before+strike);
        core=filament(seal-1.12,.068)*teeth*(before+fade*step(0.,dt));
        if(m==37)light+=filament(seal-.54,.017)*before;
        if(m==37||m==10)core+=filament(b.x,.025)*smoothstep(-.1,.06,b.y)*(1.-smoothstep(.73,.92,b.y))*before;
    }else if(m==14||m==16||m==17||m==19||m==26||m==28||m==29||m==32){
        // Local headlights, impact dust or contrails, leaving the miniature actors legible.
        vec2 track=p;
        if(m==19)track=vec2(p.y,-p.x);
        float travel=m==17||m==26?dt*4.:m==14?dt*1.7:0.;
        float dust=exp(-abs(track.y+.63)*6.-abs(track.x-travel)*1.7)*noise(track*9.-t);
        light=dust*(before+fade*step(0.,dt));
        core=streak*strike;
        if(m==14||m==17||m==26){
            float beams=sparkle(vec2(abs(track.x-travel)-.49,track.y+.31),.21);
            core+=beams*(before+fade*step(0.,dt));
        }
        if(m==16)core+=filament(p.y+.67,.038)*strike*exp(-abs(p.x));
        if(m==26)core+=filament(p.y+.24,.064)*exp(-abs(p.x-travel)*.68)*strike;
        if(m==32)light+=exp(-abs(p.y)*8.)*before*.29;
        if(m==16||m==28)light+=exp(-abs(track.y+.64)*10.-abs(track.x)*.9)*wave;
        if(m==29||m==32)light+=sparkle(vec2(abs(p.x)-.84,p.y-.61),.36)*(before+strike);
    }else{
        // Burst, pulse, supernova and nuclear blast.
        float front=m==2?abs(r-radius*.72):abs(r-radius*.5);
        core=exp(-r*3.1)*strike*2.+streak*strike;
        light=exp(-front*7.)*fade*step(0.,dt)+before*exp(-r*5.);
        if(m==6||m==25){
            light+=pow(.5+.5*cos(a*13.+r*3.),3.)*exp(-r)*strike;
            core+=filament(p.y,.047)*exp(-abs(p.x)*.88)*strike;
        }
        if(m==25)ink=mix(ink,vec3(1.,.54,.07)*energy,.8);
    }
    float debris=0.;
    if(dt>0.){
        float al=(a/6.2831853+.5)*83.;
        for(int k=-1;k<=1;k++){
            float seed=hash(vec2(mod(floor(al)+float(k),83.),float(m)+.34));
            float da=fract(al)-float(k)-seed;
            float target=(.41+seed*2.47)*u+.08;
            float dotD=length(vec2(da*max(.13,r)*.077,(r-target)*.45));
            debris+=exp(-dotD*112.)*fade*(.3+seed);
        }
    }
    vec2 shift=offset*scale/(loc.z*proj)*params.z;
    float edge=1.-smoothstep(2.8,3.68,r);
    rgb+=(sampleScene(uv+shift)-sampleScene(uv))*visible*edge;
    vec3 lightFX=ink*(light*.75+.44*wave)+hot*(core*.85+debris*params.w*1.48);
    return rgb+(1.-clamp(rgb,0.,1.))*lightFX*visible*edge;
}

// Vesper: all positions are relative to the eye until the material sample.
vec3 vesperLight(vec3 rgb,vec2 uv,vec2 proj,vec2 px,float z,float t){
    vec4 air=vesper[0],night=vesper[1],stone=vesper[2],water=vesper[3],lens=vesper[4],env=vesper[5];
    mat3 basis=afterBasis();
    vec3 ray=basis*vec3((uv-.5)*proj,1.);
    vec3 dir=normalize(ray);
    vec3 sun=vec3(solar.xy,0.);
    vec3 screenSun=transpose(basis)*sun;
    float altitude=solar.y;
    float moon=1.-smoothstep(-.49,.03,altitude);
    float day=smoothstep(.01,.31,altitude);
    float sky=smoothstep(800.,1200.,z);
    float luma=dot(rgb,vec3(.2126,.7152,.0722));
    float dry=1.-solar.w;
    float arc=atan(dir.z,dir.x+.000001);
    if(solar.z>.5){
        if(air.x>0.&&sky>0.&&dir.y>0.){
            vec2 v=(dir.xz*105./max(.035,dir.y)+eyeLight.xz)*vec2(.0038,.014)+vec2(t*.024,.0);
            float cloud=cirrus(v+noise(v*.6));
            float lip=smoothstep(.46,.76,cloud);
            float mask=smoothstep(.008,.13,dir.y)*(1.-smoothstep(.21,.69,dir.y));
            vec3 edge=mix(vec3(.14,.17,.31),vec3(1.,.71,.52),1.-moon);
            vec3 haze=mix(edge,vec3(1.)*(.27+.55*day),lip);
            rgb=mix(rgb,haze,sky*air.x*mask*smoothstep(.38,.64,cloud)*(.34+.48*day));
        }
        if(screenSun.z>.05&&air.y+air.z>0.){
            vec2 light=.5+screenSun.xy/(screenSun.z*proj);
            if(all(lessThan(abs(light-.5),vec2(.499)))){
                vec2 delta=light-uv;
                if(air.y>0.){
                    float sum=0.,windows=0.,prev=0.;
                    for(int i=0;i<36;i++){
                        float x=(float(i)+.5)/36.;
                        float v=smoothstep(800.,1200.,zAt(uv+delta*x));
                        windows+=abs(v-prev);
                        prev=v;sum+=v*(1.-.6*x);
                    }
                    float shade=smoothstep(2.,10.,z)*smoothstep(.5,4.,windows);
                    vec3 shafts=mix(vec3(1.,.48,.19),vec3(1.,.91,.72),day);
                    rgb+=shafts*shade*air.y*sum*.031*exp(-length(proj*delta)*1.5)*dry;
                }
                if(air.z>0.){
                    float clear=0.;
                    for(int j=0;j<8;j++)clear+=smoothstep(700.,1200.,zAt(light+rays[j]*px*4.))*.125;
                    float weight=air.z*clear*dry*pow(max(0.,screenSun.z),5.)*smoothstep(-.09,.12,altitude);
                    float r=length(proj*delta);
                    rgb=mix(rgb,vec3(1.,.91,.73),weight*(.15*exp(-r*1.3)+.76*exp(-r*7.)));
                }
            }
        }
        if(air.w>0.){
            float hour=1.-smoothstep(.04,.31,abs(altitude+.16));
            vec3 haze=mix(vec3(.27,.18,.52),vec3(.23,.46,.88),smoothstep(-.15,.57,dir.y));
            rgb=mix(rgb,haze,hour*air.w*eyeLight.w*(1.-exp(-.021*z))*.67);
        }
        if(moon>0.&&sky>0.&&dir.y>.0){
            float strength=moon*dry*sky*smoothstep(0.,.14,dir.y);
            if(night.y>0.){
                float h=dir.y*31.+3.*noise(dir.xz*4.+t*.014)+.44*sin(arc*4.+t*.27);
                float bands=.48+.52*sin(h);
                rgb+=strength*night.y*exp(-abs(dir.y-.29)*5.)*mix(vec3(.09,.018,.14),vec3(.036,.42,.29),bands)*.68;
            }
            if(night.z>0.){
                vec3 polar=dir;polar.yz=spinFX(.72)*dir.yz;
                float dist=length(polar.xy);
                float angle=atan(polar.y,polar.x+.00001);
                float band=floor(dist*157.);
                float seed=hash(vec2(band,37.));
                float trail=fract((angle+t*.024)*.95492966+seed*11.);
                float aa=clamp(fwidth(dist)*157.,.04,1.);
                float star=exp(-abs(fract(dist*157.)-.5)*5./aa)*exp(-trail*16.);
                rgb+=mix(vec3(.47,.71,1.),vec3(1.,.78,.56),seed)*strength*night.z*star*smoothstep(.13,.39,dist);
            }
            if(night.w>0.){
                for(int i=0;i<9;i++){
                    float fi=float(i);
                    float clock=t*.13+fi*.631;
                    float age=fract(clock);
                    vec2 seed=vec2(fi,floor(clock));
                    float theta=6.2831853*hash(seed);
                    vec2 q=vec2(atan(sin(arc-theta),cos(arc-theta)),dir.y-.23-.52*hash(seed+21.));
                    q=spinFX(.48)*q;q.x+=.96*(age-.5);
                    float alpha=sin(age*3.14159);
                    float dust=exp(-abs(q.y)*151.)*exp(-abs(q.x)*6.)*smoothstep(-.008,.01,q.x);
                    float flash=exp(-length(q)*109.);
                    float fragment=exp(-length(q-vec2(.074,.014)*age)*185.);
                    rgb+=vec3(.68,.87,1.)*alpha*alpha*strength*night.w*(flash+dust*.54+fragment*.73);
                }
            }
        }
        if(lens.z>0.){
            vec3 lifted=sqrt(max(rgb,vec3(0.)))*vec3(.51,.66,.86);
            rgb=mix(rgb,max(lifted,rgb),lens.z*moon*(1.-smoothstep(.14,.64,luma))*eyeLight.w);
        }
    }
    if(stone.x>0.&&env.x<-.5){
        vec2 p=dir.xz*2.+dir.y*3.;
        float f=cirrus(p*2.+vec2(.047,-.165)*t);
        float embers=pow(noise(p*61.-vec2(.44,t*.82)),10.);
        vec3 haze=mix(vec3(.14,.019,.038),vec3(.88,.19,.04),f*f);
        rgb=mix(rgb,haze,stone.x*(1.-exp(-.024*z))*(.35+.58*f));
        rgb+=vec3(1.,.38,.08)*embers*stone.x*smoothstep(6.,26.,z);
    }
    if(stone.y>0.&&env.x>.5&&sky>0.){
        vec2 q=dir.xz+dir.y*.52;
        float f=cirrus(q*4.+t*.016);
        float vein=abs(f-.57);
        vec3 energy=mix(vec3(.52,.08,1.),vec3(.51,.97,1.),exp(-vein*260.));
        rgb+=energy*stone.y*sky*(.15*exp(-12.*vein)+.88*exp(-vein*128.));
    }
    if(z<108.&&night.x+stone.z+stone.w+water.x+water.y>0.){
        vec3 pos=eyeLight.xyz+ray*z;
        vec3 n=basis*stableNormal(uv,px,proj,ray*z);
        float flatness=smoothstep(.53,.98,n.y);
        float neutral=1.-smoothstep(.045,.19,max(rgb.r,max(rgb.g,rgb.b))-min(rgb.r,min(rgb.g,rgb.b)));
        float blue=smoothstep(.014,.18,rgb.b-rgb.r)*flatness;
        vec2 rock=pos.xz+vec2(.38,.74)*pos.y;
        float tiny=noise(rock*28.);
        if(night.x>0.&&solar.z>.5){
            float lateral=abs(dir.z);
            float glints=pow(noise(rock*vec2(2.,17.)+vec2(.74,.49)*t),3.);
            float shine=exp(-lateral*9.)*smoothstep(.0,.45,-dir.x*sun.x);
            rgb+=night.x*blue*moon*shine*(.36+2.7*glints)*vec3(.48,.75,1.);
        }
        if(stone.z>0.){
            float rain=max(env.w,solar.w);
            float oil=stone.z*rain*flatness*neutral*smoothstep(.11,.32,luma);
            float graze=pow(1.-min(1.,abs(dot(n,dir))),2.);
            rgb=mix(rgb,rgb*.71+vec3(.39,.54,.79)*graze*(.51+.75*tiny),oil);
        }
        if(stone.w>0.&&solar.z>.5){
            float green=smoothstep(.025,.16,rgb.g-max(rgb.r,rgb.b));
            vec2 cell=rock*8.;
            float light=pow(max(.0,cos(hash(floor(cell))*28.+dir.x*16.+t*.87)),7.);
            float bead=exp(-dot(fract(cell)-.5,fract(cell)-.5)*56.);
            float morning=smoothstep(.0,.17,sun.x)*(1.-smoothstep(.48,.96,altitude))*day;
            rgb+=vec3(.81,1.,.95)*light*bead*green*stone.w*morning;
        }
        if(water.x>0.&&env.z>.05){
            float frost=smoothstep(.52,.91,luma)*env.z;
            float edge=abs(z-zAt(uv+px*vec2(2.,0.)))+abs(z-zAt(uv+px*vec2(0.,2.)));
            float crystal=pow(tiny,5.)+.66*smoothstep(.032,.23,edge);
            rgb=mix(rgb,vec3(.84,.95,1.),water.x*frost*min(1.,crystal));
        }
        if(water.y>0.&&solar.z>.5){
            vec2 cell=rock*vec2(7.,24.);
            float blink=pow(.5+.5*cos(t*3.+tiny*4.+hash(floor(cell))*21.),9.);
            float peak=exp(-abs(fract(cell.y)-.5)*10.)*blink;
            rgb+=water.y*blue*day*peak*vec3(1.,.94,.73);
        }
    }
    if(water.z>0.||lens.w>0.){
        vec3 amber=vec3(0.),ghost=vec3(0.);
        for(int i=0;i<8;i++){
            for(int j=1;j<=4;j++){
                float k=float(j);
                vec3 src=sampleScene(uv+rays[i]*px*k*k*1.88);
                amber+=src*smoothstep(.71,.96,src.r)*smoothstep(.19,.41,src.r-src.b)*smoothstep(.31,.63,src.g)/k;
                vec2 sampleAt=vec2(.5)+(.5-uv)*.94+rays[i]*px*k*3.3;
                vec3 mirrored=sampleScene(sampleAt);
                ghost+=smoothstep(.78,.99,min(mirrored.g,mirrored.r))*mirrored*(.55+.45*cos(k*1.5+vec3(0.,1.,3.)));
            }
        }
        rgb+=water.z*amber*vec3(.042,.031,.016)*(1.-clamp(rgb,0.,1.));
        rgb+=lens.w*ghost*.036*smoothstep(.024,.19,length(uv-.5));
    }
    if(env.y>.5){
        if(water.w>0.){
            vec3 transmission=exp(-z*vec3(.124,.057,.031));
            rgb=mix(rgb,rgb*transmission+vec3(.012,.19,.29)*(1.-transmission),water.w);
        }
        if(lens.x>0.){
            float shafts=0.;
            for(int i=0;i<14;i++){
                vec3 samplePos=eyeLight.xyz+ray*min(z,24.)*(float(i)+.5)/14.;
                vec2 caustic=samplePos.xz+sun.xy*samplePos.y*.43;
                float a=noise(caustic*.73+t*.086);
                shafts+=exp(-abs(a-.59)*23.);
            }
            rgb+=vec3(.16,.52,.61)*day*lens.x*shafts*.09*smoothstep(.1,6.,z);
        }
        if(lens.y>0.){
            for(int j=1;j<=6;j++){
                float dist=float(j)*1.64;
                if(z<dist)break;
                vec2 p=(dir.xy+dir.z*.34)*dist*4.+eyeLight.xy*4.+eyeLight.z*.76+vec2(.08,t*.23);
                vec2 seed=floor(p);
                float alpha=smoothstep(.7,.98,hash(seed));
                vec2 d=fract(p)-.5;
                rgb+=vec3(.54,.93,1.)*alpha*exp(-dot(d,d)*185.)*lens.y*.63;
            }
        }
    }
    return rgb;
}

// Planetarium: camera-space rays, spherical atlas and local tangent-plane optics.
vec3 infinitySky(vec3 d){
    float t=observatory.x,az=observatory.y,el=observatory.z;
    int scene=int(observatory.w);
    vec3 east=vec3(-cos(az),0.,-sin(az));
    vec3 axis=vec3(-sin(az)*cos(el),sin(el),cos(az)*cos(el));
    vec3 north=cross(east,axis);
    float front=dot(axis,d);
    vec2 p=vec2(dot(east,d),dot(north,d))/(.245*optics.x*max(.1,front));
    float r=length(p);
    vec3 ray=d;
    if(scene==0 && front>0.) {
        float bend=.24*exp(-.54*r*r)/max(.1,r);
        ray=normalize(d-bend*(east*p.x+north*p.y)/max(.05,r)*optics.x);
    }
    float lon=atan(ray.x,ray.z+.000001)/6.2831853;
    float lat=asin(clamp(ray.y,-1.,1.));
    vec2 st=vec2(fract(lon+.5+t*.00052),clamp(1.-lat*.63661977,.002,.998));
    vec3 bg=textureLod(Atlas,st,0.).rgb;
    float scint=.8+.2*sin(4.*t+380.*ray.x+210.*ray.z);
    bg=bg*1.39+max(bg-.57,0.)*scint;
    if(optics.w>1.5){
        float arc=lat+.12*sin(lon*25.13274+t*.24)+.047*sin(lon*62.83185-t*.48);
        float haze=exp(-12.*abs(arc-.36));
        if(scene==0)bg+=vec3(.45,.18,.82)*haze*(.4+.6*pow(.5+.5*sin(86.*arc+t*1.7),3.));
        else if(scene==3)bg+=vec3(.08,.54,.72)*haze*(.52+.48*sin(lon*175.929+t+3.*sin(arc*5.)));
        else for(int i=0;i<3;i++){
            float k=float(i)+1.,signY=scene==2?-1.:1.;
            vec2 cell=vec2(lon*96.,lat*16.)*k+t*vec2(.28*k,signY*.83);
            float seed=hash(floor(cell));
            vec2 local=fract(cell)-.5-.29*sin(vec2(12.,37.)*seed+t*.6);
            bg+=(scene==2?vec3(1.,.35,.065):vec3(.5,.8,1.))*step(.79,seed)*exp(-340.*dot(local,local))*(.6+.4*sin(43.*seed+t*2.));
        }
    }
    if(front<=0. || r>5.)return bg;
    vec3 color=bg;
    float aa=.003;
    if(scene==0){
        vec2 a=spinFX(.22)*p;
        float h=.535;
        vec3 tint=mix(vec3(.32,.13,1.),vec3(1.,.23,.48),smoothstep(-1.2,1.2,a.x));
        color*=smoothstep(h-aa,h+aa,r);
        float arc=sqrt(max(0.,1.-a.x*a.x/1.28));
        float offset=.81*arc*arc;
        float ring=abs(r-h);
        color+=tint*(.25*exp(-ring*6.)+1.6*exp(-ring*92.));
        for(int i=0;i<3;i++){
            float side=i==0?0.:i==1?1.:-.68;
            float y=a.y-side*offset;
            float dist=length(vec2(a.x,y*(i==0?6.:4.)));
            float flow=atan(y*5.,a.x+.00001)+t*(i==0?1.:-.62)/max(.37,dist);
            float swirl=cirrus(vec2(dist*13.+.53*sin(flow),cos(flow)*1.5+dist*1.6));
            float bands=.78+.22*sin(67.*dist+swirl*7.);
            float amount=(.28+.72*bands)*(.24+swirl)*exp(-abs(y)*(i==0?13.:17.));
            amount*=i==0?1.-smoothstep(1.25,2.45,dist):arc*smoothstep(h-.04,h+.055,r);
            if(i==0)amount*=smoothstep(-.045,.01,-a.y+.075*abs(a.x));
            vec3 plasma=mix(tint,vec3(1.,.81,.65),clamp(amount*1.15,0.,1.));
            color+=plasma*amount*2.6*(1.+.33*sin(flow));
        }
    }else if(scene==1){
        vec2 q=spinFX(-.34)*p;
        float ringDist=length(q*vec2(1.,4.75));
        float ring=smoothstep(1.04,1.09,ringDist)*(1.-smoothstep(1.82,1.86,ringDist));
        ring*=.22+.66*noise(vec2(167.*ringDist,1.))+.12*cos(357.*ringDist);
        vec3 ice=vec3(.31,.96,.94);
        vec3 dust=mix(vec3(.9,.56,.27),ice,smoothstep(1.,1.8,ringDist));
        if(q.y>=0.)color=mix(color,dust,ring);
        vec3 n=vec3(q/.83,sqrt(max(0.,1.-r*r/.6889)));
        float bands=cirrus(vec2(n.x*2.+t*.08,n.y*13.+noise(n.xy*4.)));
        float fine=.5+.5*sin(100.*n.y+12.*bands);
        vec3 gas=mix(vec3(.035,.082,.19),ice,clamp(.09+bands*.86+fine*.21,0.,1.));
        float light=max(0.,dot(n,normalize(vec3(-.72,.52,.26))));
        vec3 body=gas*(.16+light)+ice*.54*pow(1.-n.z,3.)*(light+.15);
        color=mix(color,body,1.-smoothstep(.826,.834,r));
        color+=ice*.27*exp(-abs(r-.83)*22.);
        if(q.y<0.)color=mix(color,dust,ring);
        float m=length(p-vec2(1.16*cos(t*.22),.81+.26*sin(t*.22)));
        color=mix(color,vec3(.42,.71,.81)*(.2+smoothstep(.055,.103,m)),1.-smoothstep(.1,.107,m));
    }else if(scene==2){
        vec2 unit=p/max(.001,r);
        float fire=cirrus(unit*4.+t*.17+vec2(r*4.-t*.49));
        float corona=.62+fire*.21;
        float dist=abs(r-corona);
        vec3 gold=vec3(1.,.32,.045);
        color+=gold*(.6+fire*2.)*exp(-dist*4.4)+vec3(1.,.77,.33)*exp(-dist*24.);
        float shadow=length(p-vec2(.103*sin(t*.23),.053));
        color=mix(vec3(.016,.004,.021),color,smoothstep(.654,.662,shadow));
        color+=gold*.61*exp(-abs(shadow-.658)*76.);
        for(int i=0;i<3;i++){
           float a=t*(.13+.024*float(i))+2.09*float(i);
           vec2 k=spinFX(a)*p;
           float loop=length((k-vec2(.8,0.))*vec2(1.,1.8));
           color+=gold*.44*exp(-abs(loop-.29-.04*fire)*85.)*smoothstep(.66,.77,shadow);
        }
    }else{
        vec2 q=spinFX(t*.145)*p;
        for(int i=0;i<2;i++){
            float signum=i==0?1.:-1.;
            vec3 hue=i==0?vec3(.2,.55,1.):vec3(1.,.17,.49);
            vec2 c=q-vec2(.61*signum,0.);
            float dist=length(c);
            color+=hue*(.12/max(.05,dist)+.75*exp(-dist*5.))*exp(-dist*.92);
            color+=vec3(1.)*(1.-smoothstep(.083,.122,dist));
            float a=atan(c.y,c.x+.00001)+dist*4.4+t*.87;
            float vortex=pow(max(0.,cos(2.*a)),5.)*cirrus(c*11.+t*.21);
            color+=hue*vortex*exp(-dist*1.35);
            color+=hue*.42*exp(-abs(q.y)*130.-abs(c.x)*2.);
        }
        color+=vec3(.68,.31,1.)*exp(-abs(q.y-.055*sin(q.x*15.+t*3.))*26.)*(1.-smoothstep(.48,.66,abs(q.x)));
    }
    return mix(bg,color,1.-smoothstep(3.,5.,r));
}

// Darkroom uses raw scene samples for neighbourhood filters and adds their
// difference to the processed image so upstream lighting survives the pass.
vec3 pigment24(float h) {
    return clamp(abs(fract(h+vec3(0.,.6666667,.3333333))*6.-3.)-1.,0.,1.);
}
vec3 darkroom24(vec3 rgb,vec2 uv,vec2 px) {
    const vec3 Y=vec3(.2126,.7152,.0722);
    vec3 src=sampleScene(uv);
    vec2 unit=px*clamp(1./(px.y*1080.),.55,2.8);
    if(mini24.x>0.){
        float angle=(mini24.w-.5)*3.141593;
        vec2 axis=vec2(sin(angle),cos(angle));
        float height=abs(dot((uv-vec2(.5,mini24.y))*vec2(px.y/px.x,1.),axis));
        float blur=smoothstep(.012+mini24.z*.28,.19+mini24.z*.29,height)*mini24.x;
        if(blur>.001){
            vec3 bokeh=vec3(0.);float sum=0.;
            for(int i=0;i<36;i++){
                float a=float(i)*2.399963;
                vec2 offset=vec2(cos(a),sin(a))*sqrt((float(i)+.5)/36.);
                vec3 c=sampleScene(uv+unit*offset*blur*19.);
                float weight=1.+pow(max(0.,dot(c,Y)),4.)*4.;
                bokeh+=c*weight;sum+=weight;
            }
            rgb+=(bokeh/sum-src)*smoothstep(0.,.3,blur);
        }
    }
    if(ink24.x>0.){
        vec3 paint=vec3(0.);float sum=0.;
        for(int q=0;q<4;q++){
            vec2 dir=vec2((q&1)==0?-1.:1.,q<2?-1.:1.);
            vec3 mean=vec3(0.);float square=0.;
            for(int x=0;x<4;x++)for(int y=0;y<4;y++){
                vec3 c=sampleScene(uv+vec2(x,y)*dir*unit*(.55+ink24.y*2.65));
                mean+=c;square+=dot(c,Y)*dot(c,Y);
            }
            mean*=.0625;
            float variance=max(0.,square*.0625-dot(mean,Y)*dot(mean,Y));
            float weight=1./(1.+pow(variance*(55.+1400.*ink24.z),2.));
            sum+=weight;paint+=mean*weight;
        }
        rgb+=ink24.x*(paint/max(sum,.0000001)-src);
        float grain=hash(floor(gl_FragCoord.xy*.66))-.5;
        rgb+=ink24.w*grain*.082*ink24.x;
    }
    if(detail24.x>0.){
        float l=dot(src,Y),avg=0.,sum=0.;
        for(int i=0;i<16;i++){
            float a=float(i)*2.399963;
            vec2 d=vec2(cos(a),sin(a))*(.5+float(i))*(.12+detail24.y*2.35);
            float v=dot(sampleScene(uv+d*unit),Y);
            float w=exp(-abs(l-v)*detail24.z*13.);
            avg+=v*w;sum+=w;
        }
        float delta=l-avg/max(.000001,sum);
        rgb+=detail24.x*clamp(delta,-.13,.13)*smoothstep(.0,.012+detail24.w*.09,abs(delta));
    }
    if(red24.x>0.){
        float halo=0.;
        for(int i=0;i<32;i++){
            float a=float(i)*2.399963,r=(float(i)+.5)/32.;
            vec2 d=vec2(cos(a),sin(a))*(1.+r*r*(4.+42.*red24.y));
            float l=dot(sampleScene(uv+d*unit),Y);
            halo+=smoothstep(.24+.56*red24.z,.5+.5*red24.z,l)*(1.-.65*r);
        }
        rgb+=halo*.038*red24.x*max(0.,1.-dot(src,Y))*vec3(1.,.08+.52*red24.w,.045);
    }
    if(chroma24.x>0.){
        float l=dot(rgb,Y);
        vec3 key=pigment24(chroma24.y);
        vec3 c=rgb-vec3(dot(rgb,vec3(1./3.)));
        vec3 k=key-vec3(dot(key,vec3(1./3.)));
        float sine=dot(c,k)/max(.00001,length(c)*length(k));
        float edge=cos(.07+2.96*chroma24.z);
        float mask=smoothstep(edge-.19,edge+.014,sine);
        rgb=mix(rgb,vec3(l),chroma24.x*(1.-mask));
        rgb+=mask*chroma24.x*chroma24.w*c*.73;
    }
    if(duo24.x>0.){
        float l=clamp(dot(rgb,Y),0.,1.);
        vec3 a=pigment24(duo24.y),b=pigment24(duo24.z);
        vec3 ramp=mix(a,b,smoothstep(.02+.43*duo24.w,.51+.47*duo24.w,l));
        rgb=mix(rgb,vec3(l)+(ramp-dot(ramp,Y))*min(l,1.-l)*1.45,duo24.x);
    }
    return rgb;
}

vec3 sceneFilters(vec2 uv,vec2 size){
    vec2 px=1./size;
    vec2 proj=vec2(size.x/size.y,1.)*extra.w;
    float z=zAt(uv),t=material.y;
    float encoded=-material.x-2.;
    int flags=int(floor(encoded+.001));
    float impact=fract(encoded)*2.;
    vec2 p=uv;
    vec2 radial=(uv-.5)*proj;
    if((flags&1024)!=0){
        for(int j=0;j<int(immersion.y);j++){
            vec3 center=lamps[2*j].xyz;
            vec3 shift=lamps[2*j+1].xyz;
            vec2 offset=(radial*center.z-center.xy);
            int kind=int(lamps[2*j].w);
            float radius=kind==2?.16:kind==1?.43:.64;
            float drop=kind==3?.95:.0;
            if(abs(offset.x)>radius+.14 || abs(offset.y+drop*.5)>.69+drop*.5 || z<center.z-.82)continue;
            float pin=1.-smoothstep(-.25-drop,.51,offset.y);
            if(kind==5)pin=1.-pin;
            if(kind==3)pin*=.68+.32*cos(offset.y*5.+t*3.);
            pin*=1.-smoothstep(radius*.62,radius+.1,abs(offset.x));
            vec2 delta=pin*(shift.xy-radial*shift.z)/(center.z*proj);
            vec2 displaced=uv-delta;
            float target=zAt(displaced);
            if(abs(target-center.z)<.53 && abs(offset.y+drop*.5)<.56+drop*.5)p=displaced;
            else if(abs(z-center.z)<.53 && abs(offset.y+drop*.5)<.50+drop*.5)p=uv-delta*1.3;
        }
    }
    int liveMask=int(live.x);
    for(int j=0;j<2;j++){
        if((liveMask&(4<<j))==0)continue;
        vec3 at=transpose(afterBasis())*(j==0?critical.xyz:orb22.xyz);
        if(at.z<.12||at.z>z+.65)continue;
        vec2 offset=(uv-.5)*proj-at.xy/at.z;
        float d=length(offset)*at.z;
        if(j==0){
            float a=critical.w;
            float wave=d-.09-a*1.34;
            p+=offset*(sin(wave*21.)*exp(-13.*abs(wave))*(1.-a)*.48)/proj;
        }else{
            float power=1.-smoothstep(.09,.53,d);
            p+=(offset*.45+vec2(-offset.y,offset.x)*.51)*power/proj;
        }
    }
    if(abs(novaTime.y)>.001){
        float wave=length(radial);
        p+=radial*.095*novaTime.y*sin(wave*23.-t*18.)*exp(-wave*1.8);
    }
    if(impact>.001){
        float wave=length(radial)-(.05+.67*(1.-impact));
        p+=radial*(.11*impact*sin(wave*49.)*exp(-abs(wave)*18.));
    }
    if(effect.w>0.)p.x+=effect.w*.007*(noise(vec2(p.x*25.,p.y*11.-t*2.))-.5);
    if(palette.z>0.)p+=.005*palette.z*vec2(sin(uv.y*27.+t*2.),cos(uv.x*19.+t*1.7));
    vec3 rgb=sampleScene(p);
    if(tint.z>0.){
        vec2 d=uv-.5;vec2 delta=d*dot(d,d)*.035*tint.z;
        rgb.r=sampleScene(p+delta).r;rgb.b=sampleScene(p-delta).b;
    }
    if(tint.y>0.){
        vec3 blur=vec3(0.);
        for(int i=0;i<6;i++)blur+=sampleScene(p+material.zw*(float(i)/5.-.5)*tint.y);
        rgb=mix(rgb,blur/6.,.76);
    }
    if(tint.w>0.){
        float focal=zAt(vec2(.5));
        float coc=tint.w*min(1.,abs(z-focal)/max(z,focal))*10.;
        vec3 blur=vec3(0.);
        for(int i=0;i<8;i++)blur+=sampleScene(p+px*rays[i]*coc);
        rgb=mix(rgb,blur*.125,min(.89,coc*.25));
    }
    if(tint.x>0.){
        vec3 bloom=vec3(0.);
        for(int i=0;i<8;i++)for(int j=1;j<=3;j++){
            vec3 b=sampleScene(p+px*rays[i]*float(j*j)*2.);
            bloom+=b*smoothstep(.63,.96,max(b.r,max(b.g,b.b)));
        }
        rgb+=tint.x*bloom/26.;
    }
    if(effect.y>0.&&z<140.){
        float shade=0.;
        vec3 center=fromDepth(uv,proj);
        vec3 normal=stableNormal(uv,px,proj,center);
        for(int i=0;i<32;i++){
            float r=(float(i)+.5)/32.;
            float angle=float(i)*2.399963+.85*hash(floor(uv*size));
            vec2 sampleUV=uv+vec2(cos(angle),sin(angle))*px*(1.+r*clamp(107./z,3.,26.));
            vec3 delta=fromDepth(sampleUV,proj)-center;
            float d=length(delta);
            float contact=max(0.,dot(normal,delta)/max(.0001,d)-.072);
            shade+=contact*(1.-smoothstep(.03,1.1,d));
        }
        rgb*=1.-effect.y*min(.48,shade*.046);
    }
    if((effect.x+extra.x)>0.&&z<110.){
        vec3 pos=fromDepth(uv,proj);
        vec3 dx=fromDepth(uv+vec2(px.x,0.),proj)-pos;
        vec3 dy=fromDepth(uv+vec2(0.,px.y),proj)-pos;
        vec3 normal=normalize(cross(dx,dy));
        vec3 reflection=reflect(normalize(pos),normal);
        float grazing=1.-abs(dot(normalize(pos),normal));
        float facing=abs(normal.y*cos(jewel.z)-normal.z*sin(jewel.z));
        float roughness=smoothstep(.02,.36,max(rgb.g-rgb.r,rgb.g-rgb.b));
        float wet=extra.x*smoothstep(.73,.97,facing)*(1.-.72*roughness);
        float mirror=max(effect.x,wet*.84);
        if(mirror>0.){
            vec3 q=pos;
            for(int i=1;i<=32;i++){
                q+=reflection*(.026+.014*float(i));
                if(q.z<=.05)break;
                vec2 at=.5+q.xy/(q.z*proj);
                if(any(greaterThan(abs(at-.5),vec2(.495))))break;
                float diff=q.z-zAt(at);
                if(diff>0.&&diff<.34&&length(at-uv)>.012){
                    float fade23=1.-smoothstep(.37,.49,max(abs(at.x-.5),abs(at.y-.5)));
                    vec2 step23=px*(1.+roughness*3.);
                    vec3 reflect23=(sampleScene(at)*2.+sampleScene(at+step23)+sampleScene(at-step23))*.25;
                    rgb=mix(rgb,reflect23,fade23*mirror*(.16+.59*grazing));
                    break;
                }
            }
        }

        rgb=mix(rgb,rgb*.77+vec3(.17,.23,.32)*grazing,wet);
    }
    // Ray-plane hit, then test the exact footprint of uncovered source blocks.
    if((flags&256)!=0 && lake.y>0.){
        vec3 ray=vec3((uv-.5)*proj,1.);
        float c=cos(jewel.z),s=sin(jewel.z);
        vec3 up=vec3(0.,c,-s);
        float slope=-dot(ray,up);
        if(slope>.025){
            float d=lake.y/slope;
            vec3 local=ray*d;
            vec2 floorPos=vec2(-local.x,s*local.y+c*local.z);
            floorPos=mat2(cos(jewel.y),sin(jewel.y),-sin(jewel.y),cos(jewel.y))*floorPos;
            vec2 tile=lake.xz+floorPos;
            if(d<z+.09 && all(greaterThanEqual(tile,vec2(0.))) && all(lessThan(tile,vec2(24.)))){
                ivec2 cell=ivec2(tile);
                if((maskRows[cell.y/4][cell.y%4]&(1<<cell.x))!=0){
                    vec3 normal=normalize(up+vec3(.013*sin(floorPos.x*6.+t*1.8),0.,.018*sin(floorPos.y*4.-t*2.1)));
                    ivec2 grid=ivec2(floor(tile-.5));
                    vec2 f=fract(tile-.5);
                    float h00=waterHeight(grid),h10=waterHeight(grid+ivec2(1,0));
                    float h01=waterHeight(grid+ivec2(0,1)),h11=waterHeight(grid+ivec2(1,1));
                    vec2 gradient=vec2(mix(h10-h00,h11-h01,f.y),mix(h01-h00,h11-h10,f.x));
                    gradient=mat2(cos(jewel.y),-sin(jewel.y),sin(jewel.y),cos(jewel.y))*gradient;
                    normal=normalize(normal+vec3(gradient.x,-s*gradient.y,-c*gradient.y));
                    rgb+=vec3(.48,.83,1.)*min(.4,length(gradient)*2.);
                    vec3 stepDir=reflect(normalize(ray),normal);
                    vec3 q=local;
                    float weight=lake.w*(.18+.68*pow(1.-clamp(slope/length(ray),0.,1.),3.))*(1.-smoothstep(8.,12.,length(floorPos)));
                    for(int j=0;j<23 && weight>.001;j++){
                        float stride=.085+.039*float(j);
                        q+=stepDir*stride;
                        if(q.z<=.05)break;
                        vec2 dest=.5+q.xy/(q.z*proj);
                        float edge=max(abs(dest.x-.5),abs(dest.y-.5));
                        if(edge>.499)break;
                        float delta=q.z-zAt(dest);
                        if(delta>=0. && delta<stride*1.9 && length(dest-uv)>.009){
                            rgb=mix(rgb,sampleScene(dest)*vec3(.86,.96,1.),weight*(1.-smoothstep(.425,.499,edge)));
                            break;
                        }
                    }
                }
            }
        }
    }
    int lamp=flags&192;
    if(lamp!=0 && z<9.){
        vec3 pos=fromDepth(uv,proj);
        vec3 source=vec3(.29,-.28,.48);
        vec3 toward=source-pos;
        float dist=max(length(toward),.001);
        vec3 dx=fromDepth(uv+vec2(px.x,0.),proj)-pos;
        vec3 dy=fromDepth(uv+vec2(0.,px.y),proj)-pos;
        vec3 n=cross(dx,dy);
        n/=max(length(n),.000001);
        float lambert=abs(dot(n,toward/dist));
        float visibility=1.;
        for(int i=1;i<7;i++){
            vec3 q=mix(pos,source,float(i)/7.);
            vec2 at=.5+q.xy/(max(.05,q.z)*proj);
            if(any(greaterThan(abs(at-.5),vec2(.498))))break;
            float behind=q.z-zAt(at);
            visibility*=1.-.65*smoothstep(.035,.24,behind);
        }
        vec3 hue=lamp==128?vec3(.2,.78,1.):lamp==192?vec3(1.,.11,.045):vec3(1.,.53,.19);
        float flux=(1.-smoothstep(5.,8.,dist))*(.96+.024*sin(t*11.)+.033*sin(t*19.+sin(t*4.)))/(1.+.20*dist*dist);
        rgb+=hue*(.16+.64*rgb)*(1.-rgb)*flux*(.14+.86*lambert*visibility);
    }
    if((flags&512)!=0){
        float density=immersion.x*(.79+.28*noise(radial*3.5+t*.064));
        vec3 haze=mix(vec3(.21,.25,.38),vec3(.83,.89,.98),jewel.w);
        rgb=mix(rgb,haze,1.-exp(-max(0.,min(70.,z)-1.1)*density*.082));
    }
    int air=flags&7;
    if(air!=0){
        vec3 haze=air==1?vec3(.68,.84,1.):air==2?vec3(1.,.61,.3):air==3?vec3(.38,.79,.58):air==4?vec3(.25,.62,.9):vec3(.85,.72,1.);
        rgb=mix(rgb,haze*(.31+.69*jewel.w),.32*smoothstep(2.,88.,z));
    }
    vec2 sun=extra.yz;
    if((flags&16)!=0&&sun.x>0.&&sun.x<1.&&sun.y>0.&&sun.y<1.&&z>180.&&zAt(sun)>220.){
        vec2 delta=(uv-sun)*proj;
        float d=length(delta);
        rgb+=mix(vec3(1.,.46,.18),vec3(1.,.94,.75),jewel.w)*
            (1.-smoothstep(.069,.075,d)+.53*exp(-d*7.)+.1*exp(-abs(d-.124)*88.));
    }
    if((flags&32)!=0&&z<45.){
        vec3 q=fromDepth(uv,proj);
        vec2 cell=vec2(q.x,q.z*cos(jewel.z)+q.y*sin(jewel.z))*.96;
        float lace=abs(noise(cell*2.+.29*t)-noise(cell.yx*1.5-.22*t));
        rgb+=vec3(.16,.44,.51)*(1.-smoothstep(.003,.091,lace))*exp(-z*.09);
    }
    if(all(lessThan(abs(sun-.5),vec2(.5)))&&(effect.z+palette.w)>0.){
        vec2 delta=sun-uv;
        if(palette.w>0.){
            float beam=0.;
            float jitter=hash(floor(gl_FragCoord.xy*.5));
            for(int i=0;i<36;i++){
                float f=(float(i)+jitter)/36.;
                beam+=smoothstep(176.,320.,zAt(uv+delta*f))*(.5-.33*f);
            }
            beam*=smoothstep(.45,4.,z);
            rgb+=palette.w*vec3(1.,.81,.55)*beam*.022*exp(-length(delta)*2.);
        }
        if(effect.z>0.&&zAt(sun)>280.){
            vec2 d=(uv-sun)*proj;
            vec3 flare=vec3(1.,.78,.47)*exp(-length(d)*9.);
            for(int i=0;i<4;i++){
                vec2 q=proj*(uv-.5+(.5-sun)*(.22-float(i)*.48));
                flare+=(.55+.45*cos(vec3(0.,2.,4.)+float(i)))*.19*exp(-abs(length(q)-.036*float(i+1))*80.);
            }
            rgb+=effect.z*flare;
        }
    }
    if(palette.x>0.){
        float avg=0.;
        for(int i=0;i<9;i++)avg+=dot(sampleScene((vec2(i%3,i/3)+.5)/3.),vec3(.2126,.7152,.0722));
        rgb*=mix(1.,clamp(.44/(avg/9.+.04),.71,1.75),palette.x);
    }
    if(palette.y>0.){
        vec3 grade=(rgb-.5)*1.13+.5;
        grade+=vec3(.042,.014,-.022)*rgb+vec3(-.022,.01,.057)*(1.-rgb);
        rgb=mix(rgb,grade,palette.y);
    }
    if(jewel.x>0.){
        vec3 dir=vec3((uv-.5)*proj,1.);
        float c=cos(jewel.z),s=sin(jewel.z);
        dir.yz=mat2(c,s,-s,c)*dir.yz;
        dir.xz=mat2(cos(jewel.y),sin(jewel.y),-sin(jewel.y),cos(jewel.y))*dir.xz;
        float stride=min(72.,z)/9.;
        float haze=0.;
        float jitter=hash(gl_FragCoord.xy);
        for(int i=0;i<9;i++){
            vec3 q=dir*((float(i)+jitter)*stride);
            vec2 uvw=q.xz*.064+vec2(.035*t,q.y*.09);
            float vapor=noise(uvw)+.3*noise(uvw*2.46-.03*t);
            haze+=smoothstep(.24,1.1,vapor)*exp(-abs(q.y+1.6)*.23);
        }
        vec3 mist=mix(vec3(.26,.27,.49),vec3(.81,.89,1.),jewel.w);
        rgb=mix(rgb,mist,1.-exp(-haze*stride*.088*jewel.x));
    }
    if((flags&8)!=0){
        vec2 fire=vec2(uv.x*9.,uv.y*5.-t*1.45);
        float flames=noise(fire+noise(fire*1.52))*.7+.3*noise(fire*2.75);
        float f=flames-uv.y*2.8+.28*abs(uv.x-.5);
        rgb=mix(rgb,mix(vec3(1.,.16,.02),vec3(1.,.87,.28),smoothstep(.36,.78,f)),.72*smoothstep(.09,.38,f));
    }
    if(dot(artA+artB,vec4(1.))>0.)rgb=afterglow(rgb,uv,z,proj,px,t);
    if(dot(vesper[0]+vesper[1]+vesper[2]+vesper[3]+vesper[4],vec4(1.))>0.)rgb=vesperLight(rgb,uv,proj,px,z,t);
    if(optics.y>0. && z>1199. && solar.z>.5 && textureLod(HandDepth,uv,0.).r>=.9999999){
        vec3 dir=normalize(afterBasis()*vec3((uv-.5)*proj,1.));
        float fade=smoothstep(.012,.23,dir.y)*optics.y*(1.-.38*solar.w);
        if(optics.z>.5)fade*=1.-smoothstep(-.18,.11,solar.y);
        if(fade>0.)rgb=mix(rgb,infinitySky(dir),fade);
    }
    if(liveMask!=0){
        vec3 dir=afterBasis()*vec3((uv-.5)*proj,1.);
        vec3 wp=eyeLight.xyz+dir*min(z,192.);
        if((liveMask&1)!=0&&z<48.){
            vec2 cell=wp.xz*1.53+wp.y*.23;
            cell+=.19*sin(cell.yx*2.3+t*.67);
            float a=abs(noise(cell+t*.16)-noise(cell.yx*1.32-t*.28));
            float focus=.16+.84*abs((afterBasis()*stableNormal(uv,px,proj,fromDepth(uv,proj))).y);
            rgb+=vec3(.21,.61,.74)*exp(-a*34.-z*.066)*focus*eyeLight.w;
        }
        if((liveMask&2)!=0&&live.y>.001){
            float fog=0.;
            for(int k=0;k<10;k++){
                vec3 pt=eyeLight.xyz+dir*(min(z,82.)*(float(k)+.5)*.1);
                float bank=4.*noise(pt.xz*.054+.017*t);
                fog+=exp(-.29*abs(pt.y-eyeLight.y+2.5-bank))*(1.-smoothstep(65.,112.,pt.y));
            }
            rgb=mix(rgb,vec3(.87,.77,.83),live.y*.072*fog*eyeLight.w*smoothstep(2.,27.,z));
        }
        if((liveMask&16)!=0){
            bool across=portal22.w>0.;
            float den=across?dir.z:dir.x;
            float dist=abs(den)<.0001?-1.:(across?portal22.z:portal22.x)/den;
            vec3 delta=dir*dist-portal22.xyz;
            vec2 bounds=vec2(abs(portal22.w),orb22.w)*.5-abs(vec2(across?delta.x:delta.z,delta.y));
            float edge=min(bounds.x,bounds.y);
            if(dist>.14&&dist<=z+.22&&edge>0.){
                vec2 mirror=vec2(1.-uv.x,uv.y)+.008*sin(delta.xy*7.+t);
                vec3 night=sampleScene(mirror)*vec3(.32,.23,.8);
                vec2 cell=normalize(dir).xy*100.;
                night+=vec3(.65,.87,1.)*step(.96,hash(floor(cell)))*exp(-54.*dot(fract(cell)-.5,fract(cell)-.5));
                night+=vec3(.32,.13,.61)*cirrus(dir.xy*3.7+.023*t);
                rgb=mix(rgb,night,.86*smoothstep(0.,.1,edge))+vec3(.41,.11,.88)*exp(-22.*edge);
            }
        }
        if((liveMask&32)!=0)rgb*=1.-.46*exp(-4.*abs(sin(live.w*.046)))*eyeLight.w;
        if((liveMask&64)!=0)rgb+=vec3(.39,.45,.62)*live.z*eyeLight.w*(.28+.72*smoothstep(3.,120.,z));
    }
    if(solar.z>.5 && dot(novaAir,vec4(1.))>.0){
        vec3 ray23=afterBasis()*vec3((uv-.5)*proj,1.);
        vec3 d=normalize(ray23);
        float mu=clamp(dot(d,vec3(solar.xy,0.)),-1.,1.);
        float day=smoothstep(-.22,.29,solar.y);
        vec3 coeff=vec3(.16,.39,.93);
        float path=1./max(.13,d.y+.13);
        vec3 transmit=exp(-coeff*path*.22);
        float mie=.036/pow(max(.035,1.72-1.68*mu),1.32);
        vec3 light=mix(vec3(1.,.32,.09),vec3(1.,.94,.86),smoothstep(.02,.59,solar.y));
        vec3 sky=(1.-transmit)*(.9+mu*mu*.33)+light*mie*novaAir.w;
        if(z>1150.&&d.y>-.09)rgb=mix(rgb,sky,novaAir.x*day*(1.-solar.w*.65)*.65);
        if(z<1150.){
            vec3 wp=eyeLight.xyz+ray23*z;
            vec2 cloudUV=wp.xz*.016+t*novaTime.x*vec2(.026,.007);
            float shadow=smoothstep(.39,.74,cirrus(cloudUV));
            rgb*=1.-novaAir.z*.37*shadow*day*eyeLight.w;
        }
        float fog=(1.-exp(-min(z,146.)*.007))*novaAir.y*day*eyeLight.w;
        rgb=mix(rgb,light*(.68+.23*mie),fog);
        rgb+=light*mie*.075*novaAir.w*day*eyeLight.w*smoothstep(1.,52.,z);
    }
    if(abs(proof24.z)>.001&&solar.z>.5){
        vec3 ray25=normalize(afterBasis()*vec3((uv-.5)*proj,1.));
        float dawn=1.-smoothstep(.015,.35,abs(solar.y));
        float day25=smoothstep(-.26,.25,solar.y);
        float facing25=max(0.,dot(ray25,normalize(vec3(solar.xy,.001))));
        float low=exp(-4.8*abs(ray25.y));
        bool frost=proof24.z>0.;
        vec3 base25=frost?mix(vec3(.15,.19,.33),vec3(.79,.84,.97),day25)
                         :mix(vec3(.065,.085,.15),vec3(.34,.41,.53),day25);
        vec3 glow25=vec3(1.,.55,.34)*dawn*low*(.13+.54*pow(facing25,6.));
        float depth25=min(z,116.);
        vec2 drifting=(eyeLight.xz+ray25.xz*depth25)*.031-t*vec2(.019+proof24.w*.025,.005);
        float bands=.7+.5*cirrus(drifting);
        float haze25=1.-exp(-max(0.,depth25-3.)*(frost?.042:.019)*bands);
        float fog25=haze25*abs(proof24.z)*(.29+.71*low)*smoothstep(.0,.7,eyeLight.w);
        rgb=mix(rgb,base25+glow25,clamp(fog25,0.,.93));
    }
    if(dot(abs(novaGrade),vec4(1.))+novaLens.x+novaLens.y>.001){
        float luma=dot(rgb,vec3(.2126,.7152,.0722));
        rgb=mix(vec3(luma),rgb,1.+novaGrade.z*2.);
        rgb=(rgb-.43)*(1.+novaGrade.w*1.32)+.43;
        rgb+=vec3(.28,.06,-.34)*novaGrade.x*luma+vec3(.105,-.125,.25)*novaGrade.y*(1.-luma);
        rgb=mix(rgb,vec3(.21,.21,.27),.44*novaLens.x);
        rgb+=novaLens.y*(hash(gl_FragCoord.xy+floor(t*24.))-.5)*.087;
    }
    if(proof24.y>.5)rgb=darkroom24(rgb,uv,px);
    if(proof24.x>0.){
        if(uv.x<proof24.x)rgb=sampleScene(uv);
        if(abs(uv.x-proof24.x)<px.x)rgb=vec3(.89,.82,1.);
    }
    rgb*=1.-novaLens.z*smoothstep(.24,.73,length(uv-.5));
    rgb=targetLight(rgb,uv,z,proj);
    for(int i=0;i<12;i+=3)if(finishFX[i].w>0.)rgb=finalLight(rgb,uv,z,proj,i);
    if(min(uv.y,1.-uv.y)<novaLens.w*.22)rgb=vec3(0.);
    return clamp(rgb,0.,1.);
}

void main() {
    if(material.x< -60000.) {
        vec2 screen=gl_FragCoord.xy/effect.xy-.5;
        screen.y=-screen.y;
        vec3 dir=normalize(afterBasis()*vec3(screen*vec2(effect.x/effect.y,1.)*effect.z,1.));
        if(dir.y<0.){dir.y=-dir.y;dir.x+=.009*sin(dir.y*170.+observatory.x*2.);fragColor=vec4(infinitySky(normalize(dir))*.28,1.);return;}
        fragColor=vec4(infinitySky(dir),1.);return;
    }
    vec2 size = vec2(textureSize(HandDepth,0));
    vec2 uv = gl_FragCoord.xy/size;
    if(material.x< -1.5){fragColor=vec4(sceneFilters(uv,size),1.);return;}
    if(material.x<0.){
        vec2 radial=(uv-.5)*vec2(size.x/size.y,1.);
        float dist=length(radial);
        float offset=dist-.53*material.z;
        float wave=sin(offset*85.)*exp(-abs(offset)*29.)*(1.-material.z);
        vec2 sampleUV=clamp(uv+radial/max(.001,dist)*wave*.022,.001,.999);
        vec2 liquid=vec2(sin(uv.y*17.+effect.y),cos(uv.x*13.-effect.y*2.));
        sampleUV=clamp(sampleUV+effect.x*.013*liquid*smoothstep(.12,.64,dist),.001,.999);
        vec3 src=texture(Scene,sampleUV).rgb;
        float pool=1.-smoothstep(.05,.83,length(radial+vec2(0.,.3)));
        src+=tint.rgb*pool*(.085+.42*src)*(1.-src);
        float lum=dot(src,vec3(.2126,.7152,.0722));
        fragColor=vec4(clamp(mix(vec3(lum),src,material.y),0.,1.),1.);
        return;
    }
    vec2 p = (gl_FragCoord.xy-.5*size)/size.y;
    vec2 radius = max(1.0,effect.x*size.y/1080.0*effect.z)/size;
    int bits=int(extra.x);
    float clock=extra.y;
    if (coverage(uv)>.5) {
        vec3 base = tint.rgb;
        float opacity = (effect.w<.5 && material.x<.5)?0.:tint.a;
        if (material.x > .5) {
            if (material.x < 1.5) base = galaxy(p,material.y);
            else if (material.x < 2.5) base = crystal(p,material.y);
            else if(material.x<3.5) base = glass(uv,p,2.0/size,material.y);
            else if(abs(material.x-19.)<.1){
                vec2 q=fract(uv*vec2(2.,1.))-vec2(.5,.32);
                float d=length(q);
                float a=atan(q.y,q.x)+material.y*.35+2.4*exp(-d*7.);
                base=galaxy(vec2(cos(a),sin(a))*d,material.y*.7);
                base+=vec3(.68,.35,1.)*exp(-abs(d-.18)*92.);
                base*=smoothstep(.025,.12,d);
            }
            else if(material.x>20.5){
                vec2 q=mat2(.8,-.6,.6,.8)*p;
                float grain=noise(q*37.)*.22+noise(q*8.)*.65;
                if(material.x<21.5){
                    float heat=clamp(.16+.68*material.w+.24*sin(q.y*5.+clock*1.8)+.32*grain,0.,1.);
                    float veins=exp(-34.*abs(grain-.45));
                    base=mix(vec3(.16,.025,.07),vec3(1.,.22,.028),heat)+vec3(.94,.71,.28)*veins*heat;
                    opacity=material.z*(.32+.62*heat);
                }else if(material.x<22.5){
                    float cold=.5+.5*sin(q.y*3.+clock*1.3+grain*3.);
                    float frost=smoothstep(.15,.86,cold+grain*.32);
                    base=mix(vec3(.07,.28,.59),vec3(.86,.98,1.),grain+frost*.3);
                    base+=exp(-52.*abs(grain-.44))*vec3(.4,.71,1.);
                    opacity=material.z*(.22+.78*frost);
                }else{
                    vec2 cell=vec2(q.x*10.,q.y*8.+clock*.33);
                    vec2 tile=fract(cell)-.5;
                    float glyph=abs(abs(tile.x)+abs(tile.y)*.7-.24);
                    glyph=min(glyph,abs(tile.x)+max(0.,abs(tile.y)-.42));
                    float shine=exp(-46.*glyph)*(.6+.4*sin(clock*2.+floor(cell.y)));
                    base=mix(vec3(.12,.025,.34),vec3(.72,.98,1.),shine);
                    opacity=material.z*(.23+.77*shine);
                }
            }
            else if(material.x>19.5){
                float t=material.y;
                vec2 u=vec2(p.x*.8+p.y*.6,p.y*.8-p.x*.6);
                float grain=noise(u*6.+vec2(t*.15,-t*.24));
                float flow=u.x*16.+t*2.7+sin(u.y*7.-t)+grain*2.;
                float silk=.5+.5*cos(flow);
                vec3 pearl=.64+.36*cos(flow*.38+vec3(.2,2.3,4.4)+t*.5);
                if(palette.w<.5){
                    float swash=sin(p.x*14.+p.y*9.+t*3.+sin(p.y*18.-t));
                    float crest=pow(.5+.5*swash,5.);
                    base=mix(palette.rgb,vec3(.98,.89,1.),crest);
                    opacity=material.z*(.13+.87*crest);
                }else if(palette.w<1.5){
                    float line=pow(silk,21.);
                    base=mix(palette.rgb,pearl,.55)+line*.52;
                    opacity=material.z*(.19+.48*silk+.32*line);
                }else if(palette.w<2.5){
                    vec2 grid=u*39.+vec2(t*.8,t*1.6);
                    vec2 d=abs(fract(grid)-.5);
                    float seed=hash(floor(grid));
                    float ray=exp(-42.*min(d.x,d.y)-7.*max(d.x,d.y));
                    float star=step(.72,seed)*pow(.5+.5*cos(t*4.+seed*41.),3.)*(ray+exp(-18.*length(d)));
                    base=mix(palette.rgb*.6,pearl,grain*.7)+star*1.8;
                    opacity=material.z*clamp(.13+grain*.46+star,0.,1.);
                }else if(palette.w<3.5){
                    float gold=abs(sin(flow*.5+noise(u*18.-t*.4)));
                    float vein=exp(-gold*8.);
                    base=mix(mix(palette.rgb,vec3(1.,.39,.06),.72),vec3(1.,.97,.65),vein);
                    opacity=material.z*(.17+.8*sqrt(vein));
                }else{
                    vec2 q=u*12.+vec2(t*.35,-t*.24);
                    vec2 f=fract(q);
                    float facet=hash(floor(q)+step(1.,f.x+f.y)*71.);
                    float split=min(abs(1.-f.x-f.y),min(min(f.x,f.y),min(1.-f.x,1.-f.y)));
                    float flash=pow(.5+.5*sin(6.28*facet+t*2.2+u.y*5.),5.);
                    base=mix(palette.rgb,pearl,facet)+.35*flash+.28*exp(-55.*split);
                    opacity=material.z*(.14+.59*flash+.24*exp(-36.*split));
                }
            }
            else base = forge(p,uv,1./size,material.y,int(material.x));
            if(material.x<19.5) opacity = material.z;
        }
        if((bits&8)!=0){
            float band=sin(p.x*22.+sin(p.y*16.+clock*1.8)*2.5+clock*1.5);
            base=mix(vec3(.07,.08,.16),vec3(.95,.98,1.),pow(abs(band),3.))+.19*palette.rgb;
            opacity=.88;
        }
        if((bits&2)!=0){
            float line=abs(fract(uv.y*19.+uv.x*5.+sin(clock*2.)*.2)-.5);
            base=mix(vec3(.044,.04,.09),palette.rgb,exp(-line*24.));opacity=.85;
        }
        if((bits&4)!=0){
            float bolt=abs(fract(p.x*5.+noise(vec2(62.*p.y,floor(clock*14.)))*.62)-.5);
            float k=exp(-bolt*36.);
            base=mix(base,vec3(.62,.83,1.)+palette.rgb*.4,k);
            opacity=max(opacity,k);
        }
        if((bits&16)!=0){
            float d=noise(p*49.)-extra.z;
            if(d<0.){base=sampleScene(uv);opacity=1.;}
            else if(d<.048){base=vec3(1.,.53,.11);opacity=1.;}
        }
        if((bits&64)!=0){
            float level=.62-.58*extra.w+.023*sin(p.x*25.+clock*7.);
            float edge=exp(-80.*abs(uv.y-level));
            vec2 dots=fract(p*vec2(37.,19.)-vec2(.0,clock*1.6))-.5;
            float bubble=exp(-58.*abs(length(dots)-.12));
            float volume=(1.-smoothstep(level-.015,level+.015,uv.y))*(1.-extra.w);
            base=mix(base,mix(jewel.rgb,vec3(1.),min(1.,edge+bubble)),.84);
            opacity=max(opacity,.41*volume+.33*edge+.21*bubble*volume);
        }
        if((bits&32)!=0){
            float band=abs(uv.y-.19-.031*sin(p.x*8.+clock));
            if(band<.022 || (jewel.w>5.&&abs(band-.045)<.005)){
                base=mix(jewel.rgb,vec3(1.),pow(.5+.5*cos(p.x*(60.+jewel.w*12.)+clock*3.),8.));
                opacity=.93;
            }
        }
        if((bits&384)!=0){
            bool custom=(bits&256)!=0;
            vec4 m=custom?observatory:vec4(-1.,.91,.65,.15);
            float tm=clock*(custom?optics.x:.67);
            float a=p.x*17.+p.y*8.+tm+sin(p.y*15.+tm)*m.z*3.;
            float b=sin(a)+.45*cos(1.73*a+tm)+.3*sin(p.y*41.+tm);
            vec2 offset=vec2(sin(a),cos(b*2.))*m.z;
            vec2 reflected=vec2(1.-uv.x,uv.y)+offset*.21;
            vec3 env=sampleScene(reflected);
            if(!custom){
                vec2 stepUV=3./size;
                vec2 edge=vec2(coverage(uv-stepUV*vec2(1,0))-coverage(uv+stepUV*vec2(1,0)),
                               coverage(uv-stepUV*vec2(0,1))-coverage(uv+stepUV*vec2(0,1)));
                env=mix(sampleScene(vec2(1.-uv.x,uv.y)+edge*.16),env,.35)+length(edge)*.23;
            }
            vec3 dye=m.x<0.?vec3(.77,.86,1.):m.x<.5?vec3(.4,.76,1.):m.x<1.5?.6+.36*cos(b+tm*.4+vec3(0,2,4)):m.x<2.5?vec3(.18,.11,.3):vec3(1.,.57,.13);
            float spec=pow(.5+.5*cos(b*3.),16.);
            vec3 coat=dye*(.37+.24*b+m.w*.55)+m.y*(env*.75+spec*vec3(1.,.95,.9));
            base=mix(opacity>.01?base:coat,coat,.76);opacity=max(opacity,.72);
        }
        if((bits&512)!=0){
            vec2 field=p*26.;
            field.y+=clock*.6+sin(field.x*.8)*.24;
            float seed=hash(floor(field));
            vec2 q=fract(field)-.5-.23*sin(seed*vec2(61.,22.));
            q.y*=.8;
            float rad=(.07+.155*seed)*sqrt(optics.y);
            if(length(q)<rad && seed>.45){
                q/=rad;
                float gleam=exp(-35.*dot(q-vec2(-.3,.42),q-vec2(-.3,.42)));
                vec3 bead=sampleScene(uv-q*.042)*.7+gleam+.51*pow(length(q),6.);
                base=mix(opacity>.01?base:bead,bead,.81);opacity=max(opacity,.83);
            }
        }
        if((bits&1024)!=0){
            float edge=0.;
            for(int i=0;i<8;i++)edge+=1.-coverage(uv+rays[i]*(1.+optics.z*4.)/size);
            if(edge>0.){
                base=mix(vec3(.98,.37,.078),vec3(1.,.93,.37),optics.z);
                opacity=max(opacity,min(1.,.28*edge)*optics.z*(.84+.16*sin(18.*clock)));
            }
        }
        if((bits&2048)!=0){
            int alloy=int(novaAir.x);
            vec2 q=p*vec2(15.,19.);
            float marbling=noise(q*.53+noise(q*2.4)+clock*.21);
            float bands=.5+.5*sin(marbling*57.+q.y*2.);
            vec3 metal=sampleScene(vec2(1.-uv.x,uv.y)+.06*sin(q.yx+marbling*4.));
            vec3 dye=vec3(.43,.56,.72);
            if(alloy==1)dye=mix(vec3(.15,.17,.25),vec3(.63,.78,.83),bands);
            if(alloy==2)dye=vec3(.12,.05,.23)+vec3(.47,.14,.86)*pow(bands,9.);
            if(alloy==3)dye=vec3(.31,.76,.98)+vec3(.5)*pow(1.-bands,12.);
            if(alloy==4)dye=vec3(.17,.05,.02)+vec3(1.,.38,.04)*pow(bands,5.);
            vec3 coat=.48*metal+.77*dye;
            float edge=0.;
            for(int i=0;i<8;i++)edge+=1.-coverage(uv+rays[i]*vec2(6.)/size);
            coat+=vec3(1.25,.31,.04)*novaAir.z*(.23+min(1.,edge*.36));
            coat+=novaAir.w*(.9-.65*novaGrade.x)*vec3(.52,.27,.94)*pow(.5+.5*cos(q.x+q.y*2.-clock*4.),4.);
            base=mix(opacity>.005?base:coat,coat,novaAir.y);opacity=max(opacity,novaAir.y);
        }
        fragColor = vec4(base,opacity);
        return;
    }
    if((bits&1)!=0){
        float k=0.;
        for(int i=0;i<8;i++)k+=coverage(uv+radius*rays[i]*(3.4+.7*sin(clock*4.)));
        if(k>.1){fragColor=vec4(palette.rgb,.115*k);return;}
    }
    if (effect.w < .5) discard;
    float edge = 0.0;
    float halo = 0.0;
    for (int i=0; i<8; ++i) {
        vec2 stepUV = rays[i]*radius;
        edge = max(edge,coverage(uv+stepUV));
        if (effect.y>0.0) {
            halo += coverage(uv+1.6*stepUV)*.26;
            halo += coverage(uv+2.6*stepUV)*.09;
        }
    }
    vec3 line = tint.rgb;
    if (material.w > .5) {
        line = .63 + .37*cos(6.283185*(p.x+p.y)+material.y*1.4+vec3(0,2.094,4.189));
    }
    vec3 rim = mix(line,vec3(1),.34);
    fragColor = vec4(mix(line,rim,edge),max(edge*.98,min(halo*effect.y,.82)));
}
