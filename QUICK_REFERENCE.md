# 🚀 Telegram Watcher 配置验证 - 快速参考

## ⚡ 最常用的命令

```bash
# 快速验证配置加载
mvn test -Dtest=ConfigLoadingVerificationTest

# 启动应用（自动验证）
mvn spring-boot:run

# 完整测试
mvn test -Dtest=TgWatcherPropertiesTest,ConfigLoadingVerificationTest
```

---

## 📝 配置文件位置

| 环境 | 文件路径 | 说明 |
|-----|--------|------|
| 开发 | `src/main/resources/application-dev.yml` | 开发环境配置，资源消耗少 |
| 生产 | `src/main/resources/application-prd.yml` | 生产环境配置，资源消耗大 |
| 通用 | `src/main/resources/application.yml` | 默认配置 |

---

## 🧪 测试文件

| 文件名 | 位置 | 用例数 | 用途 |
|-------|------|--------|------|
| TgWatcherPropertiesTest | `src/test/java/com/cjlabs/tgwatcher/config/` | 27 | 详细测试 |
| ConfigLoadingVerificationTest | `src/test/java/com/cjlabs/tgwatcher/config/` | 9 | 快速验证 |

---

## 📚 文档文件

| 文件名 | 说明 |
|-------|------|
| CONFIG_TEST_GUIDE.md | 详细的测试运行指南和排查方法 |
| TESTING_SUMMARY.md | 测试系统的完整总结 |
| IMPROVEMENTS.md | 本次改进的详细说明 |
| QUICK_REFERENCE.md | 本文件，快速参考 |

---

## ✅ 验证清单

每次修改配置后：

- [ ] 保存配置文件
- [ ] 运行：`mvn test -Dtest=ConfigLoadingVerificationTest`
- [ ] 确保测试通过（0 Failures）
- [ ] 查看日志中的配置输出
- [ ] 确认所有值符合预期

---

## 🔍 常见问题快速解决

| 问题 | 解决方案 |
|-----|--------|
| 配置未加载 | 检查配置文件 YAML 格式和缩进 |
| 路径包含 ~ | 路径扩展代码可能未执行，检查 `validate()` 方法 |
| 群组为空 | 确认 YAML 中的 `groups:` 部分有数据 |
| 测试无法运行 | 检查 Java 版本和 Maven 安装 |

详见：`CONFIG_TEST_GUIDE.md` 的常见问题部分

---

## 📊 配置验证覆盖范围

```
✓ 存储配置 (7 项)       ✓ 去重配置 (4 项)
✓ 过滤配置 (5 项)       ✓ 群组配置 (6 项)
────────────────────────────────────
    总计：22 项配置     100% 覆盖
```

---

## 🎯 不同场景的使用

### 开发中修改配置
```bash
# 1. 修改配置文件
# 2. 快速验证
mvn test -Dtest=ConfigLoadingVerificationTest
# 3. 查看输出，确认无误
```

### 提交代码前
```bash
# 运行完整测试
mvn test -Dtest=TgWatcherPropertiesTest,ConfigLoadingVerificationTest
# 确保所有测试通过
```

### 应用启动验证
```bash
# 启动应用
mvn spring-boot:run
# 查看日志中的验证信息
# 确认 "配置验证完成" 消息
```

---

## 📍 配置注释说明

每个配置项都有三层注释：

```yaml
# ========== 大标题：说明配置块的目的 ==========
storage:
  # 小标题：说明子配置块的目的
  type: rocksdb  # 行注释：说明该项的作用、范围、默认值等
```

---

## 🚨 验证失败时

1. 查看错误信息
2. 翻看 `CONFIG_TEST_GUIDE.md` 的"常见问题排查"
3. 检查配置文件的 YAML 格式
4. 运行：`mvn clean test` 清除缓存后重试

---

## 💡 配置修改指南

| 操作 | 步骤 |
|-----|------|
| 添加新群组 | 在 `groups:` 下添加新项 → 测试 → 启动验证 |
| 修改参数值 | 编辑配置文件 → 测试 → 检查是否合理 |
| 调整缓冲大小 | 修改值 → 测试通过后启动验证 |

---

## 📞 获取帮助

1. **快速问题** → 查看本文件的快速解决表
2. **详细问题** → 阅读 `CONFIG_TEST_GUIDE.md`
3. **系统说明** → 查看 `TESTING_SUMMARY.md`
4. **改进细节** → 阅读 `IMPROVEMENTS.md`

---

## 🔗 关键代码位置

| 功能 | 文件位置 |
|-----|--------|
| 配置属性定义 | `src/main/java/com/cjlabs/tgwatcher/config/TgWatcherProperties.java` |
| 自动验证器 | `src/main/java/com/cjlabs/tgwatcher/config/ConfigurationValidator.java` |
| 单元测试 | `src/test/java/com/cjlabs/tgwatcher/config/TgWatcherPropertiesTest.java` |
| 集成测试 | `src/test/java/com/cjlabs/tgwatcher/config/ConfigLoadingVerificationTest.java` |

---

## ⚙️ 配置分类速查

**存储相关：** `storage.type`, `storage.db-path`, `storage.compression`...

**去重相关：** `deduplication.enabled`, `deduplication.retention-days`...

**过滤相关：** `filter.ignore-user-ids`, `filter.min-message-length`...

**群组相关：** `groups.<群组ID>.name`, `groups.<群组ID>.keywords`...

详见配置文件的注释说明

---

## ✨ 最佳实践

```
修改配置 → 快速验证 → 确认输出 → 启动应用 → 检查日志
```

```
定期运行 → 完整测试 → 检查覆盖率 → 更新文档
```

---

**Last Updated:** 2026-03-02  
**Version:** v1.0

---

### 快速链接

- [CONFIG_TEST_GUIDE.md](CONFIG_TEST_GUIDE.md) - 详细指南
- [TESTING_SUMMARY.md](TESTING_SUMMARY.md) - 测试总结
- [IMPROVEMENTS.md](IMPROVEMENTS.md) - 改进说明

---

**提示：** 这个快速参考可以保存到浏览器书签或打印出来！
