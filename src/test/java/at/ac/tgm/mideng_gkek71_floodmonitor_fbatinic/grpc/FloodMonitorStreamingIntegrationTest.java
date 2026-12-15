package at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.grpc;

import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.event.MeasurementGeneratedEvent;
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
import at.tgm.dezsys.gk72.floodmonitor.grpc.v1.SubscribeMeasurementsRequest;
import io.grpc.stub.ClientCallStreamObserver;
import io.grpc.stub.ClientResponseObserver;
import io.grpc.ManagedChannel;
import io.grpc.Server;
import io.grpc.inprocess.InProcessChannelBuilder;
import io.grpc.inprocess.InProcessServerBuilder;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import io.grpc.Status;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FloodMonitorStreamingIntegrationTest {

    private StationRepository stationRepository;
    private MeasurementRepository measurementRepository;

    private GrpcSubscriptionManager subscriptionManager;
    private Server server;
    private ManagedChannel channel;

    private FloodMonitorServiceGrpc.FloodMonitorServiceStub stub;

    @BeforeEach
    void setUp() throws Exception {
        stationRepository = mock(StationRepository.class);
        measurementRepository = mock(MeasurementRepository.class);

        Station station1 = new Station(
                "ST-001", "Wien", "Donau",
                new Location(48.2082, 16.3738),
                200, 300, 400, true);

        Station station2 = new Station(
                "ST-002", "Innsbruck", "Inn",
                new Location(47.2692, 11.4041),
                150, 250, 350, true);

        when(stationRepository.findAll())
                .thenReturn(List.of(station1, station2));

        when(stationRepository.findById(anyString()))
                .thenAnswer(invocation -> {
                    String id = invocation.getArgument(0);
                    if (id.equals("ST-001")) {
                        return Optional.of(station1);
                    }
                    if (id.equals("ST-002")) {
                        return Optional.of(station2);
                    }
                    return Optional.empty();
                });

        when(measurementRepository.findByStationId(anyString()))
                .thenReturn(List.of());

        when(measurementRepository.findLatestByStationId(anyString()))
                .thenReturn(Optional.empty());

        FloodMonitorMapper mapper = new FloodMonitorMapper();
        subscriptionManager = new GrpcSubscriptionManager(mapper);

        FloodMonitorGrpcService grpcService = new FloodMonitorGrpcService(
                new StationService(stationRepository, measurementRepository),
                new MeasurementService(
                        stationRepository,
                        measurementRepository,
                        event -> {}),
                new AlertService(stationRepository, measurementRepository),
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

        stub = FloodMonitorServiceGrpc.newStub(channel);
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

        if (subscriptionManager != null) {
            subscriptionManager.shutDown();
        }
    }

    @Test
    void deliversMultipleMatchingMeasurementsAndFiltersOthers() throws Exception {
        CountDownLatch receivedTwo = new CountDownLatch(2);
        List<at.tgm.dezsys.gk72.floodmonitor.grpc.v1.Measurement> received =
                new CopyOnWriteArrayList<>();

        AtomicReference<ClientCallStreamObserver<SubscribeMeasurementsRequest>> call =
                new AtomicReference<>();

        SubscribeMeasurementsRequest request =
                SubscribeMeasurementsRequest.newBuilder()
                        .setStationId("ST-001")
                        .setWarningLevel(
                                at.tgm.dezsys.gk72.floodmonitor.grpc.v1.WarningLevel
                                        .WARNING_LEVEL_WARNING)
                        .build();

        stub.subscribeMeasurements(
                request,
                new ClientResponseObserver<
                        SubscribeMeasurementsRequest,
                        at.tgm.dezsys.gk72.floodmonitor.grpc.v1.Measurement>() {

                    @Override
                    public void beforeStart(
                            ClientCallStreamObserver<SubscribeMeasurementsRequest> stream) {
                        call.set(stream);
                    }

                    @Override
                    public void onNext(
                            at.tgm.dezsys.gk72.floodmonitor.grpc.v1.Measurement value) {
                        received.add(value);
                        receivedTwo.countDown();
                    }

                    @Override
                    public void onError(Throwable error) {
                        // Der Test bricht den Stream erst nach den erwarteten Nachrichten ab.
                    }

                    @Override
                    public void onCompleted() {
                    }
                });

        awaitSubscriptionCount(1);

        Instant future = Instant.now().plusSeconds(2);

        subscriptionManager.onMeasurementGenerated(
                new MeasurementGeneratedEvent(
                        measurement("ST-002", future, WarningLevel.WARNING)));

        subscriptionManager.onMeasurementGenerated(
                new MeasurementGeneratedEvent(
                        measurement("ST-001", future, WarningLevel.NORMAL)));

        subscriptionManager.onMeasurementGenerated(
                new MeasurementGeneratedEvent(
                        measurement("ST-001", future.plusMillis(1), WarningLevel.WARNING)));

        subscriptionManager.onMeasurementGenerated(
                new MeasurementGeneratedEvent(
                        measurement("ST-001", future.plusMillis(2), WarningLevel.WARNING)));

        assertTrue(receivedTwo.await(3, TimeUnit.SECONDS));
        assertEquals(2, received.size());
        assertEquals("ST-001", received.get(0).getStationId());
        assertEquals("ST-001", received.get(1).getStationId());

        call.get().cancel("Test beendet", null);
        awaitSubscriptionCount(0);
    }

    @Test
    void clientCancellationRemovesSubscription() throws Exception {
        AtomicReference<ClientCallStreamObserver<SubscribeMeasurementsRequest>> call =
                new AtomicReference<>();

        stub.subscribeMeasurements(
                SubscribeMeasurementsRequest.newBuilder()
                        .setStationId("ST-001")
                        .build(),
                new ClientResponseObserver<
                        SubscribeMeasurementsRequest,
                        at.tgm.dezsys.gk72.floodmonitor.grpc.v1.Measurement>() {

                    @Override
                    public void beforeStart(
                            ClientCallStreamObserver<SubscribeMeasurementsRequest> stream) {
                        call.set(stream);
                    }

                    @Override
                    public void onNext(
                            at.tgm.dezsys.gk72.floodmonitor.grpc.v1.Measurement value) {
                    }

                    @Override
                    public void onError(Throwable error) {
                    }

                    @Override
                    public void onCompleted() {
                    }
                });

        awaitSubscriptionCount(1);

        call.get().cancel("Testabbruch", null);

        awaitSubscriptionCount(0);
        assertEquals(0, subscriptionManager.activeSubscriptionCount());
    }

    private void awaitSubscriptionCount(int expected) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(3);

        while (subscriptionManager.activeSubscriptionCount() != expected
                && System.nanoTime() < deadline) {
            Thread.sleep(10);
        }

        assertEquals(expected, subscriptionManager.activeSubscriptionCount());
    }

    private static Measurement measurement(
            String stationId,
            Instant timestamp,
            WarningLevel warningLevel) {
        return new Measurement(
                stationId,
                timestamp,
                320,
                640,
                5,
                15,
                90,
                StationStatus.ONLINE,
                warningLevel);
    }
    @Test
    void slowSubscriberGetsResourceExhaustedWhenQueueFills() throws Exception {
        CountDownLatch deliveryStarted = new CountDownLatch(1);
        CountDownLatch releaseDelivery = new CountDownLatch(1);
        CountDownLatch errorReceived = new CountDownLatch(1);
        AtomicReference<Throwable> streamError = new AtomicReference<>();

        StreamObserver<at.tgm.dezsys.gk72.floodmonitor.grpc.v1.Measurement> slowObserver =
                new StreamObserver<>() {
                    @Override
                    public void onNext(
                            at.tgm.dezsys.gk72.floodmonitor.grpc.v1.Measurement value) {
                        deliveryStarted.countDown();
                        try {
                            releaseDelivery.await();
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                        }
                    }

                    @Override
                    public void onError(Throwable error) {
                        streamError.set(error);
                        errorReceived.countDown();
                    }

                    @Override
                    public void onCompleted() {
                    }
                };

        subscriptionManager.register("ST-001", null, slowObserver);

        Instant timestamp = Instant.now().plusSeconds(2);

        try {
            subscriptionManager.onMeasurementGenerated(
                    new MeasurementGeneratedEvent(
                            measurement("ST-001", timestamp, WarningLevel.NORMAL)));

            assertTrue(deliveryStarted.await(3, TimeUnit.SECONDS));

            // Der erste Messwert wird gerade zugestellt; diese 64 füllen den Puffer.
            for (int i = 0; i < 64; i++) {
                subscriptionManager.onMeasurementGenerated(
                        new MeasurementGeneratedEvent(
                                measurement(
                                        "ST-001",
                                        timestamp.plusMillis(i + 1),
                                        WarningLevel.NORMAL)));
            }

            // Der nächste Messwert überläuft den Puffer.
            Thread overflowPublisher = new Thread(() ->
                    subscriptionManager.onMeasurementGenerated(
                            new MeasurementGeneratedEvent(
                                    measurement(
                                            "ST-001",
                                            timestamp.plusMillis(65),
                                            WarningLevel.NORMAL))));

            overflowPublisher.start();
            awaitBlocked(overflowPublisher);
            releaseDelivery.countDown();

            overflowPublisher.join(3000);

            assertTrue(errorReceived.await(3, TimeUnit.SECONDS));
            assertEquals(
                    Status.Code.RESOURCE_EXHAUSTED,
                    Status.fromThrowable(streamError.get()).getCode());

            awaitSubscriptionCount(0);
        } finally {
            releaseDelivery.countDown();
        }
    }

    private static void awaitBlocked(Thread thread) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(3);

        while (thread.getState() != Thread.State.BLOCKED
                && System.nanoTime() < deadline) {
            Thread.sleep(5);
        }

        assertEquals(Thread.State.BLOCKED, thread.getState());
    }
}