package at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.controller;

import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.ApiError;
import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.Measurement;
import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.WarningLevel;
import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.service.MeasurementService;
import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.service.StationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;

@RestController
@Tag(name = "Messungen", description = "Aktuelle und historische Messwerte")
@RequestMapping("/api/v1/stations/{stationId}/measurements")
public class MeasurementController {

    private final MeasurementService measurementService;
    private final StationService stationService;

    public MeasurementController(
            MeasurementService measurementService,
            StationService stationService) {
        this.measurementService = measurementService;
        this.stationService = stationService;
    }

    @Operation(summary = "Aktuellsten Messwert einer Station abrufen")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Messwert wurde geliefert.",
                    content = {
                            @Content(mediaType = "application/json",
                                    schema = @Schema(implementation = Measurement.class)),
                            @Content(mediaType = "application/xml",
                                    schema = @Schema(implementation = Measurement.class))
                    }),
            @ApiResponse(responseCode = "404", description = "Station oder Messwert nicht gefunden.",
                    content = {
                            @Content(mediaType = "application/json",
                                    schema = @Schema(implementation = ApiError.class)),
                            @Content(mediaType = "application/xml",
                                    schema = @Schema(implementation = ApiError.class))
                    }),
            @ApiResponse(responseCode = "406", description = "Antwortformat nicht unterstützt."),
            @ApiResponse(responseCode = "500", description = "Interner Serverfehler.")
    })
    @GetMapping(value = "/latest", produces = {
            MediaType.APPLICATION_JSON_VALUE,
            MediaType.APPLICATION_XML_VALUE
    })
    public Measurement latest(
            @Parameter(description = "ID der Station, zum Beispiel ST-001")
            @PathVariable String stationId) {
        requireStation(stationId);
        return measurementService.findLatestByStationId(stationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Noch keine Messung vorhanden"));
    }

    @Operation(summary = "Historische Messwerte abrufen",
            description = "Zeitraumgrenzen sind ISO-8601-Zeitpunkte. limit muss 1 bis 500 sein.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Messwerte wurden geliefert.",
                    content = {
                            @Content(mediaType = "application/json",
                                    array = @ArraySchema(schema = @Schema(implementation = Measurement.class))),
                            @Content(mediaType = "application/xml",
                                    array = @ArraySchema(schema = @Schema(implementation = Measurement.class)))
                    }),
            @ApiResponse(responseCode = "400", description = "Ungültiger Zeitraum oder Filter.",
                    content = {
                            @Content(mediaType = "application/json",
                                    schema = @Schema(implementation = ApiError.class)),
                            @Content(mediaType = "application/xml",
                                    schema = @Schema(implementation = ApiError.class))
                    }),
            @ApiResponse(responseCode = "404", description = "Station nicht gefunden.",
                    content = {
                            @Content(mediaType = "application/json",
                                    schema = @Schema(implementation = ApiError.class)),
                            @Content(mediaType = "application/xml",
                                    schema = @Schema(implementation = ApiError.class))
                    }),
            @ApiResponse(responseCode = "406", description = "Antwortformat nicht unterstützt."),
            @ApiResponse(responseCode = "500", description = "Interner Serverfehler.")
    })
    @GetMapping(produces = {
            MediaType.APPLICATION_JSON_VALUE,
            MediaType.APPLICATION_XML_VALUE
    })
    public List<Measurement> history(
            @Parameter(description = "Stations-ID")
            @PathVariable String stationId,

            @Parameter(description = "Startzeitpunkt, ISO-8601")
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,

            @Parameter(description = "Endzeitpunkt, ISO-8601")
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,

            @Parameter(description = "Maximale Anzahl; erlaubt sind 1 bis 500")
            @RequestParam(defaultValue = "100") int limit,

            @Parameter(description = "NORMAL, WARNING, CRITICAL oder UNKNOWN")
            @RequestParam(required = false) WarningLevel warningLevel) {

        requireStation(stationId);

        if (from != null && to != null && from.isAfter(to)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "'from' muss vor oder gleich 'to' liegen");
        }
        if (limit < 1 || limit > 500) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "limit muss zwischen 1 und 500 liegen");
        }

        return measurementService.findByStationId(
                stationId, from, to, limit, warningLevel);
    }

    private void requireStation(String stationId) {
        if (stationService.findById(stationId).isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Station " + stationId + " wurde nicht gefunden");
        }
    }
}