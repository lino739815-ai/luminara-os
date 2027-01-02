package org.luminara.launcher;

import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Calculatrice Luminara : operations de base, design original.
 */
public class CalculatorActivity extends LuminaraActivity {

    private TextView display;
    private String current = "0";
    private String previous = null;
    private String op = null;
    private boolean fresh = true;

    @Override
    protected String title() { return "Calculatrice"; }

    @Override
    protected View buildContent() {
        LinearLayout col = Ui.column(this);

        FrameLayout card = Ui.glassCard(this, 24f, 0x2BFFFFFF);
        LinearLayout inner = Ui.column(this);
        inner.setPadding(dp(16), dp(16), dp(16), dp(16));
        card.addView(inner, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        display = Ui.text(this, "0", 48f, Ui.C_TEXT, Ui.TF_LIGHT, Typeface.NORMAL);
        display.setGravity(Gravity.END);
        display.setMinHeight(dp(64));
        inner.addView(display);

        String[][] keys = {
                {"C", "±", "%", "÷"},
                {"7", "8", "9", "×"},
                {"4", "5", "6", "−"},
                {"1", "2", "3", "+"},
                {"0", ",", "="},
        };
        for (int r = 0; r < keys.length; r++) {
            LinearLayout row = Ui.row(this);
            for (int c = 0; c < keys[r].length; c++) {
                String k = keys[r][c];
                boolean isOp = k.equals("÷") || k.equals("×") || k.equals("−") || k.equals("+") || k.equals("=");
                FrameLayout key = Ui.glassCard(this, 18f, isOp ? Ui.C_ACCENT : 0x1FFFFFFF);
                TextView kt = Ui.text(this, k, 22f, Ui.C_TEXT, Ui.TF_MED, Typeface.NORMAL);
                kt.setGravity(Gravity.CENTER);
                kt.setPadding(dp(8), dp(16), dp(8), dp(16));
                key.addView(kt, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                key.setClickable(true);
                key.setOnClickListener(v -> press(k));
                Easing.attachPress(key);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                if (c > 0) lp.leftMargin = dp(8);
                row.addView(key, lp);
            }
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rlp.topMargin = dp(8);
            inner.addView(row, rlp);
        }
        col.addView(card);
        return col;
    }

    private void press(String k) {
        if (k.equals("C")) {
            current = "0"; previous = null; op = null; fresh = true;
        } else if (k.equals("±")) {
            if (current.startsWith("-")) current = current.substring(1);
            else if (!current.equals("0")) current = "-" + current;
        } else if (k.equals("%")) {
            try { current = String.valueOf(Double.parseDouble(current) / 100.0); } catch (Exception ignored) {}
        } else if (k.equals(",")) {
            if (!current.contains(".")) current += ".";
        } else if (k.equals("=")) {
            compute();
        } else if (k.equals("÷") || k.equals("×") || k.equals("−") || k.equals("+")) {
            compute();
            previous = current;
            op = k;
            fresh = true;
        } else {
            if (fresh) { current = k; fresh = false; }
            else if (current.equals("0")) current = k;
            else current += k;
        }
        update();
    }

    private void compute() {
        if (previous == null || op == null) return;
        try {
            double a = Double.parseDouble(previous);
            double b = Double.parseDouble(current);
            double r;
            switch (op) {
                case "+": r = a + b; break;
                case "−": r = a - b; break;
                case "×": r = a * b; break;
                case "÷": r = b == 0 ? Double.NaN : a / b; break;
                default: r = b; break;
            }
            if (Double.isNaN(r) || Double.isInfinite(r)) current = "Erreur";
            else if (r == Math.floor(r) && Math.abs(r) < 1e12) current = String.valueOf((long) r);
            else current = String.valueOf(r);
        } catch (Exception e) { current = "Erreur"; }
        previous = null;
        op = null;
        fresh = true;
    }

    private void update() {
        if (display != null) display.setText(current.replace(".", ","));
    }
}
