package com.cjlabs.tgwatcher.dedup;

import com.cjlabs.tgwatcher.watch.domain.db.MessageRecordDB;
import com.cjlabs.tgwatcher.storage.RocksDbStore;
import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 基于 RocksDB 的消息去重实现
 * 高性能的键值对存储，适合大规模消息处理
 */
@Slf4j
public class RocksDbDeduplicator implements IDeduplicator {

    private final RocksDbStore rocksDbStore;
    private final int retentionDays;
    private final ScheduledExecutorService scheduler;
    private final AtomicLong duplicateCount = new AtomicLong(0);
    private final String messageHashPrefix;

    public RocksDbDeduplicator(RocksDbStore rocksDbStore, String messageHashPrefix, int retentionDays) {
        this.rocksDbStore = rocksDbStore;
        this.messageHashPrefix = messageHashPrefix;
        this.retentionDays = retentionDays;
        this.scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "RocksDbDeduplicator-Cleanup");
            t.setDaemon(true);
            return t;
        });

        log.info("RocksDB 去重器已初始化，保留天数: {}, 消息哈希前缀: {}", retentionDays, messageHashPrefix);
    }

    /**
     * 启动定时清理任务
     */
    public void startCleanupSchedule(int cleanupIntervalMinutes) {
        scheduler.scheduleAtFixedRate(
            this::cleanupExpiredData,
            cleanupIntervalMinutes,
            cleanupIntervalMinutes,
            TimeUnit.MINUTES
        );
        log.info("消息清理任务已启动，间隔: {} 分钟", cleanupIntervalMinutes);
    }

    @Override
    public boolean isDuplicate(String messageHash) {
        String key = messageHashPrefix + messageHash;
        try {
            MessageRecordDB existing = rocksDbStore.get(key, MessageRecordDB.class);
            if (existing != null) {
                duplicateCount.incrementAndGet();
                log.debug("检测到重复消息: {}", messageHash);
                return true;
            }
            return false;
        } catch (Exception e) {
            log.error("检查消息是否重复时出错: {}", messageHash, e);
            return false;
        }
    }

    @Override
    public void recordMessage(String messageHash, String metadata) {
        try {
            String key = messageHashPrefix + messageHash;
            
            // 从元数据创建或更新消息记录
            MessageRecordDB record = MessageRecordDB.builder()
                .messageHash(messageHash)
                .status("success")
                .remark(metadata)
                .build();
            
            record.initTimestamps();
            
            rocksDbStore.put(key, record);
            log.debug("消息记录已保存: hash={}", messageHash);
        } catch (Exception e) {
            log.error("保存消息记录时出错: hash={}", messageHash, e);
        }
    }

    /**
     * 记录完整的消息对象
     */
    public void recordMessageFull(MessageRecordDB record) {
        try {
            if (record.getMessageHash() == null) {
                log.warn("消息哈希值为空，无法记录");
                return;
            }
            
            String key = messageHashPrefix + record.getMessageHash();
            record.initTimestamps();
            rocksDbStore.put(key, record);
            log.debug("消息记录已保存: hash={}, sourceGroup={}", record.getMessageHash(), record.getSourceGroupId());
        } catch (Exception e) {
            log.error("保存消息记录时出错: hash={}", record.getMessageHash(), e);
        }
    }

    @Override
    public void cleanupExpiredData() {
        try {
            long cutoffTimestamp = System.currentTimeMillis() 
                - (long) retentionDays * 24 * 60 * 60 * 1000;
            
            long removedCount = rocksDbStore.deleteExpired(
                messageHashPrefix,
                cutoffTimestamp
            );
            
            if (removedCount > 0) {
                log.info("清理过期消息: {} 条", removedCount);
            }
        } catch (Exception e) {
            log.error("清理过期数据时出错", e);
        }
    }

    @Override
    public IDeduplicator.DeduplicatorStats getStats() {
        try {
            long totalMessages = rocksDbStore.countByPrefix(messageHashPrefix);
            return new IDeduplicator.DeduplicatorStats(
                totalMessages,
                duplicateCount.get(),
                totalMessages  // RocksDB 中消息数就是缓存大小
            );
        } catch (Exception e) {
            log.error("获取统计信息时出错", e);
            return new IDeduplicator.DeduplicatorStats(0, duplicateCount.get(), 0);
        }
    }

    /**
     * 获取消息记录
     */
    public MessageRecordDB getMessageRecord(String messageHash) {
        try {
            String key = messageHashPrefix + messageHash;
            return rocksDbStore.get(key, MessageRecordDB.class);
        } catch (Exception e) {
            log.error("获取消息记录时出错: {}", messageHash, e);
            return null;
        }
    }

    /**
     * 关闭调度线程
     */
    public void shutdown() {
        scheduler.shutdown();
        try {
            if (!scheduler.awaitTermination(10, TimeUnit.SECONDS)) {
                scheduler.shutdownNow();
            }
        } catch (InterruptedException e) {
            scheduler.shutdownNow();
            Thread.currentThread().interrupt();
        }
        log.info("RocksDB 去重器已关闭");
    }
}
