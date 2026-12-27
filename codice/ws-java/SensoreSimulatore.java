import com.google.gson.Gson;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.util.Random;
import java.util.concurrent.CompletionStage;

/**
 * SensoreSimulatore — Client Java (JDK 11+ nativo) che simula sensori CO2 di più aule
 * inviando telemetria JSON ogni 3 secondi al Server WebSocket Smart Campus.
 */
public class SensoreSimulatore {

    private static final String[] AULE = {"LAB-INFO-1", "LAB-INFO-2", "AULA-MAGNA", "LAB-TPSIT"};

    public static void main(String[] args) throws Exception {
        String wsUrl = args.length > 0 ? args[0] : "ws://localhost:8081";
        Gson gson = new Gson();
        Random rnd = new Random();

        System.out.println("[Simulatore] Connessione a " + wsUrl + "...");
        HttpClient client = HttpClient.newHttpClient();

        WebSocket ws = client.newWebSocketBuilder()
                .buildAsync(URI.create(wsUrl), new WebSocket.Listener() {
                    @Override
                    public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
                        System.out.println("[Server -> Simulatore] " + data);
                        return WebSocket.Listener.super.onText(webSocket, data, last);
                    }
                })
                .join();

        System.out.println("[Simulatore] Connesso! Invio telemetria ogni 3 secondi (Ctrl+C per fermare).");
        while (true) {
            String aula = AULE[rnd.nextInt(AULE.length)];
            // Genera valori tra 550 e 1450 ppm (circa il 35% supera la soglia di 1000 ppm)
            int valoreCo2 = 550 + rnd.nextInt(901);

            SmartCampusWsServer.MessaggioCampus msg = new SmartCampusWsServer.MessaggioCampus();
            msg.tipo = "TELEMETRIA";
            msg.aula = aula;
            msg.sensore = "CO2";
            msg.valore = valoreCo2;
            msg.unita = "ppm";

            String json = gson.toJson(msg);
            ws.sendText(json, true).join();
            System.out.println("[Simulatore -> Server] " + aula + " CO2=" + valoreCo2 + " ppm");

            Thread.sleep(3000);
        }
    }
}
