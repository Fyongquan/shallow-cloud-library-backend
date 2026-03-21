package com.fyq.shallowcloudlibrarybackend.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fyq.shallowcloudlibrarybackend.annotation.AuthCheck;
import com.fyq.shallowcloudlibrarybackend.common.AuthTokenPayload;
import com.fyq.shallowcloudlibrarybackend.common.AuthTokenUtils;
import com.fyq.shallowcloudlibrarybackend.common.BaseResponse;
import com.fyq.shallowcloudlibrarybackend.common.DeleteRequest;
import com.fyq.shallowcloudlibrarybackend.common.ErrorCode;
import com.fyq.shallowcloudlibrarybackend.common.ResultUtils;
import com.fyq.shallowcloudlibrarybackend.constant.AuthConstant;
import com.fyq.shallowcloudlibrarybackend.constant.UserConstant;
import com.fyq.shallowcloudlibrarybackend.exception.ThrowUtils;
import com.fyq.shallowcloudlibrarybackend.model.dto.user.*;
import com.fyq.shallowcloudlibrarybackend.model.entity.User;
import com.fyq.shallowcloudlibrarybackend.model.vo.LoginUserVO;
import com.fyq.shallowcloudlibrarybackend.model.vo.UserVO;
import com.fyq.shallowcloudlibrarybackend.model.vo.UserScoreInfoVO;
import com.fyq.shallowcloudlibrarybackend.model.vo.UserScoreRecordVO;
import com.fyq.shallowcloudlibrarybackend.model.vo.VipPackageVO;
import com.fyq.shallowcloudlibrarybackend.service.UserScoreService;
import com.fyq.shallowcloudlibrarybackend.service.UserService;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;

/**
 * UserController
 *
 * @author <a href="https://github.com/Fyongquan">FuYongquan</a>
 * @version 1.0.0
 */
@RestController
@RequestMapping("/user")
public class UserController {

    @Value("${auth.token.cookie-name:" + AuthConstant.DEFAULT_TOKEN_COOKIE_NAME + "}")
    private String tokenCookieName;

    @Value("${auth.token.secret:${SHALLOW_AUTH_TOKEN_SECRET:shallow-cloud-library-token-secret}}")
    private String tokenSecret;

    @Value("${auth.token.expire-seconds:2592000}")
    private long tokenExpireSeconds;

    private UserService userService;
    private final UserScoreService userScoreService;

    @Autowired
    public UserController(UserService userService, UserScoreService userScoreService) {
        this.userService = userService;
        this.userScoreService = userScoreService;
    }

    /**
     * 用户注册
     *
     * @param userRegisterRequest
     */
    @PostMapping("/register")
    public BaseResponse<Long> userRegister(@RequestBody UserRegisterRequest userRegisterRequest) {
        ThrowUtils.throwIf(userRegisterRequest == null, ErrorCode.PARAMS_ERROR);
        String userAccount = userRegisterRequest.getUserAccount();
        String userPassword = userRegisterRequest.getUserPassword();
        String checkPassword = userRegisterRequest.getCheckPassword();
        long result = userService.userRegister(userAccount, userPassword, checkPassword);
        return ResultUtils.success(result);
    }

    /**
     * 兑换会员
     */
    @PostMapping("/exchange/vip")
    public BaseResponse<Boolean> exchangeVip(@RequestBody VipExchangeRequest vipExchangeRequest,
                                             HttpServletRequest request,
                                             HttpServletResponse response) {
        ThrowUtils.throwIf(vipExchangeRequest == null, ErrorCode.PARAMS_ERROR);
        User loginUser = userService.getLoginUser(request);
        boolean result = userService.exchangeVip(loginUser, vipExchangeRequest.getVipCode());
        User latestUser = userService.getById(loginUser.getId());
        writeAuthCookie(response, latestUser);
        return ResultUtils.success(result);
    }

