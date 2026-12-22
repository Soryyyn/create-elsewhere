package io.github.soryyyn.elsewhere.client.compat.sodium;

import io.github.soryyyn.elsewhere.client.depths.VoidMist;
import net.caffeinemc.mods.sodium.client.render.viewport.Viewport;
import net.caffeinemc.mods.sodium.client.render.viewport.frustum.Frustum;
import org.joml.FrustumIntersection;

/** What is in view and not behind the mist. All of it is measured from the eye, as Sodium asks for it. */
public record SodiumMistFrustum(Frustum seen, VoidMist.Sight sight) implements Frustum {
    @Override
    public boolean testAab(float minX, float minY, float minZ, float maxX, float maxY, float maxZ) {
        return !sight.isHidden(minY, maxY) && seen.testAab(minX, minY, minZ, maxX, maxY, maxZ);
    }

    @Override
    public int intersectAab(float minX, float minY, float minZ, float maxX, float maxY, float maxZ) {
        if (sight.isHidden(minY, maxY))
            return FrustumIntersection.OUTSIDE;
        int in = seen.intersectAab(minX, minY, minZ, maxX, maxY, maxZ);
        return in == FrustumIntersection.INSIDE && !sight.isWhole(minY, maxY) ? FrustumIntersection.INTERSECT : in;
    }

    @Override
    public boolean testSection(float x, float y, float z) {
        return !isSectionHidden(y) && seen.testSection(x, y, z);
    }

    @Override
    public boolean testSectionExpanded(float x, float y, float z, float more) {
        return !isSectionHidden(y) && seen.testSectionExpanded(x, y, z, more);
    }

    private boolean isSectionHidden(float middle) {
        return sight.isHidden(middle - Viewport.CHUNK_SECTION_RADIUS, middle + Viewport.CHUNK_SECTION_RADIUS);
    }
}
