package com.fyq.shallowcloudlibrarybackend.service;

import com.fyq.shallowcloudlibrarybackend.constant.UserConstant;
import com.fyq.shallowcloudlibrarybackend.model.dto.user.UserMessageAddRequest;
import com.fyq.shallowcloudlibrarybackend.model.entity.Message;
import com.fyq.shallowcloudlibrarybackend.model.entity.User;
import com.fyq.shallowcloudlibrarybackend.model.enums.MessageTypeEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.List;
import java.util.Set;

/**
 * 会员生命周期任务：到期提醒 + 到期回收
 */
@Slf4j
@Service
public class VipLifecycleNotifyService {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    /**
     * 在会员到期前 7/3/1 天发送提醒
     */
    private static final Set<Long> REMIND_DAYS = Set.of(7L, 3L, 1L);

    private final UserService userService;

    private final MessageService messageService;

    public VipLifecycleNotifyService(UserService userService, MessageService messageService) {
        this.userService = userService;
        this.messageService = messageService;
    }

    @Scheduled(cron = "${vip.lifecycle.cron:0 30 8 * * ?}")
    public void syncVipLifecycle() {
        LocalDate today = LocalDate.now();
        List<User> vipUsers = userService.lambdaQuery()
                .eq(User::getUserRole, UserConstant.VIP_ROLE)
                .isNotNull(User::getVipExpireTime)
                .list();
        if (vipUsers.isEmpty()) {
            return;
        }
        for (User user : vipUsers) {
            try {
                processUserVipLifecycle(user, today);
            } catch (Exception e) {
                log.error("sync vip lifecycle failed, userId={}", user.getId(), e);
            }
        }
    }

    private void processUserVipLifecycle(User user, LocalDate today) {
        Date vipExpireTime = user.getVipExpireTime();
        if (vipExpireTime == null || user.getId() == null) {
            return;
        }
        LocalDate expireDate = Instant.ofEpochMilli(vipExpireTime.getTime())
                .atZone(ZoneId.systemDefault())
                .toLocalDate();
        if (vipExpireTime.before(new Date())) {
            recycleExpiredVipAndNotify(user, expireDate);
            return;
        }
        long daysLeft = ChronoUnit.DAYS.between(today, expireDate);
        if (!REMIND_DAYS.contains(daysLeft)) {
            return;
        }
        String content = String.format("您的会员将于 %s 到期（剩余 %d 天），到期后将恢复普通用户权益。",
                DATE_FORMATTER.format(expireDate), daysLeft);
        sendSystemMessageIfAbsentToday(user.getId(), content, today);
    }

    private void recycleExpiredVipAndNotify(User user, LocalDate expireDate) {
        User updateUser = new User();
        updateUser.setId(user.getId());
        updateUser.setUserRole(UserConstant.DEFAULT_ROLE);
        boolean updated = userService.updateById(updateUser);
        if (!updated) {
            return;
        }
        String content = String.format("您的会员已于 %s 到期，系统已恢复普通用户权益。",
                DATE_FORMATTER.format(expireDate));
        sendSystemMessageIfAbsentToday(user.getId(), content, LocalDate.now());
    }

    private void sendSystemMessageIfAbsentToday(Long userId, String content, LocalDate today) {
        Date dayStart = Date.from(today.atStartOfDay(ZoneId.systemDefault()).toInstant());
        boolean exists = messageService.lambdaQuery()
                .eq(Message::getUserId, userId)
                .eq(Message::getMessageType, MessageTypeEnum.SYSTEM.getValue())
                .eq(Message::getContent, content)
                .ge(Message::getCreateTime, dayStart)
                .exists();
        if (exists) {
            return;
        }
        UserMessageAddRequest addRequest = new UserMessageAddRequest();
        addRequest.setUserId(userId);
        addRequest.setMessageType(MessageTypeEnum.SYSTEM.getValue());
        addRequest.setContent(content);
        addRequest.setMessageState(0);
        messageService.addMessage(addRequest);
    }
}