    /**
     * 积分兑换会员
     */
    @PostMapping("/exchange/vip/score")
    public BaseResponse<Boolean> exchangeVipByScore(@RequestBody VipScoreExchangeRequest vipScoreExchangeRequest,
                                                    HttpServletRequest request,
                                                    HttpServletResponse response) {
        ThrowUtils.throwIf(vipScoreExchangeRequest == null, ErrorCode.PARAMS_ERROR);
        User loginUser = userService.getLoginUser(request);
        boolean result = userScoreService.exchangeVipByScore(loginUser, vipScoreExchangeRequest);
        User latestUser = userService.getById(loginUser.getId());
        writeAuthCookie(response, latestUser);
        return ResultUtils.success(result);
    }

    /**
     * 会员积分套餐
     */
    @GetMapping("/vip/package/list")
    public BaseResponse<List<VipPackageVO>> listVipPackage() {
        return ResultUtils.success(userScoreService.listVipPackages());
    }

    /**
     * 用户登录
     *
     * @param userLoginRequest
     */
    @PostMapping("/login")
    public BaseResponse<LoginUserVO> userLogin(@RequestBody UserLoginRequest userLoginRequest,
                                               HttpServletResponse response) {
        ThrowUtils.throwIf(userLoginRequest == null, ErrorCode.PARAMS_ERROR);
        String userAccount = userLoginRequest.getUserAccount();
        String userPassword = userLoginRequest.getUserPassword();
        LoginUserVO loginUserVO = userService.userLogin(userAccount, userPassword);
        User loginUser = userService.getById(loginUserVO.getId());
        writeAuthCookie(response, loginUser);
        return ResultUtils.success(loginUserVO);
    }

    /**
     * 获取当前登录用户
     */
    @GetMapping("/get/login")
    public BaseResponse<LoginUserVO> getLoginUser(HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        return ResultUtils.success(userService.getLoginUserVO(loginUser));
    }

    /**
     * 获取我的积分信息
     */
    @GetMapping("/score/info")
    public BaseResponse<UserScoreInfoVO> getMyScoreInfo(HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        return ResultUtils.success(userScoreService.getMyScoreInfo(loginUser));
    }

    /**
     * 分页查询我的积分流水
     */
    @PostMapping("/score/record/page")
    public BaseResponse<Page<UserScoreRecordVO>> listMyScoreRecordByPage(
            @RequestBody UserScoreRecordQueryRequest userScoreRecordQueryRequest,
            HttpServletRequest request) {
        ThrowUtils.throwIf(userScoreRecordQueryRequest == null, ErrorCode.PARAMS_ERROR);
        User loginUser = userService.getLoginUser(request);
        return ResultUtils.success(userScoreService.listMyScoreRecord(loginUser, userScoreRecordQueryRequest));
    }

    /**
     * 用户注销
     */
    @PostMapping("/update/my")
    public BaseResponse<Boolean> updateMyUser(@RequestBody UserProfileUpdateRequest userProfileUpdateRequest,
                                              HttpServletRequest request) {
        ThrowUtils.throwIf(userProfileUpdateRequest == null, ErrorCode.PARAMS_ERROR);
        User loginUser = userService.getLoginUser(request);
        boolean result = userService.updateUserProfile(loginUser, userProfileUpdateRequest);
        return ResultUtils.success(result);
    }

    @PostMapping("/update/my/password")
    public BaseResponse<Boolean> updateMyUserPassword(@RequestBody UserPasswordUpdateRequest userPasswordUpdateRequest,
                                                      HttpServletRequest request) {
        ThrowUtils.throwIf(userPasswordUpdateRequest == null, ErrorCode.PARAMS_ERROR);
        User loginUser = userService.getLoginUser(request);
        boolean result = userService.updateUserPassword(loginUser, userPasswordUpdateRequest);
        return ResultUtils.success(result);
    }

    @PostMapping("/avatar/upload")
    public BaseResponse<String> uploadUserAvatar(@RequestPart("file") MultipartFile multipartFile,
                                                 HttpServletRequest request) {
        ThrowUtils.throwIf(multipartFile == null, ErrorCode.PARAMS_ERROR);
        User loginUser = userService.getLoginUser(request);
        String avatarUrl = userService.uploadUserAvatar(multipartFile, loginUser);
        return ResultUtils.success(avatarUrl);
    }

    @PostMapping("/logout")
    public BaseResponse<Boolean> userLogout(HttpServletResponse response) {
        boolean result = userService.userLogout();
        clearAuthCookie(response);
        return ResultUtils.success(result);
    }

