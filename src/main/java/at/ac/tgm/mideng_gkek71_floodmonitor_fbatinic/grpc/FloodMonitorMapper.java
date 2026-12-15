package at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.grpc;

import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.Location;
import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.Station;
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

    public at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.WarningLevel
    toDomainWarningLevel(
            at.tgm.dezsys.gk72.floodmonitor.grpc.v1.WarningLevel level) {

        return switch (level) {
            case WARNING_LEVEL_NORMAL ->
                    at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.WarningLevel.NORMAL;
            case WARNING_LEVEL_WARNING ->
                    at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.WarningLevel.WARNING;
            case WARNING_LEVEL_CRITICAL ->
                    at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.WarningLevel.CRITICAL;
            case WARNING_LEVEL_UNKNOWN ->
                    at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.WarningLevel.UNKNOWN;
            case WARNING_LEVEL_UNSPECIFIED, UNRECOGNIZED ->
                    throw new IllegalArgumentException(
                            "Ungültige Warnstufe für den Filter");
        };
    }
}