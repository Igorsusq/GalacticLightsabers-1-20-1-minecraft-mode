#version 150
uniform sampler2D Sampler0;
uniform vec2 ScreenSize;
in vec4 vertexColor;
in vec2 texCoord;
out vec4 fragColor;
float band(float x){return exp(-x*x);}
void main(){
    vec2 uv=gl_FragCoord.xy/ScreenSize;
    float v=texCoord.y;
    vec2 grad=vec2(dFdx(v),dFdy(v));
    vec2 normal=grad/max(length(grad),0.00001);
    float crest=band((v-.72)/.115);
    float wake=band((v-.54)/.15);
    float pixels=(crest*21.0-wake*12.0)*vertexColor.a;
    vec2 offset=normal*pixels/ScreenSize;
    vec3 rgb=texture(Sampler0,clamp(uv+offset,vec2(.001),vec2(.999))).rgb;
    rgb*=1.0+.042*crest-.032*wake;
    if(vertexColor.r<.5){
        float shimmer=band(sin(18.85*v)*3.0);
        rgb=mix(rgb,vec3(.30,.66,.97),.18+.28*shimmer);
    }
    fragColor=vec4(rgb,vertexColor.a);
}
