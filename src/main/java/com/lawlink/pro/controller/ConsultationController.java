package com.lawlink.pro.controller;

import com.lawlink.pro.entity.ChatMessage;
import com.lawlink.pro.entity.Consultation;
import com.lawlink.pro.entity.User;
import com.lawlink.pro.mapper.ChatMessageMapper;
import com.lawlink.pro.mapper.ConsultationMapper;
import com.lawlink.pro.mapper.UserMapper;
import com.lawlink.pro.config.SecurityConfig;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.HashMap;

@RestController
@RequestMapping("/api/consultation")
public class ConsultationController {

    private static final Logger logger = LoggerFactory.getLogger(ConsultationController.class);

    @Autowired
    private ConsultationMapper consultationMapper;

    @Autowired
    private ChatMessageMapper chatMessageMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    @GetMapping("/list")
    public List<Consultation> list() {
        Long userId = SecurityConfig.getCurrentUserId();
        String role = SecurityConfig.getCurrentUserRole();

        logger.debug("咨询列表 - userId: {}, role: {}", userId, role);

        if (userId == null || role == null) {
            return List.of();
        }

        if ("ADMIN".equals(role)) {
            return consultationMapper.selectAll();
        } else if ("LAWYER".equals(role)) {
            return consultationMapper.selectByLawyerId(userId);
        } else if ("CLIENT".equals(role)) {
            return consultationMapper.selectByClientId(userId);
        }
        return List.of();
    }

    // 其他方法保持不变
    @GetMapping("/active")
    public Consultation getActiveConsultation() {
        Long userId = SecurityConfig.getCurrentUserId();
        String role = SecurityConfig.getCurrentUserRole();

        if (userId == null || !"CLIENT".equals(role)) {
            return null;
        }

        // 查找客户当前活跃的咨询会话（状态为ONLINE且最近的）
        List<Consultation> clientConsultations = consultationMapper.selectByClientId(userId);
        return clientConsultations.stream()
                .filter(c -> "ONLINE".equals(c.getStatus()))
                .findFirst()
                .orElse(null);
    }

