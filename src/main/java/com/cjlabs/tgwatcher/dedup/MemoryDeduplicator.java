// package com.cjlabs.tgwatcher.dedup;
//
// import com.cjlabs.tgwatcher.model.MessageRecord;
// import lombok.extern.slf4j.Slf4j;
//
// import java.util.concurrent.ConcurrentHashMap;
// import java.util.concurrent.Executors;
// import java.util.concurrent.ScheduledExecutorService;
// import java.util.concurrent.TimeUnit;
// import java.util.concurrent.atomic.AtomicLong;
//
// /**
//  * 基于内存的消息去重实现
//  * 仅用于开发/测试环境，应用重启后数据会丢失
//  */
// @Slf4j
// public class MemoryDeduplicator implements IDeduplicator {
//
//     private final ConcurrentHashMap<String, RecordWithTimestamp> messageCache = new ConcurrentHashMap<>();
//     private final int retentionDays;
//     private final ScheduledExecutorService scheduler;
//     private final AtomicLong duplicateCount = new AtomicLong(0);
//
//     private static class RecordWithTimestamp {
//         MessageRecord record;
//         long timestamp;
//
//         RecordWithTimestamp(MessageRecord record) {
//             this.record = record;
//             this.timestamp = System.currentTimeMillis();
//         }
//     }
//
//     public MemoryDeduplicator(int retentionDays) {
//         this.retentionDays = retentionDays;
//         this.scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
//             Thread t = new Thread(r, "MemoryDeduplicator-Cleanup");
//             t.setDaemon(true);
//             return t;
//         });
//
//         // 定时清理过期数据（每小时执行一次）
//         this.scheduler.scheduleAtFixedRate(
//             this::cleanupExpiredData,
//             1, 1, TimeUnit.HOURS
//         );
//
//         log.info("内存去重器已初始化（仅用于开发/测试），保留天数: {}", retentionDays);
//     }
//
//     @Override
//     public boolean isDuplicate(String messageHash) {
//         boolean isDuplicate = messageCache.containsKey(messageHash);
//         if (isDuplicate) {
//             duplicateCount.incrementAndGet();
//         }
//         return isDuplicate;
//     }
//
//     @Override
//     public void recordMessage(String messageHash, String metadata) {
//         MessageRecord record = MessageRecord.builder()
//             .messageHash(messageHash)
//             .remark(metadata)
//             .status("success")
//             .build();
//         record.initTimestamps();
//         messageCache.put(messageHash, new RecordWithTimestamp(record));
//     }
//
//     /**
//      * 记录完整的消息对象
//      */
//     public void recordMessageFull(MessageRecord record) {
//         if (record.getMessageHash() == null) {
//             log.warn("消息哈希值为空，无法记录");
//             return;
//         }
//         record.initTimestamps();
//         messageCache.put(record.getMessageHash(), new RecordWithTimestamp(record));
//     }
//
//     @Override
//     public void cleanupExpiredData() {
//         long cutoffTime = System.currentTimeMillis() - (long) retentionDays * 24 * 60 * 60 * 1000;
//
//         long removedCount = messageCache.entrySet().stream()
//             .filter(entry -> entry.getValue().timestamp < cutoffTime)
//             .peek(entry -> messageCache.remove(entry.getKey()))
//             .count();
//
//         if (removedCount > 0) {
//             log.debug("清理过期消息: {} 条", removedCount);
//         }
//     }
//
//     @Override
//     public IDeduplicator.DeduplicatorStats getStats() {
//         return new IDeduplicator.DeduplicatorStats(
//             messageCache.size(),
//             duplicateCount.get(),
//             messageCache.size()
//         );
//     }
//
//     /**
//      * 获取消息记录
//      */
//     public MessageRecord getMessageRecord(String messageHash) {
//         RecordWithTimestamp record = messageCache.get(messageHash);
//         return record != null ? record.record : null;
//     }
//
//     /**
//      * 关闭调度线程
//      */
//     public void shutdown() {
//         scheduler.shutdown();
//         try {
//             if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
//                 scheduler.shutdownNow();
//             }
//         } catch (InterruptedException e) {
//             scheduler.shutdownNow();
//             Thread.currentThread().interrupt();
//         }
//         log.info("内存去重器已关闭");
//     }
// }
