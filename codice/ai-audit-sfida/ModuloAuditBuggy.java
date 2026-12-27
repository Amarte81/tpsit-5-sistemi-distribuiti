import com.google.gson.Gson;

import javax.swing.*;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

/**
 * FILE DIDATTICO INTENZIONALMENTE DIFETTOSO — Modulo T10 (Audit Codice IA)
 * Compila senza errori, ma contiene difetti subdoli di sicurezza, concorrenza Swing e rete!
 */
public class ModuloAuditBuggy {

    // BUG DIDATTICO #4 (Segreto hardcoded nel codice sorgente pronto a finire su GitHub pubblico!)
    private static final String SECRET_API_TOKEN = "PROD-SUPER-SECRET-TOKEN-998877";

    private final HttpClient client = HttpClient.newHttpClient();
    private final Gson gson = new Gson();

    static class RispostaAula {
        String codice;
        int soglia_co2;
    }

    public void caricaAulaSuLabel(String codiceAula, JLabel lblRisultato) {
        // Manca timeout di rete e manca validazione input / URL encoding
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost/smart-campus/api/aule.php?codice=" + codiceAula))
                .header("Authorization", "Bearer " + SECRET_API_TOKEN)
                .GET()
                .build();

        client.sendAsync(req, HttpResponse.BodyHandlers.ofString())
                .thenAccept(resp -> {
                    // Manca controllo resp.statusCode() == 200 e gestione null su JSON
                    RispostaAula dto = gson.fromJson(resp.body(), RispostaAula.class);

                    // BUG DIDATTICO #5 (Violazione Swing EDT: modifica diretta di JLabel dal thread HTTP!)
                    lblRisultato.setText("Aula " + dto.codice + " — soglia: " + dto.soglia_co2);
                });
    }
}
