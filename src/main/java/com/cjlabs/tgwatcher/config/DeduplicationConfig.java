package com.cjlabs.tgwatcher.config;

import com.cjlabs.tgwatcher.dedup.IDeduplicator;
import com.cjlabs.tgwatcher.dedup.RocksDbDeduplicator;
import com.cjlabs.tgwatcher.domain.bo.TgWatcherProperties;
import com.cjlabs.tgwatcher.storage.RocksDbStore;
import com.cjlabs.tgwatcher.storage.RocksDbStoreConfig;
import lombok.extern.slf4j.Slf4j;
import org.rocksdb.RocksDBException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.File;

/**
 * 去重配置
 * 负责初始化 RocksDB 存储和消息去重器
 */
@Slf4j
@Configuration
public class DeduplicationConfig {

    /**
     * 初始化 RocksDB 存储
     * RocksDB 是一个高性能的嵌入式键值数据库，用于存储消息记录
     */
    @Bean
    public RocksDbStore rocksDbStore(TgWatcherProperties properties) throws RocksDBException {
        log.info("========== 初始化 RocksDB 存储 ==========");
        
        TgWatcherProperties.StorageConfig storageConfig = properties.getStorage();
        RocksDbStoreConfig config = RocksDbStoreConfig.from(storageConfig);
        
        // 检查数据库路径
        File dbDir = new File(storageConfig.getDbPath()).getParentFile();
        if (dbDir != null && !dbDir.exists()) {
            log.info("创建 RocksDB 数据库目录: {}", dbDir.getAbsolutePath());
        }
        
        log.info("RocksDB 配置:");
        log.info("  - 数据库路径: {}", storageConfig.getDbPath());
        log.info("  - 启用压缩: {}", config.isCompression());
        log.info("  - 块缓存大小: {} MB", config.getBlockCacheMb());
        log.info("  - 写缓冲大小: {} MB", config.getWriteBufferMb());
        log.info("  - WAL保留天数: {} 天", config.getWalRetentionDays());
        
        RocksDbStore store = new RocksDbStore(storageConfig.getDbPath(), config);
        
        log.info("RocksDB 存储初始化成功");
        log.info("========== RocksDB 存储初始化完成 ==========");
        
        return store;
    }

    /**
     * 初始化去重器（使用 RocksDB）
     * 去重器用于检测和防止重复消息的处理
     */
    @Bean
    public IDeduplicator deduplicator(RocksDbStore rocksDbStore, TgWatcherProperties properties) {
        log.info("========== 初始化消息去重器 ==========");
        
        TgWatcherProperties.DeduplicationConfig dedupConfig = properties.getDeduplication();
        
        if (!dedupConfig.isEnabled()) {
            log.warn("消息去重功能已禁用！这可能导致重复消息被多次处理");
        }
        
        log.info("去重器配置:");
        log.info("  - 启用状态: {}", dedupConfig.isEnabled());
        log.info("  - 哈希前缀: {}", dedupConfig.getHashPrefix());
        log.info("  - 保留天数: {} 天", dedupConfig.getRetentionDays());
        log.info("  - 清理间隔: {} 分钟", dedupConfig.getCleanupIntervalMinutes());
        
        RocksDbDeduplicator deduplicator = new RocksDbDeduplicator(
            rocksDbStore,
            dedupConfig.getHashPrefix(),
            dedupConfig.getRetentionDays()
        );
        
        // 启动定时清理任务
        if (dedupConfig.isEnabled()) {
            deduplicator.startCleanupSchedule(dedupConfig.getCleanupIntervalMinutes());
            log.info("定时清理任务已启动，每 {} 分钟执行一次", dedupConfig.getCleanupIntervalMinutes());
        }
        
        log.info("========== 消息去重器初始化完成 ==========");
        
        return deduplicator;
    }
}
