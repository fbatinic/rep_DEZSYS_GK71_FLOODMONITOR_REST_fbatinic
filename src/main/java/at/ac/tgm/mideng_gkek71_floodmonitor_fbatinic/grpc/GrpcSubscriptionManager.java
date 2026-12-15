package at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.grpc;

import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.event.MeasurementGeneratedEvent;
import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.Measurement;
import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.WarningLevel;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import jakarta.annotation.PreDestroy;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

@Component
public class GrpcSubscriptionManager {

    private static final int SUBSCRIBER_QUEUE_SIZE = 64;

    private final FloodMonitorMapper mapper;
    private final ConcurrentMap<UUID, Subscriber> subscribers =
            new ConcurrentHashMap<>();

    // Begrenzte Zahl an Threads und begrenzte Warteschlange.
    private final ThreadPoolExecutor deliveryPool =
            new ThreadPoolExecutor(
                    2,
                    8,
                    30,
                    TimeUnit.SECONDS,
                    new ArrayBlockingQueue<>(256),
                    new ThreadPoolExecutor.AbortPolicy());

    public GrpcSubscriptionManager(FloodMonitorMapper mapper) {
        this.mapper = mapper;
    }

    public UUID register(
            String stationId,
            WarningLevel warningFilter,
            StreamObserver<at.tgm.dezsys.gk72.floodmonitor.grpc.v1.Measurement> observer) {

        UUID id = UUID.randomUUID();

        Subscriber subscriber = new Subscriber(
                id,
                stationId,
                warningFilter,
                Instant.now(),
                observer);

        subscribers.put(id, subscriber);
        return id;
    }

    public void cancel(UUID id) {
        Subscriber subscriber = subscribers.get(id);
        if (subscriber != null) {
            subscriber.cancel();
        }
    }

    @EventListener
    public void onMeasurementGenerated(MeasurementGeneratedEvent event) {
        Measurement measurement = event.measurement();

        for (Subscriber subscriber : subscribers.values()) {
            subscriber.offerIfMatching(measurement);
        }
    }

    @PreDestroy
    public void shutDown() {
        for (Subscriber subscriber : subscribers.values()) {
            subscriber.complete();
        }
        deliveryPool.shutdown();
    }

    private final class Subscriber {
        private final UUID id;
        private final String stationId;
        private final WarningLevel warningFilter;
        private final Instant registeredAt;
        private final StreamObserver<
                at.tgm.dezsys.gk72.floodmonitor.grpc.v1.Measurement> observer;

        private final ArrayBlockingQueue<Measurement> queue =
                new ArrayBlockingQueue<>(SUBSCRIBER_QUEUE_SIZE);

        private final AtomicBoolean closed = new AtomicBoolean(false);
        private final AtomicBoolean draining = new AtomicBoolean(false);
        private final Object observerLock = new Object();

        private Subscriber(
                UUID id,
                String stationId,
                WarningLevel warningFilter,
                Instant registeredAt,
                StreamObserver<
                        at.tgm.dezsys.gk72.floodmonitor.grpc.v1.Measurement> observer) {
            this.id = id;
            this.stationId = stationId;
            this.warningFilter = warningFilter;
            this.registeredAt = registeredAt;
            this.observer = observer;
        }

        private void offerIfMatching(Measurement measurement) {
            if (closed.get()) {
                return;
            }

            if (!stationId.equals(measurement.getStationId())) {
                return;
            }

            if (warningFilter != null
                    && warningFilter != measurement.getWarningLevel()) {
                return;
            }

            // Verhindert Replay von Messungen, die vor der Registrierung entstanden.
            if (!measurement.getTimestamp().isAfter(registeredAt)) {
                return;
            }

            if (!queue.offer(measurement)) {
                fail(Status.RESOURCE_EXHAUSTED,
                        "Subscriber verarbeitet Messungen zu langsam");
                return;
            }

            scheduleDrain();
        }

        private void scheduleDrain() {
            if (closed.get() || !draining.compareAndSet(false, true)) {
                return;
            }

            try {
                deliveryPool.execute(this::drain);
            } catch (RejectedExecutionException e) {
                draining.set(false);
                fail(Status.RESOURCE_EXHAUSTED,
                        "Zu viele aktive Stream-Aufgaben");
            }
        }

        private void drain() {
            try {
                Measurement measurement;

                while (!closed.get()
                        && (measurement = queue.poll()) != null) {
                    synchronized (observerLock) {
                        if (closed.get()) {
                            break;
                        }

                        observer.onNext(mapper.toProto(measurement));
                    }
                }
            } catch (RuntimeException e) {
                fail(Status.INTERNAL, "Fehler beim Senden einer Messung");
            } finally {
                draining.set(false);

                if (!closed.get() && !queue.isEmpty()) {
                    scheduleDrain();
                }
            }
        }

        private void fail(Status status, String description) {
            synchronized (observerLock) {
                if (!closed.compareAndSet(false, true)) {
                    return;
                }

                queue.clear();
                subscribers.remove(id, this);
                observer.onError(
                        status.withDescription(description)
                                .asRuntimeException());
            }
        }

        private void cancel() {
            synchronized (observerLock) {
                if (!closed.compareAndSet(false, true)) {
                    return;
                }

                queue.clear();
                subscribers.remove(id, this);
                // Der Client hat abgebrochen; hier kein onCompleted/onError senden.
            }
        }

        private void complete() {
            synchronized (observerLock) {
                if (!closed.compareAndSet(false, true)) {
                    return;
                }

                queue.clear();
                subscribers.remove(id, this);
                observer.onCompleted();
            }
        }
    }

    int activeSubscriptionCount() {
        return subscribers.size();
    }
}