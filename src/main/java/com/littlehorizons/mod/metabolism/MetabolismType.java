package com.littlehorizons.mod.metabolism;

public enum MetabolismType {

    Wet,
    Mess;

    public String key() {
        return name().toLowerCase();
    }

    public static MetabolismType fromKey(String s) {
        for (MetabolismType t : values()) {
            if (t.key()
                .equalsIgnoreCase(s)) return t;
        }
        return null;
    }
}
