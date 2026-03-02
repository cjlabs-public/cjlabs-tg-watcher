package com.cjlabs.tgwatcher.config;

import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;

/**
 * Telegram Bot 配置属性
 * 从 application.yml 中读取 tg.bot 前缀的配置
 * 用于配置 Bot 的基本信息（Token、名称、用户名等）
 */
@Slf4j
@Data
@Component
@ConfigurationProperties(prefix = "tg.bot")
public class TelegramBotConfig {

    /**
     * Bot Token - Telegram BotFather 分配的认证令牌
     * 用于与 Telegram API 交互
     * 格式：数字:字母数字混合字符串
     */
    private String token;

    /**
     * Bot 完整名称 - 显示在 Telegram 中的机器人名称
     * 用户在 Telegram 中搜索时看到的名称
     */
    private String fullName;

    /**
     * Bot 用户名 - Telegram 用户搜索和提及时使用的账户名
     * 必须以 @ 符号开头
     * 在 Telegram 中必须唯一
     */
    private String userName;

    /**
     * 配置加载后的验证
     */
    @PostConstruct
    public void validate() {
        log.info("========== Telegram Bot 配置验证 ==========");

        // 验证 Token
        if (token == null || token.trim().isEmpty()) {
            log.error("✗ Bot Token 未配置");
            throw new IllegalArgumentException("Telegram Bot Token 不能为空");
        }

        if (!isValidTokenFormat(token)) {
            log.error("✗ Bot Token 格式无效: {}", token);
            throw new IllegalArgumentException("Bot Token 格式无效，应为 'ID:Token' 的形式");
        }

        // 验证 Bot 全名
        if (fullName == null || fullName.trim().isEmpty()) {
            log.error("✗ Bot 全名未配置");
            throw new IllegalArgumentException("Bot 全名不能为空");
        }

        // 验证 Bot 用户名
        if (userName == null || userName.trim().isEmpty()) {
            log.error("✗ Bot 用户名未配置");
            throw new IllegalArgumentException("Bot 用户名不能为空");
        }

        if (!userName.startsWith("@")) {
            log.warn("⚠ Bot 用户名应以 @ 符号开头，当前: {}", userName);
        }

        log.info("✓ Telegram Bot 配置验证通过");
        log.info("  ├─ Bot Token: 已加载 ({}...)", token.substring(0, Math.min(10, token.length())));
        log.info("  ├─ Bot 全名: {}", fullName);
        log.info("  └─ Bot 用户名: {}", userName);
        log.info("========== Telegram Bot 配置加载完成 ==========");
    }

    /**
     * 验证 Token 格式是否有效
     * Token 格式应为：数字:字母数字混合字符串
     * 
     * @param token Token 字符串
     * @return true 如果格式有效，false 否则
     */
    private boolean isValidTokenFormat(String token) {
        if (token == null || token.trim().isEmpty()) {
            return false;
        }

        // Token 应该包含冒号分隔的两部分
        String[] parts = token.split(":");
        if (parts.length != 2) {
            return false;
        }

        // 第一部分应该是数字（Bot ID）
        String botId = parts[0];
        if (!botId.matches("\\d+")) {
            return false;
        }

        // 第二部分应该是字母数字和下划线的组合
        String botToken = parts[1];
        return botToken.matches("[A-Za-z0-9_-]+");
    }

    /**
     * 获取 Bot ID（从 Token 中提取）
     * 
     * @return Bot ID
     */
    public String getBotId() {
        if (token != null && token.contains(":")) {
            return token.split(":")[0];
        }
        return null;
    }

    /**
     * 获取 Bot Token 部分（从完整 Token 中提取）
     * 
     * @return Bot Token 部分
     */
    public String getBotTokenPart() {
        if (token != null && token.contains(":")) {
            return token.split(":")[1];
        }
        return null;
    }

    /**
     * 获取安全的 Token 字符串（隐藏敏感部分）
     * 
     * @return 安全的 Token 字符串，格式：ID:****...****
     */
    public String getSafeToken() {
        if (token == null) {
            return "N/A";
        }
        String[] parts = token.split(":");
        if (parts.length == 2) {
            String botToken = parts[1];
            if (botToken.length() > 8) {
                return parts[0] + ":" + botToken.substring(0, 4) + "****" + botToken.substring(botToken.length() - 4);
            }
        }
        return parts[0] + ":****";
    }
}
