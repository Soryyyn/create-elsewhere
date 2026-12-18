package io.github.soryyyn.elsewhere.ruins;

import io.github.soryyyn.elsewhere.registry.RuinsBlocks;

/** Fallstone with a glyph on each side, which lights up as the player comes near (GlyphRenderer). */
public class GlyphBlock extends DrawnBlock {
    public GlyphBlock(Properties properties) {
        super(properties, () -> RuinsBlocks.GLYPH_ENTITY);
    }
}
