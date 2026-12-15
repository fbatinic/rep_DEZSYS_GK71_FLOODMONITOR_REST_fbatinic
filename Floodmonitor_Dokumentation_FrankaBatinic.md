# Floodmonitor + gRPC Dokumentation

Franka Batinic

### Schritt 1

- `gradlew.bat` und `build.gradle` enthalten Gradle-Wrapper und Build-Konfiguration des vorhandenen Spring-Boot-Projekts.
- `src/main/resources/application.properties` konfiguriert Serverport und Simulation.
- Das vorhandene Repository wurde weiterverwendet. Ein neues Spring-Boot-Projekt war nicht nötig.

Zum Starten der REST-Anwendung:

```powershell
.\gradlew.bat bootRun
```

REST-Schnittstelle im Browser:

```
http://localhost:8081/api/v1/stations
```

Schwierigkeit: PowerShell benötigt `.\gradlew.bat` statt `gradlew.bat`, um den Wrapper im aktuellen Ordner zu starten.

### Schritt 2

Dateien:

- `model/Station.java`: Stations-ID, Name, Fluss, Standort, Wasserstandsgrenzen und Aktivstatus
- `model/Location.java`: geografische Koordinaten einer Station
- `model/Measurement.java`: Messwerte und Zeitpunkt
- `model/WarningLevel.java` und `model/StationStatus.java`: erlaubte Warn- und Stationszustände
- `repository/StationRepository.java`: stellt Beispielstationen bereit

Zwischentest:

```
http://localhost:8081/api/v1/stations
```

```
curl.exe -H "Accept: application/json" http://localhost:8081/api/v1/stations
```

Schwierigkeit: Der Browser zeigt Antworten teilweise als XML ohne Formatierung. Mit `curl.exe` und dem Header `Accept: application/json` lässt sich gezielt JSON abrufen.

### Schritt 3

Dateien:

- `service/MeasurementService.java`: erzeugt zusammenhängende Messwerte ausgehend vom vorherigen Wasserstand und berechnet die Warnstufe
- `service/MeasurementScheduler.java`: ruft die Simulation regelmäßig auf
- `repository/MeasurementRepository.java`: speichert die Messhistorie im Arbeitsspeicher
- `Application.java`: aktiviert Spring Scheduling
- `src/main/resources/application.properties`: konfiguriert Simulationsintervall und Aktivierung

Messwerte prüfen:

```
http://localhost:8081/api/v1/stations/ST-001/measurements/latest
http://localhost:8081/api/v1/stations/ST-001/measurements?limit=10
```

### Schritt 4

Dateien:

- `controller/StationController.java`: Stationsliste mit Filtern und Abruf einer einzelnen Station
- `service/StationService.java`: filtert Stationen nach Fluss, Aktivstatus und aktueller Warnstufe
- `controller/MeasurementController.java`: aktueller und historischer Messwert mit Zeitraum-, Warnstufen- und Limitfiltern
- `controller/AlertController.java` und `service/AlertService.java`: liefern aktuelle WARNING- und CRITICAL-Messwerte, optional nach Warnstufe und Fluss gefiltert
- `controller/StatisticsController.java`, `service/StatisticsService.java` und `model/StationStatistics.java`: berechnen Kennzahlen pro Station

Beispielaufrufe:

```
http://localhost:8081/api/v1/stations?river=Donau
http://localhost:8081/api/v1/stations?isActive=true
http://localhost:8081/api/v1/stations?warningLevel=CRITICAL
http://localhost:8081/api/v1/alerts
http://localhost:8081/api/v1/stations/ST-001/statistics
```

Gelöste Schwierigkeit: Bei der Statistik wurden Wasserstände gerundet. Um das zu vermeiden, wurde die Berechnung auf `DoubleSummaryStatistics` und `mapToDouble` umgestellt.

### Schritt 5

Dateien:

- `build.gradle`: Jackson XML für XML-Antworten
- `src/main/resources/static/index.html`: Seitenstruktur mit Stationenwahl, Formatwahl, Filtern, aktueller Messung und Tabelle
- `src/main/resources/static/app.js`: jQuery-Anfragen, JSON/XML-Umschaltung, XML-Auswertung mit `DOMParser` und Aktualisierung alle zehn Sekunden
- `src/main/resources/static/style.css`: Layout und Farben für Warnstufen

Webclient:

```
http://localhost:8081/
```

### Schritt 6

Dateien:

- `model/ApiError.java`: einheitliches Fehlerformat mit Zeit, Status, Nachricht und Pfad
- `exception/ApiExceptionHandler.java`: wandelt Fehler zentral in strukturierte Antworten um, ohne Stacktraces auszugeben
- `src/test/resources/application.properties`: deaktiviert die Simulation während der Tests
- `src/test/java/.../FloodMonitorApiTests.java`: prüft Endpunkte, Formate, Filter und Fehlerfälle
- `src/test/java/.../service/WarningLevelTests.java`: prüft Warnstufen an festen Grenzwerten
- `build.gradle` und `config/OpenApiConfig.java`: Springdoc-Abhängigkeit und API-Metadaten

Zwischenüberprüfung:

```
.\gradlew.bat test
curl.exe -i -H "Accept: application/json" http://localhost:8081/api/v1/stations/ST-999
```

Swagger-Oberfläche:

