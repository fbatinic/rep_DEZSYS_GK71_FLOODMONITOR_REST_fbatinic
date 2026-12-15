package at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.service;

import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.Location;
import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.Station;
import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.WarningLevel;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WarningLevelTests {

    private final Station station = new Station(
            "ST-001",
            "Wien",
            "Donau",
            new Location(48.2082, 16.3738),
            200,
            300,
            400,
            true
    );

    @Test
    void belowWarningThresholdIsNormal() {
        assertEquals(
                WarningLevel.NORMAL,
                MeasurementService.calculateWarning(station, 299.9)
        );
    }

    @Test
    void atWarningThresholdIsWarning() {
        assertEquals(
                WarningLevel.WARNING,
                MeasurementService.calculateWarning(station, 300)
        );
    }

    @Test
    void atCriticalThresholdIsCritical() {
        assertEquals(
                WarningLevel.CRITICAL,
                MeasurementService.calculateWarning(station, 400)
        );
    }
}