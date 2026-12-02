package com.dlsu.bahawatch.util;

import android.app.Activity;
import android.content.Intent;

import com.dlsu.bahawatch.LoginActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/** Dialog shown when a guest tries something that needs an account. */
public final class GuestPrompt {

    private GuestPrompt() { }

    public static void show(Activity activity, String action) {
        new MaterialAlertDialogBuilder(activity)
                .setTitle("Log in required")
                .setMessage("Create an account or log in to " + action + ". Guests can only view the flood map.")
                .setPositiveButton("Log in", (d, w) -> goToLogin(activity))
                .setNegativeButton("Not now", null)
                .show();
    }

    public static void goToLogin(Activity activity) {
        Intent intent = new Intent(activity, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        activity.startActivity(intent);
        activity.finish();
    }
}
