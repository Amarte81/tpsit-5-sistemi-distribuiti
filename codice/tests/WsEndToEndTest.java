import com.google.gson.Gson;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.WebSocket;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * Test automatico End-to-End (eseguito anche in CI GitHub Actions) per verificare:
 * 1. Richiesta HTTP normale (senza Upgrade WebSocket) -> HTTP 400 Bad Request
 * 2. Handshake RFC 6455 su MiniWebSocketServer (Java puro, zero JAR WebSocket) + INFO benvenuto
 * 3. Invio telemetria normale JSON -> broadcast TELEMETRIA
 * 4. Frame di testo > 125 byte (lunghezza estesa RFC 6455 a 16 bit, byte 126) -> decodifica intatta
 * 5. JSON malformato -> risposta ERRORE al mittente senza abbattere il server
 * 6. Invio telemetria oltre soglia -> broadcast ALLARME_SOGLIA + report_md Markdown
 * 7. Filtro ISCRIVI su 2 client concorrenti (client filtrato su LAB-INFO-1 non riceve LAB-INFO-2)
 * 8. Comando AGGIORNA_SOGLIA -> soglia aggiornata dinamicamente a runtime
 * 9. Frame di controllo PING (0x9) -> risposta PONG (0xA) con payload identico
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

        HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();

        // 1. Richiesta HTTP normale senza Upgrade -> HTTP 400
        HttpResponse<String> badReq = client.send(
                HttpRequest.newBuilder().uri(URI.create("http://127.0.0.1:" + testPort + "/")).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertTrue(badReq.statusCode() == 400, "Atteso HTTP 400 su richiesta non-WS, ricevuto: " + badReq.statusCode());

        BlockingQueue<String> inboxAll = new LinkedBlockingQueue<>();
        BlockingQueue<String> inboxLab1 = new LinkedBlockingQueue<>();
        CompletableFuture<String> pongFuture = new CompletableFuture<>();
        StringBuilder partialAll = new StringBuilder();
        StringBuilder partialLab1 = new StringBuilder();

        WebSocket wsAll = client.newWebSocketBuilder()
                .buildAsync(URI.create("ws://127.0.0.1:" + testPort), new WebSocket.Listener() {
                    @Override
                    public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
                        partialAll.append(data);
                        if (last) {
                            inboxAll.offer(partialAll.toString());
                            partialAll.setLength(0);
                        }
                        return WebSocket.Listener.super.onText(webSocket, data, last);
                    }

                    @Override
                    public CompletionStage<?> onPong(WebSocket webSocket, ByteBuffer message) {
                        byte[] bytes = new byte[message.remaining()];
                        message.get(bytes);
                        pongFuture.complete(new String(bytes, StandardCharsets.UTF_8));
                        return WebSocket.Listener.super.onPong(webSocket, message);
                    }
                })
                .join();

        WebSocket wsLab1 = client.newWebSocketBuilder()
                .buildAsync(URI.create("ws://127.0.0.1:" + testPort), new WebSocket.Listener() {
                    @Override
                    public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
                        partialLab1.append(data);
                        if (last) {
                            inboxLab1.offer(partialLab1.toString());
                            partialLab1.setLength(0);
                        }
                        return WebSocket.Listener.super.onText(webSocket, data, last);
                    }
                })
                .join();

        try {
            // 2. Messaggio di benvenuto INFO su entrambi i client
            String welcome1 = inboxAll.poll(3, TimeUnit.SECONDS);
            String welcome2 = inboxLab1.poll(3, TimeUnit.SECONDS);
            assertTrue(welcome1 != null && welcome1.contains("\"tipo\":\"INFO\""), "Atteso INFO su wsAll: " + welcome1);
            assertTrue(welcome2 != null && welcome2.contains("\"tipo\":\"INFO\""), "Atteso INFO su wsLab1: " + welcome2);

            // Iscrive wsLab1 solo ad eventi di LAB-INFO-1
            wsLab1.sendText("{\"tipo\":\"ISCRIVI\",\"aula\":\"LAB-INFO-1\"}", true).join();
            Thread.sleep(100);

            // 3. Telemetria normale sotto soglia (700 <= 1000) su LAB-INFO-2
            wsAll.sendText("{\"tipo\":\"TELEMETRIA\",\"aula\":\"LAB-INFO-2\",\"sensore\":\"CO2\",\"valore\":700,\"unita\":\"ppm\"}", true).join();
            String msgOk = inboxAll.poll(3, TimeUnit.SECONDS);
            assertTrue(msgOk != null && msgOk.contains("\"tipo\":\"TELEMETRIA\""), "Atteso TELEMETRIA: " + msgOk);

            // 4. Frame esteso > 125 byte (test campo lunghezza 16 bit = 126)
            SmartCampusWsServer.MessaggioCampus longMsg = new SmartCampusWsServer.MessaggioCampus();
            longMsg.tipo = "TELEMETRIA";
            longMsg.aula = "LAB-INFO-2";
            longMsg.sensore = "CO2";
            longMsg.valore = 720;
            longMsg.unita = "ppm";
            longMsg.report_md = "Nota estesa di test RFC 6455 oltre 125 byte: " + "A".repeat(160);
            String longJson = gson.toJson(longMsg);
            assertTrue(longJson.getBytes(StandardCharsets.UTF_8).length > 125, "Payload test deve superare 125 byte");
            wsAll.sendText(longJson, true).join();
            String msgLong = inboxAll.poll(3, TimeUnit.SECONDS);
            assertTrue(msgLong != null && msgLong.contains("\"valore\":720.0"), "Attesa risposta da frame >125B: " + msgLong);

            // 5. JSON malformato -> risposta ERRORE senza crash
            wsAll.sendText("{json_rotto", true).join();
            String msgErr = inboxAll.poll(3, TimeUnit.SECONDS);
            assertTrue(msgErr != null && msgErr.contains("\"tipo\":\"ERRORE\""), "Atteso ERRORE su JSON rotto: " + msgErr);

            // 6. Telemetria sopra soglia (1350 > 1000) -> ALLARME_SOGLIA + report_md
            wsAll.sendText("{\"tipo\":\"TELEMETRIA\",\"aula\":\"LAB-INFO-2\",\"sensore\":\"CO2\",\"valore\":1350,\"unita\":\"ppm\"}", true).join();
            String msgAlarm = inboxAll.poll(3, TimeUnit.SECONDS);
            assertTrue(msgAlarm != null && msgAlarm.contains("\"tipo\":\"ALLARME_SOGLIA\"")
                            && msgAlarm.contains("### Allarme CO2"),
                    "Atteso ALLARME_SOGLIA con report_md Markdown, ricevuto: " + msgAlarm);

            // 7. Verifica isolamento filtro ISCRIVI: wsLab1 NON deve aver ricevuto eventi di LAB-INFO-2
            String leaked = inboxLab1.poll(250, TimeUnit.MILLISECONDS);
            assertTrue(leaked == null, "wsLab1 (filtrato su LAB-INFO-1) non doveva ricevere eventi LAB-INFO-2: " + leaked);

            // Ma wsLab1 DEVE ricevere un evento di LAB-INFO-1!
            wsAll.sendText("{\"tipo\":\"TELEMETRIA\",\"aula\":\"LAB-INFO-1\",\"sensore\":\"RUMORE\",\"valore\":82}", true).join();
            String msgLab1All = inboxAll.poll(3, TimeUnit.SECONDS);
            String msgLab1Filtered = inboxLab1.poll(3, TimeUnit.SECONDS);
            assertTrue(msgLab1All != null && msgLab1All.contains("\"tipo\":\"ALLARME_SOGLIA\"") && msgLab1All.contains("\"unita\":\"dB\""),
                    "Atteso allarme RUMORE in dB su wsAll: " + msgLab1All);
            assertTrue(msgLab1Filtered != null && msgLab1Filtered.contains("\"aula\":\"LAB-INFO-1\""),
                    "Atteso evento LAB-INFO-1 su wsLab1: " + msgLab1Filtered);

            // 8. Aggiornamento soglia dinamico (LAB-INFO-2 -> 1400) e nuova lettura 1350 -> ora TELEMETRIA regolare
            wsAll.sendText("{\"tipo\":\"AGGIORNA_SOGLIA\",\"aula\":\"LAB-INFO-2\",\"soglia\":1400}", true).join();
            String msgSoglia = inboxAll.poll(3, TimeUnit.SECONDS);
            assertTrue(msgSoglia != null && msgSoglia.contains("\"tipo\":\"AGGIORNA_SOGLIA\""), "Attesa conferma AGGIORNA_SOGLIA: " + msgSoglia);

            wsAll.sendText("{\"tipo\":\"TELEMETRIA\",\"aula\":\"LAB-INFO-2\",\"sensore\":\"CO2\",\"valore\":1350,\"unita\":\"ppm\"}", true).join();
            String msgNowOk = inboxAll.poll(3, TimeUnit.SECONDS);
            assertTrue(msgNowOk != null && msgNowOk.contains("\"tipo\":\"TELEMETRIA\""), "Dopo soglia=1400 atteso TELEMETRIA: " + msgNowOk);

            // 9. Frame di controllo PING -> PONG
            wsAll.sendPing(ByteBuffer.wrap("PING-SC".getBytes(StandardCharsets.UTF_8))).join();
            String pong = pongFuture.get(3, TimeUnit.SECONDS);
            assertTrue("PING-SC".equals(pong), "Atteso PONG 'PING-SC', ricevuto: " + pong);

            // 10. Verifica caricamento soglie iniziali al boot da GET /aule.php (con mock HttpServer JDK)
            com.sun.net.httpserver.HttpServer mockApi = com.sun.net.httpserver.HttpServer.create(
                    new java.net.InetSocketAddress("127.0.0.1", 0), 0);
            mockApi.createContext("/api/aule.php", exchange -> {
                byte[] resp = "{\"totale\":1,\"aule\":[{\"codice\":\"LAB-INFO-2\",\"soglia_co2\":825}]}"
                        .getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
                exchange.sendResponseHeaders(200, resp.length);
                exchange.getResponseBody().write(resp);
                exchange.close();
            });
            mockApi.start();
            try {
                int apiPort = mockApi.getAddress().getPort();
                SmartCampusWsServer bootSynced = new SmartCampusWsServer(
                        18089, "http://127.0.0.1:" + apiPort + "/api", "DEMO");
                assertTrue(bootSynced.getSogliaCo2("LAB-INFO-2") == 825.0,
                        "Attesa soglia boot 825.0 da REST API, trovata: " + bootSynced.getSogliaCo2("LAB-INFO-2"));
            } finally {
                mockApi.stop(0);
            }

            System.out.println("PASS: WsEndToEndTest superato (10/10 asserzioni RFC 6455 + boot sync REST + filtri + PING/PONG + Gson)!");
        } finally {
            wsAll.sendClose(WebSocket.NORMAL_CLOSURE, "Test completato").join();
            wsLab1.sendClose(WebSocket.NORMAL_CLOSURE, "Test completato").join();
            server.stop();
        }
    }

    private static void assertTrue(boolean cond, String message) {
        if (!cond) {
            throw new AssertionError("FAIL: " + message);
        }
    }
}
