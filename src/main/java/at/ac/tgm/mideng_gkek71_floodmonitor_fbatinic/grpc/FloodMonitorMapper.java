package at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.grpc;

import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.Location;
import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.Measurement;
import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.Station;
import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.StationStatus;
import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.WarningLevel;
import org.springframework.stereotype.Component;

@Component
public class FloodMonitorMapper {

    public at.tgm.dezsys.gk72.floodmonitor.grpc.v1.Station toProto(
            Station station) {

        var builder =
                at.tgm.dezsys.gk72.floodmonitor.grpc.v1.Station.newBuilder()
                        .setId(station.getId())
                        .setName(station.getName())
                        .setRiver(station.getRiver())
                        .setNormalWaterLevelCm(station.getNormalWaterLevel())
                        .setWarningWaterLevelCm(station.getWarningWaterLevel())
                        .setCriticalWaterLevelCm(station.getCriticalWaterLevel())
                        .setIsActive(station.isActive());

        if (station.getLocation() != null) {
            builder.setLocation(toProto(station.getLocation()));
        }

        return builder.build();
    }

    private at.tgm.dezsys.gk72.floodmonitor.grpc.v1.Location toProto(
            Location location) {

        return at.tgm.dezsys.gk72.floodmonitor.grpc.v1.Location.newBuilder()
                .setLatitude(location.getLatitude())
                .setLongitude(location.getLongitude())
                .build();
    }

    public at.tgm.dezsys.gk72.floodmonitor.grpc.v1.Measurement toProto(
            Measurement measurement) {

        var timestamp = com.google.protobuf.Timestamp.newBuilder()
                .setSeconds(measurement.getTimestamp().getEpochSecond())
                .setNanos(measurement.getTimestamp().getNano())
                .build();

        return at.tgm.dezsys.gk72.floodmonitor.grpc.v1.Measurement.newBuilder()
                .setStationId(measurement.getStationId())
                .setTimestamp(timestamp)
                .setWaterLevelCm(measurement.getWaterLevel())
                .setFlowRateM3S(measurement.getFlowRate())
                .setRainfallMmPerHour(measurement.getRainfall())
                .setTemperatureC(measurement.getTemperature())
                .setBatteryLevelPercent(measurement.getBatteryLevel())
                .setStatus(toProtoStatus(measurement.getStatus()))
                .setWarningLevel(toProtoWarningLevel(measurement.getWarningLevel()))
                .build();
    }

    public at.tgm.dezsys.gk72.floodmonitor.grpc.v1.Alert toProtoAlert(
            Station station,
            Measurement measurement) {

        return at.tgm.dezsys.gk72.floodmonitor.grpc.v1.Alert.newBuilder()
                .setStation(toProto(station))
                .setLatestMeasurement(toProto(measurement))
                .setEffectiveWarningLevel(
                        toProtoWarningLevel(measurement.getWarningLevel()))
                .build();
    }

    public WarningLevel toDomainWarningLevel(
            at.tgm.dezsys.gk72.floodmonitor.grpc.v1.WarningLevel level) {

        return switch (level) {
            case WARNING_LEVEL_NORMAL -> WarningLevel.NORMAL;
            case WARNING_LEVEL_WARNING -> WarningLevel.WARNING;
            case WARNING_LEVEL_CRITICAL -> WarningLevel.CRITICAL;
            case WARNING_LEVEL_UNKNOWN -> WarningLevel.UNKNOWN;
            case WARNING_LEVEL_UNSPECIFIED, UNRECOGNIZED ->
                    throw new IllegalArgumentException("Ungültige Warnstufe");
        };
    }

    private at.tgm.dezsys.gk72.floodmonitor.grpc.v1.WarningLevel toProtoWarningLevel(
            WarningLevel level) {

        return switch (level) {
            case NORMAL ->
                    at.tgm.dezsys.gk72.floodmonitor.grpc.v1.WarningLevel.WARNING_LEVEL_NORMAL;
            case WARNING ->
                    at.tgm.dezsys.gk72.floodmonitor.grpc.v1.WarningLevel.WARNING_LEVEL_WARNING;
            case CRITICAL ->
                    at.tgm.dezsys.gk72.floodmonitor.grpc.v1.WarningLevel.WARNING_LEVEL_CRITICAL;
            case UNKNOWN ->
                    at.tgm.dezsys.gk72.floodmonitor.grpc.v1.WarningLevel.WARNING_LEVEL_UNKNOWN;
        };
    }

    private at.tgm.dezsys.gk72.floodmonitor.grpc.v1.StationStatus toProtoStatus(
            StationStatus status) {

        return switch (status) {
            case ONLINE ->
                    at.tgm.dezsys.gk72.floodmonitor.grpc.v1.StationStatus.STATION_STATUS_ONLINE;
            case MAINTENANCE ->
                    at.tgm.dezsys.gk72.floodmonitor.grpc.v1.StationStatus.STATION_STATUS_MAINTENANCE;
            case OFFLINE ->
                    at.tgm.dezsys.gk72.floodmonitor.grpc.v1.StationStatus.STATION_STATUS_OFFLINE;
        };
    }
}