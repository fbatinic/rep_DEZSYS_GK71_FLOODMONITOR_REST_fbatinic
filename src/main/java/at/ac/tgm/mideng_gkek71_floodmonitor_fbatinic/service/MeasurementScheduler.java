package at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.service;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(
        name = "simulation.enabled",
        havingValue = "true",
        matchIfMissing = true
)
public class MeasurementScheduler {
    private final MeasurementService measurementService;

    public MeasurementScheduler(MeasurementService measurementService) {
        this.measurementService = measurementService;
    }

    @Scheduled(
            fixedDelayString = "${simulation.interval:10000}",
            initialDelay = 0
    )
    public void generateMeasurements() {
        measurementService.generateForActiveStations();
    }
}
