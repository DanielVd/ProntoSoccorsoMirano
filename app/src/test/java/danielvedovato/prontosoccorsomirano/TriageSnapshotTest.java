package danielvedovato.prontosoccorsomirano;

import org.json.JSONException;
import org.json.JSONObject;
import org.junit.Test;
import static org.junit.Assert.*;

public class TriageSnapshotTest {
    private JSONObject payload() throws JSONException {
        JSONObject counts = new JSONObject();
        for (String code : TriageSnapshot.CODES) {
            counts.put(code, new JSONObject().put("cura", "2").put("attesa", 3));
        }
        return new JSONObject().put(TriageSnapshot.HOSPITAL,
                new JSONObject().put("ultimo_aggiornamento", "2026-12-16 17:00:00")
                        .put("ricoveri", counts));
    }

    @Test
    public void totalsAndRoundTrip() throws JSONException {
        TriageSnapshot snapshot = TriageSnapshot.parse(payload().toString());
        assertEquals(10, snapshot.totalCare());
        assertEquals(15, snapshot.totalWaiting());
        TriageSnapshot restored = TriageSnapshot.restore(snapshot.serialize());
        assertArrayEquals(snapshot.care, restored.care);
        assertArrayEquals(snapshot.waiting, restored.waiting);
        assertEquals(snapshot.updatedAtMillis, restored.updatedAtMillis);
    }

    @Test
    public void includesOrangeInObservedApiShape() throws JSONException {
        JSONObject json = payload();
        JSONObject counts = json.getJSONObject(TriageSnapshot.HOSPITAL).getJSONObject("ricoveri");
        int[] values = {0, 1, 3, 4, 5};
        for (int i = 0; i < values.length; i++) {
            counts.put(TriageSnapshot.CODES[i], new JSONObject().put("cura", String.valueOf(values[i])).put("attesa", "0"));
        }
        TriageSnapshot snapshot = TriageSnapshot.parse(json.toString());
        assertEquals(1, snapshot.care[1]);
        assertEquals(13, snapshot.totalCare());
        assertEquals(0, snapshot.totalWaiting());
    }

    @Test
    public void zeroIsValid() throws JSONException {
        JSONObject json = payload();
        json.getJSONObject(TriageSnapshot.HOSPITAL).getJSONObject("ricoveri")
                .put("rosso", new JSONObject().put("cura", 0).put("attesa", 0));
        TriageSnapshot snapshot = TriageSnapshot.parse(json.toString());
        assertEquals(0, snapshot.care[0]);
        assertEquals(0, snapshot.waiting[0]);
    }

    @Test(expected = JSONException.class)
    public void missingCategoryIsNotZero() throws JSONException {
        JSONObject json = payload();
        json.getJSONObject(TriageSnapshot.HOSPITAL).getJSONObject("ricoveri").remove("arancio");
        TriageSnapshot.parse(json.toString());
    }

    @Test(expected = JSONException.class)
    public void invalidCountRejected() throws JSONException {
        JSONObject json = payload();
        json.getJSONObject(TriageSnapshot.HOSPITAL).getJSONObject("ricoveri")
                .getJSONObject("verde").put("cura", -1);
        TriageSnapshot.parse(json.toString());
    }

    @Test(expected = JSONException.class)
    public void invalidTimestampRejected() throws JSONException {
        JSONObject json = payload();
        json.getJSONObject(TriageSnapshot.HOSPITAL).put("ultimo_aggiornamento", "unknown");
        TriageSnapshot.parse(json.toString());
    }

    @Test
    public void detectsStaleAndFutureData() throws JSONException {
        TriageSnapshot snapshot = TriageSnapshot.parse(payload().toString());
        assertFalse(snapshot.isStale(snapshot.updatedAtMillis));
        assertTrue(snapshot.isStale(snapshot.updatedAtMillis + 300_001));
        assertTrue(snapshot.isStale(snapshot.updatedAtMillis - 60_001));
    }
}
