package com.littlehorizons.mod.metabolism;

public enum Pang {

    None,
    Delay,
    Relief,
    Minor,
    Major,
    Accident;

    public static Pang from(String value) {
        if (value == null || value.trim()
            .isEmpty()) return None;
        try {
            return valueOf(value);
        } catch (IllegalArgumentException e) {
            return None;
        }
    }
}
