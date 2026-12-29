package com.bg8lng.cwtrainer;

import android.app.Application;

import com.bg8lng.cwtrainer.data.SettingsStore;

public class LcwoApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        SettingsStore.applyTheme(this);
    }
}
