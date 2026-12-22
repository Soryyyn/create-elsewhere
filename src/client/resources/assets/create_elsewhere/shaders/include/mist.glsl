layout(std140) uniform MistInfo {
    // the colours of the lowest and the highest step
    vec4 Low;
    vec4 High;
    // the colour it takes on until the hills end
    vec4 Far;
    // where the cell of the eye begins, seen from the eye, and where the hills end
    vec4 Corner;
    // the bubble of the dome round the eye, and its radius, or less than 0
    vec4 Bubble;
    // up or down, how high a step is, how many there are, and how far the mist reaches
    vec4 Shape;
};
