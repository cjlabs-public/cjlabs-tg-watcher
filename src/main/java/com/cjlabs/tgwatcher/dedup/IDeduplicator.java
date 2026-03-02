package com.cjlabs.tgwatcher.dedup;

import lombok.Data;
import lombok.AllArgsConstructor;

/**
 * 消息去重器接口
 * 负责检查消息是否已处理过，防止重复推送
 */
public interface IDeduplicator {

    /**
     * 检查消息是否已处理过
     * 
     * @param messageHash 消息哈希值（通常为消息内容的 SHA256）
     * @return true 如果消息已存在（需要去重），false 如果消息是新的
     */
    boolean isDuplicate(String messageHash);

    /**
     * 添加已处理的消息
     * 
     * @param messageHash 消息哈希值
     * @param metadata 消息元数据（可选），如来源群、消息ID等
     */
    void recordMessage(String messageHash, String metadata);

    /**
     * 清理过期数据
     * 根据配置的保留天数清理过期消息记录
     */
    void cleanupExpiredData();

    /**
     * 获取缓存统计信息
     */
    DeduplicatorStats getStats();

    /**
     * 统计信息
     */
    @Data
    @AllArgsConstructor
    class DeduplicatorStats {
        private long totalMessages;
        private long duplicateCount;
        private long cacheSize;
    }
}
