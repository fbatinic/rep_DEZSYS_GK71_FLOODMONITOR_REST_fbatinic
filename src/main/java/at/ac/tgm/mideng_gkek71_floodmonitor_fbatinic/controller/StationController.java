package at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.controller;

import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.ApiError;
import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.Station;
import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.WarningLevel;
import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.service.StationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@Tag(name = "Stationen", description = "Messstationen und Stationsfilter")
@RequestMapping("/api/v1/stations")
public class StationController {

    private final StationService service;

    public StationController(StationService service) {
        this.service = service;
    }

    @Operation(summary = "Alle Stationen abrufen",
            description = "Optional nach Fluss, Aktivstatus und aktueller Warnstufe filtern.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Stationen wurden geliefert.",
                    content = {
                            @Content(mediaType = "application/json",
                                    array = @ArraySchema(schema = @Schema(implementation = Station.class))),
                            @Content(mediaType = "application/xml",
                                    array = @ArraySchema(schema = @Schema(implementation = Station.class)))
                    }),
            @ApiResponse(responseCode = "400", description = "Ungültiger Filterwert.",
                    content = {
                            @Content(mediaType = "application/json",
                                    schema = @Schema(implementation = ApiError.class)),
                            @Content(mediaType = "application/xml",
                                    schema = @Schema(implementation = ApiError.class))
                    }),
            @ApiResponse(responseCode = "406", description = "Antwortformat nicht unterstützt.",
                    content = {
                            @Content(mediaType = "application/json",
                                    schema = @Schema(implementation = ApiError.class)),
                            @Content(mediaType = "application/xml",
                                    schema = @Schema(implementation = ApiError.class))
                    }),
            @ApiResponse(responseCode = "500", description = "Interner Serverfehler.",
                    content = {
                            @Content(mediaType = "application/json",
                                    schema = @Schema(implementation = ApiError.class)),
                            @Content(mediaType = "application/xml",
                                    schema = @Schema(implementation = ApiError.class))
                    })
    })
    @GetMapping(produces = {
            MediaType.APPLICATION_JSON_VALUE,
            MediaType.APPLICATION_XML_VALUE
    })
    public List<Station> findAll(
            @Parameter(description = "Flussname, zum Beispiel Donau")
            @RequestParam(required = false) String river,

            @Parameter(description = "Filtert nach true oder false")
            @RequestParam(required = false) Boolean isActive,

            @Parameter(description = "NORMAL, WARNING, CRITICAL oder UNKNOWN")
            @RequestParam(required = false) WarningLevel warningLevel) {

        return service.findAll(river, isActive, warningLevel);
    }

    @Operation(summary = "Eine Station abrufen")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Station wurde gefunden.",
                    content = {
                            @Content(mediaType = "application/json",
                                    schema = @Schema(implementation = Station.class)),
                            @Content(mediaType = "application/xml",
                                    schema = @Schema(implementation = Station.class))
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
    @GetMapping(value = "/{id}", produces = {
            MediaType.APPLICATION_JSON_VALUE,
            MediaType.APPLICATION_XML_VALUE
    })
    public Station findById(
            @Parameter(description = "ID der Station, zum Beispiel ST-001")
            @PathVariable String id) {
        return service.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Station " + id + " wurde nicht gefunden"
                ));
    }
}