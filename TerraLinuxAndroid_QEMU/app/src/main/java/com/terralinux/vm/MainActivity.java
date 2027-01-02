package com.terralinux.vm;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {

    private static final int PICK_ISO = 100;
    private TextView status;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        layout.setPadding(28, 28, 28, 28);
        layout.setBackgroundColor(0xFF101820);

        TextView title = new TextView(this);
        title.setText("TerraLinux");
        title.setTextSize(32);
        title.setTextColor(0xFFFFFFFF);
        title.setGravity(Gravity.CENTER);

        TextView subtitle = new TextView(this);
        subtitle.setText("SliTaz Linux 5.1 · QEMU TCG");
        subtitle.setTextColor(0xFFB0BEC5);
        subtitle.setTextSize(15);
        subtitle.setGravity(Gravity.CENTER);

        status = new TextView(this);
        status.setText("Machine virtuelle non démarrée");
        status.setTextColor(0xFFFFFFFF);
        status.setPadding(0, 30, 0, 30);

        Button importButton = new Button(this);
        importButton.setText("IMPORTER ISO");

        importButton.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.setType("*/*");
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(intent, PICK_ISO);
        });

        Button startButton = new Button(this);
        startButton.setText("DÉMARRER SLITAZ");

        startButton.setOnClickListener(v -> {
            Toast.makeText(
                this,
                "Moteur QEMU Android à intégrer",
                Toast.LENGTH_LONG
            ).show();
        });

        layout.addView(title);
        layout.addView(subtitle);
        layout.addView(status);
        layout.addView(importButton);
        layout.addView(startButton);

        setContentView(layout);
    }

    @Override
    protected void onActivityResult(
        int requestCode, int resultCode, Intent data
    ) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == PICK_ISO &&
            resultCode == RESULT_OK &&
            data != null) {

            Uri uri = data.getData();

            getContentResolver().takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            );

            status.setText("ISO sélectionnée : " + uri.getLastPathSegment());
        }
    }
}
