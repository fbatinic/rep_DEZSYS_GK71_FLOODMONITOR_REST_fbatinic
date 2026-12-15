package at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.controller;

import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.ApiError;
import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.Measurement;
import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.WarningLevel;
import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.service.AlertService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@Tag(name = "Warnungen", description = "Aktuelle Hochwasserwarnungen")
@RequestMapping("/api/v1/alerts")
public class AlertController {

    private final AlertService alertService;

    public AlertController(AlertService alertService) {
        this.alertService = alertService;
    }

    @Operation(
            summary = "Aktuelle Warnungen abrufen",
            description = "Liefert aktuelle WARNING- und CRITICAL-Messungen. "
                    + "Optional nach Warnstufe und Fluss filterbar."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Warnungen wurden geliefert.",
                    content = {
                            @Content(mediaType = "application/json",
                                    array = @ArraySchema(
                                            schema = @Schema(implementation = Measurement.class))),
                            @Content(mediaType = "application/xml",
                                    array = @ArraySchema(
                                            schema = @Schema(implementation = Measurement.class)))
                    }
            ),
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
    public List<Measurement> findAlerts(
            @Parameter(description = "Optional: NORMAL, WARNING oder CRITICAL")
            @RequestParam(required = false) WarningLevel warningLevel,

            @Parameter(description = "Optionaler Flussname, zum Beispiel Donau")
            @RequestParam(required = false) String river) {

        return alertService.findCurrentAlerts(warningLevel, river);
    }
}