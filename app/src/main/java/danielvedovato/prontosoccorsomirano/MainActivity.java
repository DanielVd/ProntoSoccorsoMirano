package danielvedovato.prontosoccorsomirano;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.AnimationUtils;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONException;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

public class MainActivity extends AppCompatActivity {
    private static final long UPDATE_INTERVAL_MS = 60_000L;
    private static final String API_URL = "https://www.danielvedovato.it/api/statoPS.php";
    private static final OkHttpClient CLIENT = new OkHttpClient.Builder()
            .callTimeout(20, TimeUnit.SECONDS).build();

    private static final int[][] ROW_IDS = {
            {R.id.red_total, R.id.red_care, R.id.red_waiting, R.id.red_bar_care, R.id.red_bar_waiting},
            {R.id.orange_total, R.id.orange_care, R.id.orange_waiting, R.id.orange_bar_care, R.id.orange_bar_waiting},
            {R.id.yellow_total, R.id.yellow_care, R.id.yellow_waiting, R.id.yellow_bar_care, R.id.yellow_bar_waiting},
            {R.id.green_total, R.id.green_care, R.id.green_waiting, R.id.green_bar_care, R.id.green_bar_waiting},
            {R.id.white_total, R.id.white_care, R.id.white_waiting, R.id.white_bar_care, R.id.white_bar_waiting}
    };

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable periodicRefresh = this::refresh;
    private ImageButton refreshIcon;
    private TriageSnapshot snapshot;
    private Call pendingCall;
    private boolean active;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        SystemBarInsets.apply(getWindow(), findViewById(android.R.id.content));

        refreshIcon = findViewById(R.id.refreshIcon);
        refreshIcon.setOnClickListener(v -> refresh());
        findViewById(R.id.helpIcon).setOnClickListener(v ->
                startActivity(new Intent(this, InfoActivity.class)));

        String cached = getPreferences(MODE_PRIVATE).getString("snapshot", null);
        if (cached != null) {
            try {
                snapshot = TriageSnapshot.restore(cached);
            } catch (JSONException ignored) {
                getPreferences(MODE_PRIVATE).edit().remove("snapshot").apply();
            }
        }
        render(snapshot == null ? R.string.loading : R.string.stale);
    }

    @Override
    protected void onResume() {
        super.onResume();
        active = true;
        refresh();
    }

    @Override
    protected void onPause() {
        active = false;
        handler.removeCallbacks(periodicRefresh);
        if (pendingCall != null) {
            pendingCall.cancel();
            pendingCall = null;
        }
        refreshIcon.clearAnimation();
        refreshIcon.setEnabled(true);
        super.onPause();
    }

    private void refresh() {
        if (!active || pendingCall != null) return;
        handler.removeCallbacks(periodicRefresh);
        render(snapshot == null ? R.string.loading : R.string.checking_previous);
        refreshIcon.setEnabled(false);
        refreshIcon.startAnimation(AnimationUtils.loadAnimation(this, R.anim.rotate));

        Request request = new Request.Builder()
                .url(API_URL)
                .header("User-Agent", "Pronto Soccorso Mirano - 1.4")
                .build();
        pendingCall = CLIENT.newCall(request);
        pendingCall.enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                handler.post(() -> complete(call, null));
            }

            @Override
            public void onResponse(Call call, Response response) {
                TriageSnapshot next = null;
                try (Response result = response) {
                    ResponseBody body = result.body();
                    if (result.isSuccessful() && body != null) {
                        next = TriageSnapshot.parse(body.string());
                    }
                } catch (IOException | JSONException ignored) {
                }
                TriageSnapshot parsed = next;
                handler.post(() -> complete(call, parsed));
            }
        });
    }

    private void complete(Call call, TriageSnapshot next) {
        if (!active || pendingCall != call) return;
        pendingCall = null;
        refreshIcon.clearAnimation();
        refreshIcon.setEnabled(true);
        if (next != null && (snapshot == null || next.updatedAtMillis >= snapshot.updatedAtMillis)) {
            snapshot = next;
            try {
                getPreferences(MODE_PRIVATE).edit().putString("snapshot", snapshot.serialize()).apply();
            } catch (JSONException ignored) {
            }
            render(snapshot.isStale(System.currentTimeMillis()) ? R.string.stale : R.string.available);
        } else {
            render(snapshot == null ? R.string.unavailable : R.string.stale);
        }
        handler.postDelayed(periodicRefresh, UPDATE_INTERVAL_MS);
    }

    private void render(int status) {
        setText(R.id.data_status, getString(status));
        if (snapshot == null) {
            setText(R.id.lastUpdated, getString(R.string.no_update));
            return;
        }
        setText(R.id.lastUpdated, getString(R.string.updated, snapshot.updatedAt));
        setText(R.id.summary_total, String.valueOf(snapshot.totalCare() + snapshot.totalWaiting()));
        setText(R.id.summary_care, String.valueOf(snapshot.totalCare()));
        setText(R.id.summary_waiting, String.valueOf(snapshot.totalWaiting()));
        for (int i = 0; i < ROW_IDS.length; i++) {
            int[] ids = ROW_IDS[i];
            int care = snapshot.care[i];
            int waiting = snapshot.waiting[i];
            long total = (long) care + waiting;
            setText(ids[0], String.valueOf(total));
            setText(ids[1], String.valueOf(care));
            setText(ids[2], String.valueOf(waiting));
            setWeight(ids[3], total == 0 ? 0f : (float) care / total);
            setWeight(ids[4], total == 0 ? 0f : (float) waiting / total);
        }
    }

    private void setText(int id, String value) {
        ((TextView) findViewById(id)).setText(value);
    }

    private void setWeight(int id, float weight) {
        View view = findViewById(id);
        LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) view.getLayoutParams();
        params.weight = weight;
        view.setLayoutParams(params);
    }
}
