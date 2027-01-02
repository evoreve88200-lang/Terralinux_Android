package com.terralinux.vm;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;

public class MainActivity extends Activity {

    private static final int PICK_ISO = 100;
    private TextView status;
    private VncCanvasView vncView;
    private QemuEngine qemuEngine;
    private String localIsoPath = null;
    private EditText hiddenKeyboardInput;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        qemuEngine = new QemuEngine(this);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER_HORIZONTAL);
        layout.setPadding(12, 12, 12, 12);
        layout.setBackgroundColor(0xFF101820);

        status = new TextView(this);
        status.setText("TerraLinux · SliTaz 5.1 (Prêt)");
        status.setTextColor(0xFFFFFFFF);
        status.setTextSize(14);
        status.setPadding(0, 4, 0, 8);

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        btnRow.setGravity(Gravity.CENTER);

        Button importButton = new Button(this);
        importButton.setText("ISO");
        importButton.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.setType("*/*");
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(intent, PICK_ISO);
        });

        Button startButton = new Button(this);
        startButton.setText("DÉMARRER");
        startButton.setOnClickListener(v -> startQemu());

        Button kbdButton = new Button(this);
        kbdButton.setText("CLAVIER");
        kbdButton.setOnClickListener(v -> toggleVirtualKeyboard());

        Button enterButton = new Button(this);
        enterButton.setText("ENTRÉE");
        enterButton.setOnClickListener(v -> vncView.sendKey(0xFF0D));

        Button escButton = new Button(this);
        escButton.setText("ESC");
        escButton.setOnClickListener(v -> vncView.sendKey(0xFF1B));

        Button upButton = new Button(this);
        upButton.setText("↑");
        upButton.setOnClickListener(v -> vncView.sendKey(0xFF52));

        Button downButton = new Button(this);
        downButton.setText("↓");
        downButton.setOnClickListener(v -> vncView.sendKey(0xFF54));

        btnRow.addView(importButton);
        btnRow.addView(startButton);
        btnRow.addView(kbdButton);
        btnRow.addView(enterButton);
        btnRow.addView(escButton);
        btnRow.addView(upButton);
        btnRow.addView(downButton);

        // Champ invisible relié au clavier virtuel Android
        hiddenKeyboardInput = new EditText(this);
        hiddenKeyboardInput.setLayoutParams(new LinearLayout.LayoutParams(1, 1));
        hiddenKeyboardInput.setAlpha(0f);
        hiddenKeyboardInput.setOnKeyListener((v, keyCode, event) -> {
            if (event.getAction() == KeyEvent.ACTION_DOWN) {
                if (keyCode == KeyEvent.KEYCODE_DEL) {
                    vncView.sendKey(0xFF08); // BackSpace
                    return true;
                } else if (keyCode == KeyEvent.KEYCODE_ENTER) {
                    vncView.sendKey(0xFF0D); // Return
                    return true;
                } else if (keyCode == KeyEvent.KEYCODE_TAB) {
                    vncView.sendKey(0xFF09); // Tab
                    return true;
                }
            }
            return false;
        });

        hiddenKeyboardInput.addTextChangedListener(new TextWatcher() {
            private boolean selfChange = false;
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (selfChange || s.length() == 0) return;
                for (int i = 0; i < s.length(); i++) {
                    char c = s.charAt(i);
                    if (c == '\n') {
                        vncView.sendKey(0xFF0D);
                    } else {
                        vncView.sendKey((int) c);
                    }
                }
                selfChange = true;
                hiddenKeyboardInput.setText("");
                selfChange = false;
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        vncView = new VncCanvasView(this);
        LinearLayout.LayoutParams vncParams = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1.0f
        );
        vncParams.topMargin = 8;
        vncView.setLayoutParams(vncParams);

        layout.addView(status);
        layout.addView(btnRow);
        layout.addView(hiddenKeyboardInput);
        layout.addView(vncView);

        setContentView(layout);
    }

    private void toggleVirtualKeyboard() {
        hiddenKeyboardInput.requestFocus();
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.showSoftInput(hiddenKeyboardInput, InputMethodManager.SHOW_FORCED);
        }
    }

    private void startQemu() {
        status.setText("Démarrage de SliTaz 5.1...");
        new Thread(() -> {
            try {
                Process process = qemuEngine.startVm(localIsoPath, 512);
                vncView.connectLocal();
                runOnUiThread(() -> status.setText("SliTaz 5.1 · Écran VNC actif"));

                BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
                String line;
                String lastErr = "";
                while ((line = reader.readLine()) != null) {
                    if (!line.startsWith("WARNING: linker")) {
                        lastErr = line;
                        final String msg = line;
                        runOnUiThread(() -> status.setText(msg));
                    }
                }
                int code = process.waitFor();
                final String finalMsg = "QEMU arrêté (code " + code + ") " + lastErr;
                runOnUiThread(() -> status.setText(finalMsg));
            } catch (Exception e) {
                runOnUiThread(() -> status.setText("Erreur : " + e.getMessage()));
            }
        }).start();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_ISO && resultCode == RESULT_OK && data != null) {
            Uri uri = data.getData();
            status.setText("Importation de l'ISO...");
            new Thread(() -> {
                try {
                    File dest = new File(getFilesDir(), "slitaz.iso");
                    try (InputStream in = getContentResolver().openInputStream(uri);
                         FileOutputStream out = new FileOutputStream(dest)) {
                        byte[] buf = new byte[16384];
                        int len;
                        while ((len = in.read(buf)) > 0) {
                            out.write(buf, 0, len);
                        }
                    }
                    localIsoPath = dest.getAbsolutePath();
                    runOnUiThread(() -> {
                        status.setText("ISO prête : slitaz.iso");
                        Toast.makeText(this, "ISO importée", Toast.LENGTH_SHORT).show();
                    });
                } catch (Exception e) {
                    runOnUiThread(() -> status.setText("Erreur import : " + e.getMessage()));
                }
            }).start();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        vncView.disconnect();
        qemuEngine.stopVm();
    }
}
