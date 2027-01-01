import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * SmartCampusWsServer — Server WebSocket concorrente di Smart Campus (porta 8081).
 *
 * Estende MiniWebSocketServer (Java puro, zero JAR WebSocket) e usa solo gson-2.11.0.jar
 * per serializzare/deserializzare i messaggi JSON + campo ibrido report_md in Markdown.
 *
 * Variabili d'ambiente opzionali:
 * - WS_PORT      (default: 8081)
 * - API_BASE_URL (es. http://localhost/smart-campus/api — se presente salva gli allarmi via REST POST)
 * - API_TOKEN    (default: SMART-CAMPUS-2026-DEMO)
 */
public class SmartCampusWsServer extends MiniWebSocketServer {

    private final Gson gson = new Gson();
    private final Map<String, Double> soglieCo2 = new ConcurrentHashMap<>();
    private final Map<String, String> filtroAulaClient = new ConcurrentHashMap<>();
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3))
            .build();

    private final String apiBaseUrl;
    private final String apiToken;

    /** Contratto dati unificato per messaggi in ingresso e in uscita. */
    public static class MessaggioCampus {
        public String tipo;       // TELEMETRIA | ALLARME_SOGLIA | AGGIORNA_SOGLIA | ISCRIVI | INFO
        public String aula;       // es. LAB-INFO-2 oppure ALL
        public String sensore;    // CO2 | TEMP | RUMORE
        public double valore;
        public String unita;
        public double soglia;
        public String timestamp;
        public String report_md;  // Contenuto Markdown annidato dentro il payload JSON
    }

    /** DTO per lettura soglie iniziali da GET /api/aule.php al boot. */
    static class RispostaAuleApi {
        java.util.List<AulaApiDto> aule;
    }

    static class AulaApiDto {
        String codice;
        Double soglia_co2;
    }

    public SmartCampusWsServer(int port, String apiBaseUrl, String apiToken) {
        super(port);
        this.apiBaseUrl = apiBaseUrl;
        this.apiToken = apiToken;

        // Soglie iniziali di fallback (usate finché XAMPP non è attivo)
        soglieCo2.put("LAB-INFO-1", 1000.0);
        soglieCo2.put("LAB-INFO-2", 1000.0);
        soglieCo2.put("AULA-MAGNA", 900.0);
        soglieCo2.put("LAB-TPSIT", 1000.0);

        if (apiBaseUrl != null && !apiBaseUrl.isBlank()) {
            caricaSoglieInizialiDaApi();
        }
    }

    public double getSogliaCo2(String aula) {
        return soglieCo2.getOrDefault(aula.toUpperCase(), 1000.0);
    }

    /** Sincronizza all'avvio le soglie salvate su MySQL via GET /api/aule.php (fallback silenzioso ai default). */
    public void caricaSoglieInizialiDaApi() {
        try {
            String endpoint = apiBaseUrl.replaceAll("/+$", "") + "/aule.php";
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(endpoint))
                    .timeout(Duration.ofSeconds(3))
                    .GET()
                    .build();
            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() == 200) {
                RispostaAuleApi body = gson.fromJson(resp.body(), RispostaAuleApi.class);
                if (body != null && body.aule != null) {
                    int count = 0;
                    for (AulaApiDto a : body.aule) {
                        if (a.codice != null && a.soglia_co2 != null && a.soglia_co2 >= 400 && a.soglia_co2 <= 5000) {
                            soglieCo2.put(a.codice.trim().toUpperCase(), a.soglia_co2);
                            count++;
                        }
                    }
                    System.out.println("[WS<-REST] Caricate " + count + " soglie iniziali da " + endpoint);
                }
            }
        } catch (Exception e) {
            System.out.println("[WS<-REST] API PHP non raggiungibile al boot (" + e.getMessage()
                    + "): uso soglie di default in memoria.");
        }
    }

    @Override
    protected void onOpen(ClientConnection conn) {
        filtroAulaClient.put(conn.getId(), "ALL");
        System.out.println("[WS+] Client connesso: " + conn.getId() + " (" + conn.getRemoteAddress() + ")");

        MessaggioCampus benvenuto = new MessaggioCampus();
        benvenuto.tipo = "INFO";
        benvenuto.aula = "ALL";
        benvenuto.timestamp = Instant.now().toString();
        benvenuto.report_md = "**Connesso a Smart Campus WebSocket** · Client attivo: `" + conn.getId() + "`";
        try {
            conn.sendText(gson.toJson(benvenuto));
        } catch (IOException ignored) {
        }
    }

    @Override
    protected void onMessage(ClientConnection conn, String rawJson) {
        MessaggioCampus msg;
        try {
            msg = gson.fromJson(rawJson, MessaggioCampus.class);
        } catch (JsonSyntaxException e) {
            inviaErrore(conn, "JSON non valido: " + e.getMessage());
            return;
        }

        if (msg == null || msg.tipo == null) {
            inviaErrore(conn, "Campo 'tipo' obbligatorio nel payload JSON.");
            return;
        }

        switch (msg.tipo.toUpperCase()) {
            case "ISCRIVI":
                String filtro = (msg.aula == null || msg.aula.isBlank()) ? "ALL" : msg.aula.trim().toUpperCase();
                filtroAulaClient.put(conn.getId(), filtro);
                System.out.println("[WS] Client " + conn.getId() + " filtrato su aula: " + filtro);
                break;

            case "AGGIORNA_SOGLIA":
                if (msg.aula != null && !msg.aula.isBlank() && msg.soglia >= 400 && msg.soglia <= 5000) {
                    String aula = msg.aula.trim().toUpperCase();
                    soglieCo2.put(aula, msg.soglia);
                    msg.aula = aula;
                    msg.timestamp = Instant.now().toString();
                    msg.report_md = "### Soglia aggiornata — **" + aula + "**\n- Nuova soglia CO2: `" + (int) msg.soglia + " ppm`";
                    System.out.println("[SOGLIA] " + aula + " -> " + msg.soglia + " ppm");
                    broadcastFiltrato(aula, gson.toJson(msg));
                } else {
                    inviaErrore(conn, "Soglia CO2 non valida: specifica 'aula' e 'soglia' compresa tra 400 e 5000 ppm.");
                }
                break;

            case "TELEMETRIA":
                gestisciTelemetria(msg);
                break;

            default:
                inviaErrore(conn, "Tipo messaggio non supportato: " + msg.tipo);
        }
    }

    private void gestisciTelemetria(MessaggioCampus msg) {
        if (msg.aula == null || msg.aula.isBlank()) return;
        String aula = msg.aula.trim().toUpperCase();
        String sensore = (msg.sensore == null || msg.sensore.isBlank()) ? "CO2" : msg.sensore.trim().toUpperCase();
        String defaultUnita = "TEMP".equals(sensore) ? "°C" : ("RUMORE".equals(sensore) ? "dB" : "ppm");
        String unita = (msg.unita == null || msg.unita.isBlank()) ? defaultUnita : msg.unita;

        double soglia = "TEMP".equals(sensore) ? 27.0
                : ("RUMORE".equals(sensore) ? 75.0 : soglieCo2.getOrDefault(aula, 1000.0));
        boolean inAllarme = msg.valore > soglia;

        MessaggioCampus out = new MessaggioCampus();
        out.tipo = inAllarme ? "ALLARME_SOGLIA" : "TELEMETRIA";
        out.aula = aula;
        out.sensore = sensore;
        out.valore = msg.valore;
        out.unita = unita;
        out.soglia = soglia;
        out.timestamp = Instant.now().toString();
        out.report_md = inAllarme
                ? "### Allarme " + sensore + " — **" + aula + "**\n"
                  + "- Valore rilevato: `" + msg.valore + " " + unita + "` (soglia `" + soglia + " " + unita + "`)\n"
                  + "- Azione consigliata: aerare il laboratorio per 10 minuti."
                : "### Telemetria " + sensore + " — **" + aula + "**\n"
                  + "- Valore regolare: `" + msg.valore + " " + unita + "`";

        String payload = gson.toJson(out);
        System.out.println("[" + out.tipo + "] " + aula + " " + sensore + "=" + out.valore + " " + unita);
        broadcastFiltrato(aula, payload);

        // Ponte ibrido WS -> REST: se configurato, salva gli allarmi sullo storico MySQL via API PHP
        if (inAllarme && apiBaseUrl != null && !apiBaseUrl.isBlank()) {
            salvaAllarmeSuRestApi(out);
        }
    }

    private void broadcastFiltrato(String aulaEvento, String jsonPayload) {
        for (ClientConnection client : getClients()) {
            String filtro = filtroAulaClient.getOrDefault(client.getId(), "ALL");
            if ("ALL".equals(filtro) || filtro.equalsIgnoreCase(aulaEvento)) {
                try {
                    client.sendText(jsonPayload);
                } catch (IOException e) {
                    getClients().remove(client);
                    client.closeQuietly();
                    onClose(client);
                }
            }
        }
    }

    private void salvaAllarmeSuRestApi(MessaggioCampus evento) {
        try {
            String endpoint = apiBaseUrl.replaceAll("/+$", "") + "/letture.php";
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(endpoint))
                    .timeout(Duration.ofSeconds(4))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiToken)
                    .POST(HttpRequest.BodyPublishers.ofString(gson.toJson(evento)))
                    .build();

            // Chiamata asincrona: non blocca mai il thread WebSocket!
            httpClient.sendAsync(req, HttpResponse.BodyHandlers.ofString())
                    .thenAccept(resp -> System.out.println("[WS->REST] POST " + endpoint + " -> HTTP " + resp.statusCode()))
                    .exceptionally(ex -> {
                        System.err.println("[WS->REST] API non raggiungibile: " + ex.getMessage());
                        return null;
                    });
        } catch (Exception e) {
            System.err.println("[WS->REST] Errore preparazione richiesta: " + e.getMessage());
        }
    }

    private void inviaErrore(ClientConnection conn, String dettaglio) {
        MessaggioCampus err = new MessaggioCampus();
        err.tipo = "ERRORE";
        err.timestamp = Instant.now().toString();
        err.report_md = "**Errore:** " + dettaglio;
        try {
            conn.sendText(gson.toJson(err));
        } catch (IOException ignored) {
        }
    }

    @Override
    protected void onClose(ClientConnection conn) {
        filtroAulaClient.remove(conn.getId());
        System.out.println("[WS-] Client disconnesso: " + conn.getId());
    }

    public static void main(String[] args) throws IOException {
        int port = Integer.parseInt(System.getenv().getOrDefault("WS_PORT", "8081"));
        String apiBaseUrl = System.getenv().getOrDefault("API_BASE_URL", "");
        String apiToken = System.getenv().getOrDefault("API_TOKEN", "SMART-CAMPUS-2026-DEMO");

        SmartCampusWsServer server = new SmartCampusWsServer(port, apiBaseUrl, apiToken);
        Runtime.getRuntime().addShutdownHook(new Thread(server::stop));
        server.start();
    }
}
