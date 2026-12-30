#version 150
uniform sampler2D Sampler0;
uniform vec2 ScreenSize;
in vec4 vertexColor;
in vec2 texCoord;
out vec4 fragColor;
void main() {
    vec2 uv=gl_FragCoord.xy/ScreenSize;
    float v=texCoord.y;
    vec2 gradient=vec2(dFdx(v),dFdy(v));
    vec2 normal=gradient/max(length(gradient),0.00001);
    float compression=exp(-pow((v-0.77)/0.15,2.0));
    float rarefaction=exp(-pow((v-0.50)/0.16,2.0));
    float pixels=(compression*15.0-rarefaction*8.0)*vertexColor.a;
    vec2 offset=normal*pixels/ScreenSize;
    vec2 sampleUV=clamp(uv+offset,vec2(0.001),vec2(0.999));
    vec3 refracted=texture(Sampler0,sampleUV).rgb;
    // Very subtle edge contrast, no additive emission or white flash.
    refracted=mix(refracted,vec3(dot(refracted,vec3(0.299,0.587,0.114))),compression*0.08);
    refracted*=1.0+0.07*compression-0.06*rarefaction;
    fragColor=vec4(clamp(refracted,0.0,1.0),vertexColor.a*0.92);
}
