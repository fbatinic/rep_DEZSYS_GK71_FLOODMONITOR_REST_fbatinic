package at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.grpc;

import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.Location;
import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.Measurement;
import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.Station;
import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.StationStatus;
import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.WarningLevel;
import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.repository.MeasurementRepository;
import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.repository.StationRepository;
import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.service.AlertService;
import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.service.MeasurementService;
import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.service.StationService;
import at.tgm.dezsys.gk72.floodmonitor.grpc.v1.FloodMonitorServiceGrpc;
import at.tgm.dezsys.gk72.floodmonitor.grpc.v1.GetLatestMeasurementRequest;
import at.tgm.dezsys.gk72.floodmonitor.grpc.v1.GetStationRequest;
import at.tgm.dezsys.gk72.floodmonitor.grpc.v1.ListMeasurementsRequest;
import at.tgm.dezsys.gk72.floodmonitor.grpc.v1.ListStationsRequest;
import com.google.protobuf.Timestamp;
import io.grpc.ManagedChannel;
import io.grpc.Server;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.inprocess.InProcessChannelBuilder;
import io.grpc.inprocess.InProcessServerBuilder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import at.tgm.dezsys.gk72.floodmonitor.grpc.v1.ListAlertsRequest;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FloodMonitorUnaryIntegrationTest {

    private StationRepository stationRepository;
    private MeasurementRepository measurementRepository;

    private Station station1;
    private Station station2;

    private Server server;
    private ManagedChannel channel;

    private FloodMonitorServiceGrpc.FloodMonitorServiceBlockingStub stub;

    @BeforeEach
    void setUp() throws Exception {
        stationRepository = mock(StationRepository.class);
        measurementRepository = mock(MeasurementRepository.class);

        station1 = new Station(
                "ST-001",
                "Wien",
                "Donau",
                new Location(48.2082, 16.3738),
                200,
                300,
                400,
                true);

        station2 = new Station(
                "ST-002",
                "Innsbruck",
                "Inn",
                new Location(47.2692, 11.4041),
                150,
                250,
                350,
                false);

        when(stationRepository.findAll())
                .thenReturn(List.of(station1, station2));

        when(stationRepository.findById(anyString()))
                .thenAnswer(invocation -> {
                    String id = invocation.getArgument(0);

                    if (station1.getId().equals(id)) {
                        return Optional.of(station1);
                    }
                    if (station2.getId().equals(id)) {
                        return Optional.of(station2);
                    }
                    return Optional.empty();
                });

        when(measurementRepository.findByStationId(anyString()))
                .thenReturn(List.of());

        when(measurementRepository.findLatestByStationId(anyString()))
                .thenReturn(Optional.empty());

        StationService stationService =
                new StationService(stationRepository, measurementRepository);

        MeasurementService measurementService =
                new MeasurementService(
                        stationRepository,
                        measurementRepository,
                        event -> {});

        AlertService alertService =
                new AlertService(stationRepository, measurementRepository);

        FloodMonitorMapper mapper = new FloodMonitorMapper();

        GrpcSubscriptionManager subscriptionManager =
                mock(GrpcSubscriptionManager.class);

        FloodMonitorGrpcService grpcService = new FloodMonitorGrpcService(
                stationService,
                measurementService,
                alertService,
                mapper,
                subscriptionManager);

        String serverName = InProcessServerBuilder.generateName();

        server = InProcessServerBuilder.forName(serverName)
                .directExecutor()
                .addService(grpcService)
                .build()
                .start();

        channel = InProcessChannelBuilder.forName(serverName)
                .directExecutor()
                .build();

        stub = FloodMonitorServiceGrpc.newBlockingStub(channel)
                .withDeadlineAfter(2, TimeUnit.SECONDS);
    }

    @AfterEach
    void tearDown() throws Exception {
        if (channel != null) {
            channel.shutdownNow();
            channel.awaitTermination(5, TimeUnit.SECONDS);
        }

        if (server != null) {
            server.shutdownNow();
            server.awaitTermination(5, TimeUnit.SECONDS);
        }
    }

    @Test
    void listStationsReturnsAllStations() {
        var response = stub.listStations(ListStationsRequest.getDefaultInstance());

        assertEquals(2, response.getStationsCount());
    }

    @Test
    void listStationsDistinguishesOmittedActiveFromFalse() {
        var all = stub.listStations(ListStationsRequest.getDefaultInstance());

        var inactiveOnly = stub.listStations(
                ListStationsRequest.newBuilder()
                        .setIsActive(false)
                        .build());

        assertEquals(2, all.getStationsCount());
        assertEquals(1, inactiveOnly.getStationsCount());
        assertEquals("ST-002", inactiveOnly.getStations(0).getId());
    }

    @Test
    void getExistingStationReturnsStation() {
        var response = stub.getStation(
                GetStationRequest.newBuilder()
                        .setStationId("ST-001")
                        .build());

        assertEquals("ST-001", response.getId());
        assertEquals("Wien", response.getName());
    }

    @Test
    void unknownStationReturnsNotFound() {
        StatusRuntimeException error = assertThrows(
                StatusRuntimeException.class,
                () -> stub.getStation(
                        GetStationRequest.newBuilder()
                                .setStationId("missing")
                                .build()));

        assertEquals(Status.Code.NOT_FOUND, error.getStatus().getCode());
    }

    @Test
    void latestMeasurementReturnsLatestValue() {
        Instant timestamp = Instant.parse("2026-12-15T12:00:00Z");
        Measurement latest = measurement("ST-001", timestamp, 310, WarningLevel.WARNING);

        when(measurementRepository.findLatestByStationId("ST-001"))
                .thenReturn(Optional.of(latest));

        var response = stub.getLatestMeasurement(
                GetLatestMeasurementRequest.newBuilder()
                        .setStationId("ST-001")
                        .build());

        assertEquals("ST-001", response.getStationId());
        assertEquals(310, response.getWaterLevelCm());
        assertEquals(
                at.tgm.dezsys.gk72.floodmonitor.grpc.v1.WarningLevel
                        .WARNING_LEVEL_WARNING,
                response.getWarningLevel());
    }

    @Test
    void historyCanBeFilteredByPeriod() {
        Instant start = Instant.parse("2026-12-15T10:00:00Z");
        Instant middle = Instant.parse("2026-12-15T11:00:00Z");
        Instant end = Instant.parse("2026-12-15T12:00:00Z");

        when(measurementRepository.findByStationId("ST-001"))
                .thenReturn(List.of(
                        measurement("ST-001", start, 210, WarningLevel.NORMAL),
                        measurement("ST-001", middle, 310, WarningLevel.WARNING),
                        measurement("ST-001", end, 410, WarningLevel.CRITICAL)));

        var response = stub.listMeasurements(
                ListMeasurementsRequest.newBuilder()
                        .setStationId("ST-001")
                        .setFromTime(timestamp(middle))
                        .setToTime(timestamp(middle))
                        .setLimit(10)
                        .build());

        assertEquals(1, response.getMeasurementsCount());
        assertEquals(310, response.getMeasurements(0).getWaterLevelCm());
    }

    @Test
    void reversedPeriodReturnsInvalidArgument() {
        Instant from = Instant.parse("2026-12-15T12:00:00Z");
        Instant to = Instant.parse("2026-12-15T11:00:00Z");

        StatusRuntimeException error = assertThrows(
                StatusRuntimeException.class,
                () -> stub.listMeasurements(
                        ListMeasurementsRequest.newBuilder()
                                .setStationId("ST-001")
                                .setFromTime(timestamp(from))
                                .setToTime(timestamp(to))
                                .build()));

        assertEquals(
                Status.Code.INVALID_ARGUMENT,
                error.getStatus().getCode());
    }

    @Test
    void defaultLimitIsApplied() {
        Instant base = Instant.parse("2026-12-15T10:00:00Z");

        List<Measurement> measurements = IntStream.range(0, 120)
                .mapToObj(index -> measurement(
                        "ST-001",
                        base.plusSeconds(index),
                        200 + index,
                        WarningLevel.NORMAL))
                .toList();

        when(measurementRepository.findByStationId("ST-001"))
                .thenReturn(measurements);

        var response = stub.listMeasurements(
                ListMeasurementsRequest.newBuilder()
                        .setStationId("ST-001")
                        .build());

        assertEquals(100, response.getMeasurementsCount());
    }

    @Test
    void limitAbove500ReturnsInvalidArgument() {
        StatusRuntimeException error = assertThrows(
                StatusRuntimeException.class,
                () -> stub.listMeasurements(
                        ListMeasurementsRequest.newBuilder()
                                .setStationId("ST-001")
                                .setLimit(501)
                                .build()));

        assertEquals(
                Status.Code.INVALID_ARGUMENT,
                error.getStatus().getCode());
    }

    @Test
    void noMatchingMeasurementsReturnsEmptyList() {
        when(measurementRepository.findByStationId("ST-001"))
                .thenReturn(List.of());

        var response = stub.listMeasurements(
                ListMeasurementsRequest.newBuilder()
                        .setStationId("ST-001")
                        .setLimit(20)
                        .build());

        assertEquals(0, response.getMeasurementsCount());
    }

    private static Measurement measurement(
            String stationId,
            Instant timestamp,
            double waterLevel,
            WarningLevel warningLevel) {
        return new Measurement(
                stationId,
                timestamp,
                waterLevel,
                waterLevel * 2,
                2.5,
                15,
                95,
                StationStatus.ONLINE,
                warningLevel);
    }

    private static Timestamp timestamp(Instant instant) {
        return Timestamp.newBuilder()
                .setSeconds(instant.getEpochSecond())
                .setNanos(instant.getNano())
                .build();
    }

    @Test
    void zeroLimitReturnsInvalidArgument() {
        StatusRuntimeException error = assertThrows(
                StatusRuntimeException.class,
                () -> stub.listMeasurements(
                        ListMeasurementsRequest.newBuilder()
                                .setStationId("ST-001")
                                .setLimit(0)
                                .build()));

        assertEquals(Status.Code.INVALID_ARGUMENT, error.getStatus().getCode());
    }
    @Test
    void listAlertsFiltersByRiverAndWarningLevel() {
        station2.setActive(true);

        Instant now = Instant.now();

        when(measurementRepository.findLatestByStationId("ST-001"))
                .thenReturn(Optional.of(
                        measurement("ST-001", now, 320, WarningLevel.WARNING)));

        when(measurementRepository.findLatestByStationId("ST-002"))
                .thenReturn(Optional.of(
                        measurement("ST-002", now, 360, WarningLevel.CRITICAL)));

        var byRiver = stub.listAlerts(
                ListAlertsRequest.newBuilder()
                        .setRiver("Donau")
                        .build());

        assertEquals(1, byRiver.getAlertsCount());
        assertEquals("ST-001", byRiver.getAlerts(0).getStation().getId());

        var byWarningLevel = stub.listAlerts(
                ListAlertsRequest.newBuilder()
                        .setWarningLevel(
                                at.tgm.dezsys.gk72.floodmonitor.grpc.v1.WarningLevel
                                        .WARNING_LEVEL_CRITICAL)
                        .build());

        assertEquals(1, byWarningLevel.getAlertsCount());
        assertEquals("ST-002", byWarningLevel.getAlerts(0).getStation().getId());

        var byBothFilters = stub.listAlerts(
                ListAlertsRequest.newBuilder()
                        .setRiver("Donau")
                        .setWarningLevel(
                                at.tgm.dezsys.gk72.floodmonitor.grpc.v1.WarningLevel
                                        .WARNING_LEVEL_WARNING)
                        .build());

        assertEquals(1, byBothFilters.getAlertsCount());
        assertEquals("ST-001", byBothFilters.getAlerts(0).getStation().getId());
    }
    @Test
    void expiredDeadlineReturnsDeadlineExceeded() {
        var expiredStub = stub.withDeadlineAfter(-1, TimeUnit.MILLISECONDS);

        StatusRuntimeException error = assertThrows(
                StatusRuntimeException.class,
                () -> expiredStub.listStations(
                        ListStationsRequest.getDefaultInstance()));

        assertEquals(
                Status.Code.DEADLINE_EXCEEDED,
                error.getStatus().getCode());
    }
}