package com.fyq.shallowcloudlibrarybackend.utils;

import cn.hutool.core.codec.Base64;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.SecureUtil;

import java.nio.charset.StandardCharsets;

/**
 * 图片分享码工具类
 */
public class PictureShareUtils {

    private PictureShareUtils() {
    }

    public static String generateShareCode(Long pictureId, long expireTime, String secret) {
        String payload = pictureId + ":" + expireTime;
        String signature = SecureUtil.hmacSha256(secret).digestHex(payload);
        return Base64.encodeUrlSafe((payload + ":" + signature).getBytes(StandardCharsets.UTF_8));
    }

    public static boolean verifyShareCode(String shareCode, Long pictureId, String secret) {
        if (StrUtil.hasBlank(shareCode, secret) || pictureId == null) {
            return false;
        }
        try {
            String content = Base64.decodeStr(shareCode, StandardCharsets.UTF_8);
            String[] parts = content.split(":");
            if (parts.length != 3) {
                return false;
            }
            Long sharePictureId = Long.parseLong(parts[0]);
            long expireTime = Long.parseLong(parts[1]);
            if (!ObjUtil.equal(sharePictureId, pictureId) || System.currentTimeMillis() > expireTime) {
                return false;
            }
            String payload = sharePictureId + ":" + expireTime;
            String expectedSignature = SecureUtil.hmacSha256(secret).digestHex(payload);
            return StrUtil.equals(expectedSignature, parts[2]);
        } catch (Exception e) {
            return false;
        }
    }
}
