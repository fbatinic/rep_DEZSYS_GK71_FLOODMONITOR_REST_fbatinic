package at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.service;

import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.*;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class WarningLevelTests {

    @Test
    void calculatesWarningLevelsAtThresholdBoundaries() {
        Station station = new Station(
                "ST-001",
                "Wien",
                "Donau",
                new Location(48.2082, 16.3738),
                200,
                300,
                400,
                true);

        assertEquals(
                WarningLevel.NORMAL,
                MeasurementService.calculateWarning(station, 299.9));

        assertEquals(
                WarningLevel.WARNING,
                MeasurementService.calculateWarning(station, 300.0));

        assertEquals(
                WarningLevel.WARNING,
                MeasurementService.calculateWarning(station, 399.9));

        assertEquals(
                WarningLevel.CRITICAL,
                MeasurementService.calculateWarning(station, 400.0));
    }

    @Test
    void measurementAtOrOlderThanThreeIntervalsIsStale() {
        Instant now = Instant.parse("2026-12-15T12:00:00Z");
        Clock fixedClock = Clock.fixed(now, ZoneOffset.UTC);

        var freshness = new MeasurementFreshnessService(
                fixedClock,
                Duration.ofSeconds(30));

        Measurement exactlyAtLimit = new Measurement(
                "ST-001",
                now.minusSeconds(30),
                250, 500, 1, 15, 90,
                StationStatus.ONLINE,
                WarningLevel.WARNING);

        Measurement tooOld = new Measurement(
                "ST-001",
                now.minusSeconds(31),
                250, 500, 1, 15, 90,
                StationStatus.ONLINE,
                WarningLevel.WARNING);

        assertFalse(freshness.isFresh(exactlyAtLimit));
        assertFalse(freshness.isFresh(tooOld));

        assertEquals(
                WarningLevel.UNKNOWN,
                freshness.effectiveWarning(Optional.of(exactlyAtLimit)));

        assertEquals(
                WarningLevel.UNKNOWN,
                freshness.effectiveWarning(Optional.of(tooOld)));
    }
}