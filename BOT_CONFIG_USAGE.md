# Telegram Bot 配置使用指南

## 📋 概述

`TelegramBotConfig` 是一个 Spring Boot 配置类，用于管理和验证 Telegram Bot 的配置信息。它从 `application.yml` 中读取 `tg.bot` 前缀的配置，并提供便利的方法来访问和处理这些配置。

---

## 🏗️ 类结构

### 主要属性

```java
private String token;      // Bot Token
private String fullName;   // Bot 完整名称
private String userName;   // Bot 用户名
```

### 主要方法

| 方法名 | 返回类型 | 说明 |
|-------|--------|------|
| `getToken()` | String | 获取完整的 Bot Token |
| `getFullName()` | String | 获取 Bot 完整名称 |
| `getUserName()` | String | 获取 Bot 用户名 |
| `getBotId()` | String | 提取 Bot ID（从 Token 中） |
| `getBotTokenPart()` | String | 提取 Token 部分（从 Token 中） |
| `getSafeToken()` | String | 获取安全的 Token（隐藏敏感信息） |
| `validate()` | void | 验证配置有效性（自动调用） |

---

## 💻 使用示例

### 在 Spring 组件中注入

```java
@Service
public class TelegramService {
    
    @Autowired
    private TelegramBotConfig botConfig;
    
    public void initBot() {
        String token = botConfig.getToken();
        String botName = botConfig.getFullName();
        // 使用配置信息初始化 Bot...
    }
}
```

### 获取 Bot ID

```java
String botId = botConfig.getBotId();
// 返回：8413703561
```

### 获取安全的 Token 字符串（用于日志）

```java
String safeToken = botConfig.getSafeToken();
// 返回：8413703561:AAHp****Ye Vg
// 这样可以在日志中安全地显示 Token，不暴露完整的敏感信息
```

### 验证配置

```java
try {
    botConfig.validate();  // 手动验证（通常在应用启动时自动调用）
    System.out.println("Bot 配置有效");
} catch (IllegalArgumentException e) {
    System.out.println("Bot 配置错误：" + e.getMessage());
}
```

---

## 🔐 Token 格式验证

### 有效的 Token 格式

```
ID:Token
8413703561:AAHpjBvqxpBfHNhoO4wpbbGIQDtmkppYeVg
│           └─ 字母数字和下划线、连字符的组合
└─ 数字形式的 Bot ID
```

### 验证规则

1. **必须包含冒号** - Token 应包含单个冒号分隔符
2. **ID 部分必须是数字** - Bot ID 只能包含数字
3. **Token 部分必须是字母数字** - 可包含：
   - 大小写字母 (A-Z, a-z)
   - 数字 (0-9)
   - 下划线 (_)
   - 连字符 (-)

### 无效的 Token 示例

```
❌ invalid-token              (缺少冒号)
❌ abc:def                    (ID 不是数字)
❌ 8413703561:abc@def        (包含不允许的字符 @)
❌ 8413703561                (缺少 Token 部分)
```

---

## 🧪 测试

### 运行 Bot 配置测试

```bash
# 运行所有 Bot 配置测试
mvn test -Dtest=TelegramBotConfigTest

# 运行特定的测试方法
mvn test -Dtest=TelegramBotConfigTest#testBotTokenFormat

# 查看调试输出
mvn test -Dtest=TelegramBotConfigTest#testBotConfigurationDebugOutput
```

### 测试覆盖范围

- ✓ Bean 注入测试
- ✓ Token 加载和格式验证
- ✓ 全名和用户名验证
- ✓ ID 提取功能
- ✓ Token 部分提取功能
- ✓ 安全 Token 生成
- ✓ 完整配置验证
- ✓ 调试输出

---

## 🚀 在应用中使用

### 例 1：初始化 Telegram Bot

```java
@Component
public class TelegramBotInitializer {
    
    @Autowired
    private TelegramBotConfig botConfig;
    
    @PostConstruct
    public void initializeBot() {
        TelegramBotsApi botsApi = new TelegramBotsApi(DefaultBotSession.class);
        MyBot bot = new MyBot(botConfig.getToken(), botConfig.getFullName());
        
        try {
            botsApi.registerBot(bot);
            log.info("Bot 已初始化: {}", botConfig.getFullName());
        } catch (TelegramApiException e) {
            log.error("初始化 Bot 失败", e);
        }
    }
}
```

### 例 2：在日志中安全地输出 Token

```java
public void logBotInfo() {
    log.info("Bot 信息:");
    log.info("  - 名称: {}", botConfig.getFullName());
    log.info("  - 用户名: {}", botConfig.getUserName());
    log.info("  - Token: {} (已隐藏)", botConfig.getSafeToken());
}
```

### 例 3：获取 Bot ID 用于 API 调用

