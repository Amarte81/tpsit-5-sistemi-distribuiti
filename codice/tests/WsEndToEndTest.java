import com.google.gson.Gson;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * Test automatico End-to-End (eseguito anche in CI GitHub Actions) per verificare:
 * 1. Handshake RFC 6455 su MiniWebSocketServer (Java puro, zero JAR WebSocket)
 * 2. Invio telemetria normale JSON -> broadcast TELEMETRIA
 * 3. Invio telemetria oltre soglia -> broadcast ALLARME_SOGLIA + report_md Markdown
 * 4. Comando AGGIORNA_SOGLIA -> soglia aggiornata dinamicamente a runtime
 */
public class WsEndToEndTest {

    public static void main(String[] args) throws Exception {
        int testPort = 18081;
        Gson gson = new Gson();
        SmartCampusWsServer server = new SmartCampusWsServer(testPort, "", "");

        Thread serverThread = new Thread(() -> {
            try {
                server.start();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        serverThread.setDaemon(true);
        serverThread.start();
        Thread.sleep(300);

        BlockingQueue<String> inbox = new LinkedBlockingQueue<>();
        HttpClient client = HttpClient.newHttpClient();
        StringBuilder partial = new StringBuilder();

        WebSocket ws = client.newWebSocketBuilder()
                .buildAsync(URI.create("ws://127.0.0.1:" + testPort), new WebSocket.Listener() {
                    @Override
                    public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
                        partial.append(data);
                        if (last) {
                            inbox.offer(partial.toString());
                            partial.setLength(0);
                        }
                        return WebSocket.Listener.super.onText(webSocket, data, last);
                    }
                })
                .join();

        try {
            // 1. Messaggio di benvenuto INFO
            String welcome = inbox.poll(3, TimeUnit.SECONDS);
            assertTrue(welcome != null && welcome.contains("\"tipo\":\"INFO\""),
                    "Atteso messaggio INFO di benvenuto, ricevuto: " + welcome);

            // 2. Telemetria sotto soglia (700 <= 1000)
            ws.sendText("{\"tipo\":\"TELEMETRIA\",\"aula\":\"LAB-INFO-2\",\"sensore\":\"CO2\",\"valore\":700,\"unita\":\"ppm\"}", true).join();
            String msgOk = inbox.poll(3, TimeUnit.SECONDS);
            assertTrue(msgOk != null && msgOk.contains("\"tipo\":\"TELEMETRIA\""),
                    "Atteso broadcast TELEMETRIA, ricevuto: " + msgOk);

            // 3. Telemetria sopra soglia (1350 > 1000) -> ALLARME_SOGLIA + report_md
            ws.sendText("{\"tipo\":\"TELEMETRIA\",\"aula\":\"LAB-INFO-2\",\"sensore\":\"CO2\",\"valore\":1350,\"unita\":\"ppm\"}", true).join();
            String msgAlarm = inbox.poll(3, TimeUnit.SECONDS);
            assertTrue(msgAlarm != null && msgAlarm.contains("\"tipo\":\"ALLARME_SOGLIA\"")
                            && msgAlarm.contains("### Allarme CO2"),
                    "Atteso ALLARME_SOGLIA con report_md Markdown, ricevuto: " + msgAlarm);

            // 4. Aggiornamento soglia dinamico (LAB-INFO-2 -> 1400) e nuova lettura 1350 -> ora OK!
            ws.sendText("{\"tipo\":\"AGGIORNA_SOGLIA\",\"aula\":\"LAB-INFO-2\",\"soglia\":1400}", true).join();
            String msgSoglia = inbox.poll(3, TimeUnit.SECONDS);
            assertTrue(msgSoglia != null && msgSoglia.contains("\"tipo\":\"AGGIORNA_SOGLIA\""),
                    "Attesa conferma AGGIORNA_SOGLIA, ricevuto: " + msgSoglia);

            ws.sendText("{\"tipo\":\"TELEMETRIA\",\"aula\":\"LAB-INFO-2\",\"sensore\":\"CO2\",\"valore\":1350,\"unita\":\"ppm\"}", true).join();
            String msgNowOk = inbox.poll(3, TimeUnit.SECONDS);
            assertTrue(msgNowOk != null && msgNowOk.contains("\"tipo\":\"TELEMETRIA\""),
                    "Dopo soglia=1400, 1350 deve essere TELEMETRIA regolare, ricevuto: " + msgNowOk);

            // 5. Verifica serializzazione/deserializzazione Gson pulita
            SmartCampusWsServer.MessaggioCampus parsed = gson.fromJson(msgAlarm, SmartCampusWsServer.MessaggioCampus.class);
            assertTrue("LAB-INFO-2".equals(parsed.aula) && parsed.valore == 1350.0,
                    "Deserializzazione Gson non coerente");

            System.out.println("PASS: WsEndToEndTest superato (5/5 asserzioni WebSocket RFC 6455 + Gson)!");
        } finally {
            ws.sendClose(WebSocket.NORMAL_CLOSURE, "Test completato").join();
            server.stop();
        }
    }

    private static void assertTrue(boolean cond, String message) {
        if (!cond) {
            throw new AssertionError("FAIL: " + message);
        }
    }
}
