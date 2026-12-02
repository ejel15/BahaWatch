package com.dlsu.bahawatch.fragments;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.fragment.app.Fragment;

import com.dlsu.bahawatch.R;
import com.dlsu.bahawatch.util.GuestPrompt;

/** "Log in to use this" screen shown on tabs that need an account. */
final class GuestViews {

    private GuestViews() { }

    static View inflate(Fragment fragment, LayoutInflater inflater, ViewGroup container,
                        int iconRes, String message) {
        View v = inflater.inflate(R.layout.fragment_guest, container, false);
        ((ImageView) v.findViewById(R.id.iv_guest_icon)).setImageResource(iconRes);
        ((TextView) v.findViewById(R.id.tv_guest_message)).setText(message);
        v.findViewById(R.id.btn_guest_login).setOnClickListener(b ->
                GuestPrompt.goToLogin(fragment.requireActivity()));
        return v;
    }
}