    @PostMapping("/start")
    public Consultation start(@RequestBody Map<String, Object> requestData) {
        Long currentUserId = SecurityConfig.getCurrentUserId();
        String role = SecurityConfig.getCurrentUserRole();
        if (currentUserId == null || role == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "请先登录");
        }
        if (!"CLIENT".equals(role)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "仅客户可发起咨询");
        }

        Object lawyerIdObj = requestData.get("lawyerId");
        if (lawyerIdObj == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请选择律师");
        }
        Long lawyerId = Long.valueOf(lawyerIdObj.toString());

        User lawyer = userMapper.selectById(lawyerId);
        if (lawyer == null || !"LAWYER".equals(lawyer.getRole())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "所选律师不存在或无效");
        }

        logger.info("发起咨询 - clientUserId: {}, lawyerId: {}", currentUserId, lawyerId);

        Consultation consultation = new Consultation();
        consultation.setLawyerId(lawyerId);
        consultation.setClientUserId(currentUserId);  // 仅使用当前登录用户，不信任请求体
        consultation.setStatus("ONLINE");
        consultation.setStartedAt(java.time.LocalDateTime.now());

        try {
            consultationMapper.insert(consultation);
            Consultation newConsultation = consultationMapper.selectById(consultation.getId());
            if (newConsultation == null) {
                newConsultation = consultation;
            }
            broadcastConsultationCreated(newConsultation);
            return newConsultation;
        } catch (Exception e) {
            logger.error("发起咨询失败: {}", e.getMessage());
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "发起咨询失败，请稍后重试");
        }
    }

    @PostMapping("/end/{id}")
    public String end(@PathVariable Long id) {
        Consultation consultation = consultationMapper.selectById(id);
        if (consultation == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "咨询会话不存在");
        }

        // 更新咨询状态为已结束
        consultationMapper.endConsultation(id);

        // 发送系统消息通知咨询已结束
        sendConsultationEndedMessage(consultation);

        // 广播咨询结束事件给所有相关用户
        broadcastConsultationEnded(consultation);

        return "success";
    }

    @GetMapping("/{id}")
    public Consultation getConsultation(@PathVariable Long id) {
        return consultationMapper.selectById(id);
    }

    @GetMapping("/messages/{consultationId}")
    public List<ChatMessage> getMessages(@PathVariable Long consultationId) {
        return chatMessageMapper.selectByConsultationId(consultationId);
    }

    @GetMapping("/unread-count/{userId}")
    public Map<String, Integer> getUnreadCount(@PathVariable Long userId) {
        String role = SecurityConfig.getCurrentUserRole();
        List<Consultation> consultations = List.of();
        int totalUnread = 0;

        if ("ADMIN".equals(role) || "LAWYER".equals(role)) {
            // 管理员和律师：查询作为律师的咨询会话
            consultations = consultationMapper.selectByLawyerId(userId);
        } else if ("CLIENT".equals(role)) {
            // 客户：查询作为客户的咨询会话
            consultations = consultationMapper.selectByClientId(userId);
        }

        logger.debug("计算用户 {} (角色: {}) 的未读消息数量", userId, role);
        logger.debug("相关咨询会话数量: {}", consultations.size());

        for (Consultation consultation : consultations) {
            int unreadInSession = chatMessageMapper.countUnreadByConsultation(consultation.getId(), userId);
            totalUnread += unreadInSession;
            if (unreadInSession > 0) {
                logger.debug("咨询会话 {} 有 {} 条未读消息", consultation.getId(), unreadInSession);
            }
        }

        logger.debug("用户 {} 总未读消息数量: {}", userId, totalUnread);

        Map<String, Integer> result = new HashMap<>();
        result.put("unreadCount", totalUnread);
        return result;
    }

    @GetMapping("/unread-sessions/{userId}")
    public List<Consultation> getUnreadSessions(@PathVariable Long userId) {
        String role = SecurityConfig.getCurrentUserRole();
        List<Consultation> consultations = List.of();

        if ("ADMIN".equals(role) || "LAWYER".equals(role)) {
            // 管理员和律师：查询作为律师的咨询会话
            consultations = consultationMapper.selectByLawyerId(userId);





        } else if ("CLIENT".equals(role)) {
            // 客户：查询作为客户的咨询会话
            consultations = consultationMapper.selectByClientId(userId);
        }

        // 过滤出有未读消息的会话
        return consultations.stream()
                .filter(consultation -> chatMessageMapper.countUnreadByConsultation(consultation.getId(), userId) > 0)
                .toList();
    }


    @PostMapping("/mark-read/{consultationId}")
    public String markMessagesAsRead(@PathVariable Long consultationId) {
        Long userId = SecurityConfig.getCurrentUserId();
        logger.debug("用户 {} 标记咨询会话 {} 的消息为已读", userId, consultationId);

        // 标记消息为已读
        int updatedCount = chatMessageMapper.markAsRead(consultationId, userId);
        logger.debug("标记了 {} 条消息为已读", updatedCount);

        if (updatedCount > 0) {
            // 获取标记后的数据，找出哪些消息被标记为已读
            List<ChatMessage> messagesAfter = chatMessageMapper.selectByConsultationId(consultationId);
            List<Long> readMessageIds = messagesAfter.stream()
                    .filter(msg -> msg.getIsRead() == 1)
                    .map(ChatMessage::getId)
                    .toList();


            // 广播消息已读事件
            broadcastMessageReadEvent(consultationId, readMessageIds);

            // 广播未读消息数量变化
            broadcastUnreadCountUpdate(consultationId);
        }

        return "success";
    }

    @PostMapping("/mark-all-read/{userId}")
    public String markAllMessagesAsRead(@PathVariable Long userId) {
        logger.info("用户 {} 请求标记所有消息为已读", userId);

        String role = SecurityConfig.getCurrentUserRole();
        List<Consultation> consultations = List.of();

        if ("ADMIN".equals(role) || "LAWYER".equals(role)) {
            consultations = consultationMapper.selectByLawyerId(userId);
        } else if ("CLIENT".equals(role)) {
            consultations = consultationMapper.selectByClientId(userId);
        }

        int totalUpdated = 0;
        for (Consultation consultation : consultations) {
            int updated = chatMessageMapper.markAsRead(consultation.getId(), userId);
            totalUpdated += updated;
        }

        logger.info("用户 {} 总共标记了 {} 条消息为已读", userId, totalUpdated);

        // 广播未读消息数量变化（这里简化处理，实际应该广播给所有相关会话）
        Map<String, Object> updateEvent = Map.of(
            "type", "unread_count_update",
            "userId", userId,
            "unreadCount", 0,
            "timestamp", System.currentTimeMillis()
        );

        messagingTemplate.convertAndSend("/topic/unread/" + userId, updateEvent);

        return "success";
    }

    /**
     * 广播消息已读事件给相关用户
     */
    private void broadcastMessageReadEvent(Long consultationId, List<Long> readMessageIds) {
        try {
            Consultation consultation = consultationMapper.selectById(consultationId);
            if (consultation != null) {
                // 广播消息已读事件到聊天频道
                Map<String, Object> readEvent = Map.of(
                    "type", "message_read",
                    "consultationId", consultationId,
                    "readMessageIds", readMessageIds,
                    "timestamp", System.currentTimeMillis()
                );

                messagingTemplate.convertAndSend("/topic/chat/" + consultationId, readEvent);
            }
        } catch (Exception e) {
            System.err.println("广播消息已读事件失败: " + e.getMessage());
        }
    }

    /**
     * 广播未读消息数量变化给相关用户
     */
    private void broadcastUnreadCountUpdate(Long consultationId) {
        try {
            Consultation consultation = consultationMapper.selectById(consultationId);
            if (consultation != null) {
                // 广播给律师
                if (consultation.getLawyerId() != null) {
                    int lawyerUnreadCount = calculateUnreadCount(consultation.getLawyerId(), "LAWYER");
                    messagingTemplate.convertAndSend("/topic/unread/" + consultation.getLawyerId(),
                            Map.of("unreadCount", lawyerUnreadCount));
                }

                // 广播给客户（通过clientUserId）
                if (consultation.getClientUserId() != null) {
                    int clientUnreadCount = calculateUnreadCount(consultation.getClientUserId(), "CLIENT");
                    messagingTemplate.convertAndSend("/topic/unread/" + consultation.getClientUserId(),
                            Map.of("unreadCount", clientUnreadCount));
                }
            }
        } catch (Exception e) {
            System.err.println("广播未读消息数量失败: " + e.getMessage());
        }
    }

    /**
     * 计算用户的未读消息数量
     */
    private int calculateUnreadCount(Long userId, String role) {
        List<Consultation> consultations = List.of();

        if ("ADMIN".equals(role) || "LAWYER".equals(role)) {
            consultations = consultationMapper.selectByLawyerId(userId);
        } else if ("CLIENT".equals(role)) {
            consultations = consultationMapper.selectByClientId(userId);
        }

        int totalUnread = 0;
        for (Consultation consultation : consultations) {
            totalUnread += chatMessageMapper.countUnreadByConsultation(consultation.getId(), userId);
        }

        return totalUnread;
    }

    /**
     * 广播新咨询创建事件
     */
    private void broadcastConsultationCreated(Consultation consultation) {
        try {
            // 创建新咨询事件
            Map<String, Object> createEvent = Map.of(
                "type", "consultation_created",
                "action", "new_consultation",
                "consultationId", consultation.getId(),
                "clientName", consultation.getClientName(),
                "lawyerName", consultation.getLawyerName(),
                "status", consultation.getStatus(),
                "message", "有客户" + consultation.getClientName() + "发起新的咨询，请查看",
                "timestamp", System.currentTimeMillis()
            );

            // 广播到律师的咨询频道
            if (consultation.getLawyerId() != null) {
                messagingTemplate.convertAndSend("/topic/consultation/" + consultation.getLawyerId(), createEvent);
            }

            // 广播到客户的咨询频道
            if (consultation.getClientUserId() != null) {
                messagingTemplate.convertAndSend("/topic/consultation/" + consultation.getClientUserId(), createEvent);
            }

            // 广播到管理员频道
            messagingTemplate.convertAndSend("/topic/admin/consultation-updates", createEvent);

            // 广播到全局咨询更新频道
            messagingTemplate.convertAndSend("/topic/consultation/global-updates", createEvent);

            logger.info("已广播新咨询创建事件: consultationId={}, client={}, lawyer={}",
                       consultation.getId(), consultation.getClientName(), consultation.getLawyerName());

        } catch (Exception e) {
            logger.error("广播新咨询创建事件失败: {}", e.getMessage());
        }
    }

    /**
     * 发送咨询结束的系统消息
     */
    private void sendConsultationEndedMessage(Consultation consultation) {
        try {
            // 创建系统结束消息
            ChatMessage endMessage = new ChatMessage();
            endMessage.setConsultationId(consultation.getId());
            endMessage.setSenderId(0L); // 系统消息使用ID 0
            endMessage.setReceiverId(consultation.getClientUserId()); // 发送给客户
            endMessage.setContent("咨询会话已结束。如有需要，可以发起新的咨询。");
            endMessage.setIsRead(0);

            // 插入系统消息
            chatMessageMapper.insert(endMessage);

            // 同时创建另一条发送给律师的消息
            ChatMessage endMessageToLawyer = new ChatMessage();
            endMessageToLawyer.setConsultationId(consultation.getId());
            endMessageToLawyer.setSenderId(0L); // 系统消息
            endMessageToLawyer.setReceiverId(consultation.getLawyerId()); // 发送给律师
            endMessageToLawyer.setContent("咨询会话已结束。如有需要，可以发起新的咨询。");
            endMessageToLawyer.setIsRead(0);

            chatMessageMapper.insert(endMessageToLawyer);

            // 广播未读消息数量更新
            broadcastUnreadCountUpdate(consultation.getId());

            // 广播系统消息到聊天频道，让双方都能收到
            Map<String, Object> systemMessageEvent = Map.of(
                "type", "chat_message",
                "id", endMessage.getId(),
                "consultationId", consultation.getId(),
                "senderId", 0L,
                "senderName", "系统",
                "receiverId", consultation.getClientUserId(),
                "content", "咨询会话已结束。如有需要，可以发起新的咨询。",
                "isRead", 0,
                "createdAt", endMessage.getCreatedAt().toString()
            );

            messagingTemplate.convertAndSend("/topic/chat/" + consultation.getId(), systemMessageEvent);

            logger.info("已发送咨询结束系统消息: consultationId={}", consultation.getId());

        } catch (Exception e) {
            logger.error("发送咨询结束系统消息失败: {}", e.getMessage());
        }
    }

    /**
     * 广播咨询结束事件给所有相关用户
     */
    private void broadcastConsultationEnded(Consultation consultation) {
        try {
            // 创建咨询结束事件
            Map<String, Object> endEvent = Map.of(
                "type", "consultation_ended",
                "action", "status_changed",
                "consultationId", consultation.getId(),
                "clientName", consultation.getClientName(),
                "lawyerName", consultation.getLawyerName(),
                "oldStatus", "ONLINE",
                "newStatus", "ENDED",
                "timestamp", System.currentTimeMillis()
            );

            // 广播到所有相关用户的咨询频道
            if (consultation.getClientUserId() != null) {
                messagingTemplate.convertAndSend("/topic/consultation/" + consultation.getClientUserId(), endEvent);
            }
            if (consultation.getLawyerId() != null) {
                messagingTemplate.convertAndSend("/topic/consultation/" + consultation.getLawyerId(), endEvent);
            }

            // 广播到管理员频道
            messagingTemplate.convertAndSend("/topic/admin/consultation-updates", endEvent);

            // 广播到全局咨询状态更新频道
            messagingTemplate.convertAndSend("/topic/consultation/global-updates", endEvent);

            logger.info("已广播咨询结束事件: consultationId={}, client={}, lawyer={}",
                       consultation.getId(), consultation.getClientName(), consultation.getLawyerName());

        } catch (Exception e) {
            logger.error("广播咨询结束事件失败: {}", e.getMessage());
        }
    }


}