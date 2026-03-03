package com.cjlabs.tgwatcher.watch.service;

import com.cjlabs.tgwatcher.config.TelegramBotConfig;
import com.cjlabs.tgwatcher.domain.bo.TgWatcherProperties;
import com.cjlabs.tgwatcher.push.service.TelegramMessageSender;
import com.cjlabs.tgwatcher.service.GroupKeywordMatcher;
import com.cjlabs.tgwatcher.service.MessageFilter;
import com.cjlabs.tgwatcher.storage.RocksDbStore;

import com.cjlabs.tgwatcher.watch.domain.bo.MessageProcessResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Telegram 消息监听服务
 * 负责监听 Telegram 消息、过滤、匹配关键词、存储和转发处理
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TelegramMessageListenerService {

    private final TgWatcherProperties tgWatcherProperties;
    private final RocksDbStore rocksDbStore;
    private final MessageFilter messageFilter;
    private final TelegramMessageSender messageSender;

    /**
     * 处理接收到的 Telegram 消息
     * 这是消息处理的核心流程
     *
     * @param messageId     消息ID
     * @param userId        用户ID
     * @param sourceGroupId 来源群组ID
     * @param messageText   消息文本
     * @param isForwarded   是否为转发消息
     * @return 处理结果，包含是否转发、转发目标等信息
     */
    public MessageProcessResult processMessage(
            Long messageId,
            Long userId,
            String sourceGroupId,
            String sourceGroupName,
            String messageText,
            boolean isForwarded) {

        log.info("接收到消息: msgId={}, userId={}, groupId={}, text长度={}",
                messageId, userId, sourceGroupId, messageText != null ? messageText.length() : 0);

        MessageProcessResult result = new MessageProcessResult();
        result.setMessageId(messageId);
        result.setUserId(userId);
        result.setSourceGroupId(sourceGroupId);
        result.setReceived(true);

        // ==================== 第一步：全局过滤 ====================
        if (!messageFilter.shouldProcess(userId, sourceGroupId, messageText, isForwarded)) {
            result.setFiltered(true);
            log.debug("消息被过滤: msgId={}", messageId);
            return result;
        }

        // ==================== 第二步：去重检查 ====================
        String messageHash = generateMessageHash(userId, sourceGroupId, messageText);
        String hashKey = "msg:hash:" + messageHash;

        try {
            if (rocksDbStore.containsKey(hashKey)) {
                result.setDeduped(true);
                log.debug("消息已去重: msgId={}", messageId);
                return result;
            }
        } catch (Exception e) {
            log.warn("去重检查失败: {}", e.getMessage());
        }

        result.setMatched(true);

        // ==================== 第三步：检查消息来源群组是否在配置中 ====================
        // 如果消息来自配置的目标群组，则不做处理（避免循环转发）
        TgWatcherProperties.GroupConfig matchingGroupConfig = tgWatcherProperties.getGroupConfig(sourceGroupId);
        if (matchingGroupConfig != null) {
            log.debug("消息来源于配置的群组，不做处理: msgId={}, groupId={}", messageId, sourceGroupId);
            result.setFiltered(true);
            return result;
        }

        // ==================== 第四步：检查关键词匹配 ====================
        try {
            TgWatcherProperties.GroupConfig groupConfig = tgWatcherProperties.getGroups().getFirst();

            Set<String> keywordSet = groupConfig.getKeywords();
            // 检查消息是否包含关键词
            if (!containsKeywords(messageText, keywordSet)) {
                log.debug("消息未匹配关键词: msgId={}", messageId);
                return result;
            }

            // 针对匹配的群组发送转发消息（带可点击的按钮）
            String notificationMessage = buildNotificationMessage(messageId, userId, sourceGroupId, sourceGroupName, messageText);

            boolean sendSuccess = messageSender.sendMessageWithButtons(
                    groupConfig.getId(),
                    notificationMessage,
                    sourceGroupId,
                    sourceGroupName,
                    userId);
            if (!sendSuccess) {
                log.warn("消息转发失败: msgId={}, groupId={}", messageId, groupConfig.getId());
            }
        } catch (Exception e) {
            log.warn("处理消息转发时发生错误: msgId={}, error={}", messageId, e.getMessage(), e);
        }

        // ==================== 第四步：标记为已处理 ====================
        try {
            // 存储消息哈希以用于去重
            Map<String, Object> hashData = new HashMap<>();
            hashData.put("messageId", messageId);
            hashData.put("userId", userId);
            hashData.put("groupId", sourceGroupId);
            rocksDbStore.put(hashKey, hashData);
        } catch (Exception e) {
            log.warn("保存消息哈希失败: {}", e.getMessage());
        }

        result.setProcessed(true);
        return result;
    }

    // ==================== 私有方法 ====================

    /**
     * 检查消息是否包含关键词
     * 如果关键词集合为空，则认为包含（不过滤）
     * 否则检查消息文本是否包含任意一个关键词（不区分大小写）
     */
    private boolean containsKeywords(String messageText, Set<String> keywordSet) {
        if (messageText == null || messageText.isEmpty()) {
            return false;
        }
        
        // 如果没有配置关键词，则不过滤
        if (keywordSet == null || keywordSet.isEmpty()) {
            return true;
        }
        
        String lowerCaseText = messageText.toLowerCase();
        for (String keyword : keywordSet) {
            if (keyword != null && !keyword.isEmpty() 
                    && lowerCaseText.contains(keyword.toLowerCase())) {
                return true;
            }
        }
        return false;
    }

    /**
     * 生成消息哈希值，用于去重
     */
    private String generateMessageHash(Long userId, String sourceGroupId, String messageText) {
        // 简单实现：使用 messageId 和消息内容的哈希值
        return Integer.toHexString(Objects.hash(userId, sourceGroupId, messageText));
    }

    /**
     * 构建通知消息
     * 用于向目标群组发送匹配结果的消息
     */
    private String buildNotificationMessage(Long messageId, Long userId, String groupId, String sourceGroupName, String messageText) {
        StringBuilder sb = new StringBuilder();
        sb.append("<b>📢 消息监听通知</b>\n");
        sb.append("─────────────────\n");
        sb.append("<b>来源群组:</b> ").append(groupId).append("\n");
        sb.append("<b>来源群组:</b> ").append("@").append(sourceGroupName).append("\n");
        sb.append("<b>用户ID:</b> ").append(userId).append("\n");
        sb.append("<b>时间:</b> ").append(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))).append("\n");
        sb.append("─────────────────\n");
        sb.append("<b>消息内容:</b>\n");
        sb.append("<code>").append(escapeHtml(messageText)).append("</code>");

        return sb.toString();
    }

    /**
     * 转义HTML特殊字符
     */
    private String escapeHtml(String text) {
        if (text == null) {
            return "";
        }
        return text.replaceAll("&", "&amp;")
                   .replaceAll("<", "&lt;")
                   .replaceAll(">", "&gt;")
                   .replaceAll("\"", "&quot;")
                   .replaceAll("'", "&#39;");
    }

}
