package com.lawlink.pro.controller;

import com.lawlink.pro.entity.ChatMessage;
import com.lawlink.pro.entity.Consultation;
import com.lawlink.pro.entity.User;
import com.lawlink.pro.mapper.ChatMessageMapper;
import com.lawlink.pro.mapper.ConsultationMapper;
import com.lawlink.pro.mapper.UserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.messaging.handler.annotation.DestinationVariable;

import java.util.List;
import java.util.Map;

@Controller
public class ChatController {

    @Autowired
    private ChatMessageMapper chatMessageMapper;

    @Autowired
    private ConsultationMapper consultationMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    @MessageMapping("/chat.user-joined/{consultationId}")
    @SendTo("/topic/chat/{consultationId}")
    public Map<String, Object> handleUserJoined(@Payload Map<String, Object> joinEvent,
                                                @DestinationVariable Long consultationId) {
        // 通知其他用户该咨询会话现在有活跃用户
        notifyConsultationStatusUpdate(consultationId, "ACTIVE");

        return Map.of(
            "type", "user_joined",
            "userId", joinEvent.get("userId"),
            "userName", joinEvent.get("userName"),
            "consultationId", consultationId,
            "timestamp", joinEvent.get("timestamp")
        );
    }

    @MessageMapping("/chat.user-left/{consultationId}")
    @SendTo("/topic/chat/{consultationId}")
    public Map<String, Object> userLeft(@Payload Map<String, Object> leaveEvent,
                                        @DestinationVariable Long consultationId) {
        // 通知其他用户该咨询会话的活跃用户离开了
        notifyConsultationStatusUpdate(consultationId, "INACTIVE");

        return Map.of(
            "type", "user_left",
            "userId", leaveEvent.get("userId"),
            "userName", leaveEvent.get("userName"),
            "consultationId", consultationId,
            "timestamp", leaveEvent.get("timestamp")
        );
    }

    @MessageMapping("/chat.send/{consultationId}")
    @SendTo("/topic/chat/{consultationId}")
    public ChatMessage sendMessage(@Payload ChatMessage message,
                                   @DestinationVariable Long consultationId) {
        message.setConsultationId(consultationId);

        try {
            // 检查咨询状态，防止在已结束的咨询中发送消息
            Consultation consultation = consultationMapper.selectById(consultationId);

            if (consultation == null) {
                throw new RuntimeException("咨询会话不存在");
            }

            if ("ENDED".equals(consultation.getStatus())) {
                throw new RuntimeException("该咨询已结束，无法发送新消息");
            }

            // 插入消息到数据库，MyBatis会自动设置生成的id
            int result = chatMessageMapper.insert(message);

            if (result > 0 && message.getId() != null) {
                // 获取发送者信息并设置senderName
                if (message.getSenderId() != null) {
                    try {
                        User sender = userMapper.selectById(message.getSenderId());
                        if (sender != null) {
                            message.setSenderName(sender.getRealName() != null ? sender.getRealName() : sender.getUsername());
                            // 设置发送者头像
                            message.setSenderAvatar(sender.getAvatar());
                        }
                    } catch (Exception e) {
                        // 如果查询失败，使用默认名称
                        message.setSenderName("用户");
                        System.err.println("获取发送者信息失败: " + e.getMessage());
                    }
                }

                // 设置其他必要字段
                // "本人已明确，结束本次咨询"消息需要等待对方已读后才结束咨询，所以暂时设为未读
                message.setIsRead(0);

                // 广播未读消息数量变化给相关用户
                broadcastUnreadCountUpdate(consultationId);

                return message;
            } else {
                throw new RuntimeException("消息插入失败");
            }
        } catch (Exception e) {
            System.err.println("消息处理失败: " + e.getMessage());
            throw new RuntimeException("消息发送失败: " + e.getMessage());
        }
    }

    /**
     * 广播未读消息数量变化给相关用户
     */
    private void broadcastUnreadCountUpdate(Long consultationId) {
        try {
            // 获取咨询会话信息
            Consultation consultation = consultationMapper.selectAll().stream()
                    .filter(c -> c.getId().equals(consultationId))
                    .findFirst()
                    .orElse(null);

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

                // 如果有管理员，也广播给管理员（这里简化处理，实际可以根据需要扩展）
                // TODO: 如果需要支持管理员接收所有消息，可以在这里添加逻辑
            }
        } catch (Exception e) {
            System.err.println("广播未读消息数量失败: " + e.getMessage());
        }
    }

    /**
     * 通知相关用户咨询状态更新
     */
    private void notifyConsultationStatusUpdate(Long consultationId, String status) {
        try {
            // 获取咨询会话信息
            Consultation consultation = consultationMapper.selectAll().stream()
                    .filter(c -> c.getId().equals(consultationId))
                    .findFirst()
                    .orElse(null);

            if (consultation != null) {
                // 创建状态更新事件
                Map<String, Object> statusEvent = Map.of(
                    "type", "consultation_status_update",
                    "consultationId", consultationId,
                    "status", status,
                    "clientName", consultation.getClientName(),
                    "lawyerName", consultation.getLawyerName(),
                    "timestamp", System.currentTimeMillis()
                );

                // 通知律师
                if (consultation.getLawyerId() != null) {
                    messagingTemplate.convertAndSend("/topic/consultation/" + consultation.getLawyerId(), statusEvent);
                }

                // 通知客户
                if (consultation.getClientUserId() != null) {
                    messagingTemplate.convertAndSend("/topic/consultation/" + consultation.getClientUserId(), statusEvent);
                }

                // 通知所有管理员
                messagingTemplate.convertAndSend("/topic/admin/consultation-updates", statusEvent);
            }
        } catch (Exception e) {
            System.err.println("通知咨询状态更新失败: " + e.getMessage());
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
}