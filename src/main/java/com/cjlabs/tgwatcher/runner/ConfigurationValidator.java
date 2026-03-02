package com.cjlabs.tgwatcher.runner;

import com.cjlabs.tgwatcher.domain.bo.TgWatcherProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * 配置验证器
 * 在应用启动后自动验证配置的完整性和正确性
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ConfigurationValidator implements ApplicationRunner {

    private final TgWatcherProperties tgWatcherProperties;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        log.info("");
        log.info("╔═══════════════════════════════════════════════════════════╗");
        log.info("║           开始验证 Telegram Watcher 配置...               ║");
        log.info("╚═══════════════════════════════════════════════════════════╝");

        validateStorageConfig();
        validateDeduplicationConfig();
        validateFilterConfig();
        validateGroupsConfig();

        log.info("╔═══════════════════════════════════════════════════════════╗");
        log.info("║                  配置验证完成！✓ 可以启动                  ║");
        log.info("╚═══════════════════════════════════════════════════════════╝");
        log.info("");
    }

    /**
     * 验证存储配置
     */
    private void validateStorageConfig() {
        log.info("");
        log.info("📦 验证存储配置...");

        TgWatcherProperties.StorageConfig storage = tgWatcherProperties.getStorage();

        if (storage == null) {
            log.error("✗ 存储配置为 null");
            throw new IllegalArgumentException("存储配置不能为空");
        }

        if (storage.getType() == null || storage.getType().isEmpty()) {
            log.error("✗ 存储类型未配置");
            throw new IllegalArgumentException("存储类型不能为空");
        }

        if (storage.getDbPath() == null || storage.getDbPath().isEmpty()) {
            log.error("✗ 数据库路径未配置");
            throw new IllegalArgumentException("数据库路径不能为空");
        }

        if (storage.getBlockCacheMb() <= 0) {
            log.error("✗ 块缓存大小不合法: {}MB", storage.getBlockCacheMb());
            throw new IllegalArgumentException("块缓存大小必须大于 0");
        }

        if (storage.getWriteBufferMb() <= 0) {
            log.error("✗ 写入缓冲大小不合法: {}MB", storage.getWriteBufferMb());
            throw new IllegalArgumentException("写入缓冲大小必须大于 0");
        }

        if (storage.getWalRetentionDays() <= 0) {
            log.warn("⚠ WAL 保留天数不合法，已使用默认值: {}天", storage.getWalRetentionDays());
        }

        log.info("✓ 存储配置验证通过");
        log.info("  ├─ 类型: {}", storage.getType());
        log.info("  ├─ 数据库路径: {}", storage.getDbPath());
        log.info("  ├─ 启用压缩: {}", storage.isCompression());
        log.info("  ├─ 块缓存: {}MB", storage.getBlockCacheMb());
        log.info("  ├─ 写入缓冲: {}MB", storage.getWriteBufferMb());
        log.info("  └─ WAL 保留: {}天", storage.getWalRetentionDays());
    }

    /**
     * 验证去重配置
     */
    private void validateDeduplicationConfig() {
        log.info("");
        log.info("🔄 验证去重配置...");

        TgWatcherProperties.DeduplicationConfig dedup = tgWatcherProperties.getDeduplication();

        if (dedup == null) {
            log.error("✗ 去重配置为 null");
            throw new IllegalArgumentException("去重配置不能为空");
        }

        if (dedup.getHashPrefix() == null || dedup.getHashPrefix().isEmpty()) {
            log.error("✗ 哈希前缀未配置");
            throw new IllegalArgumentException("哈希前缀不能为空");
        }

        if (dedup.getRetentionDays() <= 0) {
            log.error("✗ 保留天数不合法: {}天", dedup.getRetentionDays());
            throw new IllegalArgumentException("保留天数必须大于 0");
        }

        if (dedup.getCleanupIntervalMinutes() <= 0) {
            log.error("✗ 清理间隔不合法: {}分钟", dedup.getCleanupIntervalMinutes());
            throw new IllegalArgumentException("清理间隔必须大于 0");
        }

        log.info("✓ 去重配置验证通过");
        log.info("  ├─ 启用: {}", dedup.isEnabled());
        log.info("  ├─ 哈希前缀: {}", dedup.getHashPrefix());
        log.info("  ├─ 保留天数: {}天", dedup.getRetentionDays());
        log.info("  └─ 清理间隔: {}分钟", dedup.getCleanupIntervalMinutes());
    }

    /**
     * 验证过滤配置
     */
    private void validateFilterConfig() {
        log.info("");
        log.info("🔍 验证过滤配置...");

        TgWatcherProperties.FilterConfig filter = tgWatcherProperties.getFilter();

        if (filter == null) {
            log.error("✗ 过滤配置为 null");
            throw new IllegalArgumentException("过滤配置不能为空");
        }

        if (filter.getIgnoreUserIds() == null) {
            log.error("✗ 忽略用户列表为 null");
            throw new IllegalArgumentException("忽略用户列表不能为 null");
        }

        if (filter.getIgnoreGroupIds() == null) {
            log.error("✗ 忽略群组列表为 null");
            throw new IllegalArgumentException("忽略群组列表不能为 null");
        }

        if (filter.getMinMessageLength() < 0) {
            log.error("✗ 最小消息长度不合法: {}", filter.getMinMessageLength());
            throw new IllegalArgumentException("最小消息长度不能为负数");
        }

        if (filter.getMaxMessageLength() < filter.getMinMessageLength()) {
            log.error("✗ 最大消息长度小于最小长度: max={}, min={}", 
                filter.getMaxMessageLength(), filter.getMinMessageLength());
            throw new IllegalArgumentException("最大消息长度必须大于等于最小消息长度");
        }

        log.info("✓ 过滤配置验证通过");
        log.info("  ├─ 忽略用户数: {}", filter.getIgnoreUserIds().size());
        if (!filter.getIgnoreUserIds().isEmpty()) {
            log.info("  │  └─ 用户 ID: {}", filter.getIgnoreUserIds());
        }
        log.info("  ├─ 忽略群组数: {}", filter.getIgnoreGroupIds().size());
        if (!filter.getIgnoreGroupIds().isEmpty()) {
            log.info("  │  └─ 群组 ID: {}", filter.getIgnoreGroupIds());
        }
        log.info("  ├─ 消息长度范围: [{}, {}]", filter.getMinMessageLength(), filter.getMaxMessageLength());
        log.info("  └─ 过滤转发消息: {}", filter.isFilterForwardedMessages());
    }

    /**
     * 验证群组配置
     */
    private void validateGroupsConfig() {
        log.info("");
        log.info("👥 验证群组配置...");

        var groups = tgWatcherProperties.getGroups();

        if (groups == null) {
            log.error("✗ 群组配置为 null");
            throw new IllegalArgumentException("群组配置不能为 null");
        }

        if (groups.isEmpty()) {
            log.warn("⚠ 未配置任何群组，应用将监听所有群组但不会转发消息");
            log.info("✓ 群组配置验证通过（无群组）");
            return;
        }

        log.info("✓ 群组配置验证通过");
        log.info("  ├─ 总数: {}个群组", groups.size());

        groups.forEach((groupId, config) -> {
            log.info("  │");
            log.info("  ├─ 群组 ID: {}", groupId);

            // 验证群组名称
            if (config.getName() == null || config.getName().isEmpty()) {
                log.error("  │  ✗ 群组名称为空");
                throw new IllegalArgumentException("群组 " + groupId + " 的名称不能为空");
            }
            log.info("  │  ├─ 名称: {}", config.getName());

            // 验证目标群组
            if (config.getTargetGroups() == null || config.getTargetGroups().isEmpty()) {
                log.error("  │  ✗ 未配置目标群组");
                throw new IllegalArgumentException("群组 " + groupId + " 必须配置至少一个目标群组");
            }
            log.info("  │  ├─ 目标群组: {}", config.getTargetGroups());

            // 验证关键词
            if (config.getKeywords() == null || config.getKeywords().isEmpty()) {
                log.error("  │  ✗ 未配置关键词");
                throw new IllegalArgumentException("群组 " + groupId + " 必须配置至少一个关键词");
            }
            log.info("  │  ├─ 关键词数: {}", config.getKeywords().size());
            log.info("  │  ├─ 关键词: {}", config.getKeywords());

            // 验证状态
            log.info("  │  ├─ 启用: {}", config.isEnabled());

            // 验证大小写敏感
            log.info("  │  └─ 大小写敏感: {}", config.isCaseSensitive());
        });
    }
}
