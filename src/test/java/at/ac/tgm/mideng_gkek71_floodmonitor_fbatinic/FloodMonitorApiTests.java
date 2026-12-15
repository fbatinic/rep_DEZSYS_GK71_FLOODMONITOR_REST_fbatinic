package at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic;

import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.Measurement;
import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.StationStatus;
import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model.WarningLevel;
import at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.repository.MeasurementRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "simulation.enabled=false")
@AutoConfigureMockMvc
class FloodMonitorApiTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MeasurementRepository measurementRepository;

    @BeforeEach
    void prepareMeasurements() {
        measurementRepository.clear();

        add("ST-001", "2026-05-01T10:00:00Z", 200, WarningLevel.NORMAL);
        add("ST-001", "2026-05-01T10:15:00Z", 320, WarningLevel.WARNING);
        add("ST-001", "2026-05-01T10:30:00Z", 420, WarningLevel.CRITICAL);
        add("ST-002", "2026-05-01T10:20:00Z", 260, WarningLevel.WARNING);
        add("ST-003", "2026-05-01T10:25:00Z", 120, WarningLevel.NORMAL);
    }

    private void add(
            String stationId,
            String timestamp,
            double waterLevel,
            WarningLevel warningLevel) {
        measurementRepository.save(new Measurement(
                stationId,
                Instant.parse(timestamp),
                waterLevel,
                waterLevel * 2,
                1.0,
                15.0,
                90,
                StationStatus.ONLINE,
                warningLevel
        ));
    }

    @Test
    void stationsAsJson() throws Exception {
        mockMvc.perform(get("/api/v1/stations")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$[0].id").value("ST-001"));
    }

    @Test
    void stationsAsXml() throws Exception {
        mockMvc.perform(get("/api/v1/stations")
                        .accept(MediaType.APPLICATION_XML))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_XML))
                .andExpect(content().string(containsString("<id>ST-001</id>")));
    }

    @Test
    void existingStationIsFound() throws Exception {
        mockMvc.perform(get("/api/v1/stations/ST-001")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("ST-001"));
    }

    @Test
    void unknownStationReturns404() throws Exception {
        mockMvc.perform(get("/api/v1/stations/ST-999")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void latestMeasurementIsReturned() throws Exception {
        mockMvc.perform(get("/api/v1/stations/ST-001/measurements/latest")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stationId").value("ST-001"))
                .andExpect(jsonPath("$.waterLevel").value(420.0))
                .andExpect(jsonPath("$.warningLevel").value("CRITICAL"));
    }

    @Test
    void historyCanBeFilteredByPeriod() throws Exception {
        mockMvc.perform(get("/api/v1/stations/ST-001/measurements")
                        .param("from", "2026-05-01T10:15:00Z")
                        .param("to", "2026-05-01T10:30:00Z")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void fromAfterToReturns400() throws Exception {
        mockMvc.perform(get("/api/v1/stations/ST-001/measurements")
                        .param("from", "2026-05-01T10:30:00Z")
                        .param("to", "2026-05-01T10:00:00Z")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void invalidDateFormatReturns400() throws Exception {
        mockMvc.perform(get("/api/v1/stations/ST-001/measurements")
                        .param("from", "kein-datum")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    @Test
    void invalidWarningLevelReturns400() throws Exception {
        mockMvc.perform(get("/api/v1/stations")
                        .param("warningLevel", "BOGUS")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unsupportedFormatReturns406() throws Exception {
        mockMvc.perform(get("/api/v1/stations")
                        .accept(MediaType.valueOf("text/csv")))
                .andExpect(status().isNotAcceptable());
    }

    @Test
    void maximumLimit500IsAccepted() throws Exception {
        mockMvc.perform(get("/api/v1/stations/ST-001/measurements")
                        .param("limit", "500")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));
    }

    @Test
    void limit501Returns400() throws Exception {
        mockMvc.perform(get("/api/v1/stations/ST-001/measurements")
                        .param("limit", "501")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    @Test
    void stationFilterUsesLatestWarningLevel() throws Exception {
        measurementRepository.save(new Measurement(
                "ST-003",
                Instant.now(),
                120,
                240,
                1.0,
                15.0,
                90,
                StationStatus.ONLINE,
                WarningLevel.NORMAL
        ));

        mockMvc.perform(get("/api/v1/stations")
                        .param("warningLevel", "NORMAL")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value("ST-003"));
    }
}