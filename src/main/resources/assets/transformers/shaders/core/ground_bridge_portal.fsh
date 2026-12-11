#version 150

uniform sampler2D Sampler0;
uniform float GameTime;
uniform vec4 ColorModulator;

in vec2 localXY;
in vec4 vertexColor;

out vec4 fragColor;

void main() {
    // Exact 1.7.10 FiskFille TransformersMod portal.fsh shader algorithm
    float time = GameTime * 24000.0;
    float timeScaled = time * 0.1;

    vec4 vertexPosition = vec4(localXY.x, localXY.y, -vertexColor.r * 2.0, 1.0);
    vec4 distortedPosition = vertexPosition;

    vec2 scale = vec2(0.1, 0.1);

    vec2 distortedTexCoords = texture(Sampler0, vec2(vertexPosition.x + timeScaled, vertexPosition.y - timeScaled)).rg * 0.1;
    distortedTexCoords = (vertexPosition.xy) + vec2(distortedTexCoords.x, distortedTexCoords.y + timeScaled);
    vec2 rippleDirection = (texture(Sampler0, distortedTexCoords * scale).rg * 2.0 - 1.0) * 0.06;

    distortedPosition += vec4(rippleDirection.x * 5.0, rippleDirection.y * 5.0, 0.0, 0.0);

    float centerDistanceDistorted = distortedPosition.x * distortedPosition.x
            + distortedPosition.y * distortedPosition.y
            + (cos(distortedPosition.z * distortedPosition.z) * 2.0);
    float centerDistance = vertexPosition.x * vertexPosition.x
            + vertexPosition.y * vertexPosition.y
            + (cos(vertexPosition.z * vertexPosition.z) * 2.0);

    float brightness = sin(rippleDirection.x + rippleDirection.y);
    float brightnessEdge = clamp(
            sin(clamp((centerDistanceDistorted - 0.7) / 2.0, 0.0, 4.0))
            + clamp((cos(timeScaled) + 1.0) * 0.15, 0.0, 0.3),
            0.7, 1.0
    );
    float alphaEdge = 1.0 - clamp(sin((centerDistanceDistorted - 3.3) / 2.0), 0.0, 1.0);
    float alphaEdgeNonDistorted = 1.0 - clamp(sin((centerDistance - 3.3) / 2.0) * 2.0, 0.0, 1.0);
    float greenPulse = clamp(sin(timeScaled + (centerDistanceDistorted * 0.3)) * 0.1, -0.1, 0.1);

    float mixedBrightness = clamp(brightnessEdge + brightness, 0.0, 1.0);

    // Classic greenish-cyan Ground Bridge vs brighter cyan-blue Space Bridge tint
    vec4 groundBridgeTint = vec4(0.4 - greenPulse, 0.8, 0.7 - greenPulse, 1.0);
    vec4 spaceBridgeTint  = vec4(0.28 - greenPulse, 0.78, 0.96, 1.0);
    vec4 baseColor = mix(groundBridgeTint, spaceBridgeTint, vertexColor.g);

    vec4 finalColor = baseColor * vec4(brightnessEdge, mixedBrightness, brightnessEdge, alphaEdge * alphaEdgeNonDistorted);
    finalColor *= ColorModulator;

    if (finalColor.a < 0.003921569) {
        discard;
    }

    fragColor = finalColor;
}
