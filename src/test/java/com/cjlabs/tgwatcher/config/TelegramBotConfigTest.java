package com.cjlabs.tgwatcher.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Telegram Bot 配置测试
 * 验证 Bot Token、全名、用户名等配置是否被正确加载
 */
@SpringBootTest
@DisplayName("Telegram Bot 配置测试")
class TelegramBotConfigTest {

    @Autowired
    private TelegramBotConfig telegramBotConfig;

    @Test
    @DisplayName("验证 TelegramBotConfig Bean 是否成功注入")
    void testBotConfigBeanLoaded() {
        assertNotNull(telegramBotConfig, "TelegramBotConfig Bean 应该被成功注入");
    }

    @Test
    @DisplayName("验证 Bot Token 是否被正确加载")
    void testBotTokenLoaded() {
        assertNotNull(telegramBotConfig.getToken(), "Bot Token 不应该为 null");
        assertFalse(telegramBotConfig.getToken().isEmpty(), "Bot Token 不应该为空");
        assertTrue(telegramBotConfig.getToken().contains(":"), "Bot Token 应该包含冒号分隔符");
    }

    @Test
    @DisplayName("验证 Bot Token 格式是否有效")
    void testBotTokenFormat() {
        String token = telegramBotConfig.getToken();
        String[] parts = token.split(":");
        
        assertEquals(2, parts.length, "Token 应该包含两个部分");
        assertTrue(parts[0].matches("\\d+"), "Token 的第一部分应该是数字");
        assertTrue(parts[1].matches("[A-Za-z0-9_-]+"), "Token 的第二部分应该是字母数字和下划线");
    }

    @Test
    @DisplayName("验证 Bot 全名是否被正确加载")
    void testBotFullNameLoaded() {
        assertNotNull(telegramBotConfig.getFullName(), "Bot 全名不应该为 null");
        assertFalse(telegramBotConfig.getFullName().isEmpty(), "Bot 全名不应该为空");
    }

    @Test
    @DisplayName("验证 Bot 用户名是否被正确加载")
    void testBotUserNameLoaded() {
        assertNotNull(telegramBotConfig.getUserName(), "Bot 用户名不应该为 null");
        assertFalse(telegramBotConfig.getUserName().isEmpty(), "Bot 用户名不应该为空");
        assertTrue(telegramBotConfig.getUserName().startsWith("@"), "Bot 用户名应该以 @ 符号开头");
    }

    @Test
    @DisplayName("验证 Bot ID 提取功能")
    void testBotIdExtraction() {
        String botId = telegramBotConfig.getBotId();
        assertNotNull(botId, "Bot ID 不应该为 null");
        assertTrue(botId.matches("\\d+"), "Bot ID 应该是数字");
    }

    @Test
    @DisplayName("验证 Bot Token 部分提取功能")
    void testBotTokenPartExtraction() {
        String tokenPart = telegramBotConfig.getBotTokenPart();
        assertNotNull(tokenPart, "Bot Token 部分不应该为 null");
        assertTrue(tokenPart.matches("[A-Za-z0-9_-]+"), "Token 部分应该是字母数字和下划线");
    }

    @Test
    @DisplayName("验证安全的 Token 字符串生成")
    void testSafeTokenGeneration() {
        String safeToken = telegramBotConfig.getSafeToken();
        assertNotNull(safeToken, "安全的 Token 字符串不应该为 null");
        assertFalse(safeToken.isEmpty(), "安全的 Token 字符串不应该为空");
        // 应该包含隐藏符号
        assertTrue(safeToken.contains("****"), "安全的 Token 应该包含隐藏符号 ****");
    }

    @Test
    @DisplayName("验证完整的 Bot 配置信息")
    void testCompleteBotConfiguration() {
        assertNotNull(telegramBotConfig.getToken(), "Token 不应该为 null");
        assertNotNull(telegramBotConfig.getFullName(), "全名不应该为 null");
        assertNotNull(telegramBotConfig.getUserName(), "用户名不应该为 null");
        
        assertFalse(telegramBotConfig.getToken().isEmpty(), "Token 不应该为空");
        assertFalse(telegramBotConfig.getFullName().isEmpty(), "全名不应该为空");
        assertFalse(telegramBotConfig.getUserName().isEmpty(), "用户名不应该为空");
    }

    @Test
    @DisplayName("验证 Bot 配置的调试输出")
    void testBotConfigurationDebugOutput() {
        System.out.println("\n========== Telegram Bot 配置调试信息 ==========");
        System.out.println("Bot Token (Safe): " + telegramBotConfig.getSafeToken());
        System.out.println("Bot ID: " + telegramBotConfig.getBotId());
        System.out.println("Bot Full Name: " + telegramBotConfig.getFullName());
        System.out.println("Bot User Name: " + telegramBotConfig.getUserName());
        System.out.println("========== 配置调试完成 ==========\n");
        
        // 确保没有任何配置为空
        assertNotNull(telegramBotConfig.getToken());
        assertNotNull(telegramBotConfig.getFullName());
        assertNotNull(telegramBotConfig.getUserName());
    }
}
