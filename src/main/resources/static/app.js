const API = "/api/v1";

$(function () {
    const stationById = new Map();
    let loadingData = false;

    function parseXmlElement(element) {
        const children = Array.from(element.children);

        if (children.length === 0) {
            return element.textContent.trim();
        }

        const result = {};

        for (const child of children) {
            const key = child.localName;
            const value = parseXmlElement(child);

            if (Object.prototype.hasOwnProperty.call(result, key)) {
                if (!Array.isArray(result[key])) {
                    result[key] = [result[key]];
                }
                result[key].push(value);
            } else {
                result[key] = value;
            }
        }

        return result;
    }

    function parseXml(text) {
        const documentXml = new DOMParser().parseFromString(
            text,
            "application/xml"
        );

        if (documentXml.querySelector("parsererror")) {
            throw new Error("Die XML-Antwort konnte nicht gelesen werden.");
        }

        const root = documentXml.documentElement;
        const rootName = root.localName.toLowerCase();
        const children = Array.from(root.children);

        if (
            ["list", "arraylist", "stations", "measurements", "alerts"]
                .includes(rootName)
        ) {
            return children.map(parseXmlElement);
        }

        return parseXmlElement(root);
    }

    function parseResponse(text, contentType) {
        if ((contentType || "").toLowerCase().includes("xml")) {
            return parseXml(text);
        }
        return JSON.parse(text);
    }

    function apiGet(path) {
        const format = $("#formatSelect").val();
        const accept = format === "xml" ? "application/xml" : "application/json";

        return new Promise((resolve, reject) => {
            $.ajax({
                url: path,
                method: "GET",
                headers: { Accept: accept },
                dataType: "text"
            })
                .done((text, _status, xhr) => {
                    try {
                        const contentType = xhr.getResponseHeader("Content-Type");
                        resolve(parseResponse(text, contentType));
                    } catch (error) {
                        reject(error);
                    }
                })
                .fail(xhr => reject(xhr));
        });
    }

    function asArray(value) {
        if (Array.isArray(value)) return value;
        if (value == null || value === "") return [];
        return [value];
    }

    function showError(error) {
        let message = error && error.message
            ? error.message
            : "Die Anfrage ist fehlgeschlagen.";

        if (error && error.responseText) {
            try {
                const contentType = error.getResponseHeader("Content-Type");
                const body = parseResponse(error.responseText, contentType);
                message = body.message || body.error || message;
            } catch (_ignored) {
                message = `Anfrage fehlgeschlagen (HTTP ${error.status}).`;
            }
        }

        $("#error").text(message).prop("hidden", false);
    }

    function clearError() {
        $("#error").text("").prop("hidden", true);
    }

    function levelName(value) {
        const level = String(value || "UNKNOWN").toUpperCase();
        return ["NORMAL", "WARNING", "CRITICAL", "UNKNOWN"].includes(level)
            ? level
            : "UNKNOWN";
    }

    function badgeClass(level) {
        return "level-" + levelName(level).toLowerCase();
    }

    function displayNumber(value, unit) {
        if (value === null || value === undefined || value === "") return "–";

        const number = Number(value);
        if (!Number.isFinite(number)) return "–";

        return `${number.toLocaleString("de-AT", {
            maximumFractionDigits: 1
        })} ${unit}`;
    }

    function displayTime(value) {
        if (!value) return "–";

        const date = new Date(value);
        return Number.isNaN(date.getTime())
            ? String(value)
            : date.toLocaleString("de-AT");
    }

    function renderLatest(measurement, stationId) {
        const station = stationById.get(stationId);
        $("#currentStation").text(
            station ? `${station.name} (${stationId})` : stationId
        );

        if (!measurement) {
            $("#currentTimestamp").text("–");
            $("#currentWaterLevel").text("–");
            $("#currentFlowRate").text("–");
            $("#currentRainfall").text("–");
            $("#currentBattery").text("–");
            $("#currentStatus").text("–");
            $("#currentWarning")
                .text("UNKNOWN")
                .attr("class", "badge level-unknown");
            return;
        }

        const level = levelName(measurement.warningLevel);
        $("#currentTimestamp").text(displayTime(measurement.timestamp));
        $("#currentWaterLevel").text(displayNumber(measurement.waterLevel, "cm"));
        $("#currentFlowRate").text(displayNumber(measurement.flowRate, "m³/s"));
        $("#currentRainfall").text(displayNumber(measurement.rainfall, "mm/h"));
        $("#currentBattery").text(displayNumber(measurement.batteryLevel, "%"));
        $("#currentStatus").text(measurement.status || "–");
        $("#currentWarning")
            .text(level)
            .attr("class", `badge ${badgeClass(level)}`);
    }

    function renderMeasurements(measurements) {
        const $rows = $("#measurementRows").empty();

        if (measurements.length === 0) {
            $("<tr>")
                .append($("<td>").attr("colspan", 8).text("Keine Messwerte gefunden."))
                .appendTo($rows);
            return;
        }

        for (const measurement of measurements) {
            const stationId = measurement.stationId || "–";
            const station = stationById.get(stationId);
            const level = levelName(measurement.warningLevel);
            const $row = $("<tr>");

            const values = [
                station ? `${station.name} (${stationId})` : stationId,
                displayTime(measurement.timestamp),
                displayNumber(measurement.waterLevel, "cm"),
                displayNumber(measurement.flowRate, "m³/s"),
                displayNumber(measurement.rainfall, "mm/h"),
                displayNumber(measurement.batteryLevel, "%"),
                measurement.status || "–"
            ];

            for (const value of values) {
                $("<td>").text(value).appendTo($row);
            }

            const $badge = $("<span>")
                .addClass("badge")
                .addClass(badgeClass(level))
                .text(level);

            $("<td>").append($badge).appendTo($row);
            $row.appendTo($rows);
        }
    }

    function buildHistoryUrl(stationId) {
        const params = new URLSearchParams();
        params.set("limit", "100");

        const from = $("#fromInput").val();
        const to = $("#toInput").val();
        const warningLevel = $("#warningSelect").val();

        if (from) params.set("from", new Date(from).toISOString());
        if (to) params.set("to", new Date(to).toISOString());
        if (warningLevel) params.set("warningLevel", warningLevel);

        return `${API}/stations/${encodeURIComponent(stationId)}/measurements?${params}`;
    }

    async function loadData() {
        if (loadingData) return;

        const stationId = $("#stationSelect").val();
        if (!stationId) return;

        loadingData = true;
        clearError();
        $("#loading").prop("hidden", false);

        try {
            const latestRequest = apiGet(
                `${API}/stations/${encodeURIComponent(stationId)}/measurements/latest`
            ).catch(error => {
                if (error && error.status === 404) return null;
                throw error;
            });

            const historyRequest = apiGet(buildHistoryUrl(stationId));
            const [latest, history] = await Promise.all([
                latestRequest,
                historyRequest
            ]);

            renderLatest(latest, stationId);
            renderMeasurements(asArray(history));
            $("#updated").text(
                `Zuletzt aktualisiert: ${new Date().toLocaleTimeString("de-AT")}`
            );
        } catch (error) {
            showError(error);
        } finally {
            loadingData = false;
            $("#loading").prop("hidden", true);
        }
    }

    async function loadStations() {
        clearError();
        $("#loading").prop("hidden", false);

        try {
            const stations = asArray(await apiGet(`${API}/stations`));
            const $select = $("#stationSelect").empty();

            stationById.clear();

            for (const station of stations) {
                stationById.set(station.id, station);
                $select.append(
                    new Option(`${station.name} (${station.id})`, station.id)
                );
            }

            if (stations.length === 0) {
                $select.append(new Option("Keine Stationen gefunden", ""));
                return;
            }

            await loadData();
        } catch (error) {
            showError(error);
        } finally {
            $("#loading").prop("hidden", true);
        }
    }

    $("#stationSelect, #formatSelect, #warningSelect, #fromInput, #toInput")
        .on("change", loadData);

    $("#refreshButton").on("click", loadData);

    loadStations();
    window.setInterval(loadData, 10000);
});