import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArraySet;

/**
 * MiniWebSocketServer — Micro-classe didattica RFC 6455 scritta in Java standard (ZERO JAR).
 *
 * Costruita direttamente sopra ServerSocket e Thread (in continuità con i Socket TCP Java):
 * - Gestisce l'handshake HTTP/1.1 101 Switching Protocols (SHA-1 + Base64)
 * - Decodifica frame di testo mascherati (client -> server) fino a 1 MB
 * - Risponde automaticamente ai frame PING (0x9) con PONG (0xA)
 * - Gestisce la chiusura pulita (opcode 0x8) e rimuove i client disconnessi
 * - Offre broadcast thread-safe tramite CopyOnWriteArraySet
 */
public abstract class MiniWebSocketServer {

    private static final String WS_GUID = "258EAFA5-E914-47DA-95CA-C5AB0DC85B11";
    private static final int MAX_PAYLOAD_BYTES = 1024 * 1024; // 1 MB sicurezza didattica

    private final int port;
    private final Set<ClientConnection> clients = new CopyOnWriteArraySet<>();
    private volatile boolean running = false;
    private ServerSocket serverSocket;

    public MiniWebSocketServer(int port) {
        this.port = port;
    }

    /** Rappresenta una singola connessione WebSocket attiva e thread-safe in scrittura. */
    public static class ClientConnection {
        private final String id;
        private final Socket socket;
        private final OutputStream out;

        ClientConnection(Socket socket) throws IOException {
            this.id = UUID.randomUUID().toString().substring(0, 8);
            this.socket = socket;
            this.out = socket.getOutputStream();
        }

        public String getId() {
            return id;
        }

        public String getRemoteAddress() {
            return socket.getRemoteSocketAddress().toString();
        }

        public boolean isOpen() {
            return !socket.isClosed() && socket.isConnected();
        }

        /** Invia un frame di testo UTF-8 (opcode 0x1, non mascherato lato server come da RFC 6455). */
        public synchronized void sendText(String text) throws IOException {
            byte[] payload = text.getBytes(StandardCharsets.UTF_8);
            writeFrame(0x1, payload);
        }

        synchronized void sendPong(byte[] payload) throws IOException {
            writeFrame(0xA, payload);
        }

        synchronized void sendClose() {
            try {
                writeFrame(0x8, new byte[0]);
            } catch (IOException ignored) {
                // Il client potrebbe aver già chiuso il socket
            }
        }

        private void writeFrame(int opcode, byte[] payload) throws IOException {
            ByteArrayOutputStream frame = new ByteArrayOutputStream();
            frame.write(0x80 | (opcode & 0x0F)); // FIN=1, RSV=0, opcode

            int len = payload.length;
            if (len <= 125) {
                frame.write(len);
            } else if (len <= 65535) {
                frame.write(126);
                frame.write((len >>> 8) & 0xFF);
                frame.write(len & 0xFF);
            } else {
                frame.write(127);
                for (int shift = 56; shift >= 0; shift -= 8) {
                    frame.write((int) (((long) len >>> shift) & 0xFF));
                }
            }

            frame.write(payload);
            out.write(frame.toByteArray());
            out.flush();
        }

        public void closeQuietly() {
            try {
                socket.close();
            } catch (IOException ignored) {
            }
        }
    }

    // Hook da implementare nelle sottoclassi applicative (es. SmartCampusWsServer)
    protected abstract void onOpen(ClientConnection conn);
    protected abstract void onMessage(ClientConnection conn, String message);
    protected abstract void onClose(ClientConnection conn);

    public Set<ClientConnection> getClients() {
        return clients;
    }

    /** Invia un messaggio di testo a tutti i client connessi, rimuovendo eventuali socket caduti. */
    public void broadcast(String message) {
        for (ClientConnection client : clients) {
            try {
                client.sendText(message);
            } catch (IOException e) {
                clients.remove(client);
                client.closeQuietly();
                onClose(client);
            }
        }
    }

    /** Avvia il server in modo bloccante (chiamabile anche dentro un Thread dedicato). */
    public void start() throws IOException {
        serverSocket = new ServerSocket(port);
        running = true;
        System.out.println("[MiniWebSocketServer] Avviato su ws://localhost:" + port);

        while (running) {
            try {
                Socket socket = serverSocket.accept();
                Thread worker = new Thread(() -> handleClient(socket), "ws-client-" + socket.getPort());
                worker.setDaemon(true);
                worker.start();
            } catch (IOException e) {
                if (running) {
                    System.err.println("[MiniWebSocketServer] Errore accept(): " + e.getMessage());
                }
            }
        }
    }

    public void stop() {
        running = false;
        for (ClientConnection c : clients) {
            c.sendClose();
            c.closeQuietly();
        }
        clients.clear();
        if (serverSocket != null && !serverSocket.isClosed()) {
            try {
                serverSocket.close();
            } catch (IOException ignored) {
            }
        }
    }

