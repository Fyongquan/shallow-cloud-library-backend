package com.fyq.shallowcloudlibrarybackend.model.dto.user;

import com.fyq.shallowcloudlibrarybackend.common.PageRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

/**
 * 用户积分流水分页查询
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class UserScoreRecordQueryRequest extends PageRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 业务类型，可选
     */
    private String bizType;
}
