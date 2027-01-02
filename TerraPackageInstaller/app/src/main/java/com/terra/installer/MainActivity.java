package com.terra.installer;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.os.Handler;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.Chronometer;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {

    private static final int APK_REQUEST = 100;
    private static final int PDF_REQUEST = 200;

    private LinearLayout root;
    private LinearLayout content;
    private Handler handler = new Handler();

    private TextView clockText;
    private Chronometer chronometer;
    private boolean clockRunning = false;

    private ExoPlayer radioPlayer;
    private EditText radioUrl;
    private TextView radioStatus;
    private TerraComputer3DView computer3DView;

    private final Runnable clockRunnable = new Runnable() {
        @Override
        public void run() {
            if (clockText != null) {
                SimpleDateFormat format =
                    new SimpleDateFormat("HH:mm:ss", Locale.getDefault());
                clockText.setText(format.format(new Date()));
                handler.postDelayed(this, 1000);
            }
        }
    };

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        showInterface();
    }

    private int dp(int value) {
        return (int) (value *
            getResources().getDisplayMetrics().density);
    }

    private TextView text(String value, int size) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(Color.rgb(35, 45, 55));
        t.setPadding(0, dp(8), 0, dp(8));
        return t;
    }

    private Button makeButton(String value) {
        Button b = new Button(this);
        b.setText(value);
        return b;
    }

    private void showInterface() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(8), dp(12), dp(8), dp(8));
        root.setBackgroundColor(Color.rgb(245, 247, 250));

        TextView title = text("TERRA PACKAGE INSTALLER", 21);
        title.setGravity(Gravity.CENTER);
        title.setTextColor(Color.rgb(25, 75, 120));
        root.addView(title);

        TextView subtitle =
            text("Gestionnaire d'applications Linux et Android", 12);
        subtitle.setGravity(Gravity.CENTER);
        root.addView(subtitle);

        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);

        addTab(tabs, "APK", 0);
        addTab(tabs, "DEB", 1);
        addTab(tabs, "PDF", 2);
        addTab(tabs, "HORLOGE", 3);
        addTab(tabs, "RADIO", 4);

        root.addView(tabs);

        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(8), dp(12), dp(8), dp(8));

        root.addView(content,
            new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        setContentView(root);
        showTab(0);
    }

    private void addTab(
        LinearLayout tabs, String name, final int index) {

        Button button = makeButton(name);
        button.setTextSize(10);
        button.setPadding(dp(2), 0, dp(2), 0);

        LinearLayout.LayoutParams params =
            new LinearLayout.LayoutParams(0, dp(48), 1);

        params.setMargins(dp(1), dp(4), dp(1), dp(4));
        tabs.addView(button, params);

        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showTab(index);
            }
        });
    }

    private void showTab(int index) {
        if (computer3DView != null) {
            computer3DView.onPause();
            computer3DView = null;
        }

        content.removeAllViews();

        if (index == 0) showApkTab();
        if (index == 1) showDebTab();
        if (index == 2) showPdfTab();
        if (index == 3) showClockTab();
        if (index == 4) showRadioTab();
    }

    private void showApkTab() {
        content.addView(text("INSTALLATEUR ANDROID", 20));
        content.addView(text(
            "Sélectionnez un fichier APK pour demander son installation.",
            14));

        Button install = makeButton("Sélectionner un fichier APK");
        content.addView(install);

        install.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectFile(APK_REQUEST);
            }
        });

        content.addView(text(
            "Android peut demander une autorisation d'installation.",
            12));

        content.addView(text("TERRA 3D COMPUTER", 19));

        TextView instruction = text(
            "Tournez la tour avec un doigt. Pincez pour zoomer.",
            12);
        content.addView(instruction);

        computer3DView = new TerraComputer3DView(this);

        content.addView(computer3DView,
            new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(280)));

        Button soundButton = makeButton("SON PC : ON");

        soundButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                boolean enabled = !computer3DView.isSoundEnabled();
                computer3DView.setSoundEnabled(enabled);
                soundButton.setText(
                    enabled ? "SON PC : ON" : "SON PC : OFF"
                );
            }
        });

        content.addView(soundButton);
    }

    private void showDebTab() {
        content.addView(text("GESTIONNAIRE DEB", 20));

        content.addView(text(
            "Les paquets Debian .deb ne peuvent pas être installés " +
            "directement dans Android comme des APK.",
            14));

        content.addView(text(
            "Une installation sera possible dans un environnement Debian " +
            "isolé, par exemple avec Termux et proot.",
            14));

        Button info =
            makeButton("Informations sur l'installation DEB");
        content.addView(info);

        info.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new AlertDialog.Builder(MainActivity.this)
                    .setTitle("Installation Debian")
                    .setMessage(
                        "L'installation native des paquets DEB nécessite " +
                        "un système Debian. Android ne possède pas dpkg " +
                        "ni APT par défaut. L'intégration d'un environnement " +
                        "Debian sera développée séparément.")
                    .setPositiveButton("Compris", null)
                    .show();
            }
        });
    }

    private void showPdfTab() {
        content.addView(text("LECTEUR PDF", 20));

        content.addView(text(
            "Sélectionnez un document PDF pour l'ouvrir avec " +
            "une application compatible installée sur votre appareil.",
            14));

        Button open = makeButton("Ouvrir un document PDF");
        content.addView(open);

        open.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectFile(PDF_REQUEST);
            }
        });
    }

    private void showClockTab() {
        content.addView(text("HORLOGE", 20));

        clockText = text("--:--:--", 38);
        clockText.setGravity(Gravity.CENTER);
        clockText.setTextColor(Color.rgb(25, 100, 160));
        content.addView(clockText);

        handler.removeCallbacks(clockRunnable);
        handler.post(clockRunnable);

        content.addView(text("CHRONOMÈTRE", 18));

        chronometer = new Chronometer(this);
        chronometer.setTextSize(26);
        chronometer.setGravity(Gravity.CENTER);
        content.addView(chronometer);

        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);

        Button start = makeButton("Démarrer");
        Button stop = makeButton("Arrêter");
        Button reset = makeButton("Réinitialiser");

        buttons.addView(start,
            new LinearLayout.LayoutParams(0, dp(50), 1));
        buttons.addView(stop,
            new LinearLayout.LayoutParams(0, dp(50), 1));
        buttons.addView(reset,
            new LinearLayout.LayoutParams(0, dp(50), 1));

        content.addView(buttons);

        start.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!clockRunning) {
                    chronometer.start();
                    clockRunning = true;
                }
            }
        });

        stop.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                chronometer.stop();
                clockRunning = false;
            }
        });

        reset.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                chronometer.stop();
                chronometer.setBase(
                    android.os.SystemClock.elapsedRealtime());
                clockRunning = false;
            }
        });
    }

    // ============================
    // RADIO INTERNET - MEDIA3
    // ============================

    private void showRadioTab() {
        content.addView(text("TERRA RADIO", 24));

        TextView description =
            text("Lecteur de radio Internet", 14);
        content.addView(description);

        TextView stationTitle =
            text("ADRESSE DU FLUX RADIO", 14);
        content.addView(stationTitle);

        radioUrl = new EditText(this);
        radioUrl.setSingleLine(true);
        radioUrl.setTextSize(13);
        radioUrl.setText("https://icecast.radiofrance.fr/francemusique-midfi.mp3?id=openapi");
        radioUrl.setInputType(
            android.text.InputType.TYPE_CLASS_TEXT |
            android.text.InputType.TYPE_TEXT_VARIATION_URI);

        content.addView(radioUrl,
            new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(55)));

        radioStatus = text("État : En attente d'une station", 14);
        radioStatus.setTextColor(Color.rgb(25, 100, 160));
        content.addView(radioStatus);

        Button play = makeButton("▶ LIRE LA RADIO");
        content.addView(play);

        Button pause = makeButton("Ⅱ PAUSE");
        content.addView(pause);

        Button stop = makeButton("■ ARRÊTER");
        content.addView(stop);

        play.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                playRadio();
            }
        });

        pause.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (radioPlayer != null) {
                    radioPlayer.pause();
                    setRadioStatus("Radio en pause");
                }
            }
        });

        stop.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (radioPlayer != null) {
                    radioPlayer.stop();
                    radioPlayer.clearMediaItems();
                    setRadioStatus("Radio arrêtée");
                }
            }
        });

        content.addView(text(
            "Collez une URL de flux audio MP3, AAC ou HLS (.m3u8).",
            12));
    }

    private void playRadio() {
        if (radioUrl == null) return;

        String address =
            radioUrl.getText().toString().trim();

        if (address.isEmpty()) {
            Toast.makeText(this,
                "Saisissez une adresse radio.",
                Toast.LENGTH_LONG).show();
            return;
        }

        Uri uri = Uri.parse(address);
        String scheme = uri.getScheme();

        if (scheme == null ||
            !(scheme.equalsIgnoreCase("http") ||
              scheme.equalsIgnoreCase("https"))) {

            Toast.makeText(this,
                "L'adresse doit commencer par http:// ou https://",
                Toast.LENGTH_LONG).show();
            return;
        }

        try {
            if (radioPlayer == null) {
                radioPlayer = new ExoPlayer.Builder(this).build();

                radioPlayer.addListener(new Player.Listener() {

                    @Override
                    public void onPlaybackStateChanged(int state) {
                        if (state == Player.STATE_BUFFERING) {
                            setRadioStatus("Connexion à la radio...");
                        } else if (state == Player.STATE_READY) {
                            setRadioStatus("Radio prête");
                        } else if (state == Player.STATE_ENDED) {
                            setRadioStatus("Lecture terminée");
                        } else if (state == Player.STATE_IDLE) {
                            setRadioStatus("En attente");
                        }
                    }

                    @Override
                    public void onIsPlayingChanged(boolean playing) {
                        if (playing) {
                            setRadioStatus("Radio en lecture");
                        }
                    }

                    @Override
                    public void onPlayerError(PlaybackException error) {
                        setRadioStatus(
                            "Erreur : flux indisponible ou incompatible");
                    }
                });
            }

            MediaItem mediaItem = MediaItem.fromUri(uri);

            radioPlayer.setMediaItem(mediaItem);
            radioPlayer.prepare();
            radioPlayer.play();

            setRadioStatus("Connexion en cours...");

        } catch (Exception e) {
            setRadioStatus("Impossible de démarrer la radio");

            Toast.makeText(this,
                "Erreur de lecture radio : " + e.getMessage(),
                Toast.LENGTH_LONG).show();
        }
    }

    private void setRadioStatus(String message) {
        if (radioStatus != null) {
            radioStatus.setText("État : " + message);
        }
    }

    private void selectFile(int request) {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType(request == PDF_REQUEST ?
            "application/pdf" :
            "application/vnd.android.package-archive");
        intent.addCategory(Intent.CATEGORY_OPENABLE);

        try {
            startActivityForResult(intent, request);
        } catch (Exception e) {
            Toast.makeText(this,
                "Impossible d'ouvrir le sélecteur de fichiers.",
                Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onActivityResult(
        int request, int result, Intent data) {

        super.onActivityResult(request, result, data);

        if (result != RESULT_OK || data == null) return;

        Uri uri = data.getData();
        if (uri == null) return;

        if (request == APK_REQUEST) {
            installApk(uri);
        }

        if (request == PDF_REQUEST) {
            openPdf(uri);
        }
    }

    private void installApk(Uri uri) {
        if (Build.VERSION.SDK_INT >= 26) {
            if (!getPackageManager().canRequestPackageInstalls()) {
                Intent settings = new Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:" + getPackageName()));

                startActivity(settings);

                Toast.makeText(this,
                    "Autorisez les installations puis sélectionnez à nouveau l'APK.",
                    Toast.LENGTH_LONG).show();
                return;
            }
        }

        try {
            Intent install = new Intent(Intent.ACTION_INSTALL_PACKAGE);
            install.setDataAndType(
                uri, "application/vnd.android.package-archive");
            install.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(install);
        } catch (Exception e) {
            Toast.makeText(this,
                "Impossible de lancer l'installation APK.",
                Toast.LENGTH_LONG).show();
        }
    }

    private void openPdf(Uri uri) {
        try {
            Intent view = new Intent(Intent.ACTION_VIEW);
            view.setDataAndType(uri, "application/pdf");
            view.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(view, "Ouvrir le PDF"));
        } catch (Exception e) {
            Toast.makeText(this,
                "Aucune application compatible PDF n'a été trouvée.",
                Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onPause() {
        if (computer3DView != null) {
            computer3DView.onPause();
        }
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (computer3DView != null) {
            computer3DView.onResume();
        }
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(clockRunnable);

        if (radioPlayer != null) {
            radioPlayer.release();
            radioPlayer = null;
        }

        super.onDestroy();
    }
}
