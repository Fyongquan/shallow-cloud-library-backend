package com.fyq.shallowcloudlibrarybackend.utils;

import java.awt.Color;

/**
 * 颜色相似度工具类
 */
public final class ColorSimilarUtils {

    private ColorSimilarUtils() {
    }

    /**
     * 计算两个颜色的相似度
     *
     * @param color1 第一个颜色
     * @param color2 第二个颜色
     * @return 相似度，范围 [0, 1]
     */
    public static double calculateSimilarity(Color color1, Color color2) {
        int r1 = color1.getRed();
        int g1 = color1.getGreen();
        int b1 = color1.getBlue();

        int r2 = color2.getRed();
        int g2 = color2.getGreen();
        int b2 = color2.getBlue();

        double distance = Math.sqrt(Math.pow(r1 - r2, 2)
                + Math.pow(g1 - g2, 2)
                + Math.pow(b1 - b2, 2));
        return 1 - distance / Math.sqrt(3 * Math.pow(255, 2));
    }
}
