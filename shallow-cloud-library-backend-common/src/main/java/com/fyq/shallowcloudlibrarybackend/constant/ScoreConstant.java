package com.fyq.shallowcloudlibrarybackend.constant;

/**
 * 积分与会员相关常量
 */
public interface ScoreConstant {

    /**
     * 每日奖励次数上限（上传通过 / 被点赞 / 被收藏）
     */
    int DAILY_REWARD_LIMIT = 5;

    /**
     * 上传审核通过奖励积分
     */
    int UPLOAD_REWARD_SCORE = 10;

    /**
     * 被点赞奖励积分
     */
    int THUMB_REWARD_SCORE = 2;

    /**
     * 被收藏奖励积分
     */
    int FAVOR_REWARD_SCORE = 2;

    /**
     * 非会员 AI 扩图消耗积分
     */
    int AI_OUT_PAINTING_COST_SCORE = 20;
    int AI_TEXT_GEN_COST_SCORE = 20;

    /**
     * 非会员下载图片消耗积分
     */
    int DOWNLOAD_COST_SCORE = 5;

    String BIZ_TYPE_UPLOAD_PASS_REWARD = "UPLOAD_PASS_REWARD";
    String BIZ_TYPE_THUMB_REWARD = "THUMB_REWARD";
    String BIZ_TYPE_THUMB_REVOKE = "THUMB_REVOKE";
    String BIZ_TYPE_FAVOR_REWARD = "FAVOR_REWARD";
    String BIZ_TYPE_FAVOR_REVOKE = "FAVOR_REVOKE";
    String BIZ_TYPE_AI_OUT_PAINTING_COST = "AI_OUT_PAINTING_COST";
    String BIZ_TYPE_AI_TEXT_GEN_COST = "AI_TEXT_GEN_COST";
    String BIZ_TYPE_DOWNLOAD_COST = "DOWNLOAD_COST";
    String BIZ_TYPE_VIP_EXCHANGE_COST = "VIP_EXCHANGE_COST";
}
