import com.google.gson.Gson;

import javax.swing.*;
import java.awt.*;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * Palestra T9 (Simulazione pubblica) — Starter Client Java Swing.
 * Compilazione: javac -cp "../ws-java/lib/gson-2.11.0.jar" PalestraSwingStarter.java
 */
public class PalestraSwingStarter extends JFrame {

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).build();
    private final Gson gson = new Gson();
    private final JTextField txtCodice = new JTextField("LAB-INFO-2", 14);
    private final JTextArea txtOutput = new JTextArea(10, 42);

    static class RispostaDettaglio {
        AulaInfo aula;
        String errore;
    }

    static class AulaInfo {
        String codice;
        String nome;
        String stato;
        int soglia_co2;
    }

    public PalestraSwingStarter() {
        super("Palestra T9 — Verifica Stato Aula (REST)");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(520, 320);
        setLocationRelativeTo(null);

        JButton btnCerca = new JButton("Interroga API (GET)");
        btnCerca.addActionListener(e -> interrogaAula());

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Codice aula:"));
        top.add(txtCodice);
        top.add(btnCerca);

        txtOutput.setEditable(false);
        add(top, BorderLayout.NORTH);
        add(new JScrollPane(txtOutput), BorderLayout.CENTER);
    }

    private void interrogaAula() {
        String codice = txtCodice.getText().trim().toUpperCase();
        String url = "http://localhost/smart-campus/api/aule.php?codice=" + codice;

        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(4))
                .GET()
                .build();

        // TODO: sostituisci questo blocco con sendAsync(), deserializza RispostaDettaglio con Gson
        // e aggiorna txtOutput dentro SwingUtilities.invokeLater(...) gestendo sia 200 sia 404!
        http.sendAsync(req, HttpResponse.BodyHandlers.ofString())
                .thenAccept(resp -> SwingUtilities.invokeLater(() -> {
                    if (resp.statusCode() == 200) {
                        RispostaDettaglio data = gson.fromJson(resp.body(), RispostaDettaglio.class);
                        if (data != null && data.aula != null) {
                            txtOutput.setText("Aula: " + data.aula.codice + " (" + data.aula.nome + ")\n"
                                    + "Stato: " + data.aula.stato + " · Soglia CO2: " + data.aula.soglia_co2 + " ppm");
                        }
                    } else {
                        txtOutput.setText("HTTP " + resp.statusCode() + "\n" + resp.body());
                    }
                }))
                .exceptionally(ex -> {
                    SwingUtilities.invokeLater(() -> txtOutput.setText("Errore di rete: " + ex.getMessage()));
                    return null;
                });
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new PalestraSwingStarter().setVisible(true));
    }
}
