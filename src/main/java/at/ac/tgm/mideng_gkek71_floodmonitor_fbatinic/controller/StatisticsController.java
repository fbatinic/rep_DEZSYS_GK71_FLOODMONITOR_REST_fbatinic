package at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.controller;

import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.ApiError;
import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.StationStatistics;
import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.service.StatisticsService;
import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.service.StationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@Tag(name = "Statistik", description = "Kennzahlen pro Messstation")
@RequestMapping("/api/v1/stations")
public class StatisticsController {

    private final StatisticsService statisticsService;
    private final StationService stationService;

    public StatisticsController(
            StatisticsService statisticsService,
            StationService stationService) {
        this.statisticsService = statisticsService;
        this.stationService = stationService;
    }

    @Operation(summary = "Statistik für eine Station abrufen",
            description = "Liefert Minimum, Maximum und Durchschnitt des Wasserstands, "
                    + "Durchflussdurchschnitt, Niederschlagssumme und Warnungsanzahlen.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Statistik wurde berechnet.",
                    content = {
                            @Content(mediaType = "application/json",
                                    schema = @Schema(implementation = StationStatistics.class)),
                            @Content(mediaType = "application/xml",
                                    schema = @Schema(implementation = StationStatistics.class))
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
    @GetMapping(value = "/{stationId}/statistics", produces = {
            MediaType.APPLICATION_JSON_VALUE,
            MediaType.APPLICATION_XML_VALUE
    })
    public StationStatistics getStatistics(
            @Parameter(description = "ID der Station, zum Beispiel ST-001")
            @PathVariable String stationId) {

        if (stationService.findById(stationId).isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Station " + stationId + " wurde nicht gefunden"
            );
        }

        return statisticsService.calculateForStation(stationId);
    }
}