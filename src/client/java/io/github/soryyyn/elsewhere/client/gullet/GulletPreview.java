package io.github.soryyyn.elsewhere.client.gullet;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zurrtum.create.client.catnip.ghostblock.GhostBlockParams;
import com.zurrtum.create.client.catnip.ghostblock.GhostBlockRenderer;
import com.zurrtum.create.client.catnip.ghostblock.GhostBlocks;
import com.zurrtum.create.client.catnip.outliner.Outliner;
import com.zurrtum.create.client.catnip.render.CachedBuffers;
import io.github.soryyyn.elsewhere.gullet.GloamGulletBlock;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlocks;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import io.github.soryyyn.elsewhere.siphon.GloamSiphonBlock;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockStateModelSet;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * While a player holds a Gloam Gullet or a Gloam Siphon: a see-through one where it would go. Red if it doesn't fit,
 * with a box round each block that is in the way.
 */
public final class GulletPreview {
    private static final String SLOT = "gloam_gullet_preview";
    private static final int FITS = 0xB0FFFFFF, DOES_NOT_FIT = 0xB0FF7078, IN_THE_WAY = 0xFF5D6C;

    private GulletPreview() {
    }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(GulletPreview::tick);
    }

    /** What the box round a block that is in the way is called in Create's {@link Outliner}. */
    public static Object inTheWay(BlockPos pos) {
        return List.of(SLOT, pos);
    }

    private static void tick(Minecraft minecraft) {
        Player player = minecraft.player;
        if (player == null || !(minecraft.hitResult instanceof BlockHitResult hit)
            || hit.getType() != HitResult.Type.BLOCK)
            return;
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (stack.is(ElsewhereItems.GLOAM_GULLET)) {
                show(new BlockPlaceContext(player, hand, stack, hit), GloamGulletBlock::blocks, GloamGulletBlock::blocked);
                return;
            }
            if (stack.is(ElsewhereItems.GLOAM_SIPHON)) {
                show(new BlockPlaceContext(player, hand, stack, hit), GulletPreview::siphon, placing -> List.of());
                return;
            }
        }
    }

    private static Map<BlockPos, BlockState> siphon(BlockPlaceContext context) {
        return Map.of(context.getClickedPos(),
            ElsewhereBlocks.GLOAM_SIPHON.getStateForPlacement(context).setValue(GloamSiphonBlock.OPEN, true));
    }

    private static void show(BlockPlaceContext context, Function<BlockPlaceContext, Map<BlockPos, BlockState>> wouldBe,
        Function<BlockPlaceContext, List<BlockPos>> inTheWay) {
        if (!context.canPlace())
            return;
        List<BlockPos> blocked = inTheWay.apply(context);
        Map<BlockPos, BlockState> blocks = wouldBe.apply(context);
        GhostBlocks.getInstance().showGhost(SLOT, new Ghost(blocks, blocked.isEmpty() ? FITS : DOES_NOT_FIT),
            GhostBlockParams.of(context.getLevel().getBlockState(context.getClickedPos())), 1);
        for (BlockPos pos : blocked)
            Outliner.getInstance().showAABB(inTheWay(pos), new AABB(pos).inflate(1 / 64.0)).colored(IN_THE_WAY)
                .lineWidth(1 / 32f);
    }

    /** All blocks at full size. Create's own ghosts shrink every block by itself, which tears the Gullet apart. */
    private static final class Ghost extends GhostBlockRenderer {
        private final Map<BlockPos, BlockState> blocks;
        private final int color;

        private Ghost(Map<BlockPos, BlockState> blocks, int color) {
            this.blocks = blocks;
            this.color = color;
        }

        @Override
        public void render(BlockStateModelSet models, PoseStack poses, SubmitNodeCollector queue, Vec3 camera,
            GhostBlockParams params) {
            blocks.forEach((pos, state) -> {
                poses.pushPose();
                poses.translate(pos.getX() - camera.x, pos.getY() - camera.y, pos.getZ() - camera.z);
                CachedBuffers.block(state).color(color).light(LightCoordsUtil.FULL_BRIGHT)
                    .submit(RenderTypes.translucentMovingBlock(), poses, queue);
                poses.popPose();
            });
        }
    }
}
