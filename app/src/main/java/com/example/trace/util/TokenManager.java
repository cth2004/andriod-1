package com.example.trace.util;

import android.content.Context;
import android.content.SharedPreferences;

public final class TokenManager {

    private static SharedPreferences prefs;

    private TokenManager() {
    }

    public static void init(Context context) {
        prefs = context.getApplicationContext()
                .getSharedPreferences(Constants.PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static void saveAuth(String token, long userId, String username, String nickname) {
        prefs.edit()
                .putString(Constants.KEY_TOKEN, token)
                .putLong(Constants.KEY_USER_ID, userId)
                .putString(Constants.KEY_USERNAME, username)
                .putString(Constants.KEY_NICKNAME, nickname)
                .apply();
    }

    public static void updateNickname(String nickname) {
        prefs.edit().putString(Constants.KEY_NICKNAME, nickname).apply();
    }

    public static String getToken() {
        return prefs.getString(Constants.KEY_TOKEN, null);
    }

    public static long getUserId() {
        return prefs.getLong(Constants.KEY_USER_ID, -1);
    }

    public static String getUsername() {
        return prefs.getString(Constants.KEY_USERNAME, "");
    }

    public static String getNickname() {
        return prefs.getString(Constants.KEY_NICKNAME, "");
    }

    public static boolean isLoggedIn() {
        return getToken() != null && !getToken().isEmpty();
    }

    public static void clear() {
        prefs.edit()
                .remove(Constants.KEY_TOKEN)
                .remove(Constants.KEY_USER_ID)
                .remove(Constants.KEY_USERNAME)
                .remove(Constants.KEY_NICKNAME)
                .apply();
    }

    public static void saveServerUrl(String url) {
        prefs.edit().putString(Constants.KEY_SERVER_URL, url).apply();
    }

    public static String getServerUrl() {
        return prefs.getString(Constants.KEY_SERVER_URL, Constants.DEFAULT_SERVER_URL);
    }

    public static boolean isServerCustomized() {
        return prefs.getBoolean(Constants.KEY_SERVER_CUSTOMIZED, false);
    }

    public static void setServerCustomized(boolean customized) {
        prefs.edit().putBoolean(Constants.KEY_SERVER_CUSTOMIZED, customized).apply();
    }
}
