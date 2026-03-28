package com.fyq.shallowcloudlibrarybackend.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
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
import com.fyq.shallowcloudlibrarybackend.mapper.UserMapper;
import com.fyq.shallowcloudlibrarybackend.model.dto.dashboard.PlatformOverviewRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.user.*;
import com.fyq.shallowcloudlibrarybackend.model.entity.User;
import com.fyq.shallowcloudlibrarybackend.model.vo.LoginUserVO;
import com.fyq.shallowcloudlibrarybackend.model.vo.dashboard.PlatformOverviewDailyStatVO;
import com.fyq.shallowcloudlibrarybackend.model.vo.dashboard.PlatformOverviewVO;
import com.fyq.shallowcloudlibrarybackend.model.vo.dashboard.PlatformPictureStatsVO;
import com.fyq.shallowcloudlibrarybackend.model.vo.UserVO;
import com.fyq.shallowcloudlibrarybackend.model.vo.UserScoreInfoVO;
import com.fyq.shallowcloudlibrarybackend.model.vo.UserScoreRecordVO;
import com.fyq.shallowcloudlibrarybackend.model.vo.VipPackageVO;
import com.fyq.shallowcloudlibrarybackend.service.UserScoreService;
import com.fyq.shallowcloudlibrarybackend.service.UserService;
import org.fyq.shallowcloudlibrarybackendserviceclient.service.PictureFeignClient;
import org.fyq.shallowcloudlibrarybackendserviceclient.service.SpaceFeignClient;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.multipart.MultipartFile;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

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

    private final UserService userService;
    private final UserScoreService userScoreService;
    private final UserMapper userMapper;
    private final PictureFeignClient pictureFeignClient;
    private final SpaceFeignClient spaceFeignClient;

    @Autowired
    public UserController(UserService userService,
                          UserScoreService userScoreService,
                          UserMapper userMapper,
                          PictureFeignClient pictureFeignClient,
                          SpaceFeignClient spaceFeignClient) {
        this.userService = userService;
        this.userScoreService = userScoreService;
        this.userMapper = userMapper;
        this.pictureFeignClient = pictureFeignClient;
        this.spaceFeignClient = spaceFeignClient;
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

    /**
     * 管理员平台数据总览
     */
    @GetMapping("/dashboard/platform/overview")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<PlatformOverviewVO> getPlatformOverview(
            @RequestParam(value = "days", required = false) Integer days) {
        int normalizedDays = normalizeDays(days);
        LocalDate today = LocalDate.now();
        LocalDate startDate = today.minusDays(normalizedDays - 1L);
        LocalDateTime startTime = startDate.atStartOfDay();
        LocalDateTime endTimeExclusive = today.plusDays(1L).atStartOfDay();

        long totalUserCount = userService.count();
        long recentNewUserCount = userService.lambdaQuery()
                .ge(User::getCreateTime, startTime)
                .lt(User::getCreateTime, endTimeExclusive)
                .count();

        PlatformOverviewRequest pictureRequest = new PlatformOverviewRequest();
        pictureRequest.setDays(normalizedDays);
        PlatformPictureStatsVO pictureStats = pictureFeignClient.getPlatformPictureStats(pictureRequest);
        if (pictureStats == null) {
            pictureStats = new PlatformPictureStatsVO();
        }

        long totalSpaceCount = Optional.ofNullable(spaceFeignClient.getTotalSpaceCount()).orElse(0L);

        QueryWrapper<User> userDailyWrapper = new QueryWrapper<>();
        userDailyWrapper.select("DATE_FORMAT(createTime, '%Y-%m-%d') as day", "count(*) as newUserCount")
                .ge("createTime", startTime)
                .lt("createTime", endTimeExclusive)
                .groupBy("day")
                .orderByAsc("day");
        List<Map<String, Object>> rawUserDailyList = userMapper.selectMaps(userDailyWrapper);
        Map<String, Long> userDailyMap = new HashMap<>();
        for (Map<String, Object> row : rawUserDailyList) {
            if (row.get("day") == null) {
                continue;
            }
            long value = row.get("newUserCount") == null ? 0L : ((Number) row.get("newUserCount")).longValue();
            userDailyMap.put(String.valueOf(row.get("day")), value);
        }

        Map<String, PlatformOverviewDailyStatVO> pictureDailyMap = new HashMap<>();
        if (pictureStats.getDailyStats() != null) {
            for (PlatformOverviewDailyStatVO row : pictureStats.getDailyStats()) {
                if (row != null && row.getDay() != null) {
                    pictureDailyMap.put(row.getDay(), row);
                }
            }
        }

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        List<PlatformOverviewDailyStatVO> mergedDailyStats = new java.util.ArrayList<>();
        for (int i = 0; i < normalizedDays; i++) {
            String day = startDate.plusDays(i).format(formatter);
            PlatformOverviewDailyStatVO pictureDay = pictureDailyMap.get(day);
            PlatformOverviewDailyStatVO item = new PlatformOverviewDailyStatVO();
            item.setDay(day);
            item.setNewUserCount(userDailyMap.getOrDefault(day, 0L));
            item.setUploadCount(pictureDay == null || pictureDay.getUploadCount() == null ? 0L : pictureDay.getUploadCount());
            item.setActiveUserCount(
                    pictureDay == null || pictureDay.getActiveUserCount() == null ? 0L : pictureDay.getActiveUserCount());
            mergedDailyStats.add(item);
        }

        PlatformOverviewVO result = new PlatformOverviewVO();
        result.setTotalUserCount(totalUserCount);
        result.setTotalPictureCount(Optional.ofNullable(pictureStats.getTotalPictureCount()).orElse(0L));
        result.setTotalSpaceCount(totalSpaceCount);
        result.setRecentNewUserCount(recentNewUserCount);
        result.setRecentUploadCount(Optional.ofNullable(pictureStats.getRecentUploadCount()).orElse(0L));
        result.setRecentActiveUserCount(Optional.ofNullable(pictureStats.getRecentActiveUserCount()).orElse(0L));
        result.setDailyStats(mergedDailyStats);
        return ResultUtils.success(result);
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

    private int normalizeDays(Integer days) {
        if (days == null) {
            return 7;
        }
        return Math.min(Math.max(days, 1), 30);
    }
}
