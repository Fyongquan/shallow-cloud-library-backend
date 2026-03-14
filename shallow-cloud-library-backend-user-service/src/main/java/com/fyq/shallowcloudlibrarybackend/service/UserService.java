package com.fyq.shallowcloudlibrarybackend.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.IService;
import com.fyq.shallowcloudlibrarybackend.model.dto.user.UserQueryRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.user.UserPasswordUpdateRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.user.UserProfileUpdateRequest;
import com.fyq.shallowcloudlibrarybackend.model.entity.User;
import com.fyq.shallowcloudlibrarybackend.model.vo.LoginUserVO;
import com.fyq.shallowcloudlibrarybackend.model.vo.UserVO;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.multipart.MultipartFile;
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

    /**
     * 普通用户更新个人资料
     *
     * @param user 当前用户
     * @param userProfileUpdateRequest 更新请求
     * @return 是否成功
     */
    boolean updateUserProfile(User user, UserProfileUpdateRequest userProfileUpdateRequest);

    /**
     * 普通用户修改密码
     *
     * @param user 当前用户
     * @param userPasswordUpdateRequest 修改密码请求
     * @return 是否成功
     */
    boolean updateUserPassword(User user, UserPasswordUpdateRequest userPasswordUpdateRequest);

    /**
     * 上传用户头像
     *
     * @param multipartFile 裁剪后的头像文件
     * @param user 当前用户
     * @return 头像访问地址
     */
    String uploadUserAvatar(MultipartFile multipartFile, User user);

    QueryWrapper<User> getQueryWrapper(UserQueryRequest userQueryRequest);
}
