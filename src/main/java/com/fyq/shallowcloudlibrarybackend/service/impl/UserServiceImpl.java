package com.fyq.shallowcloudlibrarybackend.service.impl;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fyq.shallowcloudlibrarybackend.common.ErrorCode;
import com.fyq.shallowcloudlibrarybackend.constant.CommonConstant;
import com.fyq.shallowcloudlibrarybackend.constant.UserConstant;
import com.fyq.shallowcloudlibrarybackend.config.CosClientConfig;
import com.fyq.shallowcloudlibrarybackend.exception.BusinessException;
import com.fyq.shallowcloudlibrarybackend.manager.CosManager;
import com.fyq.shallowcloudlibrarybackend.manager.FileManager;
import com.fyq.shallowcloudlibrarybackend.mapper.UserMapper;
import com.fyq.shallowcloudlibrarybackend.model.dto.user.UserPasswordUpdateRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.user.UserProfileUpdateRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.user.UserQueryRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.user.VipCode;
import com.fyq.shallowcloudlibrarybackend.model.entity.User;
import com.fyq.shallowcloudlibrarybackend.model.vo.LoginUserVO;
import com.fyq.shallowcloudlibrarybackend.model.vo.UserVO;
import com.fyq.shallowcloudlibrarybackend.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;
import org.springframework.web.multipart.MultipartFile;

import jakarta.servlet.http.HttpServletRequest;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.concurrent.locks.ReentrantLock;
import java.util.stream.Collectors;

/**
 * @author 付yq
 */
