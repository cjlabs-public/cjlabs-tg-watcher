package com.cjlabs.tgwatcher.watch.listener;

import com.cjlabs.tgwatcher.config.TelegramBotConfig;
import com.cjlabs.web.json.FmkJacksonUtil;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.longpolling.interfaces.LongPollingUpdateConsumer;
import org.telegram.telegrambots.longpolling.starter.SpringLongPollingBot;
import org.telegram.telegrambots.meta.api.objects.Update;

@Slf4j
@Component
@RequiredArgsConstructor
public class MySpringLongPollingBot implements SpringLongPollingBot {
    private final TelegramBotConfig botConfig;
    private final TelegramMessageListener messageListener;

    @Override
    public String getBotToken() {
        return botConfig.getToken();
    }

    @Override
    public LongPollingUpdateConsumer getUpdatesConsumer() {
        return updateList -> {
            log.info("MyBot|getUpdatesConsumer|updateList={}", FmkJacksonUtil.toJson(updateList));

            for (Update update : updateList) {
                if (update.hasMessage() && update.getMessage().hasText()) {
                    String text = update.getMessage().getText();
                    Long chatId = update.getMessage().getChatId();
                    String chatUserName = update.getMessage().getChat().getUserName();
                    long messageId = update.getMessage().getMessageId().longValue();
                    Long userId = update.getMessage().getFrom().getId();
                    boolean isForwarded = update.getMessage().getForwardFrom() != null;
                    long timestamp = update.getMessage().getDate() * 1000L;

                    log.info("接收到文本消息: chatId={}, msgId={}, userId={}, text={}", 
                            chatId, messageId, userId, text);

                    messageListener.onNewMessage(chatId, chatUserName, messageId, userId, text, isForwarded, timestamp);
                }

                if (update.hasCallbackQuery()) {
                    log.debug("收到按钮点击事件: data={}", update.getCallbackQuery().getData());
                }
            }
        };
    }
}