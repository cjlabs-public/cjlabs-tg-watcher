package com.cjlabs.tgwatcher.push.service;

import com.cjlabs.tgwatcher.config.TelegramBotConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.client.okhttp.OkHttpTelegramClient;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.message.Message;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardRow;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import java.util.ArrayList;
import java.util.List;

/**
 * Telegram 消息发送服务
 * 负责向 Telegram 群组/用户发送消息
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TelegramMessageSender {

    private final TelegramBotConfig botConfig;

    /**
     * 发送带有操作按钮的消息
     *
     * @param chatId        目标聊天ID
     * @param messageText   消息文本内容
     * @param sourceGroupId 来源群组ID（用于跳转）
     * @param userId        用户ID（用于联系用户）
     * @return true 如果发送成功，false 否则
     */
    public boolean sendMessageWithButtons(String chatId,
                                          String messageText,
                                          String sourceGroupId,
                                          String sourceGroupName,
                                          Long userId) {
        try {
            if (chatId == null || chatId.trim().isEmpty()) {
                log.warn("聊天ID为空，无法发送消息");
                return false;
            }

            if (messageText == null || messageText.trim().isEmpty()) {
                log.warn("消息文本为空，无法发送消息");
                return false;
            }

            SendMessage sendMessage = SendMessage.builder()
                    .chatId(chatId)
                    .text(messageText)
                    .parseMode("HTML")
                    .disableWebPagePreview(true)
                    .replyMarkup(buildInlineKeyboard(sourceGroupId, sourceGroupName, userId))
                    .build();

            OkHttpTelegramClient client = new OkHttpTelegramClient(botConfig.getToken());
            Message sentMessage = client.execute(sendMessage);

            if (sentMessage != null) {
                log.info("带按钮的消息发送成功: chatId={}, msgId={}", chatId, sentMessage.getMessageId());
                return true;
            } else {
                log.warn("带按钮的消息发送失败: chatId={}，返回值为null", chatId);
                return false;
            }
        } catch (TelegramApiException e) {
            log.error("发送带按钮消息时出现 Telegram API 异常: chatId={}, error={}", chatId, e.getMessage(), e);
            return false;
        } catch (Exception e) {
            log.error("发送带按钮消息时出现异常: chatId={}, error={}", chatId, e.getMessage(), e);
            return false;
        }
    }

    /**
     * 构建内联键盘（按钮）
     */
    private InlineKeyboardMarkup buildInlineKeyboard(String sourceGroupId, String sourceGroupName, Long userId) {
        List<InlineKeyboardRow> keyboard = new ArrayList<>();

        // 第一行：跳转到群组 + 联系用户
        InlineKeyboardRow row1 = new InlineKeyboardRow();

        // 跳转到群组：优先使用群组名称（username），否则使用群组 ID
        String groupUrl;
        if (sourceGroupName != null && !sourceGroupName.trim().isEmpty()) {
            // 如果有群组名称（用户名），优先使用这个方式，因为更稳定
            // 处理群组名称中可能的 @ 符号
            String groupUsername = sourceGroupName.trim();
            if (groupUsername.startsWith("@")) {
                groupUsername = groupUsername.substring(1);
            }
            // 使用 tg://resolve?domain=groupname 方式
            groupUrl = "tg://resolve?domain=" + groupUsername;
        } else {
            // 否则使用群组 ID
            // Telegram 群组 ID 格式：-100 开头的数字
            // 使用 tg://openlocationchatid 需要移除 -100 前缀，只保留后面的数字
            String groupChatId = sourceGroupId;
            if (groupChatId.startsWith("-100")) {
                groupChatId = groupChatId.substring(3);  // 移除 -100 前缀
            } else if (groupChatId.startsWith("-")) {
                groupChatId = groupChatId.substring(1);  // 移除 - 符号
            }
            groupUrl = "tg://openlocationchatid/" + groupChatId;
        }

        InlineKeyboardButton groupButton = InlineKeyboardButton.builder()
                .text("📍 查看群组")
                .url(groupUrl)
                .build();
        row1.add(groupButton);

        InlineKeyboardButton userButton = InlineKeyboardButton.builder()
                .text("👤 联系用户")
                .url("tg://user?id=" + userId)
                .build();
        row1.add(userButton);

        keyboard.add(row1);

        return new InlineKeyboardMarkup(keyboard);
    }

}
