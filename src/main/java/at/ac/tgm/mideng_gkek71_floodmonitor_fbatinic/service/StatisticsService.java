package at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.service;

import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.Measurement;
import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.StationStatistics;
import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.WarningLevel;
import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.repository.MeasurementRepository;
import org.springframework.stereotype.Service;
import java.util.DoubleSummaryStatistics;
import java.util.List;

@Service
public class StatisticsService {

    private final MeasurementRepository measurementRepository;

    public StatisticsService(MeasurementRepository measurementRepository) {
        this.measurementRepository = measurementRepository;
    }

    public StationStatistics calculateForStation(String stationId) {
        List<Measurement> measurements =
                measurementRepository.findByStationId(stationId);

        DoubleSummaryStatistics waterLevels = measurements.stream()
                .mapToDouble(Measurement::getWaterLevel)
                .summaryStatistics();

        long count = measurements.size();

        Double minWaterLevel = count == 0 ? null : waterLevels.getMin();
        Double maxWaterLevel = count == 0 ? null : waterLevels.getMax();
        Double averageWaterLevel = count == 0 ? null : waterLevels.getAverage();
        Double averageFlowRate = count == 0
                ? null
                : measurements.stream()
                .mapToDouble(Measurement::getFlowRate)
                .average()
                .orElse(0.0);

        double totalRainfall = measurements.stream()
                .mapToDouble(Measurement::getRainfall)
                .sum();

        long warningCount = measurements.stream()
                .filter(m -> m.getWarningLevel() == WarningLevel.WARNING)
                .count();

        long criticalWarningCount = measurements.stream()
                .filter(m -> m.getWarningLevel() == WarningLevel.CRITICAL)
                .count();

        return new StationStatistics(
                stationId,
                count,
                minWaterLevel,
                maxWaterLevel,
                averageWaterLevel,
                averageFlowRate,
                totalRainfall,
                warningCount,
                criticalWarningCount,
                warningCount + criticalWarningCount
        );
    }
}