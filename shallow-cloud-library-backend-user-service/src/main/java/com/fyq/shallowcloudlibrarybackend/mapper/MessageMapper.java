package com.fyq.shallowcloudlibrarybackend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fyq.shallowcloudlibrarybackend.model.entity.Message;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MessageMapper extends BaseMapper<Message> {
}
