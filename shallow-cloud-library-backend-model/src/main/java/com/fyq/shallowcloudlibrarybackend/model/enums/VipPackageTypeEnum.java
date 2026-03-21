package com.fyq.shallowcloudlibrarybackend.model.enums;

import lombok.Getter;

/**
 * 积分兑换会员套餐
 */
@Getter
public enum VipPackageTypeEnum {

    MONTH("MONTH", "月度会员", 1, 300, "有效期 30 天，会员功能免积分"),
    QUARTER("QUARTER", "季度会员", 3, 800, "有效期 90 天，会员功能免积分"),
    YEAR("YEAR", "年度会员", 12, 3000, "有效期 365 天，会员功能免积分");

    private final String value;
    private final String text;
    private final int monthCount;
    private final int scoreCost;
    private final String description;

    VipPackageTypeEnum(String value, String text, int monthCount, int scoreCost, String description) {
        this.value = value;
        this.text = text;
        this.monthCount = monthCount;
        this.scoreCost = scoreCost;
        this.description = description;
    }

    public static VipPackageTypeEnum getByValue(String value) {
        if (value == null) {
            return null;
        }
        for (VipPackageTypeEnum anEnum : values()) {
            if (anEnum.value.equalsIgnoreCase(value)) {
                return anEnum;
            }
        }
        return null;
    }
}