    private void handleClient(Socket socket) {
        ClientConnection conn = null;
        try {
            InputStream rawIn = socket.getInputStream();
            OutputStream rawOut = socket.getOutputStream();

            if (!performHandshake(rawIn, rawOut)) {
                socket.close();
                return;
            }

            conn = new ClientConnection(socket);
            clients.add(conn);
            onOpen(conn);

            // Ciclo lettura frame RFC 6455 (supporta anche frame testuali frammentati FIN=0 / opcode=0x0)
            ByteArrayOutputStream textFragments = new ByteArrayOutputStream();
            boolean readingText = false;

            while (running && conn.isOpen()) {
                int b0 = rawIn.read();
                if (b0 == -1) break;
                int b1 = rawIn.read();
                if (b1 == -1) break;

                boolean fin = (b0 & 0x80) != 0;
                int opcode = b0 & 0x0F;
                boolean masked = (b1 & 0x80) != 0;
                long payloadLen = b1 & 0x7F;

                if (payloadLen == 126) {
                    int h = rawIn.read();
                    int l = rawIn.read();
                    if (h == -1 || l == -1) break;
                    payloadLen = ((h & 0xFF) << 8) | (l & 0xFF);
                } else if (payloadLen == 127) {
                    byte[] lenBytes = readExactly(rawIn, 8);
                    if (lenBytes == null) break;
                    payloadLen = 0;
                    for (byte lb : lenBytes) {
                        payloadLen = (payloadLen << 8) | (lb & 0xFFL);
                    }
                }

                if (payloadLen < 0 || payloadLen > MAX_PAYLOAD_BYTES) {
                    conn.sendClose();
                    break;
                }

                byte[] maskKey = null;
                if (masked) {
                    maskKey = readExactly(rawIn, 4);
                    if (maskKey == null) break;
                }

                byte[] payload = readExactly(rawIn, (int) payloadLen);
                if (payload == null) break;

                if (masked) {
                    for (int i = 0; i < payload.length; i++) {
                        payload[i] = (byte) (payload[i] ^ maskKey[i % 4]);
                    }
                }

                if (opcode == 0x8) { // CLOSE
                    conn.sendClose();
                    break;
                } else if (opcode == 0x9) { // PING -> risponde PONG
                    conn.sendPong(payload);
                } else if (opcode == 0x1) { // TEXT (inizio o messaggio completo)
                    textFragments.reset();
                    textFragments.write(payload);
                    if (fin) {
                        readingText = false;
                        onMessage(conn, textFragments.toString(StandardCharsets.UTF_8));
                        textFragments.reset();
                    } else {
                        readingText = true;
                    }
                } else if (opcode == 0x0 && readingText) { // CONTINUATION frame
                    if (textFragments.size() + payload.length > MAX_PAYLOAD_BYTES) {
                        conn.sendClose();
                        break;
                    }
                    textFragments.write(payload);
                    if (fin) {
                        readingText = false;
                        onMessage(conn, textFragments.toString(StandardCharsets.UTF_8));
                        textFragments.reset();
                    }
                }
            }
        } catch (Exception e) {
            // Disconnessione improvvisa o socket chiuso dal client
        } finally {
            if (conn != null) {
                clients.remove(conn);
                conn.closeQuietly();
                onClose(conn);
            } else {
                try {
                    socket.close();
                } catch (IOException ignored) {
                }
            }
        }
    }

    /** Legge gli header HTTP grezzi byte per byte (senza BufferedReader che consumerebbe i frame successivi!). */
    private boolean performHandshake(InputStream in, OutputStream out) throws Exception {
        ByteArrayOutputStream headerBuf = new ByteArrayOutputStream();
        int prev3 = 0, prev2 = 0, prev1 = 0;
        while (headerBuf.size() < 8192) {
            int cur = in.read();
            if (cur == -1) return false;
            headerBuf.write(cur);
            if (prev3 == '\r' && prev2 == '\n' && prev1 == '\r' && cur == '\n') {
                break;
            }
            prev3 = prev2;
            prev2 = prev1;
            prev1 = cur;
        }

        String headers = headerBuf.toString(StandardCharsets.UTF_8);
        String secKey = null;
        boolean hasUpgradeWs = false;
        for (String line : headers.split("\r\n")) {
            String lower = line.toLowerCase();
            if (lower.startsWith("sec-websocket-key:")) {
                secKey = line.substring("sec-websocket-key:".length()).trim();
            } else if (lower.startsWith("upgrade:") && lower.contains("websocket")) {
                hasUpgradeWs = true;
            }
        }

        if (secKey == null || secKey.isEmpty() || !hasUpgradeWs) {
            out.write("HTTP/1.1 400 Bad Request\r\nContent-Length: 0\r\n\r\n".getBytes(StandardCharsets.UTF_8));
            out.flush();
            return false;
        }

        MessageDigest sha1 = MessageDigest.getInstance("SHA-1");
        byte[] digest = sha1.digest((secKey + WS_GUID).getBytes(StandardCharsets.UTF_8));
        String accept = Base64.getEncoder().encodeToString(digest);

        String response =
                "HTTP/1.1 101 Switching Protocols\r\n" +
                "Upgrade: websocket\r\n" +
                "Connection: Upgrade\r\n" +
                "Sec-WebSocket-Accept: " + accept + "\r\n\r\n";

        out.write(response.getBytes(StandardCharsets.UTF_8));
        out.flush();
        return true;
    }

    private static byte[] readExactly(InputStream in, int length) throws IOException {
        byte[] data = new byte[length];
        int offset = 0;
        while (offset < length) {
            int read = in.read(data, offset, length - offset);
            if (read == -1) return null;
            offset += read;
        }
        return data;
    }
}
