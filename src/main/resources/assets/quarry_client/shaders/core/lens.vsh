#version 330
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>
in vec3 Position;
in vec2 UV0;
in vec4 Color;
out vec2 local;
out vec2 screen;
flat out vec4 params;
void main(){
    gl_Position=ProjMat*ModelViewMat*vec4(Position,1.0);
    local=UV0;
    screen=gl_Position.xy/gl_Position.w*.5+.5;
    params=Color;
}
