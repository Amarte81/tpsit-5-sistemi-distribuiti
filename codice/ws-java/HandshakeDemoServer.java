import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;

/**
 * Modulo T1 — Mini-esperimento didattico: Handshake RFC 6455 su ServerSocket puro.
 * Mostra come una normale connessione TCP/HTTP viene promossa a WebSocket (HTTP 101).
 *
 * Compilazione ed esecuzione (zero JAR esterni):
 *   javac HandshakeDemoServer.java
 *   java HandshakeDemoServer
 */
public class HandshakeDemoServer {

    private static final String WS_GUID = "258EAFA5-E914-47DA-95CA-C5AB0DC85B11";

    public static void main(String[] args) throws Exception {
        int porta = 8089;
        System.out.println("[T1 Demo] In ascolto su porta " + porta + " (usa new WebSocket('ws://localhost:8089') da console browser)...");

        try (ServerSocket server = new ServerSocket(porta);
             Socket client = server.accept()) {

            BufferedReader in = new BufferedReader(
                    new InputStreamReader(client.getInputStream(), StandardCharsets.UTF_8));
            OutputStream out = client.getOutputStream();

            String secWebSocketKey = null;
            String riga;
            System.out.println("--- Richiesta HTTP ricevuta dal client ---");
            while ((riga = in.readLine()) != null && !riga.isEmpty()) {
                System.out.println(riga);
                if (riga.toLowerCase().startsWith("sec-websocket-key:")) {
                    secWebSocketKey = riga.substring("sec-websocket-key:".length()).trim();
                }
            }

            if (secWebSocketKey == null) {
                out.write("HTTP/1.1 400 Bad Request\r\n\r\n".getBytes(StandardCharsets.UTF_8));
                System.out.println("Richiesta non WebSocket (header Sec-WebSocket-Key mancante).");
                return;
            }

            // Formula RFC 6455: Base64(SHA-1(Sec-WebSocket-Key + GUID))
            String accept = calcolaAccept(secWebSocketKey);
            String risposta =
                    "HTTP/1.1 101 Switching Protocols\r\n" +
                    "Upgrade: websocket\r\n" +
                    "Connection: Upgrade\r\n" +
                    "Sec-WebSocket-Accept: " + accept + "\r\n\r\n";

            out.write(risposta.getBytes(StandardCharsets.UTF_8));
            out.flush();

            System.out.println("--- Risposta HTTP 101 inviata! Connessione promossa a WebSocket ---");
            System.out.println("Sec-WebSocket-Accept: " + accept);
            System.out.println("Mantengo il canale aperto per 5 secondi per osservare onopen in DevTools...");
            Thread.sleep(5000);
        }
    }

    public static String calcolaAccept(String key) throws Exception {
        MessageDigest sha1 = MessageDigest.getInstance("SHA-1");
        byte[] hash = sha1.digest((key + WS_GUID).getBytes(StandardCharsets.UTF_8));
        return Base64.getEncoder().encodeToString(hash);
    }
}
