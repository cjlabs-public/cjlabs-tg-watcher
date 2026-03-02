package com.cjlabs.tgwatcher.watch.listener;

import com.cjlabs.tgwatcher.watch.domain.bo.MessageProcessResult;
import com.cjlabs.tgwatcher.watch.service.TelegramMessageListenerService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Telegram 消息监听器
 * 负责监听来自多个群组的消息并进行处理
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TelegramMessageListener {

    private final TelegramMessageListenerService messageListenerService;

    /**
     * 处理接收到的新消息
     * 当机器人在群组中收到新消息时调用此方法
     *
     * @param chatId      聊天ID（群组ID）
     * @param messageId   消息ID
     * @param senderId    发送者ID
     * @param messageText 消息文本内容
     * @param isForwarded 是否为转发消息
     * @param timestamp   消息时间戳
     */
    public void onNewMessage(
            long chatId,
            String chatUserName,
            long messageId,
            long senderId,
            String messageText,
            boolean isForwarded,
            long timestamp) {

        try {
            log.debug("收到新消息: chatId={}, msgId={}, senderId={}, isForwarded={}",
                    chatId, messageId, senderId, isForwarded);

            // 将 chatId 转换为字符串格式的群组ID
            String groupId = String.valueOf(chatId);

            // 调用消息处理服务
            MessageProcessResult result = messageListenerService.processMessage(
                    messageId,
                    senderId,
                    groupId,
                    chatUserName,
                    messageText,
                    isForwarded
            );

            // 记录处理结果
            if (result.isFiltered()) {
                log.debug("消息已被过滤: msgId={}", messageId);
            } else if (result.isDeduped()) {
                log.debug("消息已去重: msgId={}", messageId);
            } else if (result.isMatched()) {
                log.info("消息匹配成功: msgId={}", messageId);
            } else {
                log.debug("消息未匹配任何关键词: msgId={}", messageId);
            }

        } catch (Exception e) {
            log.error("处理消息时发生错误: chatId={}, msgId={}, error={}",
                    chatId, messageId, e.getMessage(), e);
        }
    }

}
