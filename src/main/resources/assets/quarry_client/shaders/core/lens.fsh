#version 330
uniform sampler2D Sampler0;
in vec2 local;
in vec2 screen;
flat in vec4 params;
out vec4 fragColor;
void main(){
    vec2 sz=1.0/max(fwidth(local),vec2(.00001));
    vec2 pixel=max(fwidth(screen),vec2(.000001));
    vec2 halfBox=sz*.5;
    vec2 p=(local-.5)*sz;
    float radius=min(halfBox.x,halfBox.y)*params.r;
    vec2 q=abs(p)-halfBox+radius;
    float sd=length(max(q,0.0))+min(max(q.x,q.y),0.0)-radius;
    float coverage=1.0-smoothstep(-.9,.5,sd);
    float code=round(params.g*255.0);
    bool title=code>=128.0;
    float bend=mod(code,128.0)*.01;
    float t=params.b*6.2831853;
    float edge=exp(-abs(sd)/max(2.5,min(halfBox.x,halfBox.y)*.30));
    vec2 n=vec2(dFdx(sd),dFdy(sd));
    n/=max(length(n),.001);
    vec2 wave=vec2(sin(local.y*5.0+t),cos(local.x*5.0-t));
    vec2 offset=pixel*bend*(n*edge*min(19.0,halfBox.y*.63)+wave*.52);
    vec2 uv=screen-offset;
    if(title){
        float aspect=pixel.y/pixel.x;
        float ratio=aspect/(1600.0/841.0);
        uv=(uv-.5)*vec2(min(1.,ratio),-min(1.,1./ratio))+.5;
    }
    uv=clamp(uv,pixel*4.,1.-pixel*4.);
    vec2 d=pixel*(1.3+2.5*bend);
    vec3 c=texture(Sampler0,uv).rgb*.4;
    c+=.15*(texture(Sampler0,uv+d).rgb+texture(Sampler0,uv-d).rgb+
            texture(Sampler0,uv+vec2(-d.x,d.y)).rgb+texture(Sampler0,uv+vec2(d.x,-d.y)).rgb);
    vec2 split=offset*.12;
    c.r=mix(c.r,texture(Sampler0,clamp(uv+split,.001,.999)).r,.32);
    c.b=mix(c.b,texture(Sampler0,clamp(uv-split,.001,.999)).b,.32);
    vec2 key=normalize(vec2(-.68+.23*sin(t),.76+.13*cos(t)));
    float light=pow(abs(dot(n,key)),6.);
    float lip=exp(-abs(sd+1.4)*.85);
    float line=local.x+.26*local.y-.56-.57*sin(t);
    float silk=exp(-30.*line*line);
    c=mix(vec3(dot(c,vec3(.2126,.7152,.0722))),c,.77);
    c*=.83+.10*(1.-local.y);
    c+=vec3(.83,.78,1.)*(.053*silk+lip*(.08+.50*light));
    c+=vec3(.16,.28,.45)*edge*edge*(1.-light)*.3;
    c+=vec3(.74,.89,1.)*(edge*(.04+.17*light)+.035*(1.-local.y));
    fragColor=vec4(c,coverage*params.a);
}
