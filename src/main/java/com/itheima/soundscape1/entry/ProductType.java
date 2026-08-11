package com.itheima.soundscape1.entry;

import lombok.Getter;

@Getter
public enum ProductType {
    INSTRUMENT("INSTRUMENT", "乐器"),
    AUDIO("AUDIO", "音频设备"),
    ACCESSORY("ACCESSORY", "配件"),
    TICKET("TICKET", "票务"),
    DIGITAL("DIGITAL", "数字产品");

    private final String code;
    private final String displayName;

    ProductType(String code, String displayName) {
        this.code = code;
        this.displayName = displayName;
    }

    public static ProductType fromCode(String code) {
        for (ProductType type : values()) {
            if (type.getCode().equals(code)) {
                return type;
            }
        }
        throw new IllegalArgumentException("未知的产品类型: " + code);
    }

    public static ProductType fromDisplayName(String displayName) {
        for (ProductType type : values()) {
            if (type.getDisplayName().equals(displayName)) {
                return type;
            }
        }
        throw new IllegalArgumentException("未知的产品类型: " + displayName);
    }

    @Override
    public String toString() {
        return displayName;
    }
}