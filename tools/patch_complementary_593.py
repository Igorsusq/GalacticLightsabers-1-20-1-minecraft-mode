import zipfile,sys
from pathlib import Path
source=Path(sys.argv[1]); dest=Path(sys.argv[2])
path='shaders/lib/lighting/heldLighting.glsl'
with zipfile.ZipFile(source) as src,zipfile.ZipFile(dest,'w',compression=zipfile.ZIP_DEFLATED) as out:
    for info in src.infolist():
        data=src.read(info.filename)
        if info.filename==path:
            text=data.decode('utf-8')
            newline='\r\n' if '\r\n' in text else '\n'
            text=text.replace('\r\n','\n')
            helper='''// Galactic Lightsabers: dedicated handheld RGB lights; independent of ACT/compute shaders.
vec3 GLSaberColor(int id) {
    if (id == 44990) return vec3(1.0, 0.035, 0.025);
    if (id == 44991) return vec3(0.06, 1.0, 0.13);
    if (id == 44992) return vec3(0.045, 0.30, 1.0);
    if (id == 44993) return vec3(0.63, 0.075, 1.0);
    return vec3(0.0);
}
vec3 GLSaberLighting(int id, float level, float distanceToHolder) {
    float intensity = clamp(level / 14.0, 0.0, 1.0);
    float falloff = max(0.0, 1.0 - distanceToHolder / 10.0);
    return GLSaberColor(id) * (0.85 * intensity * intensity * falloff * falloff);
}
'''
            marker='    vec3 playerPosLightM = playerPos + relativeEyePosition;'
            assert text.count(marker)==1 and text.count('    return heldLighting;')==1
            text=helper+text.replace(marker,'''    // Prevent the original beige handheld contribution for these four IDs.
    if (heldItemId >= 44990 && heldItemId <= 44993) heldLight = 0.0;
    if (heldItemId2 >= 44990 && heldItemId2 <= 44993) heldLight2 = 0.0;
'''+marker).replace('    return heldLighting;','''    heldLighting += GLSaberLighting(heldItemId, float(heldBlockLightValue), length(playerPosLightM));
    heldLighting += GLSaberLighting(heldItemId2, float(heldBlockLightValue2), length(playerPosLightM));
    return heldLighting;''')
            data=text.replace('\n',newline).encode('utf-8')
        out.writestr(info,data)
with zipfile.ZipFile(source) as src,zipfile.ZipFile(dest) as out:
    assert out.testzip() is None
    changed=[n for n in src.namelist() if src.read(n)!=out.read(n)]
    assert changed==[path],changed
    print('Patched and verified:',changed)
