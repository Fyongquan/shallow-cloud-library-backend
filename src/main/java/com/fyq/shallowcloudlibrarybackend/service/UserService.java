package com.fyq.shallowcloudlibrarybackend.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.IService;
import com.fyq.shallowcloudlibrarybackend.model.dto.user.UserQueryRequest;
import com.fyq.shallowcloudlibrarybackend.model.entity.User;
import com.fyq.shallowcloudlibrarybackend.model.vo.LoginUserVO;
import com.fyq.shallowcloudlibrarybackend.model.vo.UserVO;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;

/**
 * @author 付yq
 */
public interface UserService extends IService<User> {

    /**
     * 用户注册
     *
     * @param userAccount   用户账户
     * @param userPassword  用户密码
     * @param checkPassword 校验密码
     *
     * @return 新用户id
     */
    long userRegister(String userAccount, String userPassword, String checkPassword);

    /**
     * 用户登录
     *
     * @param userAccount  用户账户
     * @param userPassword 用户密码
     *
     * @return 脱敏后的用户信息
     */
    LoginUserVO userLogin(String userAccount, String userPassword, HttpServletRequest request);

    /**
     * 获取当前登录用户
     *
     * @param request
     */
    User getLoginUser(HttpServletRequest request);

    /**
     * 用户注销
     *
     * @param request
     */
    boolean userLogout(HttpServletRequest request);

    /**
     * 是否为管理员
     *
     * @param user 用户
     */
    boolean isAdmin(User user);

    // 获取登录用户信息
    LoginUserVO getLoginUserVO(User user);

    // 密码加密
    String getEncryptPassword(String userPassword);

    // 获取脱敏的单个用户信息
    UserVO getUserVO(User user);

    // 获取脱敏的列表用户信息
    List<UserVO> getUserVOList(List<User> userList);

    // 将查询条件转换为查询Wrapper
    /**
     * 用户兑换会员
     *
     * @param user 当前用户
     * @param vipCode 会员兑换码
     * @return 是否成功
     */
    boolean exchangeVip(User user, String vipCode);

    QueryWrapper<User> getQueryWrapper(UserQueryRequest userQueryRequest);
}
