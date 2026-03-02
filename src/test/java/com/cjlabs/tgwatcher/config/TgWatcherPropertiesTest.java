package com.cjlabs.tgwatcher.config;

import com.cjlabs.tgwatcher.domain.bo.TgWatcherProperties;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Telegram Watcher 配置属性测试
 * 验证 YAML 配置文件是否被正确读取和加载
 */
@SpringBootTest
class TgWatcherPropertiesTest {

    @Autowired
    private TgWatcherProperties tgWatcherProperties;

    // ==================== 存储配置测试 ====================

    @Test
    void testStorageConfigLoaded() {
        // 验证存储配置是否被加载
        assertNotNull(tgWatcherProperties.getStorage(), "存储配置不应该为 null");
        assertEquals("rocksdb", tgWatcherProperties.getStorage().getType(), "存储类型应该是 rocksdb");
    }

    @Test
    void testStorageDbPath() {
        // 验证数据库路径是否被正确加载并扩展了 ~
        String dbPath = tgWatcherProperties.getStorage().getDbPath();
        assertNotNull(dbPath, "数据库路径不应该为 null");
        assertFalse(dbPath.startsWith("~"), "数据库路径中的 ~ 应该被扩展为用户主目录");
        assertTrue(dbPath.contains("rocksdb"), "数据库路径应该包含 'rocksdb'");
    }

    @Test
    void testStorageCompressionEnabled() {
        // 验证数据压缩是否启用
        assertTrue(tgWatcherProperties.getStorage().isCompression(), "数据压缩应该启用");
    }

    @Test
    void testStorageBlockCacheMb() {
        // 验证块缓存大小是否被正确读取
        int blockCacheMb = tgWatcherProperties.getStorage().getBlockCacheMb();
        assertTrue(blockCacheMb > 0, "块缓存大小应该大于 0");
    }

    @Test
    void testStorageWriteBufferMb() {
        // 验证写入缓冲区大小是否被正确读取
        int writeBufferMb = tgWatcherProperties.getStorage().getWriteBufferMb();
        assertTrue(writeBufferMb > 0, "写入缓冲区大小应该大于 0");
    }

    @Test
    void testStorageWalRetentionDays() {
        // 验证 WAL 保留天数是否被正确读取
        int walRetentionDays = tgWatcherProperties.getStorage().getWalRetentionDays();
        assertTrue(walRetentionDays > 0, "WAL 保留天数应该大于 0");
    }

    // ==================== 去重配置测试 ====================

    @Test
    void testDeduplicationConfigLoaded() {
        // 验证去重配置是否被加载
        assertNotNull(tgWatcherProperties.getDeduplication(), "去重配置不应该为 null");
        assertTrue(tgWatcherProperties.getDeduplication().isEnabled(), "去重功能应该启用");
    }

    @Test
    void testDeduplicationHashPrefix() {
        // 验证去重哈希前缀是否被正确读取
        String hashPrefix = tgWatcherProperties.getDeduplication().getHashPrefix();
        assertNotNull(hashPrefix, "哈希前缀不应该为 null");
        assertEquals("msg:hash:", hashPrefix, "哈希前缀应该是 'msg:hash:'");
    }

    @Test
    void testDeduplicationRetentionDays() {
        // 验证消息保留天数是否被正确读取
        int retentionDays = tgWatcherProperties.getDeduplication().getRetentionDays();
        assertTrue(retentionDays > 0, "消息保留天数应该大于 0");
    }

    @Test
    void testDeduplicationCleanupInterval() {
        // 验证清理间隔是否被正确读取
        int cleanupInterval = tgWatcherProperties.getDeduplication().getCleanupIntervalMinutes();
        assertTrue(cleanupInterval > 0, "清理间隔应该大于 0");
    }

    // ==================== 消息过滤配置测试 ====================

    @Test
    void testFilterConfigLoaded() {
        // 验证过滤配置是否被加载
        assertNotNull(tgWatcherProperties.getFilter(), "过滤配置不应该为 null");
    }

    @Test
    void testFilterIgnoreUserIds() {
        // 验证忽略的用户 ID 是否被正确读取
        Set<Long> ignoreUserIds = tgWatcherProperties.getFilter().getIgnoreUserIds();
        assertNotNull(ignoreUserIds, "忽略用户列表不应该为 null");
        // 验证配置中的特定用户 ID 是否存在
        assertTrue(ignoreUserIds.contains(1087968824L), "应该包含用户 ID 1087968824");
    }

