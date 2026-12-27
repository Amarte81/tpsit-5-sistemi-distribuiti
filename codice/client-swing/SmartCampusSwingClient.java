import com.google.gson.Gson;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.WebSocket;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletionStage;

/**
 * SmartCampusSwingClient — Console Operatore Desktop (Java Swing + JDK 11+ HttpClient & WebSocket).
 *
 * Dimostra l'interoperabilità reale tra:
 * - Server WebSocket Java (ws://localhost:8081) -> Scheda "Live Real-Time"
 * - Micro-API REST PHP su XAMPP (http://localhost/smart-campus/api) -> Scheda "Storico & Soglie"
 *
 * REGOLA D'ORO CONCORRENZA SWING:
 * Tutte le callback di rete girano su thread di background. Ogni aggiornamento di componenti Swing
 * (JLabel, JTextArea, JTable, JOptionPane) è eseguito dentro SwingUtilities.invokeLater(...).
 */
public class SmartCampusSwingClient extends JFrame {

    private static final long serialVersionUID = 1L;
    private static final String DEFAULT_WS_URL = "ws://localhost:8081";
    private static final String DEFAULT_API_URL = "http://localhost/smart-campus/api";

    private final transient Gson gson = new Gson();
    private final transient HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(4))
            .build();

    private transient WebSocket activeWebSocket;
    private final StringBuilder wsBuffer = new StringBuilder();

    // Componenti Scheda 1: Live WebSocket
    private final JTextField txtWsUrl = new JTextField(DEFAULT_WS_URL, 22);
    private final JComboBox<String> cmbFiltroAula = new JComboBox<>(
            new String[]{"ALL", "LAB-INFO-1", "LAB-INFO-2", "AULA-MAGNA", "LAB-TPSIT"});
    private final JLabel lblStatoWs = new JLabel("Stato: DISCONNESSO");
    private final JLabel lblUltimoAllarme = new JLabel("Nessun allarme attivo");
    private final JTextArea txtLogLive = new JTextArea(14, 55);

    // Componenti Scheda 2: REST API PHP (Storico & Soglie)
    private final JTextField txtApiUrl = new JTextField(DEFAULT_API_URL, 26);
    private final JTextField txtApiToken = new JTextField(
            System.getenv().getOrDefault("API_TOKEN", "SMART-CAMPUS-2026-DEMO"), 18);
    private final JComboBox<String> cmbAulaSoglia = new JComboBox<>(
            new String[]{"LAB-INFO-1", "LAB-INFO-2", "AULA-MAGNA", "LAB-TPSIT"});
    private final JTextField txtNuovaSoglia = new JTextField("950", 6);
    private final JLabel lblStatoRest = new JLabel("Pronto per interrogare le API REST PHP.");
    private final DefaultTableModel modelStorico = new DefaultTableModel(
            new Object[]{"ID", "Aula", "Sensore", "Valore", "Allarme", "Data"}, 0);

    // DTO JSON allineati al contratto Smart Campus
    static class EventoWs {
        String tipo;
        String aula;
        String sensore;
        double valore;
        String unita;
        double soglia;
        String timestamp;
        String report_md;
    }

    static class RispostaLetture {
        int totale;
        List<LetturaDto> letture;
    }

    static class LetturaDto {
        int id;
        String codice_aula;
        String sensore;
        double valore;
        String unita;
        boolean in_allarme;
        String rilevato_il;
    }

    static class PayloadSoglia {
        String aula;
        int soglia_co2;

        PayloadSoglia(String aula, int sogliaCo2) {
            this.aula = aula;
            this.soglia_co2 = sogliaCo2;
        }
    }

    public SmartCampusSwingClient() {
        super("Smart Campus — Console Operatore Swing (WebSocket + REST)");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(860, 560);
        setLocationRelativeTo(null);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("1. Monitor Live (WebSocket)", creaPannelloLive());
        tabs.addTab("2. Storico & Soglie (REST PHP)", creaPannelloRest());
        add(tabs);
    }

    private JPanel creaPannelloLive() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JButton btnConnetti = new JButton("Connetti WS");
        JButton btnDisconnetti = new JButton("Disconnetti");
        JButton btnApplicaFiltro = new JButton("Filtra Aula");

        btnConnetti.addActionListener(e -> connettiWebSocket());
        btnDisconnetti.addActionListener(e -> disconnettiWebSocket());
        btnApplicaFiltro.addActionListener(e -> inviaFiltroAula());

        top.add(new JLabel("WS URL:"));
        top.add(txtWsUrl);
        top.add(btnConnetti);
        top.add(btnDisconnetti);
        top.add(new JLabel("Aula:"));
        top.add(cmbFiltroAula);
        top.add(btnApplicaFiltro);

        lblStatoWs.setFont(lblStatoWs.getFont().deriveFont(Font.BOLD));
        lblUltimoAllarme.setOpaque(true);
        lblUltimoAllarme.setBackground(new Color(230, 244, 234));
        lblUltimoAllarme.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));

        JPanel statusBox = new JPanel(new GridLayout(2, 1, 4, 4));
        statusBox.add(lblStatoWs);
        statusBox.add(lblUltimoAllarme);

        txtLogLive.setEditable(false);
        txtLogLive.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));

        JPanel north = new JPanel(new BorderLayout(6, 6));
        north.add(top, BorderLayout.NORTH);
        north.add(statusBox, BorderLayout.SOUTH);

        panel.add(north, BorderLayout.NORTH);
        panel.add(new JScrollPane(txtLogLive), BorderLayout.CENTER);
        return panel;
    }

    private JPanel creaPannelloRest() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel barraApi = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JButton btnCarica = new JButton("Aggiorna Storico (GET)");
        btnCarica.addActionListener(e -> caricaStoricoRest());

        barraApi.add(new JLabel("API Base:"));
        barraApi.add(txtApiUrl);
        barraApi.add(new JLabel("Token:"));
        barraApi.add(txtApiToken);
        barraApi.add(btnCarica);

        JPanel barraSoglia = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JButton btnSalvaSoglia = new JButton("Aggiorna Soglia CO2 (PUT)");
        btnSalvaSoglia.addActionListener(e -> aggiornaSogliaRest());

        barraSoglia.add(new JLabel("Aula:"));
        barraSoglia.add(cmbAulaSoglia);
        barraSoglia.add(new JLabel("Nuova soglia CO2 (ppm):"));
        barraSoglia.add(txtNuovaSoglia);
        barraSoglia.add(btnSalvaSoglia);

        JPanel north = new JPanel(new GridLayout(3, 1, 4, 4));
        north.add(barraApi);
        north.add(barraSoglia);
        north.add(lblStatoRest);

        JTable tabella = new JTable(modelStorico);
        tabella.setFillsViewportHeight(true);

        panel.add(north, BorderLayout.NORTH);
        panel.add(new JScrollPane(tabella), BorderLayout.CENTER);
        return panel;
    }

    private void connettiWebSocket() {
        String url = txtWsUrl.getText().trim();
        URI uri;
        try {
            uri = URI.create(url);
        } catch (IllegalArgumentException ex) {
            lblStatoWs.setText("Stato: URL WebSocket non valido");
            aggiungiLog("[ERRORE] URL non valido: " + url);
            return;
        }
        lblStatoWs.setText("Stato: Connessione in corso a " + url + "...");

        httpClient.newWebSocketBuilder()
                .connectTimeout(Duration.ofSeconds(4))
                .buildAsync(uri, new WebSocket.Listener() {
                    @Override
                    public void onOpen(WebSocket ws) {
                        activeWebSocket = ws;
                        SwingUtilities.invokeLater(() -> {
                            lblStatoWs.setText("Stato: CONNESSO a " + url);
                            aggiungiLog("[INFO] Connessione WebSocket aperta.");
                        });
                        WebSocket.Listener.super.onOpen(ws);
                    }

                    @Override
                    public CompletionStage<?> onText(WebSocket ws, CharSequence data, boolean last) {
                        wsBuffer.append(data);
                        if (last) {
                            String json = wsBuffer.toString();
                            wsBuffer.setLength(0);
                            gestisciMessaggioWs(json);
                        }
                        return WebSocket.Listener.super.onText(ws, data, last);
                    }

                    @Override
                    public CompletionStage<?> onClose(WebSocket ws, int statusCode, String reason) {
                        activeWebSocket = null;
                        SwingUtilities.invokeLater(() -> {
                            lblStatoWs.setText("Stato: DISCONNESSO (codice " + statusCode + ")");
                            aggiungiLog("[INFO] Connessione chiusa dal server.");
                        });
                        return WebSocket.Listener.super.onClose(ws, statusCode, reason);
                    }

                    @Override
                    public void onError(WebSocket ws, Throwable error) {
                        SwingUtilities.invokeLater(() -> {
                            lblStatoWs.setText("Stato: ERRORE — " + error.getMessage());
                            aggiungiLog("[ERRORE WS] " + error.getMessage());
                        });
                    }
                })
                .exceptionally(ex -> {
                    SwingUtilities.invokeLater(() -> {
                        lblStatoWs.setText("Stato: Connessione fallita");
                        aggiungiLog("[ERRORE] Impossibile connettersi: " + ex.getMessage());
                    });
                    return null;
                });
    }

    private void disconnettiWebSocket() {
        if (activeWebSocket != null) {
            activeWebSocket.sendClose(WebSocket.NORMAL_CLOSURE, "Chiusura operatore");
            activeWebSocket = null;
        }
    }

    private void inviaFiltroAula() {
        if (activeWebSocket == null) {
            aggiungiLog("[AVVISO] Connettiti prima al server WebSocket.");
            return;
        }
        String aula = String.valueOf(cmbFiltroAula.getSelectedItem());
        EventoWs cmd = new EventoWs();
        cmd.tipo = "ISCRIVI";
        cmd.aula = aula;
        activeWebSocket.sendText(gson.toJson(cmd), true);
        aggiungiLog("[FILTRO] Iscritto a: " + aula);
    }

    private void gestisciMessaggioWs(String json) {
        EventoWs ev;
        try {
            ev = gson.fromJson(json, EventoWs.class);
        } catch (Exception e) {
            SwingUtilities.invokeLater(() -> aggiungiLog("[RAW] " + json));
            return;
        }

        // Aggiornamento sicuro dell'interfaccia grafica sull'Event Dispatch Thread (EDT)
        SwingUtilities.invokeLater(() -> {
            if ("ALLARME_SOGLIA".equalsIgnoreCase(ev.tipo)) {
                lblUltimoAllarme.setBackground(new Color(254, 226, 226));
                lblUltimoAllarme.setText("ALLARME " + ev.aula + ": " + ev.valore + " " + ev.unita
                        + " (soglia " + ev.soglia + ")");
                Toolkit.getDefaultToolkit().beep();
            } else if ("TELEMETRIA".equalsIgnoreCase(ev.tipo)) {
                lblUltimoAllarme.setBackground(new Color(230, 244, 234));
                lblUltimoAllarme.setText("OK " + ev.aula + ": " + ev.valore + " " + ev.unita);
            }
            aggiungiLog("[" + ev.tipo + "] " + (ev.aula != null ? ev.aula + " — " : "")
                    + (ev.report_md != null ? ev.report_md.replace("\n", " | ") : json));
        });
    }

    private void caricaStoricoRest() {
        String endpoint = txtApiUrl.getText().trim().replaceAll("/+$", "") + "/letture.php?limit=30";
        URI uri;
        try {
            uri = URI.create(endpoint);
        } catch (IllegalArgumentException ex) {
            lblStatoRest.setText("URL API non valido: " + endpoint);
            return;
        }
        lblStatoRest.setText("Caricamento GET " + endpoint + "...");

        HttpRequest req = HttpRequest.newBuilder()
                .uri(uri)
                .timeout(Duration.ofSeconds(5))
                .GET()
                .build();

        httpClient.sendAsync(req, HttpResponse.BodyHandlers.ofString())
                .thenAccept(resp -> SwingUtilities.invokeLater(() -> {
                    if (resp.statusCode() != 200) {
                        lblStatoRest.setText("Errore HTTP " + resp.statusCode() + ": " + resp.body());
                        return;
                    }
                    RispostaLetture data = gson.fromJson(resp.body(), RispostaLetture.class);
                    modelStorico.setRowCount(0);
                    if (data != null && data.letture != null) {
                        for (LetturaDto l : data.letture) {
                            modelStorico.addRow(new Object[]{
                                    l.id, l.codice_aula, l.sensore,
                                    l.valore + " " + l.unita,
                                    l.in_allarme ? "SI" : "NO",
                                    l.rilevato_il
                            });
                        }
                        lblStatoRest.setText("HTTP 200 OK · Caricate " + data.totale + " letture da PHP/MySQL.");
                    }
                }))
                .exceptionally(ex -> {
                    SwingUtilities.invokeLater(() ->
                            lblStatoRest.setText("Errore di rete REST: " + ex.getMessage()));
                    return null;
                });
    }

    private void aggiornaSogliaRest() {
        String aula = String.valueOf(cmbAulaSoglia.getSelectedItem());
        int nuovaSoglia;
        try {
            nuovaSoglia = Integer.parseInt(txtNuovaSoglia.getText().trim());
        } catch (NumberFormatException ex) {
            lblStatoRest.setText("Inserisci un numero intero valido per la soglia CO2.");
            return;
        }

        String endpoint = txtApiUrl.getText().trim().replaceAll("/+$", "") + "/soglie.php";
        URI uri;
        try {
            uri = URI.create(endpoint);
        } catch (IllegalArgumentException ex) {
            lblStatoRest.setText("URL API non valido: " + endpoint);
            return;
        }
        String token = txtApiToken.getText().trim();
        String jsonBody = gson.toJson(new PayloadSoglia(aula, nuovaSoglia));

        HttpRequest req = HttpRequest.newBuilder()
                .uri(uri)
                .timeout(Duration.ofSeconds(5))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + token)
                .PUT(HttpRequest.BodyPublishers.ofString(jsonBody))
                .build();

        lblStatoRest.setText("Invio PUT " + endpoint + "...");
        httpClient.sendAsync(req, HttpResponse.BodyHandlers.ofString())
                .thenAccept(resp -> SwingUtilities.invokeLater(() -> {
                    if (resp.statusCode() == 200) {
                        lblStatoRest.setText("HTTP 200 OK · Soglia " + aula + " aggiornata a " + nuovaSoglia + " ppm.");
                        // Notifica anche il Server WebSocket così applica la nuova soglia in tempo reale!
                        if (activeWebSocket != null) {
                            EventoWs wsCmd = new EventoWs();
                            wsCmd.tipo = "AGGIORNA_SOGLIA";
                            wsCmd.aula = aula;
                            wsCmd.soglia = nuovaSoglia;
                            activeWebSocket.sendText(gson.toJson(wsCmd), true);
                        }
                    } else {
                        lblStatoRest.setText("Errore HTTP " + resp.statusCode() + ": " + resp.body());
                    }
                }))
                .exceptionally(ex -> {
                    SwingUtilities.invokeLater(() ->
                            lblStatoRest.setText("Errore PUT REST: " + ex.getMessage()));
                    return null;
                });
    }

    private void aggiungiLog(String riga) {
        txtLogLive.append(riga + "\n");
        txtLogLive.setCaretPosition(txtLogLive.getDocument().getLength());
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new SmartCampusSwingClient().setVisible(true));
    }
}
