package at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.service;

import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.Measurement;
import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.Station;
import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.WarningLevel;
import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.repository.MeasurementRepository;
import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.repository.StationRepository;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Service
public class AlertService {

    private final StationRepository stationRepository;
    private final MeasurementRepository measurementRepository;

    public AlertService(
            StationRepository stationRepository,
            MeasurementRepository measurementRepository) {
        this.stationRepository = stationRepository;
        this.measurementRepository = measurementRepository;
    }

    public List<Measurement> findCurrentAlerts(
            WarningLevel warningLevel,
            String river) {

        String cleanedRiver = river == null ? null : river.trim();
        final String riverFilter =
                cleanedRiver == null || cleanedRiver.isEmpty()
                        ? null
                        : cleanedRiver;

        return stationRepository.findAll().stream()
                .filter(Station::isActive)
                .filter(station ->
                        riverFilter == null
                                || station.getRiver().equalsIgnoreCase(riverFilter))
                .map(station ->
                        measurementRepository.findLatestByStationId(station.getId()))
                .flatMap(Optional::stream)
                .filter(measurement ->
                        measurement.getWarningLevel() == WarningLevel.WARNING
                                || measurement.getWarningLevel() == WarningLevel.CRITICAL)
                .filter(measurement ->
                        warningLevel == null
                                || measurement.getWarningLevel() == warningLevel)
                .sorted(Comparator.comparing(Measurement::getTimestamp).reversed())
                .toList();
    }
}