package danielvedovato.prontosoccorsomirano;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.net.Uri;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

public class InfoActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_info);
        SystemBarInsets.apply(getWindow(), findViewById(android.R.id.content));

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Informazioni");

            if (toolbar.getNavigationIcon() != null) toolbar.getNavigationIcon().setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_ATOP);

        }

        toolbar.setNavigationOnClickListener(v -> finish());

        TextView appName = findViewById(R.id.app_name);
        appName.setText(getString(R.string.app_name));

        TextView appVersion = findViewById(R.id.app_version);
        try {
            String versionName = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
            appVersion.setText("Versione " + versionName);
        } catch (Exception e) {
            appVersion.setText("Versione non disponibile");
        }

        TextView appDescription = findViewById(R.id.app_description);
        appDescription.setText(getString(R.string.app_description));

        TextView appWebsite = findViewById(R.id.app_website);
        appWebsite.setOnClickListener(v -> {
            Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.danielvedovato.it"));
            startActivity(browserIntent);
        });

        findViewById(R.id.privacy_policy).setOnClickListener(v ->
                startActivity(new Intent(Intent.ACTION_VIEW,
                        Uri.parse(getString(R.string.privacy_policy_url)))));
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
