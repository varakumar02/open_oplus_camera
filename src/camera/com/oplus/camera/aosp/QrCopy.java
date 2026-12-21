/*
 * SPDX-FileCopyrightText: varakumar02
 * SPDX-License-Identifier: Apache-2.0
 */

package com.oplus.camera.aosp;

import android.content.ClipData;
import android.content.ClipDescription;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.os.PersistableBundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.ImageView;
import android.widget.TextView;

/**
 * A round copy button next to the QR chip: puts the link or text on the clipboard; for a Wi-Fi code
 * the password. It follows the chip (shown, hidden, moved, rotated).
 */
public final class QrCopy {

    private QrCopy() {
    }

    /** Called when the camera sets the chip up; the same chip may come again. */
    public static void attach(TextView chip) {
        if (!(chip.getParent() instanceof ViewGroup)) {
            return;
        }
        ViewGroup parent = (ViewGroup) chip.getParent();
        String tag = "qr_copy_" + System.identityHashCode(chip);
        if (parent.findViewWithTag(tag) != null) {
            return;
        }
        ImageView button = new ImageView(chip.getContext());
        button.setTag(tag);
        button.setContentDescription(chip.getResources().getText(android.R.string.copy));
        button.setImageDrawable(new CopyIcon());
        button.setVisibility(View.GONE);
        Drawable bg = chip.getBackground();
        if (bg != null && bg.getConstantState() != null) {
            button.setBackground(bg.getConstantState().newDrawable().mutate());
        }
        button.setOnClickListener(v -> copy(v.getContext()));
        parent.addView(button, new ViewGroup.LayoutParams(1, 1));
        ViewTreeObserver.OnPreDrawListener follow = () -> {
            follow(chip, button);
            return true;
        };
        button.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(View v) {
                v.getViewTreeObserver().addOnPreDrawListener(follow);
            }

            @Override
            public void onViewDetachedFromWindow(View v) {
                v.getViewTreeObserver().removeOnPreDrawListener(follow);
            }
        });
        if (button.isAttachedToWindow()) {
            button.getViewTreeObserver().addOnPreDrawListener(follow);
        }
    }

    private static void follow(View chip, View button) {
        int h = chip.getHeight();
        boolean show = chip.getVisibility() == View.VISIBLE && h > 0;
        int want = show ? View.VISIBLE : View.GONE;
        if (button.getVisibility() != want) {
            button.setVisibility(want);
        }
        if (!show) {
            return;
        }
        ViewGroup.LayoutParams lp = button.getLayoutParams();
        if (lp.width != h) {
            lp.width = lp.height = h;
            button.setLayoutParams(lp);
            int pad = h * 3 / 10;
            button.setPadding(pad, pad, pad, pad);
        }
        // the chip turns with the phone: go along its own direction
        double a = Math.toRadians(chip.getRotation());
        float d = chip.getWidth() / 2f + h * 0.65f;
        button.setX(chip.getX() + chip.getWidth() / 2f + (float) Math.cos(a) * d - h / 2f);
        button.setY(chip.getY() + h / 2f + (float) Math.sin(a) * d - h / 2f);
        button.setRotation(chip.getRotation());
        button.setAlpha(chip.getAlpha());
    }

    private static void copy(Context context) {
        String raw = QrActions.sRaw;
        if (raw == null) {
            return;
        }
        String pass = QrActions.field(raw, "P");
        ClipData clip = ClipData.newPlainText("QR", pass != null && !pass.isEmpty() ? pass : raw);
        if (pass != null) {
            PersistableBundle extras = new PersistableBundle();
            extras.putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true);
            clip.getDescription().setExtras(extras);
        }
        context.getSystemService(ClipboardManager.class).setPrimaryClip(clip);
    }

    /** Two overlapping sheets. */
    private static final class CopyIcon extends Drawable {
        private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        CopyIcon() {
            mPaint.setColor(Color.WHITE);
            mPaint.setStyle(Paint.Style.STROKE);
        }

        @Override
        public void draw(Canvas c) {
            android.graphics.Rect b = getBounds();
            float s = Math.min(b.width(), b.height()), w = s * 0.09f;
            mPaint.setStrokeWidth(w);
            float r = s * 0.12f, x = b.left + w / 2, y = b.top + w / 2, e = s - w;
            c.drawRoundRect(x + e * 0.3f, y + e * 0.3f, x + e, y + e, r, r, mPaint);
            android.graphics.Path p = new android.graphics.Path();
            p.moveTo(x + e * 0.12f, y + e * 0.7f);
            p.quadTo(x, y + e * 0.7f, x, y + e * 0.58f);
            p.lineTo(x, y + e * 0.12f);
            p.quadTo(x, y, x + e * 0.12f, y);
            p.lineTo(x + e * 0.58f, y);
            p.quadTo(x + e * 0.7f, y, x + e * 0.7f, y + e * 0.12f);
            c.drawPath(p, mPaint);
        }

        @Override
        public void setAlpha(int alpha) {
            mPaint.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(ColorFilter f) {
            mPaint.setColorFilter(f);
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }
}
