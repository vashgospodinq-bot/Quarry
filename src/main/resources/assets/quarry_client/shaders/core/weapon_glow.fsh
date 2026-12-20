#version 330
uniform sampler2D HandDepth;
uniform sampler2D Scene;
layout(std140) uniform GlowSettings {
    vec4 tint;
    vec4 effect;   // radius, bloom, pulse, outline
    vec4 material; // mode, time, opacity, prism
    vec4 palette;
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

void main() {
    vec2 size = vec2(textureSize(HandDepth,0));
    vec2 uv = gl_FragCoord.xy/size;
    if(material.x<0.){
        vec2 radial=(uv-.5)*vec2(size.x/size.y,1.);
        float dist=length(radial);
        float offset=dist-.53*material.z;
        float wave=sin(offset*85.)*exp(-abs(offset)*29.)*(1.-material.z);
        vec2 sampleUV=clamp(uv+radial/max(.001,dist)*wave*.022,.001,.999);
        vec3 src=texture(Scene,sampleUV).rgb;
        float pool=1.-smoothstep(.05,.83,length(radial+vec2(0.,.3)));
        src+=tint.rgb*pool*(.085+.42*src)*(1.-src);
        float lum=dot(src,vec3(.2126,.7152,.0722));
        fragColor=vec4(clamp(mix(vec3(lum),src,material.y),0.,1.),1.);
        return;
    }
    vec2 p = (gl_FragCoord.xy-.5*size)/size.y;
    vec2 radius = max(1.0,effect.x*size.y/1080.0*effect.z)/size;
    if (coverage(uv)>.5) {
        vec3 base = tint.rgb;
        float opacity = tint.a;
        if (material.x > .5) {
            if (material.x < 1.5) base = galaxy(p,material.y);
            else if (material.x < 2.5) base = crystal(p,material.y);
            else if(material.x<3.5) base = glass(uv,p,2.0/size,material.y);
            else if(material.x>19.5){
                float swash=sin(p.x*14.+p.y*9.+material.y*3.+sin(p.y*18.-material.y));
                float crest=pow(.5+.5*swash,5.);
                base=mix(palette.rgb,vec3(.98,.89,1.),crest);
                opacity=material.z*(.13+.87*crest);
            }
            else base = forge(p,uv,1./size,material.y,int(material.x));
            if(material.x<19.5) opacity = material.z;
        }
        fragColor = vec4(base,opacity);
        return;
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
