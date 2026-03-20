package com.fyq.shallowcloudlibrarybackend.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

@TableName(value = "picture_comment")
@Data
public class PictureComment implements Serializable {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long userId;

    private Long pictureId;

    /**
     * 父评论 id，0 表示一级评论
     */
    private Long parentId;

    /**
     * 一级评论 id，0 表示一级评论本身
     */
    private Long rootId;

    /**
     * 被回复用户 id
     */
    private Long replyUserId;

    private String content;

    private Date createTime;

    private Date updateTime;

    @TableLogic
    private Integer isDelete;

    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}
