package com.fyq.shallowcloudlibrarybackend.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fyq.shallowcloudlibrarybackend.mapper.UserScoreRecordMapper;
import com.fyq.shallowcloudlibrarybackend.model.entity.UserScoreRecord;
import com.fyq.shallowcloudlibrarybackend.service.UserScoreRecordService;
import org.springframework.stereotype.Service;

/**
 * 用户积分流水服务实现
 */
@Service
public class UserScoreRecordServiceImpl extends ServiceImpl<UserScoreRecordMapper, UserScoreRecord>
        implements UserScoreRecordService {
}
