package org.luminara.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Locale;

/**
 * Boussole Luminara : cap reel via les capteurs du telephone
 * (rotation vector), cadran dessine au Canvas. Design original.
 */
public class CompassActivity extends LuminaraActivity implements SensorEventListener {

    private DialView dial;
    private TextView headingLabel;
    private SensorManager manager;
    private Sensor rotation;
    private float heading = 0f;
    private boolean hasSensor;

    @Override
    protected String title() { return "Boussole"; }

    @Override
    protected View buildContent() {
        LinearLayout col = Ui.column(this);

        FrameLayout card = Ui.glassCard(this, 24f, 0x2BFFFFFF);
        dial = new DialView(this);
        card.addView(dial, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        col.addView(card);

        headingLabel = Ui.text(this, "--°", 34f, Ui.C_TEXT, Ui.TF_LIGHT, Typeface.NORMAL);
        headingLabel.setGravity(Gravity.CENTER);
        headingLabel.setLetterSpacing(-0.02f);
        col.addView(headingLabel);

        TextView dir = Ui.text(this, "Nord", 15f, Ui.C_SUB, Ui.TF_REG, Typeface.NORMAL);
        dir.setGravity(Gravity.CENTER);
        col.addView(dir);

        col.addView(Ui.spacer(this, 12));
        col.addView(Ui.primaryButton(this, "Ouvrir Cartes", v ->
                startActivity(new android.content.Intent(this, MapsActivity.class))));

        manager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        if (manager != null) {
            rotation = manager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
            if (rotation == null) {
                rotation = manager.getDefaultSensor(Sensor.TYPE_ORIENTATION);
            }
            hasSensor = rotation != null;
        }
        if (!hasSensor) {
            headingLabel.setText("N/D");
            toast("Aucun capteur d'orientation sur cet appareil");
        }
        return col;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (manager != null && rotation != null) {
            manager.registerListener(this, rotation, SensorManager.SENSOR_DELAY_UI);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (manager != null) {
            manager.unregisterListener(this);
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        float azimuth;
        if (event.sensor.getType() == Sensor.TYPE_ROTATION_VECTOR) {
            float[] matrix = new float[9];
            SensorManager.getRotationMatrixFromVector(matrix, event.values);
            float[] orientation = new float[3];
            SensorManager.getOrientation(matrix, orientation);
            azimuth = orientation[0];
        } else {
            azimuth = event.values[0];
        }
        heading = (float) Math.toDegrees(azimuth);
        if (heading < 0) heading += 360f;
        if (headingLabel != null) {
            headingLabel.setText(String.format(Locale.FRENCH, "%.0f°", heading));
        }
        if (dial != null) {
            dial.setHeading(heading);
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }

    /** Cadran : rose des vents + aiguille, dessine au Canvas. */
    private final class DialView extends View {
        private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint tick = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint needle = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint cardinal = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint cardinalText = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float angle = 0f;

        DialView(Context c) {
            super(c);
            ring.setStyle(Paint.Style.STROKE);
            ring.setStrokeWidth(dp(2));
            ring.setColor(0x33FFFFFF);
            tick.setStyle(Paint.Style.STROKE);
            tick.setStrokeWidth(dp(1.5f));
            tick.setColor(0x55FFFFFF);
            needle.setStyle(Paint.Style.FILL);
            cardinal.setStyle(Paint.Style.FILL);
            cardinalText.setTextSize(dp(13));
            cardinalText.setColor(0xCCE9E7F6);
            cardinalText.setTextAlign(Paint.Align.CENTER);
        }

        void setHeading(float h) {
            angle = h;
            invalidate();
        }

        @Override
        protected void onMeasure(int wSpec, int hSpec) {
            int size = Math.min(dp(260), Math.min(
                    MeasureSpec.getSize(wSpec), MeasureSpec.getSize(hSpec)));
            setMeasuredDimension(size, size);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            float r = Math.min(cx, cy) - dp(16);
            if (r <= 0) {
                return;
            }
            canvas.drawCircle(cx, cy, r, ring);
            canvas.drawCircle(cx, cy, r * 0.62f, ring);

            // rose des vents (tournee inverse de l'aimant pour que le nord
            // indique la direction reelle)
            canvas.save();
            canvas.rotate(-angle, cx, cy);
            for (int i = 0; i < 36; i++) {
                double a = Math.toRadians(i * 10);
                float x1 = cx + (float) Math.sin(a) * r;
                float y1 = cy - (float) Math.cos(a) * r;
                float x2 = cx + (float) Math.sin(a) * (r - (i % 9 == 0 ? dp(14) : dp(7)));
                float y2 = cy - (float) Math.cos(a) * (r - (i % 9 == 0 ? dp(14) : dp(7)));
                tick.setStrokeWidth(i % 9 == 0 ? dp(2.5f) : dp(1));
                canvas.drawLine(x1, y1, x2, y2, tick);
            }
            String[] letters = {"N", "E", "S", "O"};
            for (int i = 0; i < 4; i++) {
                double a = Math.toRadians(i * 90);
                float x = cx + (float) Math.sin(a) * (r - dp(30));
                float y = cy - (float) Math.cos(a) * (r - dp(30)) + dp(5);
                cardinalText.setColor(i == 0 ? 0xFFFF453A : 0xCCE9E7F6);
                canvas.drawText(letters[i], x, y, cardinalText);
            }
            canvas.restore();

            // aiguille
            double a = Math.toRadians(angle);
            float nx = cx + (float) Math.sin(a) * r * 0.8f;
            float ny = cy - (float) Math.cos(a) * r * 0.8f;
            needle.setColor(0xFFFF453A);
            canvas.drawLine(cx, cy, nx, ny, needle);
            needle.setColor(0xFFFFFFFF);
            canvas.drawCircle(cx, cy, dp(6), needle);
        }
    }
}
