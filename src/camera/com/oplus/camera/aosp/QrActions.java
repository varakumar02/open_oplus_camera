/*
 * SPDX-FileCopyrightText: varakumar02
 * SPDX-License-Identifier: Apache-2.0
 */

package com.oplus.camera.aosp;

import android.app.Activity;
import android.app.KeyguardManager;
import android.content.Context;
import android.content.Intent;
import android.net.wifi.WifiNetworkSuggestion;
import android.provider.Settings;
import android.util.Log;

import java.util.ArrayList;

/**
 * QR results the camera's scan engine only sends to ColorOS apps: a Wi-Fi code opens Android's
 * "Save network?" dialog, any other text opens the share sheet (copy, search, send).
 */
public final class QrActions {

    private static final String TAG = "QrActions";

    private QrActions() {
    }

    /** "WIFI:T:WPA;S:name;P:secret;H:false;;" -> Android's add-network dialog. */
    public static void wifi(Context context, String raw) {
        String ssid = field(raw, "S"), pass = field(raw, "P"), type = field(raw, "T");
        if (ssid == null) {
            share(context, raw);
            return;
        }
        WifiNetworkSuggestion.Builder b = new WifiNetworkSuggestion.Builder().setSsid(ssid);
        if ("true".equalsIgnoreCase(field(raw, "H"))) {
            b.setIsHiddenSsid(true);
        }
        try {
            if (pass != null && !pass.isEmpty() && !"nopass".equalsIgnoreCase(type)) {
                if ("SAE".equalsIgnoreCase(type) || "WPA3".equalsIgnoreCase(type)) {
                    b.setWpa3Passphrase(pass);
                } else {
                    b.setWpa2Passphrase(pass);
                }
            }
            ArrayList<WifiNetworkSuggestion> list = new ArrayList<>();
            list.add(b.build());
            Intent i = new Intent(Settings.ACTION_WIFI_ADD_NETWORKS)
                    .putParcelableArrayListExtra(Settings.EXTRA_WIFI_NETWORK_LIST, list);
            start(context, i);
        } catch (RuntimeException e) {
            // WEP or a malformed password: the user can still copy it
            Log.w(TAG, "wifi code not usable", e);
            share(context, raw);
        }
    }

    /** Share sheet with the text, which also offers Copy. */
    public static void share(Context context, String text) {
        Intent send = new Intent(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, text);
        start(context, Intent.createChooser(send, null));
    }

    /** Over the lock screen (secure camera) the user unlocks first. */
    private static void start(Context context, Intent intent) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        KeyguardManager km = context.getSystemService(KeyguardManager.class);
        if (context instanceof Activity && km != null && km.isKeyguardLocked()) {
            km.requestDismissKeyguard((Activity) context,
                    new KeyguardManager.KeyguardDismissCallback() {
                        @Override
                        public void onDismissSucceeded() {
                            launch(context, intent);
                        }
                    });
            return;
        }
        launch(context, intent);
    }

    private static void launch(Context context, Intent intent) {
        try {
            context.startActivity(intent);
        } catch (RuntimeException e) {
            Log.w(TAG, "no activity for " + intent, e);
        }
    }

    /** Value of "K:" in a WIFI: code; \ escapes ; , : " and \. */
    static String field(String raw, String key) {
        if (raw == null || !raw.regionMatches(true, 0, "WIFI:", 0, 5)) {
            return null;
        }
        String body = raw.substring(5);
        int i = 0;
        while (i < body.length()) {
            int colon = body.indexOf(':', i);
            if (colon < 0) {
                return null;
            }
            String k = body.substring(i, colon);
            StringBuilder v = new StringBuilder();
            int j = colon + 1;
            for (; j < body.length() && body.charAt(j) != ';'; j++) {
                char c = body.charAt(j);
                if (c == '\\' && j + 1 < body.length()) {
                    c = body.charAt(++j);
                }
                v.append(c);
            }
            if (k.equalsIgnoreCase(key)) {
                return v.toString();
            }
            i = j + 1;
        }
        return null;
    }
}
