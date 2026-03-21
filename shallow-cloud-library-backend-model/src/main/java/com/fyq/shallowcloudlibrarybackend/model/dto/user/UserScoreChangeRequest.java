package com.fyq.shallowcloudlibrarybackend.model.dto.user;

import lombok.Data;

import java.io.Serializable;

/**
 * 用户积分变更请求（供内部服务与业务链路调用）
 */
@Data
public class UserScoreChangeRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 目标用户 id
     */
    private Long userId;

    /**
     * 积分变动值，正数增加，负数扣减
     */
    private Integer scoreChange;

    /**
     * 业务类型
     */
    private String bizType;

    /**
     * 业务幂等键（如 pictureId:userId）
     */
    private String bizKey;

    /**
     * 说明
     */
    private String description;

    /**
     * 每日奖励次数上限（仅正向积分变动生效）
     */
    private Integer dailyLimit;

    /**
     * 是否拒绝相同 bizType + bizKey 的重复请求
     */
    private Boolean rejectDuplicateBizKey;

    /**
     * 负向积分是否要求余额充足
     */
    private Boolean checkScoreEnough;

    /**
     * 回收积分时，要求对应奖励流水存在的业务类型
     */
    private String relatedBizType;
}
