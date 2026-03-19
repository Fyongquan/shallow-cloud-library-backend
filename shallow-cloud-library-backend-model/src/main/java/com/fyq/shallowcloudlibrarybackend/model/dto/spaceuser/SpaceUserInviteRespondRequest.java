package com.fyq.shallowcloudlibrarybackend.model.dto.spaceuser;

import lombok.Data;

import java.io.Serializable;

@Data
public class SpaceUserInviteRespondRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 娑堟伅涓績涓殑閭€璇锋秷鎭?id
     */
    private Long messageId;

    /**
     * 鏄惁鍚屾剰閭€璇?     */
    private Boolean accept;
}