@Slf4j
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User>
        implements UserService {

    private static final String VIP_CODE_FILE_RELATIVE_PATH = "src/main/resources/biz/vipCode.json";

    private final ReentrantLock vipCodeLock = new ReentrantLock();
    private final FileManager fileManager;
    private final CosManager cosManager;
    private final CosClientConfig cosClientConfig;

    public UserServiceImpl(FileManager fileManager, CosManager cosManager, CosClientConfig cosClientConfig) {
        this.fileManager = fileManager;
        this.cosManager = cosManager;
        this.cosClientConfig = cosClientConfig;
    }

    /**
     * 用户注册
     * @param userAccount   用户账户
     * @param userPassword  用户密码
     * @param checkPassword 校验密码
     * @return 新用户id
     */
    @Override
    public long userRegister(String userAccount, String userPassword, String checkPassword) {
        // 1、校验
        if (StrUtil.hasBlank(userAccount, userPassword, checkPassword)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "参数为空");
        }
        if (userAccount.length() < 4) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户账号过短");
        }
        if (userPassword.length() < 8 || checkPassword.length() < 8) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户密码过短");
        }
        if (!userPassword.equals(checkPassword)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "两次输入的密码不一致");
        }
        // 2、检查是否重复
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("userAccount", userAccount);
        long count = this.baseMapper.selectCount(queryWrapper);
        if (count > 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "账号重复");
        }
        // 3、加密
        String encryptPassword = getEncryptPassword(userPassword);
        // 4、插入数据
        User user = new User();
        user.setUserAccount(userAccount);
        user.setUserPassword(encryptPassword);
        user.setUserName("无名");
        user.setUserRole(UserConstant.DEFAULT_ROLE);
        boolean saveResult = this.save(user);
        if (!saveResult) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "注册失败，数据库错误");
        }
        return user.getId();
    }

    /**
     * 用户登录
     * @param userAccount  用户账户
     * @param userPassword 用户密码
     * @return 脱敏后的用户信息
     */
    @Override
    public LoginUserVO userLogin(String userAccount, String userPassword, HttpServletRequest request) {
        // 1、校验
        if (StrUtil.hasBlank(userAccount, userPassword)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "参数为空");
        }
        if (userAccount.length() < 4) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "账号错误");
        }
        if (userPassword.length() < 8) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "密码错误");
        }
        // 2、加密
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("userAccount", userAccount);
        queryWrapper.eq("userPassword", getEncryptPassword(userPassword));
        User user = this.baseMapper.selectOne(queryWrapper);
        // 用户不存在
        if (user == null) {
            log.info("用户不存在或密码错误");
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户不存在或密码错误");
        }
        // 3、记录用户的登录信息
        request.getSession().setAttribute(UserConstant.USER_LOGIN_STATE, user);
        return this.getLoginUserVO(user);
    }


    /**
     * 获取当前登录用户
     * @param request 用户请求
     */
    @Override
    public User getLoginUser(HttpServletRequest request) {
        //先判断是否已登录
        User currentUser = (User) request.getSession().getAttribute(UserConstant.USER_LOGIN_STATE);
        if (currentUser == null || currentUser.getId() == null) {
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR);
        }
        // 从数据库中查询用户信息
        currentUser = this.getById(currentUser.getId());
        if (currentUser == null) {
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR);
        }
        return currentUser;
    }

    /**
     * 用户注销
     * 从session中移除用户
     * @param request 用户请求
     */
    @Override
    public boolean userLogout(HttpServletRequest request) {
        // 判断是否已登录
        Object userObj = request.getSession().getAttribute(UserConstant.USER_LOGIN_STATE);
        if (userObj == null) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "未登录");
        }
        // 移除登录状态
        request.getSession().removeAttribute(UserConstant.USER_LOGIN_STATE);
        return true;
    }

    /**
     * @param user: 
     * @return boolean
     * @author FuYongquan
     * @description
     * @date 2025/10/12 22:55
     */
    @Override
    public boolean isAdmin(User user) {
        return user != null && UserConstant.ADMIN_ROLE.equals(user.getUserRole());
    }

    /**
     * @param user:
     * @return LoginUserVO
     * @author FuYongquan
     * @description 获取脱敏的用户信息
     * @date 2025/10/12 22:59
     */
    @Override
    public LoginUserVO getLoginUserVO(User user) {
        if (user == null) {
            return null;
        }
        LoginUserVO loginUserVO = new LoginUserVO();
        BeanUtils.copyProperties(user, loginUserVO);
        return loginUserVO;
    }

    /**
     * 密码加密
     * @param userPassword 用户密码
     * @return 加密后的密码
     */
    @Override
    public String getEncryptPassword(String userPassword) {
        // md5加密
        final String SALT = "sazhi";
        return DigestUtils.md5DigestAsHex((SALT + userPassword).getBytes());
    }

    /**
     * 获取脱敏的用户信息
     * @param user 用户
     * @return 脱敏的用户信息
     */
    @Override
    public UserVO getUserVO(User user) {
        if (user == null) {
            return null;
        }
        UserVO userVO = new UserVO();
        BeanUtils.copyProperties(user, userVO);
        return userVO;
    }

    /**
     * 获取脱敏的用户信息列表
     * @param userList 用户列表
     * @return 脱敏的用户信息列表
     */
    @Override
    public List<UserVO> getUserVOList(List<User> userList) {
        if (CollUtil.isEmpty(userList)) {
            return new ArrayList<>();
        }
        return userList.stream().map(this::getUserVO)
                .collect(Collectors.toList());
    }

    @Override
    public boolean exchangeVip(User user, String vipCode) {
        if (user == null || user.getId() == null) {
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR);
        }
        if (StrUtil.isBlank(vipCode)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "会员兑换码不能为空");
        }
        VipCode targetVipCode = validateAndMarkVipCode(vipCode.trim());
        updateUserVipInfo(user, targetVipCode.getCode());
        return true;
    }

    /**
     * 将查询条件转换为查询Wrapper
     * @param userQueryRequest 查询条件
     * @return 查询Wrapper
     */
    @Override
    public boolean updateUserProfile(User user, UserProfileUpdateRequest userProfileUpdateRequest) {
        if (user == null || user.getId() == null) {
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR);
        }
        if (userProfileUpdateRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "请求参数为空");
        }
        String userName = StrUtil.trim(userProfileUpdateRequest.getUserName());
        String userAvatar = StrUtil.trim(userProfileUpdateRequest.getUserAvatar());
        String userProfile = StrUtil.trim(userProfileUpdateRequest.getUserProfile());
        if (StrUtil.isBlank(userName)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "昵称不能为空");
        }
        if (userName.length() > 20) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "昵称长度不能超过 20");
        }
        if (StrUtil.isNotBlank(userAvatar) && userAvatar.length() > 1024) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "头像地址过长");
        }
        if (StrUtil.isNotBlank(userProfile) && userProfile.length() > 500) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "个人简介不能超过 500 字");
        }
        User updateUser = new User();
        updateUser.setId(user.getId());
        updateUser.setUserName(userName);
        updateUser.setUserAvatar(userAvatar);
        updateUser.setUserProfile(userProfile);
        boolean result = this.updateById(updateUser);
        if (!result) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "更新个人资料失败");
        }
        return true;
    }

    @Override
    public boolean updateUserPassword(User user, UserPasswordUpdateRequest userPasswordUpdateRequest) {
        if (user == null || user.getId() == null) {
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR);
        }
        if (userPasswordUpdateRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "请求参数为空");
        }
        String oldPassword = StrUtil.trim(userPasswordUpdateRequest.getOldPassword());
        String newPassword = StrUtil.trim(userPasswordUpdateRequest.getNewPassword());
        String checkPassword = StrUtil.trim(userPasswordUpdateRequest.getCheckPassword());
        if (StrUtil.hasBlank(oldPassword, newPassword, checkPassword)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "密码参数不能为空");
        }
        if (oldPassword.length() < 8 || newPassword.length() < 8 || checkPassword.length() < 8) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "密码长度不能小于 8 位");
        }
        if (!newPassword.equals(checkPassword)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "两次输入的新密码不一致");
        }
        if (oldPassword.equals(newPassword)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "新密码不能与原密码相同");
        }
        User latestUser = this.getById(user.getId());
        if (latestUser == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "用户不存在");
        }
        String encryptOldPassword = getEncryptPassword(oldPassword);
        if (!encryptOldPassword.equals(latestUser.getUserPassword())) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "原密码错误");
        }
        User updateUser = new User();
        updateUser.setId(latestUser.getId());
        updateUser.setUserPassword(getEncryptPassword(newPassword));
        boolean result = this.updateById(updateUser);
        if (!result) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "修改密码失败");
        }
        return true;
    }

    @Override
    public String uploadUserAvatar(MultipartFile multipartFile, User user) {
        if (user == null || user.getId() == null) {
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR);
        }
        fileManager.validPicture(multipartFile);
        String originalFilename = multipartFile.getOriginalFilename();
        String suffix = FileUtil.getSuffix(originalFilename);
        String safeSuffix = StrUtil.isBlank(suffix) ? "png" : suffix;
        String uploadFilename = String.format("%s_%s.%s",
                DateUtil.formatDate(new Date()), RandomUtil.randomString(12), safeSuffix);
        String uploadPath = String.format("avatar/%s/%s", user.getId(), uploadFilename);
        File tempFile = null;
        try {
            tempFile = File.createTempFile("avatar_", "." + safeSuffix);
            multipartFile.transferTo(tempFile);
            cosManager.putObject(uploadPath, tempFile);
            return cosClientConfig.getHost() + "/" + uploadPath;
        } catch (IOException e) {
            log.error("用户头像上传失败, userId={}", user.getId(), e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "头像上传失败");
        } finally {
            fileManager.deleteTempFile(tempFile);
        }
    }

    @Override
    public QueryWrapper<User> getQueryWrapper(UserQueryRequest userQueryRequest) {
        if (userQueryRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "请求参数为空");
        }
        Long id = userQueryRequest.getId();
        String userAccount = userQueryRequest.getUserAccount();
        String userName = userQueryRequest.getUserName();
        String userProfile = userQueryRequest.getUserProfile();
        String userRole = userQueryRequest.getUserRole();
        String sortField = userQueryRequest.getSortField();
        String sortOrder = userQueryRequest.getSortOrder();
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq(ObjUtil.isNotNull(id), "id", id)
                .eq(StrUtil.isNotBlank(userRole), "userRole", userRole)
                .like(StrUtil.isNotBlank(userAccount), "userAccount", userAccount)
                .like(StrUtil.isNotBlank(userName), "userName", userName)
                .like(StrUtil.isNotBlank(userProfile), "userProfile", userProfile)
                .orderBy(StrUtil.isNotBlank(sortField),
                        sortOrder.equals(CommonConstant.SORT_ORDER_ASC), sortField);
        return queryWrapper;
    }

    private VipCode validateAndMarkVipCode(String vipCode) {
        vipCodeLock.lock();
        try {
            List<VipCode> vipCodeList = readVipCodeList();
            VipCode targetVipCode = vipCodeList.stream()
                    .filter(item -> vipCode.equalsIgnoreCase(item.getCode()) && !item.isHasUsed())
                    .findFirst()
                    .orElseThrow(() -> new BusinessException(ErrorCode.PARAMS_ERROR, "会员兑换码无效或已使用"));
            targetVipCode.setHasUsed(true);
            writeVipCodeList(vipCodeList);
            return targetVipCode;
        } finally {
            vipCodeLock.unlock();
        }
    }

    private List<VipCode> readVipCodeList() {
        Path vipCodePath = getVipCodePath();
        if (!vipCodePath.toFile().exists()) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "会员兑换码配置不存在");
        }
        String content = FileUtil.readString(vipCodePath.toFile(), StandardCharsets.UTF_8);
        if (StrUtil.isBlank(content)) {
            return new ArrayList<>();
        }
        return JSONUtil.toList(JSONUtil.parseArray(content), VipCode.class);
    }

    private void writeVipCodeList(List<VipCode> vipCodeList) {
        Path vipCodePath = getVipCodePath();
        FileUtil.writeString(JSONUtil.toJsonPrettyStr(vipCodeList), vipCodePath.toFile(), StandardCharsets.UTF_8);
    }

    private Path getVipCodePath() {
        return Paths.get(System.getProperty("user.dir"), VIP_CODE_FILE_RELATIVE_PATH);
    }

    private void updateUserVipInfo(User user, String usedVipCode) {
        User latestUser = this.getById(user.getId());
        if (latestUser == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "用户不存在");
        }
        Calendar calendar = Calendar.getInstance();
        Date now = new Date();
        Date baseExpireTime = latestUser.getVipExpireTime();
        if (baseExpireTime != null && baseExpireTime.after(now)) {
            calendar.setTime(baseExpireTime);
        } else {
            calendar.setTime(now);
        }
        calendar.add(Calendar.MONTH, 12);

        User updateUser = new User();
        updateUser.setId(latestUser.getId());
        updateUser.setUserRole(UserConstant.VIP_ROLE);
        updateUser.setVipExpireTime(calendar.getTime());
        updateUser.setVipCode(usedVipCode);
        if (latestUser.getVipNumber() == null) {
            long vipCount = this.lambdaQuery().isNotNull(User::getVipNumber).count();
            updateUser.setVipNumber(10000L + vipCount + 1);
        }
        boolean result = this.updateById(updateUser);
        if (!result) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "会员兑换失败");
        }
    }


}




