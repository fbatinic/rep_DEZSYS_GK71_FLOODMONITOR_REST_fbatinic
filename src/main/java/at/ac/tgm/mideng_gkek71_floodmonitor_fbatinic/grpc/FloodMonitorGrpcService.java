package at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.grpc;

import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.service.StationService;
import at.tgm.dezsys.gk72.floodmonitor.grpc.v1.FloodMonitorServiceGrpc;
import at.tgm.dezsys.gk72.floodmonitor.grpc.v1.ListStationsRequest;
import at.tgm.dezsys.gk72.floodmonitor.grpc.v1.ListStationsResponse;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import org.springframework.stereotype.Service;

@Service
public class FloodMonitorGrpcService
        extends FloodMonitorServiceGrpc.FloodMonitorServiceImplBase {

    private final StationService stationService;
    private final FloodMonitorMapper mapper;

    public FloodMonitorGrpcService(
            StationService stationService,
            FloodMonitorMapper mapper) {
        this.stationService = stationService;
        this.mapper = mapper;
    }

    @Override
    public void listStations(
            ListStationsRequest request,
            StreamObserver<ListStationsResponse> responseObserver) {
        try {
            // null bedeutet: Filter wurde nicht angegeben.
            // Bei optional bool bleibt false von "nicht angegeben" unterscheidbar.
            String river = request.hasRiver()
                    ? request.getRiver()
                    : null;

            Boolean active = request.hasIsActive()
                    ? request.getIsActive()
                    : null;

            at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.WarningLevel warningLevel =
                    request.hasWarningLevel()
                            ? mapper.toDomainWarningLevel(request.getWarningLevel())
                            : null;

            var stations = stationService.findAll(river, active, warningLevel);

            var response = ListStationsResponse.newBuilder()
                    .addAllStations(stations.stream()
                            .map(mapper::toProto)
                            .toList())
                    .build();

            responseObserver.onNext(response);
            responseObserver.onCompleted();

        } catch (IllegalArgumentException e) {
            responseObserver.onError(
                    Status.INVALID_ARGUMENT
                            .withDescription(e.getMessage())
                            .asRuntimeException());
        } catch (Exception e) {
            responseObserver.onError(
                    Status.INTERNAL
                            .withDescription("Interner Serverfehler")
                            .asRuntimeException());
        }
    }
}