```java
public void sendMessage(String chatId, String message) {
    SendMessage sendMessage = new SendMessage();
    sendMessage.setChatId(chatId);
    sendMessage.setText(message);
    
    String botId = botConfig.getBotId();
    // 可能需要在某些 API 调用中使用 Bot ID
}
```

---

## ⚙️ 配置文件示例

### application-dev.yml

```yaml
tg:
  bot:
    token: 8413703561:AAHpjBvqxpBfHNhoO4wpbbGIQDtmkppYeVg
    full-name: TG万事通-小助手机器人
    user-name: @da_anything_tg_info_bot
```

### application-prd.yml（使用环境变量）

```yaml
tg:
  bot:
    token: ${TG_BOT_TOKEN}
    full-name: TG万事通-小助手机器人
    user-name: @da_anything_tg_info_bot
```

### 环境变量设置

```bash
# 在 .env 文件中
TG_BOT_TOKEN=8413703561:AAHpjBvqxpBfHNhoO4wpbbGIQDtmkppYeVg

# 或在启动脚本中
export TG_BOT_TOKEN=8413703561:AAHpjBvqxpBfHNhoO4wpbbGIQDtmkppYeVg
java -jar cjlabs-tg-watcher.jar
```

---

## 🔍 验证流程

### 应用启动时的自动验证

```
TelegramBotConfig Bean 创建
          ↓
@PostConstruct validate() 被调用
          ↓
检查 Token 是否为空和格式有效
          ↓
检查全名是否为空
          ↓
检查用户名是否为空和格式有效
          ↓
所有验证通过 ✓ 或 抛出异常 ✗
```

### 验证失败的情况

| 条件 | 异常信息 |
|-----|--------|
| Token 为空 | "Telegram Bot Token 不能为空" |
| Token 格式无效 | "Bot Token 格式无效，应为 'ID:Token' 的形式" |
| 全名为空 | "Bot 全名不能为空" |
| 用户名为空 | "Bot 用户名不能为空" |

---

## 📝 日志输出示例

### 成功加载

```
========== Telegram Bot 配置验证 ==========
✓ Telegram Bot 配置验证通过
  ├─ Bot Token: 已加载 (8413703561...)
  ├─ Bot 全名: TG万事通-小助手机器人
  └─ Bot 用户名: @da_anything_tg_info_bot
========== Telegram Bot 配置加载完成 ==========
```

### 验证失败

```
========== Telegram Bot 配置验证 ==========
✗ Bot Token 未配置
java.lang.IllegalArgumentException: Telegram Bot Token 不能为空
```

---

## 🔒 安全最佳实践

### 1. 不在代码中硬编码 Token

❌ **不要这样做：**
```java
String token = "8413703561:AAHpjBvqxpBfHNhoO4wpbbGIQDtmkppYeVg";
```

✅ **应该这样做：**
```java
@Autowired
private TelegramBotConfig botConfig;
String token = botConfig.getToken();
```

### 2. 使用环境变量存储敏感信息

✅ **推荐：**
```yaml
tg:
  bot:
    token: ${TG_BOT_TOKEN}  # 从环境变量读取
```

### 3. 在日志中使用安全的 Token

✅ **推荐：**
```java
log.info("Bot Token: {}", botConfig.getSafeToken());
// 输出: Bot Token: 8413703561:AAHp****YeVg
```

❌ **不要这样做：**
```java
log.info("Bot Token: {}", botConfig.getToken());
// 输出: Bot Token: 8413703561:AAHpjBvqxpBfHNhoO4wpbbGIQDtmkppYeVg (暴露敏感信息)
```

---

## 📚 相关文档

- [BOT_CONFIG_GUIDE.md](BOT_CONFIG_GUIDE.md) - Bot 配置详细指南
- [CONFIG_TEST_GUIDE.md](CONFIG_TEST_GUIDE.md) - 配置测试运行指南
- [QUICK_REFERENCE.md](QUICK_REFERENCE.md) - 快速参考卡片

---

## 🎯 常见任务

### 任务 1：在服务中使用 Bot 配置

```java
@Service
@Slf4j
public class TelegramService {
    @Autowired
    private TelegramBotConfig botConfig;
    
    public String getBotInfo() {
        return String.format(
            "Bot: %s (%s) - Token: %s",
            botConfig.getFullName(),
            botConfig.getUserName(),
            botConfig.getSafeToken()
        );
    }
}
```

### 任务 2：验证 Token 有效性

```java
public boolean isValidBotToken() {
    try {
        String token = botConfig.getToken();
        return token != null && !token.isEmpty() && token.contains(":");
    } catch (Exception e) {
        return false;
    }
}
```

### 任务 3：切换不同环境的 Bot

```bash
# 开发环境
mvn spring-boot:run -Dspring.profiles.active=dev

# 生产环境
mvn spring-boot:run -Dspring.profiles.active=prd
```

---

**最后更新：** 2026-03-02  
**版本：** v1.0
