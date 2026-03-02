package com.cjlabs.tgwatcher.domain.bo;

import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Telegram Watcher 配置属性
 * 从 application.yml 中读取 tg-watcher 前缀的配置
 */
@Slf4j
@Data
@Component
@ConfigurationProperties(prefix = "tg-watcher")
public class TgWatcherProperties {

    private StorageConfig storage = new StorageConfig();
    private DeduplicationConfig deduplication = new DeduplicationConfig();
    private Map<String, GroupConfig> groups = new HashMap<>();
    private FilterConfig filter = new FilterConfig();
    private LoggingConfig logging = new LoggingConfig();

    /**
     * 配置加载后的验证
     */
    @PostConstruct
    public void validate() {
        log.info("========== Telegram Watcher 配置加载 ==========");
        
        // 验证存储配置
        if (storage.getDbPath() == null || storage.getDbPath().isEmpty()) {
            throw new IllegalArgumentException("RocksDB 数据库路径不能为空");
        }
        
        // 扩展 ~ 为用户主目录
        if (storage.getDbPath().startsWith("~")) {
            String userHome = System.getProperty("user.home");
            storage.setDbPath(storage.getDbPath().replace("~", userHome));
        }
        
        log.info("存储配置: type={}, path={}, compression={}, blockCache={}MB, writeBuffer={}MB",
            storage.getType(), storage.getDbPath(), storage.isCompression(),
            storage.getBlockCacheMb(), storage.getWriteBufferMb());
        
        // 验证去重配置
        if (deduplication.getRetentionDays() <= 0) {
            log.warn("消息保留天数必须大于0，已重置为默认值30天");
            deduplication.setRetentionDays(30);
        }
        
        log.info("去重配置: enabled={}, retentionDays={}, cleanupInterval={}分钟",
            deduplication.isEnabled(), deduplication.getRetentionDays(),
            deduplication.getCleanupIntervalMinutes());
        
        // 验证群组配置
        if (groups.isEmpty()) {
            log.warn("未配置任何群组映射，机器人将监听所有群组但不会转发消息");
        } else {
            log.info("群组配置: 共配置 {} 个源群组", groups.size());
            groups.forEach((groupId, config) -> {
                if (config.getTargetGroups().isEmpty()) {
                    log.warn("群组 {}({}) 未配置目标群组", groupId, config.getName());
                }
                if (config.getKeywords().isEmpty()) {
                    log.warn("群组 {}({}) 未配置关键词", groupId, config.getName());
                }
                log.info("  - {}({}): {} 个目标群, {} 个关键词",
                    groupId, config.getName(),
                    config.getTargetGroups().size(),
                    config.getKeywords().size());
            });
        }
        
        // 验证过滤配置
        log.info("过滤配置: 忽略用户{}个, 忽略群组{}个, 消息长度[{}-{}], 过滤转发消息:{}",
            filter.getIgnoreUserIds().size(),
            filter.getIgnoreGroupIds().size(),
            filter.getMinMessageLength(),
            filter.getMaxMessageLength(),
            filter.isFilterForwardedMessages());
        
        log.info("日志配置: level={}, enableMessageLog={}",
            logging.getLevel(), logging.isEnableMessageLog());
        
        log.info("========== 配置加载完成 ==========");
    }

    /**
     * 存储配置
     */
    @Data
    public static class StorageConfig {
        private String type = "rocksdb";
        private String dbPath = "./data/rocksdb-watcher";
        private boolean compression = true;
        private int blockCacheMb = 100;
        private int writeBufferMb = 64;
        private int walRetentionDays = 7;
    }

    /**
     * 去重配置
     */
    @Data
    public static class DeduplicationConfig {
        private boolean enabled = true;
        private String hashPrefix = "msg:hash:";
        private int retentionDays = 30;
        private int cleanupIntervalMinutes = 60;
    }

    /**
     * 群组配置
     * 包含源群组到目标群组的映射关系和关键词列表
     */
    @Data
    public static class GroupConfig {
        /**
         * 群组名称（便于识别）
         */
        private String name;
        
        /**
         * 目标群组ID列表（匹配到关键词后推送到这些群组）
         */
        private Set<String> targetGroups = new HashSet<>();
        
        /**
         * 关键词列表（支持正则表达式）
         */
        private Set<String> keywords = new HashSet<>();
        
        /**
         * 是否启用此群组配置（默认启用）
         */
        private boolean enabled = true;
        
        /**
         * 是否区分大小写（默认不区分）
         */
        private boolean caseSensitive = false;
    }

    /**
     * 消息过滤配置
     */
    @Data
    public static class FilterConfig {
        /**
         * 忽略的用户ID列表
         */
        private Set<Long> ignoreUserIds = new HashSet<>();
        
        /**
         * 忽略的群组ID列表
         */
        private Set<String> ignoreGroupIds = new HashSet<>();
        
        /**
         * 最小消息长度
         */
        private int minMessageLength = 5;
        
        /**
         * 最大消息长度
         */
        private int maxMessageLength = 5000;
        
        /**
         * 是否过滤转发消息
         */
        private boolean filterForwardedMessages = false;
    }

    /**
     * 日志配置
     */
    @Data
    public static class LoggingConfig {
        private String level = "INFO";
        private boolean enableMessageLog = true;
    }
    
    /**
     * 获取所有已启用的群组配置
     */
    public Map<String, GroupConfig> getEnabledGroups() {
        Map<String, GroupConfig> enabledGroups = new HashMap<>();
        groups.forEach((groupId, config) -> {
            if (config.isEnabled()) {
                enabledGroups.put(groupId, config);
            }
        });
        return enabledGroups;
    }
    
    /**
     * 检查群组是否已配置
     */
    public boolean hasGroupConfig(String groupId) {
        return groups.containsKey(groupId);
    }
    
    /**
     * 获取群组配置
     */
    public GroupConfig getGroupConfig(String groupId) {
        return groups.get(groupId);
    }
}
