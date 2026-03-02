package com.cjlabs.tgwatcher.service;

import lombok.extern.slf4j.Slf4j;

import java.util.Set;

/**
 * 消息过滤器
 * 根据配置的规则过滤不需要处理的消息
 */
@Slf4j
public class MessageFilter {

    private final Set<Long> ignoreUserIds;
    private final Set<String> ignoreGroupIds;
    private final int minMessageLength;
    private final int maxMessageLength;
    private final boolean filterForwardedMessages;

    public MessageFilter(
        Set<Long> ignoreUserIds,
        Set<String> ignoreGroupIds,
        int minMessageLength,
        int maxMessageLength,
        boolean filterForwardedMessages
    ) {
        this.ignoreUserIds = ignoreUserIds;
        this.ignoreGroupIds = ignoreGroupIds;
        this.minMessageLength = minMessageLength;
        this.maxMessageLength = maxMessageLength;
        this.filterForwardedMessages = filterForwardedMessages;
    }

    /**
     * 检查消息是否应该被处理
     * 
     * @param userId 用户ID
     * @param groupId 群组ID
     * @param messageContent 消息内容
     * @param isForwarded 是否为转发消息
     * @return true 如果消息应该被处理，false 如果应该被过滤掉
     */
    public boolean shouldProcess(Long userId, String groupId, String messageContent, boolean isForwarded) {
        // 检查用户是否在忽略列表
        if (ignoreUserIds.contains(userId)) {
            log.debug("消息来自被忽略的用户: {}", userId);
            return false;
        }

        // 检查群组是否在忽略列表
        if (ignoreGroupIds.contains(groupId)) {
            log.debug("消息来自被忽略的群组: {}", groupId);
            return false;
        }

        // 检查消息长度
        int contentLength = messageContent == null ? 0 : messageContent.length();
        if (contentLength < minMessageLength) {
            log.debug("消息长度过短: {} < {}", contentLength, minMessageLength);
            return false;
        }

        if (contentLength > maxMessageLength) {
            log.debug("消息长度过长: {} > {}", contentLength, maxMessageLength);
            return false;
        }

        // 检查是否过滤转发消息
        if (filterForwardedMessages && isForwarded) {
            log.debug("消息为转发消息，已被过滤");
            return false;
        }

        // 检查消息内容是否为空或只包含空白符
        if (messageContent == null || messageContent.trim().isEmpty()) {
            log.debug("消息内容为空");
            return false;
        }

        return true;
    }

    /**
     * 快速检查用户是否被忽略
     */
    public boolean isUserIgnored(Long userId) {
        return ignoreUserIds.contains(userId);
    }

    /**
     * 快速检查群组是否被忽略
     */
    public boolean isGroupIgnored(String groupId) {
        return ignoreGroupIds.contains(groupId);
    }

    /**
     * 验证消息长度是否合法
     */
    public boolean isMessageLengthValid(String messageContent) {
        int length = messageContent == null ? 0 : messageContent.length();
        return length >= minMessageLength && length <= maxMessageLength;
    }
}
