/*
 * SPDX-FileCopyrightText: 2026 The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package me.jxl.echo.service;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.net.wifi.WifiConfiguration;
import android.net.wifi.WifiManager;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemProperties;
import android.provider.Settings;
import android.util.Log;

import java.util.List;

/**
 * Wi-Fi setup on the screen, for a Show with no Wi-Fi network saved. The
 * image has no setup wizard, so a fresh Show otherwise sits on the launcher
 * until echo_service wifi connect is run over adb. After boot this opens
 * Android's Wi-Fi picker, and opens it again while no network is saved and
 * nothing is connected, in case it was left. Once Wi-Fi connects it goes to
 * the home screen, where Kiosk Satellite takes over once it is installed.
 * A Show with a saved network never sees it, so an existing install and one
 * set up from adb are left alone. ro.echo.wifi_setup=0 turns it off.
 */
final class WifiSetup {
    private static final String TAG = "EchoWifiSetup";

    // Lets the launcher come up first, so it does not cover the picker.
    private static final long FIRST_DELAY_MS = 5000;
    // How long the picker can be left before it opens again.
    private static final long REPEAT_MS = 120000;

    private WifiSetup() {
    }

    static void start(Context context) {
        if (!SystemProperties.getBoolean("ro.echo.wifi_setup", true)) return;
        final WifiManager wifi = context.getSystemService(WifiManager.class);
        final ConnectivityManager connectivity = context.getSystemService(ConnectivityManager.class);
        if (wifi == null || connectivity == null || hasSavedNetwork(wifi)) return;

        final Handler handler = new Handler(Looper.getMainLooper());
        final boolean[] connected = { false };
        final boolean[] shown = { false };

        final Runnable open = new Runnable() {
            @Override
            public void run() {
                if (connected[0] || isConnected(connectivity)) return;
                if (hasSavedNetwork(wifi)) {
                    // Saved from adb or the picker and still joining: the
                    // network callback finishes up once it connects.
                    handler.postDelayed(this, REPEAT_MS);
                    return;
                }
                shown[0] |= openPicker(context);
                handler.postDelayed(this, REPEAT_MS);
            }
        };

        NetworkRequest request = new NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build();
        connectivity.registerNetworkCallback(request, new ConnectivityManager.NetworkCallback() {
            @Override
            public void onAvailable(Network network) {
                handler.post(() -> {
                    if (connected[0]) return;
                    connected[0] = true;
                    connectivity.unregisterNetworkCallback(this);
                    handler.removeCallbacks(open);
                    if (shown[0]) {
                        Log.i(TAG, "Wi-Fi connected, going to the home screen");
                        goHome(context);
                    }
                });
            }
        });
        handler.postDelayed(open, FIRST_DELAY_MS);
    }

    private static boolean hasSavedNetwork(WifiManager wifi) {
        try {
            List<WifiConfiguration> saved = wifi.getConfiguredNetworks();
            return saved != null && !saved.isEmpty();
        } catch (RuntimeException e) {
            Log.w(TAG, "cannot read the saved Wi-Fi networks", e);
            // Unknown: better no picker than one over a working kiosk.
            return true;
        }
    }

    private static boolean isConnected(ConnectivityManager connectivity) {
        Network network = connectivity.getActiveNetwork();
        NetworkCapabilities caps = network == null ? null : connectivity.getNetworkCapabilities(network);
        return caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
    }

    // Settings' Wi-Fi picker, the one the setup wizard uses, or Settings >
    // Wi-Fi where it is missing. EchoService runs in system_server, which may
    // start an activity from the background.
    private static boolean openPicker(Context context) {
        for (String action : new String[] { WifiManager.ACTION_PICK_WIFI_NETWORK, Settings.ACTION_WIFI_SETTINGS }) {
            Intent intent = new Intent(action)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
            try {
                context.startActivity(intent);
                Log.i(TAG, "no Wi-Fi network saved, opened " + action);
                return true;
            } catch (ActivityNotFoundException e) {
                Log.w(TAG, "nothing handles " + action);
            } catch (RuntimeException e) {
                Log.w(TAG, "cannot open " + action, e);
                return false;
            }
        }
        return false;
    }

    private static void goHome(Context context) {
        try {
            context.startActivity(new Intent(Intent.ACTION_MAIN)
                    .addCategory(Intent.CATEGORY_HOME)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (RuntimeException e) {
            Log.w(TAG, "cannot go to the home screen", e);
        }
    }
}
