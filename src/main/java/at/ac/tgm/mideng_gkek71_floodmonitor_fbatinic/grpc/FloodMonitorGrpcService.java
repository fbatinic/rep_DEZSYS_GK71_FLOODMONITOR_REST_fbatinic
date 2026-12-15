package at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.grpc;

import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.service.AlertService;
import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.service.MeasurementService;
import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.service.StationService;
import at.tgm.dezsys.gk72.floodmonitor.grpc.v1.FloodMonitorServiceGrpc;
import at.tgm.dezsys.gk72.floodmonitor.grpc.v1.GetLatestMeasurementRequest;
import at.tgm.dezsys.gk72.floodmonitor.grpc.v1.GetStationRequest;
import at.tgm.dezsys.gk72.floodmonitor.grpc.v1.ListAlertsRequest;
import at.tgm.dezsys.gk72.floodmonitor.grpc.v1.ListAlertsResponse;
import at.tgm.dezsys.gk72.floodmonitor.grpc.v1.ListMeasurementsRequest;
import at.tgm.dezsys.gk72.floodmonitor.grpc.v1.ListMeasurementsResponse;
import at.tgm.dezsys.gk72.floodmonitor.grpc.v1.ListStationsRequest;
import at.tgm.dezsys.gk72.floodmonitor.grpc.v1.ListStationsResponse;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
public class FloodMonitorGrpcService
        extends FloodMonitorServiceGrpc.FloodMonitorServiceImplBase {

    private static final int DEFAULT_LIMIT = 100;
    private static final int MAX_LIMIT = 500;

    private final StationService stationService;
    private final MeasurementService measurementService;
    private final AlertService alertService;
    private final FloodMonitorMapper mapper;
    private final GrpcSubscriptionManager subscriptionManager;

    public FloodMonitorGrpcService(
            StationService stationService,
            MeasurementService measurementService,
            AlertService alertService,
            FloodMonitorMapper mapper,
            GrpcSubscriptionManager subscriptionManager) {

        this.stationService = stationService;
        this.measurementService = measurementService;
        this.alertService = alertService;
        this.mapper = mapper;
        this.subscriptionManager = subscriptionManager;
    }

    @Override
    public void listStations(
            ListStationsRequest request,
            StreamObserver<ListStationsResponse> observer) {
        try {
            String river = request.hasRiver() ? request.getRiver() : null;
            Boolean active = request.hasIsActive() ? request.getIsActive() : null;

            var warningLevel = request.hasWarningLevel()
                    ? mapper.toDomainWarningLevel(request.getWarningLevel())
                    : null;

            var stations = stationService.findAll(river, active, warningLevel);

            var response = ListStationsResponse.newBuilder()
                    .addAllStations(stations.stream()
                            .map(mapper::toProto)
                            .toList())
                    .build();

            observer.onNext(response);
            observer.onCompleted();
        } catch (IllegalArgumentException e) {
            fail(observer, Status.INVALID_ARGUMENT, e.getMessage());
        } catch (Exception e) {
            fail(observer, Status.INTERNAL, "Interner Serverfehler");
        }
    }

    @Override
    public void getStation(
            GetStationRequest request,
            StreamObserver<at.tgm.dezsys.gk72.floodmonitor.grpc.v1.Station> observer) {

        String id = request.getStationId().trim();

        if (id.isEmpty()) {
            fail(observer, Status.INVALID_ARGUMENT, "station_id darf nicht leer sein");
            return;
        }

        var station = stationService.findById(id);

        if (station.isEmpty()) {
            fail(observer, Status.NOT_FOUND, "Station nicht gefunden");
            return;
        }

        observer.onNext(mapper.toProto(station.get()));
        observer.onCompleted();
    }

    @Override
    public void getLatestMeasurement(
            GetLatestMeasurementRequest request,
            StreamObserver<at.tgm.dezsys.gk72.floodmonitor.grpc.v1.Measurement> observer) {

        String id = request.getStationId().trim();

        if (id.isEmpty()) {
            fail(observer, Status.INVALID_ARGUMENT, "station_id darf nicht leer sein");
            return;
        }

        if (stationService.findById(id).isEmpty()) {
            fail(observer, Status.NOT_FOUND, "Station nicht gefunden");
            return;
        }

        var measurement = measurementService.findLatestByStationId(id);

        if (measurement.isEmpty()) {
            fail(observer, Status.NOT_FOUND, "Keine Messung gefunden");
            return;
        }

        observer.onNext(mapper.toProto(measurement.get()));
        observer.onCompleted();
    }

    @Override
    public void listMeasurements(
            ListMeasurementsRequest request,
            StreamObserver<ListMeasurementsResponse> observer) {

        String id = request.hasStationId()
                ? request.getStationId().trim()
                : "";

        if (id.isEmpty()) {
            fail(observer, Status.INVALID_ARGUMENT, "station_id muss angegeben werden");
            return;
        }

        if (stationService.findById(id).isEmpty()) {
            fail(observer, Status.NOT_FOUND, "Station nicht gefunden");
            return;
        }

        int limit = request.hasLimit() ? request.getLimit() : DEFAULT_LIMIT;

        if (limit < 1 || limit > MAX_LIMIT) {
            fail(observer, Status.INVALID_ARGUMENT, "limit muss zwischen 1 und 500 liegen");
            return;
        }

        try {
            Instant from = request.hasFromTime()
                    ? toInstant(request.getFromTime())
                    : null;
            Instant to = request.hasToTime()
                    ? toInstant(request.getToTime())
                    : null;

            if (from != null && to != null && from.isAfter(to)) {
                fail(observer, Status.INVALID_ARGUMENT, "from_time liegt nach to_time");
                return;
            }

            var warningLevel = request.hasWarningLevel()
                    ? mapper.toDomainWarningLevel(request.getWarningLevel())
                    : null;

            var measurements = measurementService.findByStationId(
                    id, from, to, limit, warningLevel);

            var response = ListMeasurementsResponse.newBuilder()
                    .addAllMeasurements(measurements.stream()
                            .map(mapper::toProto)
                            .toList())
                    .build();

            observer.onNext(response);
            observer.onCompleted();
        } catch (IllegalArgumentException e) {
            fail(observer, Status.INVALID_ARGUMENT, e.getMessage());
        } catch (Exception e) {
            fail(observer, Status.INTERNAL, "Interner Serverfehler");
        }
    }

    @Override
    public void listAlerts(
            ListAlertsRequest request,
            StreamObserver<ListAlertsResponse> observer) {
        try {
            String river = request.hasRiver() ? request.getRiver() : null;
            var warningLevel = request.hasWarningLevel()
                    ? mapper.toDomainWarningLevel(request.getWarningLevel())
                    : null;

            var measurements = alertService.findCurrentAlerts(warningLevel, river);

            var alerts = measurements.stream()
                    .map(measurement -> stationService
                            .findById(measurement.getStationId())
                            .map(station -> mapper.toProtoAlert(
                                    station, measurement))
                            .orElseThrow(() ->
                                    new IllegalStateException("Station zu Messung fehlt")))
                    .toList();

            var response = ListAlertsResponse.newBuilder()
                    .addAllAlerts(alerts)
                    .build();

            observer.onNext(response);
            observer.onCompleted();
        } catch (IllegalArgumentException e) {
            fail(observer, Status.INVALID_ARGUMENT, e.getMessage());
        } catch (Exception e) {
            fail(observer, Status.INTERNAL, "Interner Serverfehler");
        }
    }

    private static Instant toInstant(
            com.google.protobuf.Timestamp timestamp) {

        if (timestamp.getNanos() < 0 || timestamp.getNanos() >= 1_000_000_000) {
            throw new IllegalArgumentException("Ungültiger Timestamp");
        }

        return Instant.ofEpochSecond(
                timestamp.getSeconds(),
                timestamp.getNanos());
    }

    private static <T> void fail(
            StreamObserver<T> observer,
            Status status,
            String description) {
        observer.onError(
                status.withDescription(description).asRuntimeException());
    }

    @Override
    public void subscribeMeasurements(
            at.tgm.dezsys.gk72.floodmonitor.grpc.v1.SubscribeMeasurementsRequest request,
            StreamObserver<at.tgm.dezsys.gk72.floodmonitor.grpc.v1.Measurement> observer) {

        String stationId = request.getStationId().trim();

        if (stationId.isEmpty()) {
            fail(observer, Status.INVALID_ARGUMENT,
                    "station_id darf nicht leer sein");
            return;
        }

        if (stationService.findById(stationId).isEmpty()) {
            fail(observer, Status.NOT_FOUND, "Station nicht gefunden");
            return;
        }

        final at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.WarningLevel warningFilter;

        try {
            warningFilter = request.hasWarningLevel()
                    ? mapper.toDomainWarningLevel(request.getWarningLevel())
                    : null;
        } catch (IllegalArgumentException e) {
            fail(observer, Status.INVALID_ARGUMENT, e.getMessage());
            return;
        }

        // Erst nach vollständiger Validierung registrieren.
        java.util.UUID subscriptionId = subscriptionManager.register(
                stationId, warningFilter, observer);

        io.grpc.Context context = io.grpc.Context.current();
        context.addListener(
                ignored -> subscriptionManager.cancel(subscriptionId),
                Runnable::run);

        // Fängt den Fall ab, dass der Client genau während der Registrierung abbricht.
        if (context.isCancelled()) {
            subscriptionManager.cancel(subscriptionId);
        }
    }
}