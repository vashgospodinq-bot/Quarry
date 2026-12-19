#version 330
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
void main(){
    if(layer!=0){
        float light=(1.-smoothstep(.04,.5,abs(uv.x-.5)))*pow(1.-uv.y,1.4);
        fragColor=vec4(.68,.85,1.,opacity*light*.64);
        return;
    }
    vec2 p=relative.xz+bounds.xy;
    float wet=controls.z;
    float basin=.68*noise(p*1.27)+.25*noise(p*3.21)+.07*noise(p*11.);
    float puddle=smoothstep(.68-.31*wet,.746-.31*wet,basin);
    float rings=controls.w*(wave(impacts.xy,phase.x)+wave(impacts.zw,phase.y));
    vec3 eye=normalize(relative);
    float fresnel=pow(1.-clamp(-eye.y,0.,1.),3.);
    float cloud=noise(eye.xz*6.+p*.13+vec2(controls.x*.052,0.));
    float grain=noise(p*27.);
    float glint=smoothstep(.84,.99,dot(normalize(vec3(.5,-.47,.76)),eye)+.056*(grain-.5));
    vec3 sky=mix(vec3(.14,.25,.42),vec3(.69,.85,.98),cloud)*bounds.w;
    vec3 film=mix(vec3(.032,.055,.08),sky,.19+.58*fresnel+.17*grain);
    vec3 result=mix(film,sky*(.57+.66*fresnel)+vec3(.36,.39,.43)*glint,puddle);
    result+=vec3(.56,.79,1.)*rings;
    float alpha=wet*(.21+.13*fresnel+.33*puddle+.38*rings);
    fragColor=vec4(result,opacity*min(.9,alpha));
}
