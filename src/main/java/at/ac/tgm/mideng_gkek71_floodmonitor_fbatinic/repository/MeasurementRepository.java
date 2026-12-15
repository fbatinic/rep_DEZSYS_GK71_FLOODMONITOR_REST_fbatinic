package at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.repository;

import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.Measurement;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Repository
public class MeasurementRepository {
    private final ConcurrentHashMap<String, CopyOnWriteArrayList<Measurement>> measurements =
            new ConcurrentHashMap<>();

    public void save(Measurement measurement) {
        measurements
                .computeIfAbsent(measurement.getStationId(), id -> new CopyOnWriteArrayList<>())
                .add(measurement);
    }

    public List<Measurement> findByStationId(String stationId) {
        return List.copyOf(measurements.getOrDefault(
                stationId, new CopyOnWriteArrayList<>()));
    }

    public Optional<Measurement> findLatestByStationId(String stationId) {
        return findByStationId(stationId).stream()
                .max((a, b) -> a.getTimestamp().compareTo(b.getTimestamp()));
    }

    public void clear() {
        measurements.clear();
    }
}
