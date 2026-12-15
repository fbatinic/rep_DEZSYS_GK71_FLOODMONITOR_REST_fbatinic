package at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.service;

import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.*;
import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.repository.MeasurementRepository;
import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.repository.StationRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class MeasurementService {
    private final StationRepository stationRepository;
    private final MeasurementRepository measurementRepository;

    public MeasurementService(StationRepository stationRepository,
                              MeasurementRepository measurementRepository) {
        this.stationRepository = stationRepository;
        this.measurementRepository = measurementRepository;
    }

    public void generateForActiveStations() {
        for (var station : stationRepository.findAll()) {
            if (!station.isActive()) {
                continue;
            }

            Optional<Measurement> previous =
                    measurementRepository.findLatestByStationId(station.getId());

            if (previous.isPresent()
                    && previous.get().getStatus() == StationStatus.OFFLINE) {
                continue;
            }

            measurementRepository.save(createMeasurement(station, previous));
        }
    }

    public List<Measurement> findByStationId(String stationId) {
        return measurementRepository.findByStationId(stationId);
    }

    public Optional<Measurement> findLatestByStationId(String stationId) {
        return measurementRepository.findLatestByStationId(stationId);
    }

    private Measurement createMeasurement(
            at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.Station station,
            Optional<Measurement> previous) {

        double previousLevel = previous
                .map(Measurement::getWaterLevel)
                .orElse(station.getNormalWaterLevel());

        double rainfall = ThreadLocalRandom.current().nextDouble(0, 15);
        double smallChange = ThreadLocalRandom.current().nextDouble(-2, 2);
        double waterLevel = Math.max(0, previousLevel + rainfall * 0.05 + smallChange);
        double flowRate = Math.max(0, waterLevel * 2.0);

        int battery = previous
                .map(m -> Math.max(0, m.getBatteryLevel() - 1))
                .orElse(100);

        StationStatus status = battery < 10
                ? StationStatus.MAINTENANCE
                : StationStatus.ONLINE;

        WarningLevel warning = calculateWarning(station, waterLevel);

        return new Measurement(
                station.getId(), Instant.now(), waterLevel, flowRate, rainfall,
                15.0, battery, status, warning
        );
    }

    static WarningLevel calculateWarning(Station station, double waterLevel) {
        if (waterLevel >= station.getCriticalWaterLevel()) {
            return WarningLevel.CRITICAL;
        }
        if (waterLevel >= station.getWarningWaterLevel()) {
            return WarningLevel.WARNING;
        }
        return WarningLevel.NORMAL;
    }

    public List<Measurement> findByStationId(
            String stationId, Instant from, Instant to,
            int limit, WarningLevel warningLevel) {

        return measurementRepository.findByStationId(stationId).stream()
                .filter(m -> from == null || !m.getTimestamp().isBefore(from))
                .filter(m -> to == null || !m.getTimestamp().isAfter(to))
                .filter(m -> warningLevel == null || m.getWarningLevel() == warningLevel)
                .sorted(Comparator.comparing(Measurement::getTimestamp).reversed())
                .limit(limit)
                .toList();
    }
}
