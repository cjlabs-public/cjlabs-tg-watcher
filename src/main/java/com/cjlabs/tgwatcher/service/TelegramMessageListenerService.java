package com.cjlabs.tgwatcher.service;

import com.cjlabs.tgwatcher.config.TelegramBotConfig;
import com.cjlabs.tgwatcher.domain.bo.TgWatcherProperties;
import com.cjlabs.tgwatcher.storage.RocksDbStore;
import com.cjlabs.tgwatcher.watch.domain.db.MessageRecordDB;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Telegram 消息监听服务
 * 负责监听 Telegram 消息、过滤、匹配关键词、存储和转发处理
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TelegramMessageListenerService {

    private final TgWatcherProperties tgWatcherProperties;
    private final TelegramBotConfig botConfig;
    private final RocksDbStore rocksDbStore;
    private final MessageFilter messageFilter;
    private final GroupKeywordMatcher groupKeywordMatcher;

    // 统计指标
    private final AtomicLong totalMessagesReceived = new AtomicLong(0);
    private final AtomicLong totalMessagesFiltered = new AtomicLong(0);
    private final AtomicLong totalMessagesMatched = new AtomicLong(0);
    private final AtomicLong totalMessagesDeduped = new AtomicLong(0);
    private final Map<String, AtomicLong> groupMessageCounts = new java.util.concurrent.ConcurrentHashMap<>();
    private final Map<String, AtomicLong> keywordMatchCounts = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * 处理接收到的 Telegram 消息
     * 这是消息处理的核心流程
     * 
     * @param messageId 消息ID
     * @param userId 用户ID
     * @param sourceGroupId 来源群组ID
     * @param messageText 消息文本
     * @param isForwarded 是否为转发消息
     * @param createdAt 消息创建时间戳
     * @return 处理结果，包含是否转发、转发目标等信息
     */
    public MessageProcessResult processMessage(
            Long messageId,
            Long userId,
            String sourceGroupId,
            String messageText,
            boolean isForwarded,
            long createdAt) {

        totalMessagesReceived.incrementAndGet();
        
        log.info("接收到消息: msgId={}, userId={}, groupId={}, text长度={}",
                messageId, userId, sourceGroupId, messageText != null ? messageText.length() : 0);

        MessageProcessResult result = new MessageProcessResult();
        result.setMessageId(messageId);
        result.setUserId(userId);
        result.setSourceGroupId(sourceGroupId);
        result.setReceived(true);

        // ==================== 第一步：全局过滤 ====================
        if (!messageFilter.shouldProcess(userId, sourceGroupId, messageText, isForwarded)) {
            totalMessagesFiltered.incrementAndGet();
            result.setFiltered(true);
            log.debug("消息被过滤: msgId={}", messageId);
            return result;
        }

        // ==================== 第二步：去重检查 ====================
        String messageHash = generateMessageHash(messageId, messageText);
        String hashKey = "msg:hash:" + messageHash;

        try {
            if (rocksDbStore.containsKey(hashKey)) {
                totalMessagesDeduped.incrementAndGet();
                result.setDeduped(true);
                log.debug("消息已去重: msgId={}", messageId);
                return result;
            }
        } catch (Exception e) {
            log.warn("去重检查失败: {}", e.getMessage());
        }

        // ==================== 第三步：关键词匹配 ====================
        Set<String> targetGroups = groupKeywordMatcher.findTargetGroups(sourceGroupId, messageText);
        
        if (targetGroups.isEmpty()) {
            log.debug("消息未匹配任何关键词: msgId={}, groupId={}", messageId, sourceGroupId);
            return result;
        }

        totalMessagesMatched.incrementAndGet();
        result.setMatched(true);
        result.setTargetGroups(new ArrayList<>(targetGroups));

        log.info("消息匹配成功: msgId={}, 目标群组数={}, 目标群组={}",
                messageId, targetGroups.size(), targetGroups);

        // ==================== 第四步：保存消息记录 ====================
        try {
            saveMessageRecord(messageId, userId, sourceGroupId, messageText, targetGroups, createdAt);
            result.setSaved(true);
        } catch (Exception e) {
            log.error("保存消息记录失败: {}", e.getMessage(), e);
            result.setSaveError(e.getMessage());
        }

        // ==================== 第五步：标记为已处理 ====================
        try {
            // 存储消息哈希以用于去重
            Map<String, Object> hashData = new HashMap<>();
            hashData.put("messageId", messageId);
            hashData.put("userId", userId);
            hashData.put("groupId", sourceGroupId);
            hashData.put("created_at", createdAt);
            rocksDbStore.put(hashKey, hashData);
        } catch (Exception e) {
            log.warn("保存消息哈希失败: {}", e.getMessage());
        }

        // ==================== 更新统计信息 ====================
        updateStatistics(sourceGroupId, targetGroups);

        result.setProcessed(true);
        return result;
    }

    /**
     * 批量处理消息
     * 
     * @param messages 消息列表
     * @return 处理结果列表
     */
    public List<MessageProcessResult> processMessages(List<TelegramMessage> messages) {
        List<MessageProcessResult> results = new ArrayList<>();
        
        for (TelegramMessage message : messages) {
            MessageProcessResult result = processMessage(
                    message.getMessageId(),
                    message.getUserId(),
                    message.getSourceGroupId(),
                    message.getText(),
                    message.isForwarded(),
                    message.getCreatedAt()
            );
            results.add(result);
        }
        
        log.info("批量处理完成: 处理 {} 条消息，其中 {} 条被过滤，{} 条被去重，{} 条匹配成功",
                messages.size(),
                totalMessagesFiltered.get(),
                totalMessagesDeduped.get(),
                totalMessagesMatched.get());
        
        return results;
    }

    /**
     * 获取监听统计信息
     * 
     * @return 统计信息
     */
    public ListenerStatistics getStatistics() {
        return ListenerStatistics.builder()
                .totalReceived(totalMessagesReceived.get())
                .totalFiltered(totalMessagesFiltered.get())
                .totalDeduped(totalMessagesDeduped.get())
                .totalMatched(totalMessagesMatched.get())
                .successRate(calculateSuccessRate())
                .groupMessageCounts(new HashMap<>(groupMessageCounts))
                .keywordMatchCounts(new HashMap<>(keywordMatchCounts))
                .build();
    }

    /**
     * 重置统计信息
     */
    public void resetStatistics() {
        totalMessagesReceived.set(0);
        totalMessagesFiltered.set(0);
        totalMessagesMatched.set(0);
        totalMessagesDeduped.set(0);
        groupMessageCounts.clear();
        keywordMatchCounts.clear();
        log.info("统计信息已重置");
    }

    /**
     * 获取群组的消息统计
     * 
     * @param groupId 群组ID
     * @return 消息数量
     */
    public long getGroupMessageCount(String groupId) {
        return groupMessageCounts.getOrDefault(groupId, new AtomicLong(0)).get();
    }

    /**
     * 获取关键词的匹配统计
     * 
     * @param keyword 关键词
     * @return 匹配次数
     */
    public long getKeywordMatchCount(String keyword) {
        return keywordMatchCounts.getOrDefault(keyword, new AtomicLong(0)).get();
    }

    // ==================== 私有方法 ====================

    /**
     * 生成消息哈希值，用于去重
     */
    private String generateMessageHash(Long messageId, String messageText) {
        // 简单实现：使用 messageId 和消息内容的哈希值
        String hash = Integer.toHexString(Objects.hash(messageId, messageText));
        return hash;
    }

    /**
     * 保存消息记录到数据库
     */
    private void saveMessageRecord(
            Long messageId,
            Long userId,
            String sourceGroupId,
            String messageText,
            Set<String> targetGroups,
            long createdAt) throws Exception {

        String key = "msg:record:" + messageId;
        
        MessageRecordDB record = new MessageRecordDB();
        record.setMessageId(messageId);
        record.setUserId(userId);
        record.setSourceGroupId(sourceGroupId);
        record.setText(messageText);
        record.setTargetGroups(new ArrayList<>(targetGroups));
        record.setCreatedAt(createdAt);
        
        rocksDbStore.put(key, record);
        log.debug("消息记录已保存: msgId={}", messageId);
    }

    /**
     * 更新统计信息
     */
    private void updateStatistics(String sourceGroupId, Set<String> targetGroups) {
        // 更新群组统计
        groupMessageCounts.computeIfAbsent(sourceGroupId, k -> new AtomicLong(0)).incrementAndGet();
    }

    /**
     * 计算成功率
     */
    private double calculateSuccessRate() {
        long received = totalMessagesReceived.get();
        if (received == 0) {
            return 0.0;
        }
        long matched = totalMessagesMatched.get();
        return (double) matched / received * 100;
    }

    // ==================== 内部类 ====================

    /**
     * Telegram 消息数据类
     */
    public static class TelegramMessage {
        private Long messageId;
        private Long userId;
        private String sourceGroupId;
        private String text;
        private boolean forwarded;
        private long createdAt;

        public TelegramMessage(Long messageId, Long userId, String sourceGroupId, String text, boolean forwarded, long createdAt) {
            this.messageId = messageId;
            this.userId = userId;
            this.sourceGroupId = sourceGroupId;
            this.text = text;
            this.forwarded = forwarded;
            this.createdAt = createdAt;
        }

        public Long getMessageId() { return messageId; }
        public Long getUserId() { return userId; }
        public String getSourceGroupId() { return sourceGroupId; }
        public String getText() { return text; }
        public boolean isForwarded() { return forwarded; }
        public long getCreatedAt() { return createdAt; }
    }

    /**
     * 消息处理结果
     */
    public static class MessageProcessResult {
        private Long messageId;
        private Long userId;
        private String sourceGroupId;
        private boolean received;
        private boolean filtered;
        private boolean deduped;
        private boolean matched;
        private boolean saved;
        private boolean processed;
        private List<String> targetGroups = new ArrayList<>();
        private String saveError;

        // Getters and Setters
        public Long getMessageId() { return messageId; }
        public void setMessageId(Long messageId) { this.messageId = messageId; }

        public Long getUserId() { return userId; }
        public void setUserId(Long userId) { this.userId = userId; }

        public String getSourceGroupId() { return sourceGroupId; }
        public void setSourceGroupId(String sourceGroupId) { this.sourceGroupId = sourceGroupId; }

        public boolean isReceived() { return received; }
        public void setReceived(boolean received) { this.received = received; }

        public boolean isFiltered() { return filtered; }
        public void setFiltered(boolean filtered) { this.filtered = filtered; }

        public boolean isDeduped() { return deduped; }
        public void setDeduped(boolean deduped) { this.deduped = deduped; }

        public boolean isMatched() { return matched; }
        public void setMatched(boolean matched) { this.matched = matched; }

        public boolean isSaved() { return saved; }
        public void setSaved(boolean saved) { this.saved = saved; }

        public boolean isProcessed() { return processed; }
        public void setProcessed(boolean processed) { this.processed = processed; }

        public List<String> getTargetGroups() { return targetGroups; }
        public void setTargetGroups(List<String> targetGroups) { this.targetGroups = targetGroups; }

        public String getSaveError() { return saveError; }
        public void setSaveError(String saveError) { this.saveError = saveError; }
    }

    /**
     * 监听统计信息
     */
    public static class ListenerStatistics {
        private long totalReceived;
        private long totalFiltered;
        private long totalDeduped;
        private long totalMatched;
        private double successRate;
        private Map<String, AtomicLong> groupMessageCounts;
        private Map<String, AtomicLong> keywordMatchCounts;

        // Builder pattern
        public static Builder builder() {
            return new Builder();
        }

        public static class Builder {
            private long totalReceived;
            private long totalFiltered;
            private long totalDeduped;
            private long totalMatched;
            private double successRate;
            private Map<String, AtomicLong> groupMessageCounts;
            private Map<String, AtomicLong> keywordMatchCounts;

            public Builder totalReceived(long totalReceived) {
                this.totalReceived = totalReceived;
                return this;
            }

            public Builder totalFiltered(long totalFiltered) {
                this.totalFiltered = totalFiltered;
                return this;
            }

            public Builder totalDeduped(long totalDeduped) {
                this.totalDeduped = totalDeduped;
                return this;
            }

            public Builder totalMatched(long totalMatched) {
                this.totalMatched = totalMatched;
                return this;
            }

            public Builder successRate(double successRate) {
                this.successRate = successRate;
                return this;
            }

            public Builder groupMessageCounts(Map<String, AtomicLong> groupMessageCounts) {
                this.groupMessageCounts = groupMessageCounts;
                return this;
            }

            public Builder keywordMatchCounts(Map<String, AtomicLong> keywordMatchCounts) {
                this.keywordMatchCounts = keywordMatchCounts;
                return this;
            }

            public ListenerStatistics build() {
                ListenerStatistics stats = new ListenerStatistics();
                stats.totalReceived = this.totalReceived;
                stats.totalFiltered = this.totalFiltered;
                stats.totalDeduped = this.totalDeduped;
                stats.totalMatched = this.totalMatched;
                stats.successRate = this.successRate;
                stats.groupMessageCounts = this.groupMessageCounts;
                stats.keywordMatchCounts = this.keywordMatchCounts;
                return stats;
            }
        }

        // Getters
        public long getTotalReceived() { return totalReceived; }
        public long getTotalFiltered() { return totalFiltered; }
        public long getTotalDeduped() { return totalDeduped; }
        public long getTotalMatched() { return totalMatched; }
        public double getSuccessRate() { return successRate; }
        public Map<String, AtomicLong> getGroupMessageCounts() { return groupMessageCounts; }
        public Map<String, AtomicLong> getKeywordMatchCounts() { return keywordMatchCounts; }

        @Override
        public String toString() {
            return "ListenerStatistics{" +
                    "totalReceived=" + totalReceived +
                    ", totalFiltered=" + totalFiltered +
                    ", totalDeduped=" + totalDeduped +
                    ", totalMatched=" + totalMatched +
                    ", successRate=" + String.format("%.2f%%", successRate) +
                    '}';
        }
    }
}
