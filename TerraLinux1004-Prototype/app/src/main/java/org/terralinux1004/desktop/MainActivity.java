package org.terralinux1004.desktop;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.*;
import android.opengl.GLSurfaceView;
import android.opengl.GLES20;
import android.util.Log;
import android.opengl.GLSurfaceView.EGLContextFactory;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import javax.microedition.khronos.opengles.GL10;
import javax.microedition.khronos.egl.EGL10;
import javax.microedition.khronos.egl.EGLDisplay;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.egl.EGLContext;
import javax.microedition.khronos.egl.EGLContext;

public class MainActivity extends Activity {
    private FrameLayout root;
    private LinearLayout panel;
    private TextView terminalOutput;
    private EditText commandInput;
    private boolean drawerVisible = false;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
                             WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().setStatusBarColor(Color.rgb(13,20,30));
        getWindow().setNavigationBarColor(Color.rgb(13,20,30));
        buildDesktop();
    }

    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + .5f); }
    private TextView text(String s, int size, int color) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(size);
        t.setTextColor(color); return t;
    }
    private GradientDrawable bg(int color, int radius) {
        GradientDrawable d = new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(radius)); return d;
    }

    private void buildDesktop() {
        root = new FrameLayout(this);
        root.setBackgroundColor(Color.rgb(13,20,30));
        GLSurfaceView gl = new GLSurfaceView(this);
        gl.setEGLContextFactory(new EGLContextFactory() {
            @Override public EGLContext createContext(EGL10 egl, EGLDisplay display, EGLConfig config) {
                // KHR_create_context: demande explicite d'OpenGL ES 3.1.
                int[] attrs31 = {0x3098, 3, 0x30FB, 1, EGL10.EGL_NONE};
                EGLContext ctx = egl.eglCreateContext(display, config, EGL10.EGL_NO_CONTEXT, attrs31);
                if (ctx == null || ctx == EGL10.EGL_NO_CONTEXT) {
                    int[] attrs30 = {0x3098, 3, EGL10.EGL_NONE};
                    ctx = egl.eglCreateContext(display, config, EGL10.EGL_NO_CONTEXT, attrs30);
                }
                return ctx;
            }
            @Override public void destroyContext(EGL10 egl, EGLDisplay display, EGLContext context) {
                egl.eglDestroyContext(display, context);
            }
        });
        gl.setEGLConfigChooser(8,8,8,8,16,0);
        gl.setRenderer(new DesktopRenderer());
        gl.setRenderMode(GLSurfaceView.RENDERMODE_CONTINUOUSLY);
        root.addView(gl, new FrameLayout.LayoutParams(-1,-1));

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(20), dp(28), dp(20), dp(16));
        FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(-1,-1);
        root.addView(content, cp);

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView brand = text("TERRA  /  LINUX 1004", 17, Color.WHITE);
        brand.setTypeface(Typeface.DEFAULT_BOLD);
        top.addView(brand, new LinearLayout.LayoutParams(0, dp(44), 1));
        TextView status = text("MALI  •  GLES", 11, Color.rgb(111,220,180));
        top.addView(status);
        content.addView(top);

        TextView welcome = text("Workspace", 27, Color.WHITE);
        welcome.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams wp = new LinearLayout.LayoutParams(-1, -2);
        wp.topMargin = dp(38); content.addView(welcome, wp);
        TextView sub = text("Prototype graphique Android · 800 × 1280", 12, 0xffaab7c6);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1,-2);
        sp.topMargin = dp(5); content.addView(sub, sp);

        LinearLayout tiles = new LinearLayout(this);
        tiles.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-1,0,1);
        tp.topMargin = dp(28); tp.bottomMargin = dp(18);
        content.addView(tiles,tp);
        addTile(tiles, "Terminal", "Console de démonstration", "›", v -> showTerminal());
        addTile(tiles, "Applications", "Ouvrir le lanceur TerraLinux", "▦", v -> toggleDrawer());
        addTile(tiles, "Graphics", "OpenGL ES · surface accélérée", "◇", v -> showInfo());

        LinearLayout nav = new LinearLayout(this);
        nav.setGravity(Gravity.CENTER);
        nav.setPadding(dp(8),dp(8),dp(8),dp(8));
        nav.setBackground(bg(0xee172333,18));
        Button home = navButton("⌂");
        Button apps = navButton("▦");
        Button term = navButton(">_");
        nav.addView(home, new LinearLayout.LayoutParams(0,dp(52),1));
        nav.addView(apps, new LinearLayout.LayoutParams(0,dp(52),1));
        nav.addView(term, new LinearLayout.LayoutParams(0,dp(52),1));
        home.setOnClickListener(v -> { hidePanel(); });
        apps.setOnClickListener(v -> toggleDrawer());
        term.setOnClickListener(v -> showTerminal());
        content.addView(nav);
        setContentView(root);
    }

    private Button navButton(String label) {
        Button b = new Button(this); b.setText(label); b.setTextColor(Color.WHITE);
        b.setTextSize(20); b.setAllCaps(false); b.setBackgroundColor(Color.TRANSPARENT); return b;
    }

    private void addTile(LinearLayout parent, String title, String detail, String glyph, View.OnClickListener click) {
        LinearLayout card = new LinearLayout(this);
        card.setGravity(Gravity.CENTER_VERTICAL); card.setPadding(dp(16),dp(12),dp(16),dp(12));
        card.setBackground(bg(0xee202e40,16));
        TextView icon = text(glyph,25,0xff65d6b1);
        card.addView(icon, new LinearLayout.LayoutParams(dp(42),-2));
        LinearLayout labels = new LinearLayout(this); labels.setOrientation(LinearLayout.VERTICAL);
        TextView h = text(title,16,Color.WHITE); h.setTypeface(Typeface.DEFAULT_BOLD);
        labels.addView(h); labels.addView(text(detail,11,0xffaab7c6));
        card.addView(labels,new LinearLayout.LayoutParams(0,-2,1));
        card.addView(text("›",24,0xffaab7c6));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1,dp(82)); p.bottomMargin=dp(12);
        parent.addView(card,p); card.setOnClickListener(click);
    }

    private void hidePanel() {
        if (panel != null) { root.removeView(panel); panel=null; }
        drawerVisible=false;
    }

    private void showPanel(String title) {
        hidePanel();
        panel = new LinearLayout(this); panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(16),dp(16),dp(16),dp(16)); panel.setBackground(bg(0xff111c2a,18));
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(-1, dp(520), Gravity.BOTTOM);
        p.setMargins(dp(10),0,dp(10),dp(10)); root.addView(panel,p);
        LinearLayout head = new LinearLayout(this); head.setGravity(Gravity.CENTER_VERTICAL);
        TextView h=text(title,18,Color.WHITE); h.setTypeface(Typeface.DEFAULT_BOLD);
        head.addView(h,new LinearLayout.LayoutParams(0,-2,1));
        Button close=navButton("×"); close.setOnClickListener(v -> hidePanel()); head.addView(close);
        panel.addView(head);
    }

    private void showTerminal() {
        showPanel("Terra Terminal  ·  demo");
        ScrollView scroll = new ScrollView(this);
        terminalOutput=text("TerraLinux1004 [prototype]\nAndroid host · no root\n\n$ help\nCommands: help, uname, gpu, clear\n",12,0xffbcebd9);
        terminalOutput.setTypeface(Typeface.MONOSPACE);
        scroll.addView(terminalOutput);
        panel.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout line=new LinearLayout(this); line.setGravity(Gravity.CENTER_VERTICAL);
        commandInput=new EditText(this); commandInput.setSingleLine(true);
        commandInput.setTextColor(Color.WHITE); commandInput.setHintTextColor(0xff8190a2);
        commandInput.setHint("commande (simulation)"); commandInput.setTextSize(13);
        line.addView(commandInput,new LinearLayout.LayoutParams(0,dp(52),1));
        Button run=navButton("RUN"); line.addView(run);
        run.setOnClickListener(v -> runCommand());
        commandInput.setOnEditorActionListener((v,a,e)->{runCommand(); return true;});
        panel.addView(line);
    }

    private void runCommand() {
        String c=commandInput.getText().toString().trim();
        if (c.length()==0) return;
        String out;
        if (c.equals("help")) out="help | uname | gpu | clear";
        else if (c.equals("uname")) out="TerraLinux1004 userspace / Android 6.0 host / arm64";
        else if (c.equals("gpu")) out="ARM Mali-T720 · EGL 1.4 · OpenGL ES 3.1 (host-reported)";
        else if (c.equals("clear")) { terminalOutput.setText(""); commandInput.setText(""); return; }
        else out="Commande non disponible dans ce terminal de démonstration.";
        terminalOutput.append("\n$ "+c+"\n"+out+"\n");
        commandInput.setText("");
    }

    private void toggleDrawer() {
        if (drawerVisible) { hidePanel(); return; }
        drawerVisible=true; showPanel("Applications");
        String[] apps={"Terminal","Fichiers (à venir)","Paramètres (à venir)","Informations graphiques"};
        for (String a: apps) {
            Button b=navButton("◇   "+a); b.setGravity(Gravity.CENTER_VERTICAL|Gravity.LEFT);
            panel.addView(b,new LinearLayout.LayoutParams(-1,dp(58)));
            b.setOnClickListener(v->{ if(a.equals("Terminal")) showTerminal(); else showInfo(); });
        }
    }

    private void showInfo() {
        showPanel("Informations graphiques");
        TextView info=text("Hôte Android 6.0 · API 23\nGPU détecté : ARM Mali-T720\nEGL : 1.4 Midgard r7p0\nOpenGL ES : 3.1 annoncé par SurfaceFlinger\n\nLe contexte GL de cette application est créé par GLSurfaceView. Vérifier la version effective dans le journal Android.",13,Color.WHITE);
        panel.addView(info);
    }

    private static class DesktopRenderer implements GLSurfaceView.Renderer {
        private int program;
        private final FloatBuffer vertices=ByteBuffer.allocateDirect(6*2*4).order(ByteOrder.nativeOrder()).asFloatBuffer();
        public void onSurfaceCreated(GL10 gl, javax.microedition.khronos.egl.EGLConfig config) {
            String vs="attribute vec2 p; void main(){ gl_Position=vec4(p,0.0,1.0); }";
            String fs="precision mediump float; void main(){ gl_FragColor=vec4(0.035,0.075,0.12,1.0); }";
            int v=shader(GLES20.GL_VERTEX_SHADER,vs), f=shader(GLES20.GL_FRAGMENT_SHADER,fs);
            program=GLES20.glCreateProgram(); GLES20.glAttachShader(program,v); GLES20.glAttachShader(program,f); GLES20.glLinkProgram(program);
            Log.i("TerraLinux1004", "GL_VERSION=" + GLES20.glGetString(GLES20.GL_VERSION));
            Log.i("TerraLinux1004", "GL_RENDERER=" + GLES20.glGetString(GLES20.GL_RENDERER));
        }
        private int shader(int type,String src) {
            int s=GLES20.glCreateShader(type); GLES20.glShaderSource(s,src); GLES20.glCompileShader(s); return s;
        }
        public void onSurfaceChanged(GL10 gl,int w,int h) { GLES20.glViewport(0,0,w,h); }
        public void onDrawFrame(GL10 gl) {
            GLES20.glClearColor(0.035f,0.075f,0.12f,1f); GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT);
        }
    }
}
