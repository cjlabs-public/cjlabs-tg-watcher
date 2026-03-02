package com.cjlabs.tgwatcher.storage;

import com.cjlabs.tgwatcher.domain.bo.TgWatcherProperties;
import lombok.Builder;
import lombok.Data;

/**
 * RocksDB 存储配置
 */
@Data
@Builder
public class RocksDbStoreConfig {

    /**
     * 是否启用压缩
     */
    private boolean compression;

    /**
     * 块缓存大小（MB）
     */
    private int blockCacheMb;

    /**
     * 写缓冲大小（MB）
     */
    private int writeBufferMb;

    /**
     * WAL 日志保留时间（天）
     */
    private int walRetentionDays;

    /**
     * 从 TgWatcherProperties 创建配置
     */
    public static RocksDbStoreConfig from(TgWatcherProperties.StorageConfig config) {
        return RocksDbStoreConfig.builder()
            .compression(config.isCompression())
            .blockCacheMb(config.getBlockCacheMb())
            .writeBufferMb(config.getWriteBufferMb())
            .walRetentionDays(config.getWalRetentionDays())
            .build();
    }
}