```
http://localhost:8081/swagger-ui/index.html
```

### Schritt 7

gRPC und Protocol Buffers wurden in das bestehende Gradle-Projekt integriert.

Dateien:

- `build.gradle`: Protobuf-Gradle-Plugin sowie gRPC- und Protobuf-Abhängigkeiten
- `src/main/proto/flood_monitor.proto`: Nachrichten, Enums und RPC-Vertrag des Flood Monitors

Der Vertrag enthält Unary-Aufrufe für Stations- und Messdaten sowie `ListAlerts`. `SubscribeMeasurements` liefert Messungen als Server-Stream. Optionale Felder ermöglichen es, zwischen einem ausgelassenen Filter und einem ausdrücklich gesetzten Wert wie `false` zu unterscheiden.

Die Java-Klassen aus der `.proto`-Datei werden beim Gradle-Build generiert. Generierte Dateien werden nicht manuell bearbeitet.

Protobuf-Code generieren und Projekt bauen:

```
.\gradlew.bat clean build
```

### Schritt 8

Dateien:

- `grpc/FloodMonitorGrpcService.java`: implementiert `ListStations`, `GetStation`, `GetLatestMeasurement`, `ListMeasurements` und `ListAlerts`
- `grpc/FloodMonitorMapper.java`: überträgt Domain-Objekte in Protobuf-Nachrichten und zurück
- `grpc/GrpcServerConfiguration.java`: startet den gRPC-Server
- `src/main/proto/flood_monitor.proto`: legt die Nachrichten und RPC-Signaturen fest

Die gRPC-Implementierung verwendet die vorhandenen Services und Repositories. Dadurch bleiben Simulation und Fachlogik gemeinsam nutzbar.

Die Unary-Aufrufe prüfen Eingaben und verwenden passende gRPC-Statuscodes. Bei `ListMeasurements` gilt standardmäßig ein Limit von 100; zulässig sind Werte von 1 bis 500. Ungültige Werte wie `limit = 0` werden mit `INVALID_ARGUMENT` abgelehnt.

Der gRPC-Server läuft auf Port `9090`. Der Port lässt sich in PowerShell prüfen:

```
Test-NetConnection localhost -Port 9090
```

### Schritt 9

Dateien:

- `event/MeasurementGeneratedEvent.java`: Ereignis für eine neu erzeugte Messung
- `service/MeasurementService.java`: speichert die Messung und veröffentlicht anschließend das Ereignis
- `grpc/GrpcSubscriptionManager.java`: verwaltet aktive Subscriber und verteilt neue Messungen
- `grpc/FloodMonitorGrpcService.java`: registriert Subscriber für `SubscribeMeasurements`

Ein Subscriber erhält nur Messungen, die nach seiner Registrierung entstehen. Er startet keine eigene Simulation. Die Verteilung berücksichtigt Stations-ID und optionalen Warnstufenfilter. Bei einem Client-Abbruch wird der Subscriber aus der Verwaltung entfernt.

Jeder Subscriber hat einen begrenzten Puffer. Ist der Puffer voll, wird der Stream mit `RESOURCE_EXHAUSTED` beendet.

### Schritt 10

Der Python-Client liegt in `client/python/client.py`. Die generierten Python-Dateien liegen ebenfalls unter `client/python`.

Python-Umgebung einrichten und benötigte Pakete installieren:

```
py -m venv .venv
.\.venv\Scripts\python.exe -m pip install grpcio grpcio-tools protobuf
```

Python-Code aus der `.proto`-Datei generieren:

```
python -m grpc_tools.protoc -I src/main/proto --python_out=client/python --grpc_python_out=client/python src/main/proto/flood_monitor.proto
```

Zum Ausführen müssen Spring-Boot-Anwendung und Client in getrennten Terminals laufen. Die Anwendung wird im Projektstamm gestartet:

```
.\gradlew.bat bootRun
```

Stationsliste mit dem Python-Client abrufen:

```
.\.venv\Scripts\python.exe .\client\python\client.py list-stations
```

Schwierigkeit: `client.py` liegt nicht im Projektstamm. Der vollständige Pfad `.\client\python\client.py` muss beim Aufruf angegeben werden.

### Schritt 11

Tests und Aktualität von Messungen:

- `grpc/FloodMonitorUnaryIntegrationTest.java`: prüft Unary-Aufrufe, Filter, Grenzwerte und Fehlerstatus
- `grpc/FloodMonitorStreamingIntegrationTest.java`: prüft Streaming, Filter, Abbruch und den vollen Subscriber-Puffer
- `grpc/FloodMonitorMapperTest.java`: prüft die Zuordnung zwischen Domain- und Protobuf-Daten
- `service/WarningLevelTests.java`: prüft Warnstufen und die Veraltungsregel mit einer kontrollierbaren Uhr
- `FloodMonitorApiTests.java`: prüft weiterhin die REST-Endpunkte

Eine Messung gilt als veraltet, sobald sie mindestens drei Simulationsintervalle alt ist. Bei einem Standardintervall von 10 Sekunden sind das 30 Sekunden. Die effektive Warnstufe veralteter Messungen ist `UNKNOWN`. Veraltete Messungen erscheinen nicht bei den aktuellen Alerts, bleiben aber in der Messhistorie gespeichert.

Alle Tests ausführen:

```
.\gradlew.bat test
```
