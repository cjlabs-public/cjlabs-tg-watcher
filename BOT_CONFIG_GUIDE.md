# Telegram Bot 配置指南

## 📌 概述

新增的 `tg.bot` 配置块用于配置 Telegram Bot 的基本信息。这是应用与 Telegram 服务进行交互的必要配置。

---

## 🔧 配置项说明

### `tg.bot.token`
**类型：** `String`  
**必需：** ✅ 是  
**说明：** Telegram BotFather 分配的 Bot 认证令牌

**示例：**
```yaml
token: 8413703561:AAHpjBvqxpBfHNhoO4wpbbGIQDtmkppYeVg
```

**如何获取：**
1. 在 Telegram 中搜索 `@BotFather`
2. 发送 `/newbot` 创建新 Bot
3. BotFather 会返回你的 Token

**⚠️ 安全提示：**
- 不要将 Token 提交到公共 Git 仓库
- 考虑使用环境变量或密钥管理系统
- 定期轮换 Token 以提高安全性

---

### `tg.bot.full-name`
**类型：** `String`  
**必需：** ✅ 是  
**说明：** Telegram 中显示的 Bot 完整名称

**示例：**
```yaml
full-name: TG万事通-小助手机器人
```

**特点：**
- 用户在 Telegram 中看到的 Bot 名称
- 支持中文、Emoji 等特殊字符
- 长度通常不超过 128 字符

---

### `tg.bot.user-name`
**类型：** `String`  
**必需：** ✅ 是  
**说明：** Telegram 用户名（用于搜索和提及）

**示例：**
```yaml
user-name: @da_anything_tg_info_bot
```

**特点：**
- 必须以 `@` 符号开头
- 只能包含字母、数字和下划线
- 在 Telegram 中必须唯一
- 用户可以通过 `@user-name` 搜索你的 Bot

---

## 📋 完整配置示例

### 开发环境
```yaml
# ==================== Telegram Bot 配置 ====================
tg:
  bot:
    token: 8413703561:AAHpjBvqxpBfHNhoO4wpbbGIQDtmkppYeVg
    full-name: TG万事通-小助手机器人
    user-name: @da_anything_tg_info_bot
```

### 生产环境
```yaml
# ==================== Telegram Bot 配置 ====================
tg:
  bot:
    token: ${TG_BOT_TOKEN}  # 推荐使用环境变量
    full-name: TG万事通-小助手机器人
    user-name: @da_anything_tg_info_bot
```

---

## 🔒 安全最佳实践

### 1. 使用环境变量
不在配置文件中存储敏感的 Token：

```yaml
token: ${TG_BOT_TOKEN}
```

设置环境变量：
```bash
export TG_BOT_TOKEN=your_token_here
```

### 2. 使用 Spring 配置服务器
如果有多个应用实例，使用 Spring Cloud Config Server：

```yaml
token: ${tg.bot.token}
```

### 3. 权限控制
确保配置文件的权限设置正确：
```bash
chmod 600 application-prd.yml
```

### 4. 定期轮换 Token
- 每季度轮换一次 Token
- 在轮换时禁用旧 Token

---

## ✅ 验证配置

### 1. 启动应用
```bash
mvn spring-boot:run
```

### 2. 查看日志
应该看到类似的输出：
```
Telegram Bot 配置加载成功
  ├─ Full Name: TG万事通-小助手机器人
  ├─ User Name: @da_anything_tg_info_bot
  └─ Token: 已加载
```

### 3. 测试 Bot 连接
在 Telegram 中搜索你的 Bot 用户名并尝试与其交互。

---

## 🐛 常见问题

### Q1: Token 无效怎么办？
**A:** 
1. 检查 Token 是否正确复制
2. 确保没有额外的空格或换行符
3. 从 BotFather 重新获取新的 Token

### Q2: Bot 无法响应消息
**A:**
1. 检查 Token 是否设置正确
2. 确认 Bot 已启用 polling 或 webhook
3. 查看应用日志找出错误信息

### Q3: 可以在开发和生产环境使用同一个 Bot 吗？
**A:** 不推荐。最佳实践是：
- 开发环境：一个测试 Bot
- 生产环境：另一个正式 Bot

这样可以避免混淆和测试数据污染。

### Q4: 如何更改 Bot 的名称或用户名？
**A:**
1. 在 Telegram 中搜索 `@BotFather`
2. 发送 `/setname` 或 `/setusername`
3. 按照提示修改配置文件

---

## 📝 配置文件位置

| 环境 | 文件路径 |
|-----|--------|
| 开发 | `src/main/resources/application-dev.yml` |
| 生产 | `src/main/resources/application-prd.yml` |
| 默认 | `src/main/resources/application.yml` |

---

## 🔗 相关资源

- [Telegram Bot API 文档](https://core.telegram.org/bots/api)
- [BotFather 使用指南](https://core.telegram.org/bots#botfather)
- [Bot 安全最佳实践](https://core.telegram.org/bots/security)

---

## 📚 相关配置

这个配置与以下内容配合使用：

- **tg-watcher** - 消息监听和转发配置
- **logging** - 日志配置
- **storage** - 数据存储配置

查看 `QUICK_REFERENCE.md` 了解所有配置项。

---

**最后更新：** 2026-03-02  
**版本：** v1.0
