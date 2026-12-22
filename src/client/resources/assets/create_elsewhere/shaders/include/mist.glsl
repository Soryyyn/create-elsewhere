// the hills of the mist lie in a map round the eye, one pixel a block: drawn once a frame, read many times
const float HILLS = 512.0;

// it starts over every 65536 blocks, where float precision would blur it, and drifts
vec3 mistEye() {
    float turn = 6.2831853 * GameTime * 3.0;
    vec3 eye = vec3(float(CameraBlockPos.x & 65535), float(CameraBlockPos.y), float(CameraBlockPos.z & 65535)) - CameraOffset;
    eye.xz += 40.0 * vec2(sin(turn), cos(turn)) - TextureMat[3].xy;
    return eye;
}

// whole blocks, so that the map shows the same spots of the mist in every frame
vec2 hillsCorner(vec3 eye) {
    return floor(eye.xz) - 0.5 * HILLS;
}
