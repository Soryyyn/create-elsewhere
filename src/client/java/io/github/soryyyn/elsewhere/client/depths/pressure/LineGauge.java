package io.github.soryyyn.elsewhere.client.depths.pressure;

import io.github.soryyyn.elsewhere.depths.pressure.VacuumGaugeBlockEntity;

/** The needle of a vacuum gauge shows how strong the vacuum in its line is. */
public class LineGauge extends Gauge {
    private final VacuumGaugeBlockEntity gauge;

    public LineGauge(VacuumGaugeBlockEntity gauge) {
        super(gauge);
        this.gauge = gauge;
    }

    @Override
    protected float reads() {
        return gauge.strength();
    }

    @Override
    protected int strength() {
        return gauge.strength();
    }
}