    @Test
    void testFilterIgnoreGroupIds() {
        // 验证忽略的群组 ID 是否被正确读取
        Set<String> ignoreGroupIds = tgWatcherProperties.getFilter().getIgnoreGroupIds();
        assertNotNull(ignoreGroupIds, "忽略群组列表不应该为 null");
    }

    @Test
    void testFilterMessageLength() {
        // 验证消息长度限制是否被正确读取
        int minLength = tgWatcherProperties.getFilter().getMinMessageLength();
        int maxLength = tgWatcherProperties.getFilter().getMaxMessageLength();
        
        assertTrue(minLength > 0, "最小消息长度应该大于 0");
        assertTrue(maxLength > minLength, "最大消息长度应该大于最小长度");
    }

    @Test
    void testFilterForwardedMessages() {
        // 验证转发消息过滤设置是否被正确读取
        boolean filterForwarded = tgWatcherProperties.getFilter().isFilterForwardedMessages();
        assertNotNull(filterForwarded, "转发消息过滤设置不应该为 null");
    }

    // ==================== 群组配置测试 ====================

    @Test
    void testGroupsConfigLoaded() {
        // 验证群组配置是否被加载
        assertNotNull(tgWatcherProperties.getGroups(), "群组配置不应该为 null");
        assertFalse(tgWatcherProperties.getGroups().isEmpty(), "群组配置不应该为空");
    }

    @Test
    void testGroupConfigStructure() {
        // 验证群组配置的结构是否正确
        Map<String, TgWatcherProperties.GroupConfig> groups = tgWatcherProperties.getGroups();
        
        groups.forEach((groupId, config) -> {
            assertNotNull(groupId, "群组 ID 不应该为 null");
            assertNotNull(config, "群组配置不应该为 null");
            assertNotNull(config.getName(), "群组名称不应该为 null");
            assertFalse(config.getName().isEmpty(), "群组名称不应该为空");
        });
    }

    @Test
    void testGroupTargetGroups() {
        // 验证群组的目标群组是否被正确读取
        Map<String, TgWatcherProperties.GroupConfig> groups = tgWatcherProperties.getGroups();
        
        groups.forEach((groupId, config) -> {
            assertNotNull(config.getTargetGroups(), "目标群组列表不应该为 null");
            assertFalse(config.getTargetGroups().isEmpty(), 
                "群组 " + groupId + " 应该有至少一个目标群组");
        });
    }

    @Test
    void testGroupKeywords() {
        // 验证群组的关键词是否被正确读取
        Map<String, TgWatcherProperties.GroupConfig> groups = tgWatcherProperties.getGroups();
        
        groups.forEach((groupId, config) -> {
            assertNotNull(config.getKeywords(), "关键词列表不应该为 null");
            assertFalse(config.getKeywords().isEmpty(), 
                "群组 " + groupId + " 应该有至少一个关键词");
        });
    }

    @Test
    void testGroupEnabled() {
        // 验证群组的启用状态是否被正确读取
        Map<String, TgWatcherProperties.GroupConfig> groups = tgWatcherProperties.getGroups();
        
        groups.forEach((groupId, config) -> {
            assertTrue(config.isEnabled(), "群组 " + groupId + " 应该被启用");
        });
    }

    @Test
    void testGroupCaseSensitive() {
        // 验证群组的大小写敏感设置是否被正确读取
        Map<String, TgWatcherProperties.GroupConfig> groups = tgWatcherProperties.getGroups();
        
        groups.forEach((groupId, config) -> {
            assertNotNull(config.isCaseSensitive(), "大小写敏感设置不应该为 null");
        });
    }

    @Test
    void testGetEnabledGroups() {
        // 验证获取已启用群组的方法是否正常工作
        Map<String, TgWatcherProperties.GroupConfig> enabledGroups = tgWatcherProperties.getEnabledGroups();
        assertNotNull(enabledGroups, "已启用群组列表不应该为 null");
        assertFalse(enabledGroups.isEmpty(), "应该有至少一个启用的群组");
    }

