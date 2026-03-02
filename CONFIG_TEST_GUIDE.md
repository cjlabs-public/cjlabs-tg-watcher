# 配置加载测试指南

本文档说明如何验证 Telegram Watcher 应用的配置文件是否被正确读取和加载。

## 📋 测试文件

我为项目编写了两个测试类，用于验证配置的加载：

### 1. `TgWatcherPropertiesTest.java`
**位置：** `src/test/java/com/cjlabs/tgwatcher/config/TgWatcherPropertiesTest.java`

**功能：**
- 详细的配置属性测试
- 验证每个配置项是否被正确读取
- 包含调试输出和完整配置信息的打印

**包含的测试用例：**
- ✓ 存储配置测试（6个）
- ✓ 去重配置测试（4个）
- ✓ 过滤配置测试（6个）
- ✓ 群组配置测试（8个）
- ✓ 完整配置验证（3个）

**总计 27 个测试用例**

### 2. `ConfigLoadingVerificationTest.java`
**位置：** `src/test/java/com/cjlabs/tgwatcher/config/ConfigLoadingVerificationTest.java`

**功能：**
- 简洁的配置验证测试
- 使用 `@DisplayName` 注解提供更清晰的测试描述
- 美观的日志输出格式

**包含的测试用例：**
- ✓ Bean 注入验证
- ✓ 存储配置完整性验证
- ✓ 去重配置完整性验证
- ✓ 过滤配置完整性验证
- ✓ 群组配置完整性验证
- ✓ 数据库路径扩展验证
- ✓ 群组配置访问验证
- ✓ 启用群组过滤验证
- ✓ 完整配置验证和调试输出

**总计 9 个测试用例**

---

## 🚀 运行测试

### 方法 1：运行所有配置测试

```bash
# 从项目根目录运行
mvn test -Dtest=TgWatcherPropertiesTest,ConfigLoadingVerificationTest
```

### 方法 2：运行特定的测试类

**运行第一个测试类：**
```bash
mvn test -Dtest=TgWatcherPropertiesTest
```

**运行第二个测试类：**
```bash
mvn test -Dtest=ConfigLoadingVerificationTest
```

### 方法 3：在 IDE 中运行

#### IntelliJ IDEA / JetBrains IDE：
1. 打开测试文件
2. 点击类名或方法名旁的绿色 ▶ 按钮
3. 选择 "Run" 或 "Debug"

#### VS Code (with Spring Boot extension)：
1. 打开测试文件
2. 点击代码文件中的 "Run" 按钮

### 方法 4：运行单个测试方法

```bash
# 运行特定测试方法
mvn test -Dtest=ConfigLoadingVerificationTest#testCompleteConfigurationDebug
```

---

## 📊 测试输出示例

成功运行测试时，你应该看到类似的输出：

```
[INFO] Tests run: 9, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 2.345 s
```

如果测试通过，日志中会显示：

```
✓ TgWatcherProperties Bean 加载成功
✓ 存储配置加载完整
✓ 去重配置加载完整
✓ 过滤配置加载完整
✓ 群组配置加载完整
✓ 数据库路径已正确扩展
✓ 群组配置访问方法验证通过
✓ 启用的群组过滤验证通过

╔═══════════════════════════════════════════════════════════╗
║              Telegram Watcher 配置完整性验证              ║
╚═══════════════════════════════════════════════════════════╝

✓ 所有配置已成功加载

📦 存储配置（RocksDB）
  ├─ 类型: rocksdb
  ├─ 数据库路径: /Users/your-username/rocksdb/cjlabs-tg-watcher-dev
  ├─ 启用压缩: true
  ├─ 块缓存: 128MB
  ├─ 写入缓冲: 64MB
  └─ WAL 保留: 3天

🔄 去重配置
  ├─ 启用: true
  ├─ 哈希前缀: msg:hash:
  ├─ 保留天数: 7天
  └─ 清理间隔: 60分钟

🔍 过滤配置
  ├─ 忽略用户: 1个
  ├─ 忽略群组: 0个
  ├─ 消息长度: [10, 5000]
  └─ 过滤转发消息: false

👥 群组配置
  ├─ 总配置群组数: 1
  ├─ 群组: -100XXXXXXXXX1 (Java技术交流群)
  │  ├─ 启用: true
  │  ├─ 大小写敏感: false
  │  ├─ 目标群组: [-100YYYYYYYYY1]
  │  └─ 关键词: [java, go, 产品经理, 运营]

╔═══════════════════════════════════════════════════════════╗
║                     配置加载验证完成 ✓                     ║
╚═══════════════════════════════════════════════════════════╝
```

