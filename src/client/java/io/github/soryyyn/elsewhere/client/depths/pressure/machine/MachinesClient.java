package io.github.soryyyn.elsewhere.client.depths.pressure.machine;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import io.github.soryyyn.elsewhere.client.depths.dome.DomeBubbleRenderer;
import io.github.soryyyn.elsewhere.client.depths.dome.VoidDomeGoggles;
import io.github.soryyyn.elsewhere.client.depths.dome.VoidDomeRenderer;
import io.github.soryyyn.elsewhere.client.depths.pressure.MovingParts;
import io.github.soryyyn.elsewhere.client.gui.MachinePictureRenderer;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.PictureInPictureRendererRegistry;

/** The client side of the Condenser, the Crystallization Chamber, the Decompressor and the Void Dome. */
public final class MachinesClient {
    private MachinesClient() {
    }

    public static void register() {
        BlockEntityBehaviour.addClient(PressureMachines.CONDENSER_ENTITY, CondenserGoggles::new);
        BlockEntityBehaviour.addClient(PressureMachines.CRYSTALLIZATION_CHAMBER_ENTITY, ChamberGoggles::new);
        BlockEntityRendererRegistry.register(PressureMachines.CRYSTALLIZATION_CHAMBER_ENTITY, CrystallizationChamberRenderer::new);
        BlockEntityBehaviour.addClient(PressureMachines.DECOMPRESSOR_ENTITY, DecompressorGoggles::new);
        BlockEntityBehaviour.addClient(PressureMachines.DECOMPRESSOR_ENTITY, DecompressorHood::new);
        MovingParts.register(PressureMachines.DECOMPRESSOR_ENTITY, new DecompressorParts());
        BlockEntityBehaviour.addClient(PressureMachines.VOID_DOME_ENTITY, VoidDomeGoggles::new);
        VoidDomeRenderer.init();
        BlockEntityRendererRegistry.register(PressureMachines.VOID_DOME_ENTITY, context -> new VoidDomeRenderer());
        DomeBubbleRenderer.register();
        PictureInPictureRendererRegistry.register(context -> new MachinePictureRenderer());
    }
}
