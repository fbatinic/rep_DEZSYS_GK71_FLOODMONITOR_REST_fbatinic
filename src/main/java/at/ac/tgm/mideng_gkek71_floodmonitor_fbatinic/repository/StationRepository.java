package at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.repository;

import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.Location;
import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.Station;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class StationRepository {

    private final List<Station> stations = List.of(
            new Station("ST-001", "Wien", "Donau",
                    new Location(48.2082, 16.3738), 200, 300, 400, true),
            new Station("ST-002", "Innsbruck", "Inn",
                    new Location(47.2692, 11.4041), 150, 250, 350, true),
            new Station("ST-003", "Graz", "Mur",
                    new Location(47.0707, 15.4395), 100, 180, 260, true)
    );

    public List<Station> findAll() {
        return stations;
    }

    public Optional<Station> findById(String id) {
        return stations.stream()
                .filter(station -> station.getId().equals(id))
                .findFirst();
    }
}