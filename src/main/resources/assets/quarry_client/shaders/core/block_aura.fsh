#version 330
layout(std140) uniform AuraData {
    mat4 inv;
    vec4 lo;      // xyz box min (camera relative), w time
    vec4 hi;      // xyz box max, w pattern
    vec4 colorA;  // w rainbow
    vec4 colorB;  // w fill
    vec4 screen;  // xy size, z pixel angle
};
out vec4 fragColor;

float hash(vec2 p){ vec3 q=fract(p.xyx*.1031); q+=dot(q,q.yzx+33.33); return fract((q.x+q.y)*q.z); }
float noise(vec2 p){
    vec2 i=floor(p), f=fract(p); f=f*f*(3.-2.*f);
    return mix(mix(hash(i),hash(i+vec2(1,0)),f.x),mix(hash(i+vec2(0,1)),hash(i+1.),f.x),f.y);
}
float stars(vec2 uv,float t,float scale){
    vec2 g=uv*scale, c=floor(g);
    float r=hash(c);
    vec2 d=fract(g)-(.25+.5*vec2(r,hash(c+7.)));
    float tw=.55+.45*sin(t*(1.5+r*3.)+r*40.);
    float dot_=exp(-dot(d,d)*190.);
    float ray=exp(-min(abs(d.x),abs(d.y))*60.-length(d)*9.);
    return (dot_+ray*step(.6,r))*tw*step(.3,r);
}
float web(vec2 uv,float t){
    vec2 q=uv-.5;
    float r=length(q), k=12./6.2831853, a=atan(q.y,q.x)*k;
    float spoke=abs(fract(a+.5)-.5)/k*r;
    float sag=.022*(1.-pow(abs(fract(a)-.5)*2.,2.));
    float ring=abs(fract((r+sag)*7.5)-.5)/7.5;
    float line=max(exp(-spoke*170.),exp(-ring*170.));
    return line*(.75+.6*exp(-abs(fract(r-t*.35)-.5)*14.));
}
float hexes(vec2 uv,float t){
    vec2 s=vec2(1.,1.7320508), p=uv*5.;
    vec2 a=mod(p,s)-s*.5, b=mod(p-s*.5,s)-s*.5;
    vec2 h=dot(a,a)<dot(b,b)?a:b;
    vec2 id=p-h; h=abs(h);
    float edge=.5-max(h.x,dot(h,vec2(.5,.8660254)));
    float pulse=pow(.5+.5*sin(t*2.+hash(floor(id*2.))*6.28),6.);
    return exp(-edge*28.)+pulse*.35;
}
float circuit(vec2 uv,float t){
    vec2 g=uv*6., c=floor(g), f=fract(g);
    float r=hash(c);
    float d=r<.5?abs(f.y-.5):abs(f.x-.5);
    float along=r<.5?f.x:f.y;
    float pulse=exp(-abs(fract(along-t*.8+r*5.)-.5)*9.);
    float node=exp(-abs(length(f-.5)-.13)*30.)*step(.72,hash(c+3.));
    return exp(-d*26.)*(.35+pulse)+node;
}

void main(){
    vec2 ndc=gl_FragCoord.xy/screen.xy*2.-1.;
    vec4 h=inv*vec4(ndc,.5,1.);
    vec3 d=normalize(h.xyz/h.w);
    vec3 mid=(lo.xyz+hi.xyz)*.5;
    float radius=length(hi.xyz-lo.xyz)*.5;
    if(length(mid-d*max(dot(mid,d),0.))>radius+.35) discard;
    d+=vec3(equal(d,vec3(0.)))*1e-6;
    float t=lo.w;

    // 12 glowing edges, drawn regardless of depth
    float core=0., glow=0.;
    for(int axis=0;axis<3;axis++)for(int k=0;k<4;k++){
        int u=(axis+1)%3, v=(axis+2)%3;
        vec3 A=lo.xyz;
        A[u]=(k&1)==0?lo[u]:hi[u];
        A[v]=(k&2)==0?lo[v]:hi[v];
        vec3 E=vec3(0.); E[axis]=hi[axis]-lo[axis];
        float b=dot(E,d), e=dot(E,E), c=dot(A,E), f=dot(A,d);
        float s=clamp((f*b-c)/max(e-b*b,1e-6),0.,1.);
        vec3 P=A+E*s;
        float along=max(dot(P,d),0.);
        float dist=length(P-d*along);
        float px=max(along*screen.z,1e-4);
        core=max(core,1.-smoothstep(px*.9,px*2.2,dist));
        glow=max(glow,exp(-dist/(px*5.+.012)));
    }

    // pattern on the near and far faces
    vec3 t1=lo.xyz/d, t2=hi.xyz/d, mn=min(t1,t2), mx=max(t1,t2);
    float tn=max(max(mn.x,mn.y),mn.z), tf=min(min(mx.x,mx.y),mx.z);
    float pattern=0., face=0., plasma=0.;
    int style=int(hi.w+.5);
    if(tf>=max(tn,0.)) for(int i=0;i<2;i++){
        float hit=i==0?tn:tf;
        if(hit<=0.) continue;
        vec3 q=d*hit-lo.xyz, size=hi.xyz-lo.xyz;
        vec3 e=min(abs(q),abs(q-size));
        vec2 uv=e.x<=e.y&&e.x<=e.z?q.zy:(e.y<=e.z?q.xz:q.xy);
        float v;
        if(style==1) v=web(uv,t);
        else if(style==2){
            vec2 w=uv*3.+vec2(noise(uv*4.+t*.2),noise(uv*4.-t*.17));
            float n=noise(w+t*.1)*.65+noise(w*2.7)*.35;
            v=smoothstep(.35,.85,n)*.8+stars(uv,t,9.);
        } else if(style==3) v=hexes(uv,t);
        else if(style==4) v=circuit(uv,t);
        else if(style==5){
            vec3 o=q*5.;
            float s=sin(o.x+t*1.4)+sin(o.y*1.3-t*1.1)+sin(o.z*1.1+t*.9)+sin(length(o-2.5+vec3(sin(t*.7),cos(t*.5),0.))*2.2-t*2.);
            float band=.5+.5*sin(s*2.2+t);
            if(i==0) plasma=band;
            v=.3+.55*band+.5*pow(1.-abs(sin(s*3.14159)),6.);
        }
        else v=stars(uv,t,4.)+stars(uv+3.7,t*1.3,8.)*.7+.12*noise(uv*3.+t*.15);
        float weight=i==0?1.:.45;
        pattern+=v*weight;
        face=max(face,weight);
    }

    float wave=.5+.5*sin((d.x+d.y-d.z)*9.+t*1.6);
    vec3 ink=mix(colorA.rgb,colorB.rgb,wave);
    if(colorA.w>.5) ink=.55+.45*cos(6.2831853*(wave*.5+t*.12+vec3(0.,.33,.67)));
    if(style==5 && face>0.){
        vec3 hot=colorA.w>.5?.5+.5*cos(6.2831853*(plasma+t*.1+vec3(0.,.33,.67))):mix(colorA.rgb,colorB.rgb,plasma);
        ink=mix(hot,vec3(1.,.96,1.),pow(plasma,5.)*.8);
    }
    vec3 color=mix(ink,vec3(1.),clamp(core*.55+max(pattern-.6,0.)*(style==5?.35:1.),0.,.85));
    float body=colorB.w>1.5?.68:colorB.w*.14;
    float alpha=clamp(max(core,glow*.55)+pattern*.85+face*body,0.,1.);
    if(alpha<.004) discard;
    fragColor=vec4(color,alpha);
}
