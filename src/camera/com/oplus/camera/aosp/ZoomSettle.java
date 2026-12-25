/*
 * SPDX-FileCopyrightText: 2026 The AxionOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.oplus.camera.aosp;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import java.util.function.Consumer;

/**
 * Holds a shutter press until the zoom has been still for SETTLE_MS. The camera HAL loses the
 * buffer of a photo that is requested right after a zoom change, and aborts 512 frames later.
 * Main thread only, except changed().
 */
public final class ZoomSettle implements Runnable {
    private static final long SETTLE_MS = 400;

    private static volatile long sLast;
    private static boolean sPending;

    private final Consumer mTarget;
    private final Object mEvent;

    private ZoomSettle(Consumer target, Object event) {
        mTarget = target;
        mEvent = event;
    }

    public static void changed() {
        sLast = SystemClock.uptimeMillis();
    }

    /** True when the press is held; target gets the event again once the zoom is still. */
    public static boolean hold(Consumer target, Object event) {
        long wait = sLast + SETTLE_MS - SystemClock.uptimeMillis();
        if (wait <= 0) {
            return false;
        }
        if (!sPending) {
            sPending = true;
            new Handler(Looper.getMainLooper()).postDelayed(new ZoomSettle(target, event), wait);
        }
        return true;
    }

    @Override
    public void run() {
        sPending = false;
        mTarget.accept(mEvent);
    }
}
