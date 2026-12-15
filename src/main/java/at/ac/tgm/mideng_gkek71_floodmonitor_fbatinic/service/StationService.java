package at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.service;

import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.Measurement;
import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.Station;
import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.WarningLevel;
import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.repository.MeasurementRepository;
import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.repository.StationRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Optional;

@Service
public class StationService {

    private final StationRepository stationRepository;
    private final MeasurementRepository measurementRepository;
    private final MeasurementFreshnessService freshnessService;

    @Autowired
    public StationService(
            StationRepository stationRepository,
            MeasurementRepository measurementRepository,
            MeasurementFreshnessService freshnessService) {
        this.stationRepository = stationRepository;
        this.measurementRepository = measurementRepository;
        this.freshnessService = freshnessService;
    }

    public StationService(
            StationRepository stationRepository,
            MeasurementRepository measurementRepository) {
        this(
                stationRepository,
                measurementRepository,
                new MeasurementFreshnessService(
                        Clock.systemUTC(),
                        Duration.ofSeconds(30)));
    }

    public List<Station> findAll(
            String river,
            Boolean isActive,
            WarningLevel warningLevel) {

        String riverFilter = river == null ? null : river.trim();
        if (riverFilter != null && riverFilter.isEmpty()) {
            riverFilter = null;
        }

        final String normalizedRiver = riverFilter;

        return stationRepository.findAll().stream()
                .filter(station ->
                        normalizedRiver == null
                                || station.getRiver().equalsIgnoreCase(normalizedRiver))
                .filter(station ->
                        isActive == null || station.isActive() == isActive)
                .filter(station ->
                        warningLevel == null
                                || getCurrentWarning(station.getId()) == warningLevel)
                .toList();
    }

    public Optional<Station> findById(String id) {
        return stationRepository.findById(id);
    }

    private WarningLevel getCurrentWarning(String stationId) {
        return freshnessService.effectiveWarning(
                measurementRepository.findLatestByStationId(stationId));
    }
}