package com.cjlabs.tgwatcher.config;

import com.cjlabs.tgwatcher.domain.bo.TgWatcherProperties;
import com.cjlabs.web.json.FmkJacksonUtil;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 配置加载验证测试
 * 确保 application.yml 配置文件被正确读取和加载到 Spring 容器中
 */
@Slf4j
@SpringBootTest
@DisplayName("配置加载验证测试")
class ConfigLoadingVerificationTest {

    @Autowired
    private TgWatcherProperties tgWatcherProperties;

    @Test
    @DisplayName("验证 TgWatcherProperties Bean 是否成功注入")
    void testPropertiesBeanLoaded() {
        assertNotNull(tgWatcherProperties, "TgWatcherProperties Bean 应该被成功注入");
        log.info("✓ TgWatcherProperties Bean 加载成功");
        log.info("ConfigLoadingVerificationTest|testPropertiesBeanLoaded|tgWatcherProperties={}", FmkJacksonUtil.toJson(tgWatcherProperties));
    }

    @Test
    @DisplayName("验证存储配置是否被完整读取")
    void testStorageConfigComplete() {
        TgWatcherProperties.StorageConfig storage = tgWatcherProperties.getStorage();
        
        assertNotNull(storage, "存储配置不应该为 null");
        assertNotNull(storage.getType(), "存储类型不应该为 null");
        assertNotNull(storage.getDbPath(), "数据库路径不应该为 null");
        assertTrue(storage.getBlockCacheMb() > 0, "块缓存大小应该大于 0");
        assertTrue(storage.getWriteBufferMb() > 0, "写入缓冲区大小应该大于 0");
        
        log.info("✓ 存储配置加载完整");
        log.info("  - 类型: {}", storage.getType());
        log.info("  - 路径: {}", storage.getDbPath());
        log.info("  - 块缓存: {}MB", storage.getBlockCacheMb());
    }

    @Test
    @DisplayName("验证去重配置是否被完整读取")
    void testDeduplicationConfigComplete() {
        TgWatcherProperties.DeduplicationConfig dedup = tgWatcherProperties.getDeduplication();
        
        assertNotNull(dedup, "去重配置不应该为 null");
        assertTrue(dedup.isEnabled(), "去重应该启用");
        assertNotNull(dedup.getHashPrefix(), "哈希前缀不应该为 null");
        assertTrue(dedup.getRetentionDays() > 0, "保留天数应该大于 0");
        assertTrue(dedup.getCleanupIntervalMinutes() > 0, "清理间隔应该大于 0");
        
        log.info("✓ 去重配置加载完整");
        log.info("  - 启用: {}", dedup.isEnabled());
        log.info("  - 保留天数: {}", dedup.getRetentionDays());
        log.info("  - 清理间隔: {} 分钟", dedup.getCleanupIntervalMinutes());
    }

    @Test
    @DisplayName("验证过滤配置是否被完整读取")
    void testFilterConfigComplete() {
        TgWatcherProperties.FilterConfig filter = tgWatcherProperties.getFilter();
        
        assertNotNull(filter, "过滤配置不应该为 null");
        assertNotNull(filter.getIgnoreUserIds(), "忽略用户列表不应该为 null");
        assertNotNull(filter.getIgnoreGroupIds(), "忽略群组列表不应该为 null");
        assertTrue(filter.getMinMessageLength() > 0, "最小消息长度应该大于 0");
        assertTrue(filter.getMaxMessageLength() > filter.getMinMessageLength(), 
            "最大消息长度应该大于最小消息长度");
        
        log.info("✓ 过滤配置加载完整");
        log.info("  - 忽略用户数: {}", filter.getIgnoreUserIds().size());
        log.info("  - 消息长度范围: [{}, {}]", filter.getMinMessageLength(), filter.getMaxMessageLength());
        log.info("  - 过滤转发消息: {}", filter.isFilterForwardedMessages());
    }

    @Test
    @DisplayName("验证群组配置是否被完整读取")
    void testGroupsConfigComplete() {
        assertNotNull(tgWatcherProperties.getGroups(), "群组配置不应该为 null");
        assertFalse(tgWatcherProperties.getGroups().isEmpty(), "至少应该配置一个群组");
        
        log.info("✓ 群组配置加载完整");
        log.info("  - 总共配置的群组数: {}", tgWatcherProperties.getGroups().size());
        
        tgWatcherProperties.getGroups().forEach((groupId, config) -> {
            assertNotNull(config, "群组配置不应该为 null");
            assertNotNull(config.getName(), "群组名称不应该为 null");
            assertFalse(config.getTargetGroups().isEmpty(), "群组应该有目标群组");
            assertFalse(config.getKeywords().isEmpty(), "群组应该有关键词");
            
            log.info("  - 群组 ID: {}", groupId);
            log.info("    - 名称: {}", config.getName());
            log.info("    - 目标群组: {}", config.getTargetGroups());
            log.info("    - 关键词数: {}", config.getKeywords().size());
            log.info("    - 关键词: {}", config.getKeywords());
        });
    }

    @Test
    @DisplayName("验证配置的数据库路径是否正确扩展")
    void testDatabasePathExpansion() {
        String dbPath = tgWatcherProperties.getStorage().getDbPath();
        
        assertNotNull(dbPath, "数据库路径不应该为 null");
        assertFalse(dbPath.startsWith("~"), "数据库路径中的 ~ 应该被扩展");
        assertFalse(dbPath.isEmpty(), "数据库路径不应该为空");
        
        log.info("✓ 数据库路径已正确扩展");
        log.info("  - 原始配置应该是: ~/rocksdb/...");
        log.info("  - 实际路径: {}", dbPath);
    }

