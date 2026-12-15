package at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.grpc;

import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.Measurement;
import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.StationStatus;
import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.WarningLevel;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FloodMonitorMapperTest {

    private final FloodMonitorMapper mapper = new FloodMonitorMapper();

    @Test
    void preservesTimestampAndEnumsWhenMappingMeasurement() {
        Instant timestamp = Instant.parse("2026-12-15T12:34:56.123456789Z");

        Measurement measurement = new Measurement(
                "ST-001",
                timestamp,
                420,
                840,
                12.5,
                14.2,
                80,
                StationStatus.ONLINE,
                WarningLevel.CRITICAL);

        var proto = mapper.toProto(measurement);

        Instant mappedTimestamp = Instant.ofEpochSecond(
                proto.getTimestamp().getSeconds(),
                proto.getTimestamp().getNanos());

        assertEquals(timestamp, mappedTimestamp);
        assertEquals("ST-001", proto.getStationId());
        assertEquals(
                at.tgm.dezsys.gk72.floodmonitor.grpc.v1.StationStatus
                        .STATION_STATUS_ONLINE,
                proto.getStatus());
        assertEquals(
                at.tgm.dezsys.gk72.floodmonitor.grpc.v1.WarningLevel
                        .WARNING_LEVEL_CRITICAL,
                proto.getWarningLevel());
    }

    @Test
    void mapsWarningEnumsInBothDirections() {
        assertEquals(
                WarningLevel.WARNING,
                mapper.toDomainWarningLevel(
                        at.tgm.dezsys.gk72.floodmonitor.grpc.v1.WarningLevel
                                .WARNING_LEVEL_WARNING));

        assertEquals(
                at.tgm.dezsys.gk72.floodmonitor.grpc.v1.WarningLevel
                        .WARNING_LEVEL_UNKNOWN,
                mapper.toProtoWarningLevel(WarningLevel.UNKNOWN));
    }
}