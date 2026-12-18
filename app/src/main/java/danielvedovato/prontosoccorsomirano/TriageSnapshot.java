package danielvedovato.prontosoccorsomirano;

import org.json.JSONException;
import org.json.JSONObject;

import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

final class TriageSnapshot {
    static final String HOSPITAL = "Pronto Soccorso Mirano";
    static final String[] CODES = {"rosso", "arancio", "giallo", "verde", "bianco"};
    static final long STALE_AFTER_MS = 5 * 60 * 1000L;
    final String updatedAt;
    final long updatedAtMillis;
    final int[] care = new int[CODES.length];
    final int[] waiting = new int[CODES.length];

    private TriageSnapshot(JSONObject hospital) throws JSONException {
        updatedAt = hospital.getString("ultimo_aggiornamento").trim();
        updatedAtMillis = parseTimestamp(updatedAt);
        JSONObject counts = hospital.getJSONObject("ricoveri");
        for (int i = 0; i < CODES.length; i++) {
            JSONObject category = counts.getJSONObject(CODES[i]);
            care[i] = count(category, "cura");
            waiting[i] = count(category, "attesa");
        }
    }

    static TriageSnapshot parse(String response) throws JSONException {
        return new TriageSnapshot(new JSONObject(response).getJSONObject(HOSPITAL));
    }

    static TriageSnapshot restore(String json) throws JSONException {
        return new TriageSnapshot(new JSONObject(json));
    }

    String serialize() throws JSONException {
        JSONObject counts = new JSONObject();
        for (int i = 0; i < CODES.length; i++) {
            counts.put(CODES[i], new JSONObject().put("cura", care[i]).put("attesa", waiting[i]));
        }
        return new JSONObject().put("ultimo_aggiornamento", updatedAt).put("ricoveri", counts).toString();
    }

    long totalCare() {
        long sum = 0;
        for (int n : care) sum += n;
        return sum;
    }

    long totalWaiting() {
        long sum = 0;
        for (int n : waiting) sum += n;
        return sum;
    }

    boolean isStale(long now) {
        return updatedAtMillis > now + 60_000 || now - updatedAtMillis > STALE_AFTER_MS;
    }

    private static int count(JSONObject category, String key) throws JSONException {
        String value = String.valueOf(category.get(key)).trim();
        if (!value.matches("[0-9]+")) throw new JSONException("Invalid count: " + key);
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new JSONException("Invalid count: " + key);
        }
    }

    private static long parseTimestamp(String value) throws JSONException {
        String[] patterns = {
            "yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd HH:mm",
            "dd/MM/yyyy HH:mm:ss", "dd/MM/yyyy HH:mm",
            "yyyy-MM-dd'T'HH:mm:ssXXX", "yyyy-MM-dd'T'HH:mm:ss"
        };
        for (String pattern : patterns) {
            SimpleDateFormat format = new SimpleDateFormat(pattern, Locale.ITALY);
            format.setLenient(false);
            format.setTimeZone(TimeZone.getTimeZone("Europe/Rome"));
            ParsePosition position = new ParsePosition(0);
            Date date = format.parse(value, position);
            if (date != null && position.getIndex() == value.length()) return date.getTime();
        }
        throw new JSONException("Invalid update timestamp");
    }
}
