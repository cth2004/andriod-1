package com.example.trace.util;

import com.example.trace.data.remote.RetrofitClient;

public final class ServerUrlHelper {

    private ServerUrlHelper() {
    }

    public static String normalize(String url) {
        if (url == null) {
            return Constants.DEFAULT_SERVER_URL;
        }
        String trimmed = url.trim();
        if (trimmed.isEmpty()) {
            return Constants.DEFAULT_SERVER_URL;
        }
        if (!trimmed.endsWith("/")) {
            trimmed = trimmed + "/";
        }
        return trimmed;
    }

    /** 未手动改过地址时，始终使用内置默认服务 */
    public static void ensureDefault() {
        if (!TokenManager.isServerCustomized()) {
            applyAndSave(Constants.DEFAULT_SERVER_URL);
        } else {
            RetrofitClient.rebuild(normalize(TokenManager.getServerUrl()));
        }
    }

    public static void applyAndSave(String url) {
        String normalized = normalize(url);
        TokenManager.saveServerUrl(normalized);
        RetrofitClient.rebuild(normalized);
    }

    public static void applyAndSaveCustom(String url) {
        applyAndSave(url);
        TokenManager.setServerCustomized(true);
    }
}