---

## ✅ 验证清单

运行测试后，请检查以下事项：

### 基础验证
- [ ] 测试是否全部通过（0 Failures, 0 Errors）
- [ ] 是否看到 "配置加载验证完成" 的消息
- [ ] 日志中是否显示了所有配置项的值

### 存储配置验证
- [ ] 数据库路径是否被正确展开（不包含 `~`）
- [ ] 块缓存大小是否大于 0
- [ ] 写入缓冲大小是否大于 0
- [ ] WAL 保留天数是否合理

### 去重配置验证
- [ ] 去重是否启用
- [ ] 哈希前缀是否为 `msg:hash:`
- [ ] 保留天数是否大于 0
- [ ] 清理间隔是否大于 0

### 过滤配置验证
- [ ] 忽略用户列表是否被正确读取
- [ ] 消息长度范围是否合理（最小 < 最大）
- [ ] 转发消息过滤设置是否符合预期

### 群组配置验证
- [ ] 至少配置了一个群组
- [ ] 每个群组都有名称
- [ ] 每个群组都有目标群组
- [ ] 每个群组都有关键词
- [ ] 群组启用状态是否正确

---

## 🔍 常见问题排查

### Q1：测试运行失败，显示 "TgWatcherProperties Bean 不能为 null"

**原因：** Spring 容器未能加载 `TgWatcherProperties` Bean。

**解决方案：**
1. 检查 `TgWatcherProperties` 是否标有 `@Component` 注解
2. 检查类是否位于 Spring 扫描的包范围内
3. 确认配置文件路径正确（`application.yml` 或 `application-dev.yml`）

### Q2：数据库路径显示包含 `~` 而不是完整路径

**原因：** 路径扩展代码可能未执行。

**解决方案：**
1. 检查 `TgWatcherProperties` 中的 `validate()` 方法是否有 `@PostConstruct` 注解
2. 检查路径扩展逻辑是否正确

### Q3：配置文件中的某些值未被读取

**原因：** 配置键可能不匹配或格式错误。

**解决方案：**
1. 检查 YAML 文件中的缩进是否正确（使用空格，不使用制表符）
2. 检查 Java 属性名称是否与 YAML 键匹配（使用 camelCase）
3. 确认 `@ConfigurationProperties(prefix = "tg-watcher")` 前缀正确

### Q4：群组配置读取为空

**原因：** YAML 格式可能有误或群组定义不正确。

**解决方案：**
1. 查看 `application-dev.yml` 或 `application-prd.yml` 的 `groups:` 部分
2. 确保群组 ID 用双引号括起来
3. 检查缩进和结构是否正确

---

## 📝 配置文件检查清单

在运行测试前，请确保配置文件正确：

### `application-dev.yml` 检查
- [ ] 存储 `storage` 部分配置完整
- [ ] 去重 `deduplication` 部分配置完整
- [ ] 过滤 `filter` 部分配置完整
- [ ] 群组 `groups` 部分至少有一个群组
- [ ] YAML 语法正确（缩进、冒号、连字符）

### `application-prd.yml` 检查
- 同上述检查项

---

## 🎯 下一步

配置测试通过后，你可以：

1. **集成测试** - 编写集成测试来测试完整的消息处理流程
2. **性能测试** - 验证配置参数是否能达到预期的性能
3. **部署验证** - 在生产环境中验证配置是否正确应用

---

## 📚 相关文件

- 配置属性文件：`src/main/java/com/cjlabs/tgwatcher/config/TgWatcherProperties.java`
- 开发环境配置：`src/main/resources/application-dev.yml`
- 生产环境配置：`src/main/resources/application-prd.yml`
- 默认配置：`src/main/resources/application.yml`

---

## 💡 提示

- 使用 `mvn test -Dtest=ConfigLoadingVerificationTest#testCompleteConfigurationDebug -X` 来运行特定测试并查看详细的 Maven 输出
- 可以在 IDE 的 "Run" → "Edit Configurations" 中设置测试运行参数
- 定期运行这些测试以确保配置文件的完整性和正确性