    /**
     * 添加用户
     */
    @PostMapping("/add")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Long> addUser(@RequestBody UserAddRequest userAddRequest){
        ThrowUtils.throwIf(userAddRequest == null, ErrorCode.PARAMS_ERROR);
        User user = new User();
        BeanUtils.copyProperties(userAddRequest, user);
        // 默认密码12345678
        final String DEFAULT_PASSWORD = "12345678";
        String encryptPassword = userService.getEncryptPassword(DEFAULT_PASSWORD);
        user.setUserPassword(encryptPassword);
        boolean result = userService.save(user);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
        return ResultUtils.success(user.getId());
    }

    /**
     * 根据 id 获取用户(管理员)
     */
    @GetMapping("/get")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<User> getUserById(@RequestParam("id") long id){
        ThrowUtils.throwIf(id <= 0, ErrorCode.PARAMS_ERROR);
        User user = userService.getById(id);
        ThrowUtils.throwIf(user == null, ErrorCode.NOT_FOUND_ERROR);
        return ResultUtils.success(user);
    }

    /**
     * 根据 id 获取包装类
     */
    @GetMapping("/get/vo")
    public BaseResponse<UserVO> getUserVOById(@RequestParam("id") long id){
        BaseResponse<User> response = getUserById(id);
        User user = response.getData();
        return ResultUtils.success(userService.getUserVO(user));
    }

    /**
     * 删除用户
     */
    @PostMapping("/delete")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Boolean> deleteUser(@RequestBody DeleteRequest deleteRequest){
        ThrowUtils.throwIf(deleteRequest == null || deleteRequest.getId() <= 0, ErrorCode.PARAMS_ERROR);
        boolean result = userService.removeById(deleteRequest.getId());
        return ResultUtils.success(result);
    }

    /**
     * 更新用户
     */
    @PostMapping("/update")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Boolean> updateUser(@RequestBody UserUpdateRequest userUpdateRequest){
        ThrowUtils.throwIf(userUpdateRequest == null || userUpdateRequest.getId() == null, ErrorCode.PARAMS_ERROR);
        User user = new User();
        BeanUtils.copyProperties(userUpdateRequest, user);
        boolean result = userService.updateById(user);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
        return ResultUtils.success(result);
    }

    /**
     * 分页获取用户封装列表（管理员）
     */
    @PostMapping("/list/page/vo")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Page<UserVO>> listUserVOByPage(@RequestBody UserQueryRequest userQueryRequest){
        ThrowUtils.throwIf(userQueryRequest == null, ErrorCode.PARAMS_ERROR);
        long current = userQueryRequest.getCurrent();
        long size = userQueryRequest.getPageSize();
        Page<User> userPage = userService.page(new Page<>(current, size),
                userService.getQueryWrapper(userQueryRequest));
        Page<UserVO> userVOPage = new Page<>(current, size, userPage.getTotal());
        List<UserVO> userVOList = userService.getUserVOList(userPage.getRecords());
        userVOPage.setRecords(userVOList);
        return ResultUtils.success(userVOPage);

    }

    private void writeAuthCookie(HttpServletResponse response, User loginUser) {
        AuthTokenPayload authTokenPayload = new AuthTokenPayload(
                loginUser.getId(),
                loginUser.getUserAccount(),
                loginUser.getUserRole()
        );
        String token = AuthTokenUtils.createToken(authTokenPayload, tokenSecret, tokenExpireSeconds);
        ResponseCookie authCookie = ResponseCookie.from(tokenCookieName, token)
                .httpOnly(true)
                .path("/")
                .sameSite("Lax")
                .maxAge(tokenExpireSeconds)
                .build();
        response.addHeader("Set-Cookie", authCookie.toString());
    }

    private void clearAuthCookie(HttpServletResponse response) {
        ResponseCookie authCookie = ResponseCookie.from(tokenCookieName, "")
                .httpOnly(true)
                .path("/")
                .sameSite("Lax")
                .maxAge(0)
                .build();
        response.addHeader("Set-Cookie", authCookie.toString());
    }
}
