package dev.prismstudio.prismjail.util;

import java.util.HashMap;
import java.util.Map;

public final class Maps {
    private Maps() {
    }

    public static Map<String, String> of() {
        return new HashMap<String, String>();
    }

    public static Map<String, String> of(String key, String value) {
        Map<String, String> map = of();
        map.put(key, value);
        return map;
    }

    public static Map<String, String> of(String key1, String value1, String key2, String value2) {
        Map<String, String> map = of(key1, value1);
        map.put(key2, value2);
        return map;
    }

    public static Map<String, String> of(String key1, String value1, String key2, String value2, String key3, String value3) {
        Map<String, String> map = of(key1, value1, key2, value2);
        map.put(key3, value3);
        return map;
    }

    public static Map<String, String> of(String key1, String value1, String key2, String value2, String key3, String value3, String key4, String value4) {
        Map<String, String> map = of(key1, value1, key2, value2, key3, value3);
        map.put(key4, value4);
        return map;
    }
}