    @Test
    void testHasGroupConfig() {
        // 验证检查群组配置的方法是否正常工作
        Map<String, TgWatcherProperties.GroupConfig> groups = tgWatcherProperties.getGroups();
        
        groups.forEach((groupId, config) -> {
            assertTrue(tgWatcherProperties.hasGroupConfig(groupId), 
                "群组 " + groupId + " 的配置应该存在");
        });
    }

    @Test
    void testGetGroupConfig() {
        // 验证获取特定群组配置的方法是否正常工作
        Map<String, TgWatcherProperties.GroupConfig> groups = tgWatcherProperties.getGroups();
        
        groups.forEach((groupId, config) -> {
            TgWatcherProperties.GroupConfig retrievedConfig = tgWatcherProperties.getGroupConfig(groupId);
            assertNotNull(retrievedConfig, "群组 " + groupId + " 的配置不应该为 null");
            assertEquals(config.getName(), retrievedConfig.getName(), "群组名称应该匹配");
        });
    }

    // ==================== 完整配置验证 ====================

    @Test
    void testCompleteConfigurationLoading() {
        // 综合验证所有配置是否都被正确加载
        assertNotNull(tgWatcherProperties, "TgWatcherProperties Bean 不应该为 null");
        assertNotNull(tgWatcherProperties.getStorage(), "存储配置应该被加载");
        assertNotNull(tgWatcherProperties.getDeduplication(), "去重配置应该被加载");
        assertNotNull(tgWatcherProperties.getFilter(), "过滤配置应该被加载");
        assertNotNull(tgWatcherProperties.getGroups(), "群组配置应该被加载");
        assertFalse(tgWatcherProperties.getGroups().isEmpty(), "群组配置不应该为空");
    }

    @Test
    void testConfigurationPrintDebugInfo() {
        // 打印配置信息用于调试
        System.out.println("\n========== 配置加载调试信息 ==========");
        
        // 存储配置
        TgWatcherProperties.StorageConfig storage = tgWatcherProperties.getStorage();
        System.out.println("存储配置:");
        System.out.println("  - 类型: " + storage.getType());
        System.out.println("  - 数据库路径: " + storage.getDbPath());
        System.out.println("  - 压缩启用: " + storage.isCompression());
        System.out.println("  - 块缓存: " + storage.getBlockCacheMb() + "MB");
        System.out.println("  - 写入缓冲: " + storage.getWriteBufferMb() + "MB");
        System.out.println("  - WAL 保留: " + storage.getWalRetentionDays() + "天");
        
        // 去重配置
        TgWatcherProperties.DeduplicationConfig dedup = tgWatcherProperties.getDeduplication();
        System.out.println("\n去重配置:");
        System.out.println("  - 启用: " + dedup.isEnabled());
        System.out.println("  - 哈希前缀: " + dedup.getHashPrefix());
        System.out.println("  - 保留天数: " + dedup.getRetentionDays());
        System.out.println("  - 清理间隔: " + dedup.getCleanupIntervalMinutes() + "分钟");
        
        // 过滤配置
        TgWatcherProperties.FilterConfig filter = tgWatcherProperties.getFilter();
        System.out.println("\n过滤配置:");
        System.out.println("  - 忽略用户数: " + filter.getIgnoreUserIds().size());
        System.out.println("  - 忽略群组数: " + filter.getIgnoreGroupIds().size());
        System.out.println("  - 消息长度范围: [" + filter.getMinMessageLength() + ", " + filter.getMaxMessageLength() + "]");
        System.out.println("  - 过滤转发消息: " + filter.isFilterForwardedMessages());
        
        // 群组配置
        System.out.println("\n群组配置:");
        System.out.println("  - 总数: " + tgWatcherProperties.getGroups().size());
        tgWatcherProperties.getGroups().forEach((groupId, config) -> {
            System.out.println("  - 群组 ID: " + groupId);
            System.out.println("    - 名称: " + config.getName());
            System.out.println("    - 启用: " + config.isEnabled());
            System.out.println("    - 大小写敏感: " + config.isCaseSensitive());
            System.out.println("    - 目标群组数: " + config.getTargetGroups().size());
            System.out.println("    - 关键词数: " + config.getKeywords().size());
            System.out.println("    - 关键词: " + config.getKeywords());
        });
        
        System.out.println("\n========== 配置加载完成 ==========\n");
    }
}
