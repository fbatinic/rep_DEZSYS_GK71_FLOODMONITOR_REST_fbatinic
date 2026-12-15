package at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model;

public class StationStatistics {
    private String stationId;
    private long measurementCount;
    private Double minWaterLevel;
    private Double maxWaterLevel;
    private Double averageWaterLevel;
    private Double averageFlowRate;
    private double totalRainfall;
    private long warningCount;
    private long criticalWarningCount;
    private long totalAlertCount;

    public StationStatistics() {
    }

    public StationStatistics(
            String stationId,
            long measurementCount,
            Double minWaterLevel,
            Double maxWaterLevel,
            Double averageWaterLevel,
            Double averageFlowRate,
            double totalRainfall,
            long warningCount,
            long criticalWarningCount,
            long totalAlertCount) {
        this.stationId = stationId;
        this.measurementCount = measurementCount;
        this.minWaterLevel = minWaterLevel;
        this.maxWaterLevel = maxWaterLevel;
        this.averageWaterLevel = averageWaterLevel;
        this.averageFlowRate = averageFlowRate;
        this.totalRainfall = totalRainfall;
        this.warningCount = warningCount;
        this.criticalWarningCount = criticalWarningCount;
        this.totalAlertCount = totalAlertCount;
    }

    public String getStationId() { return stationId; }
    public long getMeasurementCount() { return measurementCount; }
    public Double getMinWaterLevel() { return minWaterLevel; }
    public Double getMaxWaterLevel() { return maxWaterLevel; }
    public Double getAverageWaterLevel() { return averageWaterLevel; }
    public Double getAverageFlowRate() { return averageFlowRate; }
    public double getTotalRainfall() { return totalRainfall; }
    public long getWarningCount() { return warningCount; }
    public long getCriticalWarningCount() { return criticalWarningCount; }
    public long getTotalAlertCount() { return totalAlertCount; }
}