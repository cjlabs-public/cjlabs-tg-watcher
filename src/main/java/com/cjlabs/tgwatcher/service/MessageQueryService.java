package com.cjlabs.tgwatcher.service;

import com.cjlabs.tgwatcher.watch.domain.db.MessageRecordDB;
import com.cjlabs.tgwatcher.storage.RocksDbStore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 消息查询服务
 * 提供各种查询功能，弥补 RocksDB 无 SQL 查询的不足
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MessageQueryService {

    private final RocksDbStore rocksDbStore;

    /**
     * 查询来自特定群组的消息
     */
    public List<MessageRecordDB> findBySourceGroupId(String sourceGroupId) {
        try {
            String prefix = "msg:hash:";
            List<String> keys = rocksDbStore.getKeysByPrefix(prefix);
            
            return keys.stream()
                .map(key -> {
                    try {
                        return rocksDbStore.get(key, MessageRecordDB.class);
                    } catch (Exception e) {
                        log.warn("解析消息记录失败: {}", key, e);
                        return null;
                    }
                })
                .filter(record -> record != null && sourceGroupId.equals(record.getSourceGroupId()))
                .sorted((a, b) -> Long.compare(b.getCreatedAt(), a.getCreatedAt()))
                .collect(Collectors.toList());
        } catch (Exception e) {
            log.error("查询来源群组消息失败: {}", sourceGroupId, e);
            return Collections.emptyList();
        }
    }

    /**
     * 查询特定用户的消息
     */
    public List<MessageRecordDB> findByUserId(Long userId) {
        try {
            String prefix = "msg:hash:";
            List<String> keys = rocksDbStore.getKeysByPrefix(prefix);
            
            return keys.stream()
                .map(key -> {
                    try {
                        return rocksDbStore.get(key, MessageRecordDB.class);
                    } catch (Exception e) {
                        log.warn("解析消息记录失败: {}", key, e);
                        return null;
                    }
                })
                .filter(record -> record != null && userId.equals(record.getUserId()))
                .sorted((a, b) -> Long.compare(b.getCreatedAt(), a.getCreatedAt()))
                .collect(Collectors.toList());
        } catch (Exception e) {
            log.error("查询用户消息失败: {}", userId, e);
            return Collections.emptyList();
        }
    }

    /**
     * 查询特定时间范围内的消息
     */
    public List<MessageRecordDB> findByTimeRange(long startTime, long endTime) {
        try {
            String prefix = "msg:hash:";
            List<String> keys = rocksDbStore.getKeysByPrefix(prefix);
            
            return keys.stream()
                .map(key -> {
                    try {
                        return rocksDbStore.get(key, MessageRecordDB.class);
                    } catch (Exception e) {
                        log.warn("解析消息记录失败: {}", key, e);
                        return null;
                    }
                })
                .filter(record -> record != null && 
                    record.getCreatedAt() >= startTime && 
                    record.getCreatedAt() <= endTime)
                .sorted((a, b) -> Long.compare(b.getCreatedAt(), a.getCreatedAt()))
                .collect(Collectors.toList());
        } catch (Exception e) {
            log.error("查询时间范围内的消息失败: start={}, end={}", startTime, endTime, e);
            return Collections.emptyList();
        }
    }

    /**
     * 统计来自特定群组的消息数
     */
    public long countBySourceGroupId(String sourceGroupId) {
        return findBySourceGroupId(sourceGroupId).size();
    }

    /**
     * 统计所有消息数
     */
    public long countAll() {
        try {
            return rocksDbStore.countByPrefix("msg:hash:");
        } catch (Exception e) {
            log.error("统计总消息数失败", e);
            return 0;
        }
    }

    /**
     * 按关键词分组统计消息
     */
    public Map<String, Long> groupByKeyword() {
        try {
            String prefix = "msg:hash:";
            List<String> keys = rocksDbStore.getKeysByPrefix(prefix);
            
            return keys.stream()
                .map(key -> {
                    try {
                        return rocksDbStore.get(key, MessageRecordDB.class);
                    } catch (Exception e) {
                        log.warn("解析消息记录失败: {}", key, e);
                        return null;
                    }
                })
                .filter(record -> record != null && record.getMatchedKeyword() != null)
                .collect(Collectors.groupingBy(
                    MessageRecordDB::getMatchedKeyword,
                    Collectors.counting()
                ));
        } catch (Exception e) {
            log.error("按关键词分组统计失败", e);
            return Collections.emptyMap();
        }
    }

    /**
     * 按群组分组统计消息
     */
    public Map<String, Long> groupBySourceGroup() {
        try {
            String prefix = "msg:hash:";
            List<String> keys = rocksDbStore.getKeysByPrefix(prefix);
            
            return keys.stream()
                .map(key -> {
                    try {
                        return rocksDbStore.get(key, MessageRecordDB.class);
                    } catch (Exception e) {
                        log.warn("解析消息记录失败: {}", key, e);
                        return null;
                    }
                })
                .filter(record -> record != null)
                .collect(Collectors.groupingBy(
                    record -> record.getSourceGroupId() + "(" + record.getSourceGroupName() + ")",
                    Collectors.counting()
                ));
        } catch (Exception e) {
            log.error("按群组分组统计失败", e);
            return Collections.emptyMap();
        }
    }

    /**
     * 获取最近的消息
     */
    public List<MessageRecordDB> findLatest(int limit) {
        try {
            String prefix = "msg:hash:";
            List<String> keys = rocksDbStore.getKeysByPrefix(prefix);
            
            return keys.stream()
                .map(key -> {
                    try {
                        return rocksDbStore.get(key, MessageRecordDB.class);
                    } catch (Exception e) {
                        log.warn("解析消息记录失败: {}", key, e);
                        return null;
                    }
                })
                .filter(record -> record != null)
                .sorted((a, b) -> Long.compare(b.getCreatedAt(), a.getCreatedAt()))
                .limit(limit)
                .collect(Collectors.toList());
        } catch (Exception e) {
            log.error("查询最近消息失败", e);
            return Collections.emptyList();
        }
    }
}
