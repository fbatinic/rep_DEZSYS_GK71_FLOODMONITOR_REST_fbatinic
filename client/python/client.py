import argparse
import asyncio
from datetime import datetime, timezone

import grpc
from google.protobuf.timestamp_pb2 import Timestamp

import flood_monitor_pb2 as pb
import flood_monitor_pb2_grpc as pb_grpc


def warning_value(name):
    if name is None:
        return None
    return getattr(pb, f"WARNING_LEVEL_{name}")


def print_station(station):
    print(
        f"{station.id}: {station.name} | Fluss: {station.river} "
        f"| aktiv: {station.is_active}"
    )
    if station.HasField("location"):
        print(
            f"  Standort: {station.location.latitude}, "
            f"{station.location.longitude}"
        )
    print(
        f"  Normal: {station.normal_water_level_cm} cm | "
        f"Warnung: {station.warning_water_level_cm} cm | "
        f"Kritisch: {station.critical_water_level_cm} cm"
    )


def print_measurement(measurement):
    timestamp = measurement.timestamp.ToDatetime(
        tzinfo=timezone.utc
    ).isoformat()

    print(
        f"{measurement.station_id} | {timestamp} | "
        f"Pegel {measurement.water_level_cm:.1f} cm | "
        f"Abfluss {measurement.flow_rate_m3_s:.1f} m³/s | "
        f"Regen {measurement.rainfall_mm_per_hour:.1f} mm/h | "
        f"Batterie {measurement.battery_level_percent:.0f}% | "
        f"Status {pb.StationStatus.Name(measurement.status)} | "
        f"Warnstufe {pb.WarningLevel.Name(measurement.warning_level)}"
    )


def to_timestamp(value):
    # Erwartet z. B. 2026-12-15T13:45:00+01:00
    dt = datetime.fromisoformat(value.replace("Z", "+00:00"))
    if dt.tzinfo is None:
        dt = dt.replace(tzinfo=timezone.utc)

    timestamp = Timestamp()
    timestamp.FromDatetime(dt)
    return timestamp


def run_unary(args):
    with grpc.insecure_channel(args.target) as channel:
        stub = pb_grpc.FloodMonitorServiceStub(channel)

        try:
            if args.command == "list-stations":
                request = pb.ListStationsRequest()
                if args.river:
                    request.river = args.river
                if args.active != "any":
                    request.is_active = args.active == "true"
                if args.warning:
                    request.warning_level = warning_value(args.warning)

                response = stub.ListStations(
                    request, timeout=args.call_timeout
                )
                for station in response.stations:
                    print_station(station)

            elif args.command == "station":
                response = stub.GetStation(
                    pb.GetStationRequest(station_id=args.station_id),
                    timeout=args.call_timeout,
                )
                print_station(response)

            elif args.command == "latest":
                response = stub.GetLatestMeasurement(
                    pb.GetLatestMeasurementRequest(
                        station_id=args.station_id
                    ),
                    timeout=args.call_timeout,
                )
                print_measurement(response)

            elif args.command == "history":
                request = pb.ListMeasurementsRequest(
                    station_id=args.station_id,
                    limit=args.limit,
                )
                if args.from_time:
                    request.from_time.CopyFrom(to_timestamp(args.from_time))
                if args.to_time:
                    request.to_time.CopyFrom(to_timestamp(args.to_time))
                if args.warning:
                    request.warning_level = warning_value(args.warning)

                response = stub.ListMeasurements(
                    request, timeout=args.call_timeout
                )
                for measurement in response.measurements:
                    print_measurement(measurement)

            elif args.command == "alerts":
                request = pb.ListAlertsRequest()
                if args.river:
                    request.river = args.river
                if args.warning:
                    request.warning_level = warning_value(args.warning)

                response = stub.ListAlerts(
                    request, timeout=args.call_timeout
                )
                for alert in response.alerts:
                    print_station(alert.station)
                    print_measurement(alert.latest_measurement)

        except grpc.RpcError as error:
            print(f"gRPC-Fehler {error.code().name}: {error.details()}")


async def run_subscription(args):
    async with grpc.aio.insecure_channel(args.target) as channel:
        stub = pb_grpc.FloodMonitorServiceStub(channel)

        request = pb.SubscribeMeasurementsRequest(
            station_id=args.station_id
        )
        if args.warning:
            request.warning_level = warning_value(args.warning)

        call = stub.SubscribeMeasurements(
            request,
            timeout=args.stream_timeout,
        )

        print("Live-Stream läuft. Mit Ctrl+C abbrechen.")
        try:
            async for measurement in call:
                print_measurement(measurement)
        except grpc.aio.AioRpcError as error:
            print(f"gRPC-Fehler {error.code().name}: {error.details()}")
        finally:
            call.cancel()


def build_parser():
    parser = argparse.ArgumentParser(description="Flood Monitor gRPC-Client")
    parser.add_argument("--target", default="localhost:9090")
    parser.add_argument("--call-timeout", type=float, default=5.0)

    commands = parser.add_subparsers(dest="command", required=True)

    stations = commands.add_parser("list-stations")
    stations.add_argument("--river")
    stations.add_argument("--active", choices=["any", "true", "false"], default="any")
    stations.add_argument(
        "--warning",
        choices=["NORMAL", "WARNING", "CRITICAL", "UNKNOWN"],
    )

    station = commands.add_parser("station")
    station.add_argument("station_id")

    latest = commands.add_parser("latest")
    latest.add_argument("station_id")

    history = commands.add_parser("history")
    history.add_argument("station_id")
    history.add_argument("--from", dest="from_time")
    history.add_argument("--to", dest="to_time")
    history.add_argument("--limit", type=int, default=100)
    history.add_argument(
        "--warning",
        choices=["NORMAL", "WARNING", "CRITICAL", "UNKNOWN"],
    )

    alerts = commands.add_parser("alerts")
    alerts.add_argument("--river")
    alerts.add_argument(
        "--warning",
        choices=["WARNING", "CRITICAL"],
    )

    subscribe = commands.add_parser("subscribe")
    subscribe.add_argument("station_id")
    subscribe.add_argument(
        "--warning",
        choices=["NORMAL", "WARNING", "CRITICAL", "UNKNOWN"],
    )
    subscribe.add_argument(
        "--stream-timeout",
        type=float,
        default=None,
        help="Optionale Stream-Frist in Sekunden; ohne Wert läuft der Stream bis Ctrl+C",
    )

    return parser


def main():
    args = build_parser().parse_args()

    if args.command == "subscribe":
        try:
            asyncio.run(run_subscription(args))
        except KeyboardInterrupt:
            print("\nStream abgebrochen.")
    else:
        run_unary(args)


if __name__ == "__main__":
    main()