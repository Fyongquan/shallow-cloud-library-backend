package com.fyq.shallowcloudlibrarybackend.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fyq.shallowcloudlibrarybackend.common.ErrorCode;
import com.fyq.shallowcloudlibrarybackend.config.CosClientConfig;
import com.fyq.shallowcloudlibrarybackend.constant.AuthConstant;
import com.fyq.shallowcloudlibrarybackend.constant.CommonConstant;
import com.fyq.shallowcloudlibrarybackend.constant.UserConstant;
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
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;
import org.springframework.web.multipart.MultipartFile;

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

@Slf4j
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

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

    @Override
    public long userRegister(String userAccount, String userPassword, String checkPassword) {
        if (StrUtil.hasBlank(userAccount, userPassword, checkPassword)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "Parameters are empty");
        }
        if (userAccount.length() < 4) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "User account is too short");
        }
        if (userPassword.length() < 8 || checkPassword.length() < 8) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "User password is too short");
        }
        if (!userPassword.equals(checkPassword)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "Passwords do not match");
        }
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("userAccount", userAccount);
        long count = this.baseMapper.selectCount(queryWrapper);
        if (count > 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "Account already exists");
        }
        String encryptPassword = getEncryptPassword(userPassword);
        User user = new User();
        user.setUserAccount(userAccount);
        user.setUserPassword(encryptPassword);
        user.setUserName("anonymous");
        user.setUserRole(UserConstant.DEFAULT_ROLE);
        user.setUserScore(0L);
        boolean saveResult = this.save(user);
        if (!saveResult) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "Register failed due to database error");
        }
        return user.getId();
    }

    @Override
    public LoginUserVO userLogin(String userAccount, String userPassword) {
        if (StrUtil.hasBlank(userAccount, userPassword)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "鍙傛暟涓虹┖");
        }
        if (userAccount.length() < 4) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "璐﹀彿閿欒");
        }
        if (userPassword.length() < 8) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "瀵嗙爜閿欒");
        }
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("userAccount", userAccount);
        queryWrapper.eq("userPassword", getEncryptPassword(userPassword));
        User user = this.baseMapper.selectOne(queryWrapper);
        if (user == null) {
            log.info("用户不存在或密码错误");
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户不存在或密码错误");
        }
        resetVipRoleIfExpired(user);
        return this.getLoginUserVO(user);
    }

    @Override
    public User getLoginUser(HttpServletRequest request) {
        User currentUser = buildLoginUserFromRequest(request);
        if (currentUser == null || currentUser.getId() == null) {
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR);
        }
        currentUser = this.getById(currentUser.getId());
        if (currentUser == null) {
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR);
        }
        resetVipRoleIfExpired(currentUser);
        return currentUser;
    }

    @Override
    public boolean userLogout() {
        return true;
    }

    private User buildLoginUserFromRequest(HttpServletRequest request) {
        Object userIdValue = request.getAttribute(AuthConstant.USER_ID_ATTRIBUTE);
        if (userIdValue == null) {
            return null;
        }
        try {
            User loginUser = new User();
            loginUser.setId(Long.parseLong(String.valueOf(userIdValue)));
            Object userAccountValue = request.getAttribute(AuthConstant.USER_ACCOUNT_ATTRIBUTE);
            Object userRoleValue = request.getAttribute(AuthConstant.USER_ROLE_ATTRIBUTE);
            loginUser.setUserAccount(userAccountValue == null ? null : String.valueOf(userAccountValue));
            loginUser.setUserRole(userRoleValue == null ? null : String.valueOf(userRoleValue));
            return loginUser;
        } catch (NumberFormatException e) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "Invalid user identity format");
        }
    }

    @Override
    public boolean isAdmin(User user) {
        return user != null && UserConstant.ADMIN_ROLE.equals(user.getUserRole());
    }

    @Override
    public LoginUserVO getLoginUserVO(User user) {
        if (user == null) {
            return null;
        }
        LoginUserVO loginUserVO = new LoginUserVO();
        BeanUtils.copyProperties(user, loginUserVO);
        return loginUserVO;
    }

    @Override
    public String getEncryptPassword(String userPassword) {
        final String salt = "sazhi";
        return DigestUtils.md5DigestAsHex((salt + userPassword).getBytes());
    }

    @Override
    public UserVO getUserVO(User user) {
        if (user == null) {
            return null;
        }
        UserVO userVO = new UserVO();
        BeanUtils.copyProperties(user, userVO);
        return userVO;
    }

    @Override
    public List<UserVO> getUserVOList(List<User> userList) {
        if (CollUtil.isEmpty(userList)) {
            return new ArrayList<>();
        }
        return userList.stream().map(this::getUserVO).collect(Collectors.toList());
    }

    @Override
    public boolean exchangeVip(User user, String vipCode) {
        if (user == null || user.getId() == null) {
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR);
        }
        if (StrUtil.isBlank(vipCode)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "VIP exchange code cannot be empty");
        }
        VipCode targetVipCode = validateAndMarkVipCode(vipCode.trim());
        updateUserVipInfo(user, targetVipCode.getCode());
        return true;
    }

    @Override
    public boolean updateUserProfile(User user, UserProfileUpdateRequest userProfileUpdateRequest) {
        if (user == null || user.getId() == null) {
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR);
        }
        if (userProfileUpdateRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "Request is empty");
        }
        String userName = StrUtil.trim(userProfileUpdateRequest.getUserName());
        String userAvatar = StrUtil.trim(userProfileUpdateRequest.getUserAvatar());
        String userProfile = StrUtil.trim(userProfileUpdateRequest.getUserProfile());
        if (StrUtil.isBlank(userName)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "User name cannot be empty");
        }
        if (userName.length() > 20) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "User name cannot exceed 20 chars");
        }
        if (StrUtil.isNotBlank(userAvatar) && userAvatar.length() > 1024) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "Avatar URL is too long");
        }
        if (StrUtil.isNotBlank(userProfile) && userProfile.length() > 500) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "User profile cannot exceed 500 chars");
        }
        User updateUser = new User();
        updateUser.setId(user.getId());
        updateUser.setUserName(userName);
        updateUser.setUserAvatar(userAvatar);
        updateUser.setUserProfile(userProfile);
        boolean result = this.updateById(updateUser);
        if (!result) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "Failed to update user profile");
        }
        return true;
    }

    @Override
    public boolean updateUserPassword(User user, UserPasswordUpdateRequest userPasswordUpdateRequest) {
        if (user == null || user.getId() == null) {
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR);
        }
        if (userPasswordUpdateRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "Request is empty");
        }
        String oldPassword = StrUtil.trim(userPasswordUpdateRequest.getOldPassword());
        String newPassword = StrUtil.trim(userPasswordUpdateRequest.getNewPassword());
        String checkPassword = StrUtil.trim(userPasswordUpdateRequest.getCheckPassword());
        if (StrUtil.hasBlank(oldPassword, newPassword, checkPassword)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "Password fields cannot be empty");
        }
        if (oldPassword.length() < 8 || newPassword.length() < 8 || checkPassword.length() < 8) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "Password length must be at least 8");
        }
        if (!newPassword.equals(checkPassword)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "New passwords do not match");
        }
        if (oldPassword.equals(newPassword)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "New password must differ from old password");
        }
        User latestUser = this.getById(user.getId());
        if (latestUser == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "User does not exist");
        }
        String encryptOldPassword = getEncryptPassword(oldPassword);
        if (!encryptOldPassword.equals(latestUser.getUserPassword())) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "Old password is incorrect");
        }
        User updateUser = new User();
        updateUser.setId(latestUser.getId());
        updateUser.setUserPassword(getEncryptPassword(newPassword));
        boolean result = this.updateById(updateUser);
        if (!result) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "Failed to update password");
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
            log.error("Upload avatar failed, userId={}", user.getId(), e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "Avatar upload failed");
        } finally {
            fileManager.deleteTempFile(tempFile);
        }
    }

    @Override
    public QueryWrapper<User> getQueryWrapper(UserQueryRequest userQueryRequest) {
        if (userQueryRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "Request is empty");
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
                .orderBy(StrUtil.isNotBlank(sortField), CommonConstant.SORT_ORDER_ASC.equals(sortOrder), sortField);
        return queryWrapper;
    }

    private VipCode validateAndMarkVipCode(String vipCode) {
        vipCodeLock.lock();
        try {
            List<VipCode> vipCodeList = readVipCodeList();
            VipCode targetVipCode = vipCodeList.stream()
                    .filter(item -> vipCode.equalsIgnoreCase(item.getCode()) && !item.isHasUsed())
                    .findFirst()
                    .orElseThrow(() -> new BusinessException(ErrorCode.PARAMS_ERROR, "VIP exchange code is invalid or used"));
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
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "VIP exchange code config does not exist");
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
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "User does not exist");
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
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "VIP exchange failed");
        }
    }
    
    private void resetVipRoleIfExpired(User user) {
        if (user == null || user.getId() == null) {
            return;
        }
        if (!UserConstant.VIP_ROLE.equals(user.getUserRole())) {
            return;
        }
        Date vipExpireTime = user.getVipExpireTime();
        if (vipExpireTime != null && vipExpireTime.after(new Date())) {
            return;
        }
        User updateUser = new User();
        updateUser.setId(user.getId());
        updateUser.setUserRole(UserConstant.DEFAULT_ROLE);
        boolean updated = this.updateById(updateUser);
        if (updated) {
            user.setUserRole(UserConstant.DEFAULT_ROLE);
        }
    }
}

