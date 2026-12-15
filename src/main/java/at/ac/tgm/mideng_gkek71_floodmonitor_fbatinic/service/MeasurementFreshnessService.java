package at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.service;

import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.Measurement;
import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.WarningLevel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

@Service
public class MeasurementFreshnessService {

    private final Clock clock;
    private final Duration maxAge;

    @Autowired
    public MeasurementFreshnessService(
            @Value("${simulation.interval:10000}") long simulationIntervalMillis) {

        this(
                Clock.systemUTC(),
                Duration.ofMillis(Math.multiplyExact(simulationIntervalMillis, 3)));
    }

    // Dieser Konstruktor ermöglicht Tests mit einer kontrollierbaren Uhr.
    public MeasurementFreshnessService(Clock clock, Duration maxAge) {
        if (simulationIntervalIsInvalid(maxAge)) {
            throw new IllegalArgumentException("maxAge muss positiv sein");
        }

        this.clock = clock;
        this.maxAge = maxAge;
    }

    public boolean isFresh(Measurement measurement) {
        if (measurement == null || measurement.getTimestamp() == null) {
            return false;
        }

        Instant cutoff = clock.instant().minus(maxAge);

        return measurement.getTimestamp().isAfter(cutoff);
    }

    public WarningLevel effectiveWarning(Optional<Measurement> latest) {
        return latest
                .filter(this::isFresh)
                .map(Measurement::getWarningLevel)
                .orElse(WarningLevel.UNKNOWN);
    }

    private static boolean simulationIntervalIsInvalid(Duration duration) {
        return duration == null || duration.isZero() || duration.isNegative();
    }
}