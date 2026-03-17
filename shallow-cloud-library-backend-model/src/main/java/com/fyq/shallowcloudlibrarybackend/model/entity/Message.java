package com.fyq.shallowcloudlibrarybackend.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

@TableName(value = "message")
@Data
public class Message implements Serializable {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 接收消息的用户 id
     */
    private Long userId;

    /**
     * 消息内容
     */
    private String content;

    /**
     * 消息类型：like / favor / comment / system
     */
    private String messageType;

    /**
     * 消息状态：0-未读，1-已读
     */
    private Integer messageState;

    /**
     * 发送者用户 id（系统消息可为空）
     */
    private Long senderId;

    /**
     * 关联图片 id
     */
    private Long pictureId;

    /**
     * 关联评论 id
     */
    private Long commentId;

    private Date createTime;

    private Date updateTime;

    @TableLogic
    private Integer isDelete;

    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}
