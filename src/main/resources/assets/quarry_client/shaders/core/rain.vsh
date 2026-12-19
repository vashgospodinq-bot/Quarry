#version 330
#moj_import <minecraft:projection.glsl>
layout(std140) uniform Storm {
    mat4 View;
    vec4 Weather;
    vec4 Region;
    vec4 Tiles[625];
};
out vec2 uv;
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
void main(){
    int id=gl_VertexID/18;
    layer=(gl_VertexID/6)%3;
    int ix=gl_VertexID%6;
    uv=vec2(ix==1 || ix==2 || ix==4?1.:0.,ix==2 || ix==4 || ix==5?1.:0.);
    vec4 tile=Tiles[id];
    vec2 cell=mod(floor(tile.xz+Region.xy+.5),4096.);
    vec3 a=hash(cell),b=hash(cell+vec2(31.7,7.1));
    impacts=.25+.5*vec4(a.xy,b.xy);
    phase=fract(Weather.x*vec2(1.125,1.375)+vec2(a.z,b.z));
    if(a.z>Weather.y)phase.x=-1.;
    if(b.z>Weather.y)phase.y=-1.;
    controls=Weather;
    bounds=Region;
    opacity=1.-smoothstep(Region.z*.68,Region.z,length(tile.xz+.5));
    if(layer==0){
        relative=tile.xyz+vec3(uv.x,.003,uv.y);
        opacity*=tile.w;
    }else{
        float p=layer==1?phase.x:phase.y;
        vec2 impact=layer==1?impacts.xy:impacts.zw;
        float h=(1.-p)*13.;
        vec2 center=tile.xz+impact;
        vec2 across=normalize(vec2(-center.y,center.x)+vec2(.0001));
        vec2 xz=center+across*(uv.x-.5)*.026;
        relative=vec3(xz.x,tile.y+h+uv.y*.63,xz.y);
        opacity*=p<0.?0.:smoothstep(.15,1.45,length(center))*(1.-smoothstep(9.,13.,h));
    }
    gl_Position=opacity<.001?vec4(2.,2.,2.,1.):ProjMat*View*vec4(relative,1.);
}
