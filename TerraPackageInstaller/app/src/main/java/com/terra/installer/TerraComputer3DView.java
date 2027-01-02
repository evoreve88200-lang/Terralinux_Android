package com.terra.installer;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Handler;
import android.os.Looper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class TerraComputer3DView extends View {

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

    // CAMERA : commandes conservées
    private float yaw = -0.55f;
    private float pitch = -0.18f;
    private float zoom = 1.35f;

    private float lastX, lastY;
    private float initialDistance;
    private float initialZoom;

    private boolean running = true;
    private long startTime = System.currentTimeMillis();
    private Handler audioHandler = new Handler(Looper.getMainLooper());
    private ToneGenerator toneGenerator;
    private boolean soundEnabled = true;
    private boolean pongAlternate = false;

    private final Runnable pongSound = new Runnable() {
        @Override
        public void run() {
            if (!running || !soundEnabled || toneGenerator == null) {
                return;
            }

            toneGenerator.startTone(
                pongAlternate
                    ? ToneGenerator.TONE_DTMF_1
                    : ToneGenerator.TONE_DTMF_5,
                65
            );

            pongAlternate = !pongAlternate;
            audioHandler.postDelayed(this, 2100);
        }
    };

    private void startRetroAudio() {
        if (!running || !soundEnabled) return;

        if (toneGenerator == null) {
            toneGenerator = new ToneGenerator(
                AudioManager.STREAM_MUSIC, 45
            );
        }

        audioHandler.removeCallbacks(pongSound);
        audioHandler.postDelayed(pongSound, 900);
    }

    private void stopRetroAudio() {
        audioHandler.removeCallbacks(pongSound);

        if (toneGenerator != null) {
            toneGenerator.release();
            toneGenerator = null;
        }
    }

    public void setSoundEnabled(boolean enabled) {
        soundEnabled = enabled;

        if (enabled) {
            startRetroAudio();
        } else {
            stopRetroAudio();
        }
    }

    public boolean isSoundEnabled() {
        return soundEnabled;
    }


    private static class Face {
        float depth;
        Path path;
        int color;
    }

    private static class Point {
        float x, y, z;
        Point(float x, float y, float z) {
            this.x=x; this.y=y; this.z=z;
        }
    }

    public TerraComputer3DView(Context context) {
        super(context);
        setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        setBackgroundColor(Color.rgb(17,22,32));
        setMinimumHeight(550);
        setMinimumWidth(550);
    }

    public void onPause() {
        running = false;
        stopRetroAudio();
        invalidate();
    }

    public void onResume() {
        running = true;
        startRetroAudio();
        invalidate();
    }

    // Transformation 3D
    private Point transform(float x, float y, float z) {

        float cy=(float)Math.cos(yaw);
        float sy=(float)Math.sin(yaw);
        float cp=(float)Math.cos(pitch);
        float sp=(float)Math.sin(pitch);

        float rx=x*cy-z*sy;
        float rz=x*sy+z*cy;

        float ry=y*cp-rz*sp;
        float depth=y*sp+rz*cp;

        return new Point(rx,ry,depth);
    }

    private Point project(float x,float y,float z,
                          float scale,float cx,float cy) {

        Point t=transform(x,y,z);

        float perspective=650f/(650f-t.z);

        return new Point(
            cx+t.x*scale*perspective,
            cy+t.y*scale*perspective,
            t.z
        );
    }

    private void polygon(Canvas c, Point[] pts, int color) {

        Path path=new Path();

        path.moveTo(pts[0].x,pts[0].y);

        for(int i=1;i<pts.length;i++)
            path.lineTo(pts[i].x,pts[i].y);

        path.close();

        p.setColor(color);
        p.setStyle(Paint.Style.FILL);
        c.drawPath(path,p);

        p.setColor(0xFF393B40);
        p.setStrokeWidth(1.2f);
        p.setStyle(Paint.Style.STROKE);
        c.drawPath(path,p);
        p.setStyle(Paint.Style.FILL);
    }

    // Dessin d'un véritable volume en perspective
    private void box(Canvas c,float x,float y,float z,
                     float w,float h,float d,
                     int color,float scale,float cx,float cy) {

        float[][] v={
            {x-w/2,y-h/2,z-d/2},
            {x+w/2,y-h/2,z-d/2},
            {x-w/2,y+h/2,z-d/2},
            {x+w/2,y+h/2,z-d/2},
            {x-w/2,y-h/2,z+d/2},
            {x+w/2,y-h/2,z+d/2},
            {x-w/2,y+h/2,z+d/2},
            {x+w/2,y+h/2,z+d/2}
        };

        int[][] faces={
            {0,1,3,2},
            {4,6,7,5},
            {0,2,6,4},
            {1,5,7,3},
            {0,4,5,1},
            {2,3,7,6}
        };

        int[] shades={
            0xFFE0D5BB,
            0xFF8F897B,
            0xFFC7BBA1,
            0xFFAAA18D,
            0xFFECE1C8,
            0xFF77766E
        };

        List<Face> list=new ArrayList<>();

        Point[] projected=new Point[8];

        for(int i=0;i<8;i++)
            projected[i]=project(v[i][0],v[i][1],v[i][2],
                                 scale,cx,cy);

        for(int i=0;i<6;i++) {

            Face f=new Face();
            f.path=new Path();

            float depth=0;

            for(int j=0;j<4;j++) {

                Point q=projected[faces[i][j]];

                if(j==0) f.path.moveTo(q.x,q.y);
                else f.path.lineTo(q.x,q.y);

                depth+=q.z;
            }

            f.path.close();
            f.depth=depth/4;

            int shade=shades[i];
            int r=Color.red(shade);
            int g=Color.green(shade);
            int b=Color.blue(shade);

            f.color=Color.rgb(
                Math.min(255,(int)(r*(0.78f+i*0.045f))),
                Math.min(255,(int)(g*(0.78f+i*0.045f))),
                Math.min(255,(int)(b*(0.78f+i*0.045f)))
            );

            list.add(f);
        }

        Collections.sort(list,new Comparator<Face>() {
            @Override
            public int compare(Face a,Face b) {
                return Float.compare(b.depth,a.depth);
            }
        });

        for(Face f:list) {
            p.setColor(f.color);
            p.setStyle(Paint.Style.FILL);
            c.drawPath(f.path,p);

            p.setColor(0xFF49463F);
            p.setStrokeWidth(1.1f);
            p.setStyle(Paint.Style.STROKE);
            c.drawPath(f.path,p);
        }

        p.setStyle(Paint.Style.FILL);
    }

    private void plane(Canvas c,float x,float y,float z,
                       float w,float h,int color,
                       float scale,float cx,float cy) {

        Point[] pts={
            project(x-w/2,y-h/2,z,scale,cx,cy),
            project(x+w/2,y-h/2,z,scale,cx,cy),
            project(x+w/2,y+h/2,z,scale,cx,cy),
            project(x-w/2,y+h/2,z,scale,cx,cy)
        };

        polygon(c,pts,color);
    }

    private void label(Canvas c,String s,float x,float y,float z,
                       float scale,float cx,float cy,int color) {

        Point pt=project(x,y,z,scale,cx,cy);

        p.setColor(color);
        p.setTextSize(Math.max(8,11*scale));
        p.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        c.drawText(s,pt.x,pt.y,p);
    }

    private void cable(Canvas c,float x1,float y1,float z1,
                       float x2,float y2,float z2,
                       float scale,float cx,float cy,int color) {

        Point a=project(x1,y1,z1,scale,cx,cy);
        Point b=project(x2,y2,z2,scale,cx,cy);

        p.setColor(color);
        p.setStrokeWidth(Math.max(2,3*scale));
        p.setStyle(Paint.Style.STROKE);
        c.drawLine(a.x,a.y,b.x,b.y,p);
        p.setStyle(Paint.Style.FILL);
    }

    // Ventilateur 3D avec rotation dans son plan local
    private void fan(Canvas c,float x,float y,float z,
                     float radius,float scale,float cx,float cy) {

        Point center = project(x,y,z,scale,cx,cy);

        float r = radius;

        p.setColor(0xFF20252C);
        c.drawCircle(center.x,center.y,r*scale,p);

        p.setColor(0xFF777F89);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(2,3*scale));
        c.drawCircle(center.x,center.y,r*0.9f*scale,p);
        p.setStyle(Paint.Style.FILL);

        float time = (System.currentTimeMillis()-startTime)*0.004f;

        for(int i=0;i<4;i++) {

            float angle = time + i*(float)Math.PI/2;

            float ex = x + (float)Math.cos(angle)*r*0.7f;
            float ey = y + (float)Math.sin(angle)*r*0.7f;

            Point end = project(ex,ey,z,scale,cx,cy);

            p.setColor(0xFFADB8C2);
            p.setStrokeWidth(Math.max(2,5*scale));

            c.drawLine(center.x,center.y,end.x,end.y,p);
        }

        p.setColor(Color.DKGRAY);
        c.drawCircle(center.x,center.y,r*0.15f*scale,p);
    }

    // Ecran CRT animé
    private void monitor(Canvas c,float scale,float cx,float cy) {

        c.save();
        c.translate(0, 150 * scale);

        box(c,-175,-155,-15,205,160,115,
            0xFFBDB39C,scale,cx,cy);

        box(c,-175,-155,47,181,137,8,
            0xFF25282B,scale,cx,cy);

        plane(c,-175,-155,53,165,117,
              0xFF07152A,scale,cx,cy);

        long elapsed=System.currentTimeMillis()-startTime;
        int stage=(int)((elapsed/3500)%4);

        int blue=0xFF071B42;

        plane(c,-175,-155,54,165,117,blue,scale,cx,cy);

        if(stage==0) {

            label(c,"TERRA BIOS", -235,-130,56,
                  scale,cx,cy,Color.WHITE);

            label(c,"Memory Test OK", -235,-105,56,
                  scale,cx,cy,0xFF8CFF8C);

            label(c,"Starting Windows 2000...",
                  -235,-80,56,scale,cx,cy,Color.WHITE);

        } else if(stage==1) {

            label(c,"Microsoft Windows 2000",
                  -235,-130,56,scale,cx,cy,Color.WHITE);

            label(c,"Loading system files...",
                  -235,-105,56,scale,cx,cy,0xFF8CFF8C);

            plane(c,-175,-85,56,105,5,
                  0xFFBBBBBB,scale,cx,cy);

            plane(c,-175,-85,57,Math.max(3,(elapsed/25)%105),
                  3,0xFF35B7FF,scale,cx,cy);

        } else {

            // Bureau Windows 2000
            plane(c,-175,-155,55,165,117,
                  0xFF008080,scale,cx,cy);

            plane(c,-175,-120,56,165,10,
                  0xFFC5C5C5,scale,cx,cy);

            plane(c,-175,-95,57,165,8,
                  0xFF202080,scale,cx,cy);

            label(c,"Windows 2000",
                  -230,-135,57,scale,cx,cy,Color.WHITE);

            label(c,"My Computer",
                  -230,-105,57,scale,cx,cy,Color.WHITE);

            label(c,"Recycle Bin",
                  -230,-75,57,scale,cx,cy,Color.WHITE);

            label(c,"TERRA SYSTEM",
                  -140,-85,57,scale,cx,cy,Color.YELLOW);

            // Fenêtre ouverte
            plane(c,-150,-145,58,95,55,
                  0xFFD8D8D8,scale,cx,cy);

            plane(c,-150,-123,59,95,9,
                  0xFF000080,scale,cx,cy);

            label(c,"Welcome",
                  -190,-120,60,scale,cx,cy,Color.WHITE);

            label(c,"Terra Computer 2000",
                  -190,-140,60,scale,cx,cy,Color.BLACK);

            // Curseur animé
            float cursorX=-110+(float)Math.sin(elapsed*0.001)*35;
            plane(c,cursorX,-150,61,3,9,
                  Color.WHITE,scale,cx,cy);
        }

        // Voyant CRT
        Point led=project(-95,-225,53,scale,cx,cy);

        p.setColor(0xFF42E879);
        c.drawCircle(led.x,led.y,Math.max(2,3*scale),p);

        // Pied du moniteur
        box(c,-175,-40,-10,65,70,50,
            0xFFAAA18D,scale,cx,cy);

        box(c,-175,-10,-5,105,12,65,
            0xFFD4C8AD,scale,cx,cy);

        c.restore();
    }

    private void drawComputer(Canvas c,float scale,
                              float cx,float cy) {

        // Boîtier ouvert
        box(c,95,5,-10,190,275,145,
            0xFFB8AD94,scale,cx,cy);

        // Panneau latéral retiré
        box(c,260,5,35,12,270,150,
            0xFFBDB39B,scale,cx,cy);

        label(c,"SIDE PANEL",260,-145,40,
              scale,cx,cy,Color.WHITE);

        // Fond de carte mère
        box(c,90,-5,65,160,215,7,
            0xFF234A38,scale,cx,cy);

        // Circuits carte mère
        for(int i=0;i<5;i++) {
            cable(c,25,-85+i*35,70,150,-85+i*35,70,
                  scale,cx,cy,0xFF63A17D);
        }

        // CPU
        box(c,70,-20,78,48,42,12,
            0xFF777D82,scale,cx,cy);

        box(c,70,-20,86,35,30,5,
            0xFF22262B,scale,cx,cy);

        label(c,"PENTIUM",70,-48,90,
              scale,cx,cy,Color.WHITE);

        // Radiateur
        box(c,70,-20,98,55,8,35,
            0xFF999999,scale,cx,cy);

        fan(c,70,-20,120,23,scale,cx,cy);

        // Barrettes RAM
        for(int i=0;i<3;i++) {
            box(c,135+i*18,-30,82,9,105,8,
                0xFF426B4D,scale,cx,cy);

            for(int j=0;j<5;j++) {
                box(c,135+i*18,-70+j*18,88,7,10,3,
                    0xFFB8B8A0,scale,cx,cy);
            }
        }

        label(c,"RAM",145,-95,90,
              scale,cx,cy,Color.WHITE);

        // Carte graphique
        box(c,80,65,100,135,22,24,
            0xFF353D46,scale,cx,cy);

        box(c,80,65,115,75,15,4,
            0xFF24282D,scale,cx,cy);

        fan(c,80,65,120,12,scale,cx,cy);

        label(c,"GRAPHICS",80,48,120,
              scale,cx,cy,Color.WHITE);

        // Ports et connecteurs
        for(int i=0;i<4;i++) {
            box(c,15+i*12,105,75,7,12,8,
                0xFFB5A76F,scale,cx,cy);
        }

        // Disque dur IDE
        box(c,245,-105,10,115,55,65,
            0xFF92969A,scale,cx,cy);

        box(c,245,-105,45,95,35,4,
            0xFF33383D,scale,cx,cy);

        label(c,"IDE HDD",245,-135,48,
              scale,cx,cy,Color.WHITE);

        // Lecteur CD-ROM
        box(c,245,-35,10,115,35,65,
            0xFFB9B7AF,scale,cx,cy);

        box(c,245,-35,45,95,22,4,
            0xFF30343A,scale,cx,cy);

        label(c,"CD-ROM",245,-45,48,
              scale,cx,cy,Color.WHITE);

        // Lecteur disquette
        box(c,245,25,10,115,28,65,
            0xFFB9B7AF,scale,cx,cy);

        box(c,245,25,45,95,12,4,
            0xFF25282B,scale,cx,cy);

        label(c,"FLOPPY",245,5,48,
              scale,cx,cy,Color.WHITE);

        // Alimentation
        box(c,105,155,-5,145,65,100,
            0xFF8B8C87,scale,cx,cy);

        fan(c,105,155,48,24,scale,cx,cy);

        label(c,"POWER SUPPLY",105,195,50,
              scale,cx,cy,Color.WHITE);

        // Câbles IDE
        cable(c,150,-100,75,245,-100,45,
              scale,cx,cy,0xFFB9B7A1);

        cable(c,150,-90,75,245,-35,45,
              scale,cx,cy,0xFFB9B7A1);

        // Câbles alimentation
        cable(c,105,130,45,70,-20,75,
              scale,cx,cy,0xFF222222);

        cable(c,105,130,45,135,-30,82,
              scale,cx,cy,0xFFCC3333);

        // Écran
        monitor(c,scale,cx,cy);

        // Clavier
        box(c,-90,115,15,190,24,75,
            0xFFD5C9AE,scale,cx,cy);

        for(int row=0;row<3;row++) {
            for(int col=0;col<12;col++) {
                box(c,-175+col*15,106+row*7,55,
                    10,4,5,0xFF494B4A,scale,cx,cy);
            }
        }

        // Souris
        box(c,-235,120,15,43,25,55,
            0xFFD8CCB3,scale,cx,cy);

        // Logo Terra
        label(c,"TERRA COMPUTER 2000",
              75,160,80,scale,cx,cy,Color.WHITE);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        float width=getWidth();
        float height=getHeight();

        canvas.drawColor(Color.rgb(17,22,32));

        float cx=width/2f;
        float cy=height/2f+65;

        // Cadrage agrandi et légèrement abaissé
        // La caméra et la géométrie restent inchangées.
        float scale=Math.min(width/650f,height/650f)*1.75f;
        scale*=zoom;

        canvas.save();

        // Sol
        p.setColor(0x332D526E);
        canvas.drawOval(cx-250*scale,cy+200*scale,
                        cx+250*scale,cy+245*scale,p);

        // Table en bois sous le poste informatique
        box(canvas,0,155,0,560,18,300,
            0xFF765238,scale,cx,cy);

        drawComputer(canvas,scale,cx,cy);

        canvas.restore();

        // Interface
        p.setColor(Color.WHITE);
        p.setTextSize(20);
        p.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        canvas.drawText("TERRA COMPUTER 2000",18,30,p);

        p.setColor(0xFF80C8FF);
        p.setTextSize(12);
        canvas.drawText("EXPLODED PC - HARDWARE 3D",20,52,p);

        p.setColor(Color.LTGRAY);
        canvas.drawText(
            "Glisser : rotation | Deux doigts : zoom",
            18,height-20,p
        );

        if(running) {
            postInvalidateDelayed(50);
        }

    }

    // CAMERA : rotation horizontale et verticale conservée
    @Override
    public boolean onTouchEvent(MotionEvent event) {

        switch(event.getActionMasked()) {

            case MotionEvent.ACTION_DOWN:

                lastX=event.getX();
                lastY=event.getY();
                return true;

            case MotionEvent.ACTION_POINTER_DOWN:

                if(event.getPointerCount()>=2) {

                    float dx=event.getX(0)-event.getX(1);
                    float dy=event.getY(0)-event.getY(1);

                    initialDistance=(float)Math.sqrt(dx*dx+dy*dy);
                    initialZoom=zoom;
                }
                return true;

            case MotionEvent.ACTION_MOVE:

                if(event.getPointerCount()==1) {

                    float dx=event.getX()-lastX;
                    float dy=event.getY()-lastY;

                    yaw+=dx*0.008f;
                    pitch+=dy*0.008f;

                    pitch=Math.max(-1.35f,
                                   Math.min(1.35f,pitch));

                    lastX=event.getX();
                    lastY=event.getY();

                } else if(event.getPointerCount()>=2) {

                    float dx=event.getX(0)-event.getX(1);
                    float dy=event.getY(0)-event.getY(1);

                    float distance=(float)Math.sqrt(dx*dx+dy*dy);

                    if(initialDistance>0) {
                        zoom=initialZoom*distance/initialDistance;
                        zoom=Math.max(0.65f,
                                      Math.min(2.8f,zoom));
                    }
                }

                invalidate();
                return true;

            case MotionEvent.ACTION_POINTER_UP:

                if(event.getPointerCount()==2) {
                    int remaining=event.getActionIndex()==0?1:0;
                    lastX=event.getX(remaining);
                    lastY=event.getY(remaining);
                }
                return true;

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:

                performClick();
                return true;
        }

        return true;
    }

    @Override
    public boolean performClick() {
        super.performClick();
        return true;
    }
}
