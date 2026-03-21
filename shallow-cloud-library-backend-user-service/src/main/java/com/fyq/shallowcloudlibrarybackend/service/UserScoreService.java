package com.fyq.shallowcloudlibrarybackend.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fyq.shallowcloudlibrarybackend.model.dto.user.UserScoreChangeRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.user.UserScoreRecordQueryRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.user.VipScoreExchangeRequest;
import com.fyq.shallowcloudlibrarybackend.model.entity.User;
import com.fyq.shallowcloudlibrarybackend.model.vo.UserScoreInfoVO;
import com.fyq.shallowcloudlibrarybackend.model.vo.UserScoreRecordVO;
import com.fyq.shallowcloudlibrarybackend.model.vo.VipPackageVO;

import java.util.List;

/**
 * 积分与会员商城服务
 */
public interface UserScoreService {

    /**
     * 调整用户积分
     *
     * @return true 表示成功执行；false 表示被幂等/规则拦截并跳过
     */
    boolean changeUserScore(UserScoreChangeRequest request);

    /**
     * 获取当前登录用户积分信息
     */
    UserScoreInfoVO getMyScoreInfo(User loginUser);

    /**
     * 分页查询当前用户积分流水
     */
    Page<UserScoreRecordVO> listMyScoreRecord(User loginUser, UserScoreRecordQueryRequest request);

    /**
     * 查询会员积分套餐
     */
    List<VipPackageVO> listVipPackages();

    /**
     * 使用积分兑换会员
     */
    boolean exchangeVipByScore(User loginUser, VipScoreExchangeRequest request);

    /**
     * 判断用户当前是否为有效会员
     */
    boolean isVipActive(User user);
}