    @Test
    @DisplayName("验证关键词匹配器是否能够正确使用配置")
    void testGroupConfigAccess() {
        tgWatcherProperties.getGroups().forEach((groupId, config) -> {
            // 验证 hasGroupConfig 方法
            assertTrue(tgWatcherProperties.hasGroupConfig(groupId), 
                "应该能够找到群组 " + groupId + " 的配置");
            
            // 验证 getGroupConfig 方法
            TgWatcherProperties.GroupConfig retrievedConfig = tgWatcherProperties.getGroupConfig(groupId);
            assertNotNull(retrievedConfig, "getGroupConfig 应该返回非 null 配置");
            assertEquals(config.getName(), retrievedConfig.getName(), "群组名称应该匹配");
            assertEquals(config.getKeywords(), retrievedConfig.getKeywords(), "关键词应该匹配");
        });
        
        log.info("✓ 群组配置访问方法验证通过");
    }

    @Test
    @DisplayName("验证启用的群组过滤")
    void testEnabledGroupsFiltering() {
        tgWatcherProperties.getGroups().forEach((groupId, config) -> {
            config.setEnabled(true);  // 确保测试群组启用
        });
        
        var enabledGroups = tgWatcherProperties.getEnabledGroups();
        assertNotNull(enabledGroups, "启用群组列表不应该为 null");
        assertEquals(tgWatcherProperties.getGroups().size(), enabledGroups.size(), 
            "所有群组都应该被启用");
        
        log.info("✓ 启用的群组过滤验证通过");
        log.info("  - 启用的群组数: {}", enabledGroups.size());
    }

    @Test
    @DisplayName("完整配置验证和调试输出")
    void testCompleteConfigurationDebug() {
        log.info("\n");
        log.info("╔═══════════════════════════════════════════════════════════╗");
        log.info("║              Telegram Watcher 配置完整性验证              ║");
        log.info("╚═══════════════════════════════════════════════════════════╝");
        
        // 验证所有配置都已加载
        assertNotNull(tgWatcherProperties.getStorage(), "存储配置未加载");
        assertNotNull(tgWatcherProperties.getDeduplication(), "去重配置未加载");
        assertNotNull(tgWatcherProperties.getFilter(), "过滤配置未加载");
        assertNotNull(tgWatcherProperties.getGroups(), "群组配置未加载");
        
        log.info("✓ 所有配置已成功加载");
        log.info("");
        
        // 打印详细配置信息
        logStorageConfig();
        logDeduplicationConfig();
        logFilterConfig();
        logGroupsConfig();
        
        log.info("╔═══════════════════════════════════════════════════════════╗");
        log.info("║                     配置加载验证完成 ✓                     ║");
        log.info("╚═══════════════════════════════════════════════════════════╝");
        log.info("");
    }

    private void logStorageConfig() {
        TgWatcherProperties.StorageConfig storage = tgWatcherProperties.getStorage();
        log.info("📦 存储配置（RocksDB）");
        log.info("  ├─ 类型: {}", storage.getType());
        log.info("  ├─ 数据库路径: {}", storage.getDbPath());
        log.info("  ├─ 启用压缩: {}", storage.isCompression());
        log.info("  ├─ 块缓存: {}MB", storage.getBlockCacheMb());
        log.info("  ├─ 写入缓冲: {}MB", storage.getWriteBufferMb());
        log.info("  └─ WAL 保留: {}天", storage.getWalRetentionDays());
    }

    private void logDeduplicationConfig() {
        TgWatcherProperties.DeduplicationConfig dedup = tgWatcherProperties.getDeduplication();
        log.info("🔄 去重配置");
        log.info("  ├─ 启用: {}", dedup.isEnabled());
        log.info("  ├─ 哈希前缀: {}", dedup.getHashPrefix());
        log.info("  ├─ 保留天数: {}天", dedup.getRetentionDays());
        log.info("  └─ 清理间隔: {}分钟", dedup.getCleanupIntervalMinutes());
    }

    private void logFilterConfig() {
        TgWatcherProperties.FilterConfig filter = tgWatcherProperties.getFilter();
        log.info("🔍 过滤配置");
        log.info("  ├─ 忽略用户: {}个", filter.getIgnoreUserIds().size());
        log.info("  ├─ 忽略群组: {}个", filter.getIgnoreGroupIds().size());
        log.info("  ├─ 消息长度: [{}, {}]", filter.getMinMessageLength(), filter.getMaxMessageLength());
        log.info("  └─ 过滤转发消息: {}", filter.isFilterForwardedMessages());
    }

    private void logGroupsConfig() {
        log.info("👥 群组配置");
        log.info("  ├─ 总配置群组数: {}", tgWatcherProperties.getGroups().size());
        
        tgWatcherProperties.getGroups().forEach((groupId, config) -> {
            log.info("  ├─ 群组: {} ({})", groupId, config.getName());
            log.info("  │  ├─ 启用: {}", config.isEnabled());
            log.info("  │  ├─ 大小写敏感: {}", config.isCaseSensitive());
            log.info("  │  ├─ 目标群组: {}", config.getTargetGroups());
            log.info("  │  └─ 关键词: {}", config.getKeywords());
        });
    }
}
