package com.example.trace.data.scanner;

import java.util.Locale;

/**
 * 过滤截图、应用保存图等非相机拍摄内容。
 */
public final class PhotoFilter {

    private PhotoFilter() {
    }

    public static boolean shouldExclude(String displayName, String relativePath) {
        String name = safe(displayName).toLowerCase(Locale.ROOT);
        String path = safe(relativePath).toLowerCase(Locale.ROOT);
        String combined = name + " " + path;

        if (matchesAny(combined,
                "screenshot", "screen_shot", "screen-shot", "screenrecorder",
                "screen recorder", "screenrecord", "截屏", "截图", "屏幕截图",
                "screencap", "screencapture", "miui/screenshot", "/screenshots/")) {
            return true;
        }

        if (matchesAny(path,
                "pictures/screenshots", "dcim/screenshots", "movies/screenrecords",
                "screen records", "screenrecords", "screen recordings")) {
            return true;
        }

        if (matchesAny(combined,
                "/download/", "/downloads/", "bluetooth/", "telegram/",
                "weixin/", "tencent/micromsg", "qq/", "dingtalk/",
                "feishu/", "lark/", "cache/", "temp/", "tmp/")) {
            return true;
        }

        if (name.startsWith("screenshot_") || name.startsWith("screen_")
                || name.contains("_screenshot") || name.matches(".*\\d{8}_\\d{6}.*screenshot.*")) {
            return true;
        }

        // 常见应用导出长图 / 软件生成图
        if (matchesAny(name, "long_image", "longimage", "share_image", "shareimage",
                "poster_", "cover_", "emoji_", "sticker_")) {
            return true;
        }

        return false;
    }

    private static boolean matchesAny(String text, String... keywords) {
        for (String keyword : keywords) {
            if (text.contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    private static String safe(String value) {
        return value != null ? value : "";
    }
}
