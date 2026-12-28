package com.dshgo.lcwo;

import android.app.Application;

import com.dshgo.lcwo.data.SettingsStore;

public class LcwoApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        SettingsStore.applyTheme(this);
    }
}
