package com.peoplesphere.spms.util;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

public final class QueryStrings {
    private QueryStrings() {}

    /** Builds "&k=v&k2=v2" (URL-encoded) from alternating key/value args, skipping null/blank values. */
    public static String build(Object... kv) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i + 1 < kv.length; i += 2) {
            Object v = kv[i + 1];
            if (v == null || v.toString().isBlank()) continue;
            sb.append('&').append(kv[i]).append('=').append(URLEncoder.encode(v.toString(), StandardCharsets.UTF_8));
        }
        return sb.toString();
    }
}
