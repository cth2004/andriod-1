package com.example.trace;

import android.app.Application;

import com.amap.api.maps.MapsInitializer;
import com.example.trace.data.local.PhotoFileStore;
import com.example.trace.data.remote.RetrofitClient;
import com.example.trace.util.ServerUrlHelper;
import com.example.trace.util.TokenManager;

public class TraceApplication extends Application {

    private static TraceApplication instance;

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        TokenManager.init(this);
        ServerUrlHelper.ensureDefault();
        PhotoFileStore.getInstance(this);
        RetrofitClient.init(this);
        try {
            MapsInitializer.updatePrivacyShow(this, true, true);
            MapsInitializer.updatePrivacyAgree(this, true);
        } catch (Exception ignored) {
        }
    }

    public static TraceApplication getInstance() {
        return instance;
    }
}
