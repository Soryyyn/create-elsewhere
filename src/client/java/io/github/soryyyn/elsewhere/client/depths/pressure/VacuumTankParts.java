package io.github.soryyyn.elsewhere.client.depths.pressure;

import io.github.soryyyn.elsewhere.depths.pressure.VacuumTankBlockEntity;

/**
 * The gauges of a Vacuum Tank, drawn by its controller: one on each side, in the middle of its lowest blocks, like the
 * gauges of Create's boiler. A lone block's dials are in its block model, so it only needs their needles.
 */
final class VacuumTankParts implements MovingParts<VacuumTankBlockEntity> {
    @Override
    public void place(VacuumTankBlockEntity tank, float partialTick, Stage stage) {
        if (!tank.isController())
            return;
        boolean lone = tank.blocks() <= 1;
        int width = tank.getWidth(), across = (width - 1) / 2;
        float middle = width / 2F, turned = Gauge.needle(tank, partialTick);
        for (int quarter = 0; quarter < 4; quarter++) {
            int x = quarter == 1 ? -1 : quarter == 3 ? width : across, z = quarter == 0 ? -1 : quarter == 2 ? width : across;
            if (!lone)
                Gauge.on(stage.part(Gauge.DIAL, x, 0, z), quarter, middle);
            Gauge.point(Gauge.on(stage.part(lone ? Gauge.NEEDLE : Gauge.LONG_NEEDLE, x, 0, z), quarter, middle), turned);
        }
    }

    @Override
    public boolean leaveBlock() {
        return true;
    }
}
