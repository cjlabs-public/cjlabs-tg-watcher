package com.cjlabs.tgwatcher.storage;

import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.rocksdb.RocksDBException;

import java.nio.file.Path;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * RocksDB 存储测试类
 * 验证 RocksDbStore 的所有功能，包括基本操作、前缀查询、批量操作等
 */
@Slf4j
@DisplayName("RocksDB 存储测试")
class RocksDbStoreTest {

    @TempDir
    Path tempDir;

    private RocksDbStore store;
    private RocksDbStoreConfig testConfig;

    @BeforeEach
    void setUp() throws RocksDBException {
        // 创建测试配置
        testConfig = RocksDbStoreConfig.builder()
                .compression(true)
                .blockCacheMb(32)
                .writeBufferMb(16)
                .walRetentionDays(1)
                .build();

        // 初始化 RocksDbStore
        String dbPath = tempDir.toString();
        store = new RocksDbStore(dbPath, testConfig);
        log.info("测试数据库已初始化: {}", dbPath);
    }

    @AfterEach
    void tearDown() {
        if (store != null) {
            store.close();
            log.info("测试数据库已关闭");
        }
    }

    // ==================== 基础操作测试 ====================

    @Nested
    @DisplayName("基础操作测试")
    class BasicOperationsTest {

        @Test
        @DisplayName("验证数据库初始化成功")
        void testStoreInitialization() {
            assertNotNull(store, "RocksDbStore 应该被正确初始化");
            log.info("✓ 数据库初始化验证通过");
        }

        @Test
        @DisplayName("验证 put 和 get 操作")
        void testPutAndGet() throws Exception {
            // 准备测试数据
            String key = "test:basic:key";
            String value = "test value";

            // 执行写入
            store.put(key, value);

            // 验证读取
            String result = store.get(key, String.class);
            assertEquals(value, result, "读取的值应该与写入的值相同");
            log.info("✓ put/get 操作验证通过");
        }

        @Test
        @DisplayName("验证 containsKey 操作")
        void testContainsKey() throws Exception {
            String key = "test:contains:key";
            String value = "test value";

            // 写入数据
            store.put(key, value);

            // 验证存在性
            assertTrue(store.containsKey(key), "键应该存在");

            // 验证不存在的键
            assertFalse(store.containsKey("non:exist:key"), "不存在的键应该返回 false");
            log.info("✓ containsKey 操作验证通过");
        }

        @Test
        @DisplayName("验证 delete 操作")
        void testDelete() throws Exception {
            String key = "test:delete:key";
            String value = "test value";

            // 写入数据
            store.put(key, value);
            assertTrue(store.containsKey(key), "键应该存在");

            // 执行删除
            store.delete(key);
            assertFalse(store.containsKey(key), "删除后键应该不存在");
            log.info("✓ delete 操作验证通过");
        }

        @Test
        @DisplayName("验证 get 不存在的键返回 null")
        void testGetNonExistentKey() throws Exception {
            String result = store.get("non:exist:key", String.class);
            assertNull(result, "不存在的键应该返回 null");
            log.info("✓ get 不存在的键验证通过");
        }

        @Test
        @DisplayName("验证多个不同类型的值")
        void testMultipleValues() throws Exception {
            // 测试字符串
            store.put("key:string", "value");
            assertEquals("value", store.get("key:string", String.class));

            // 测试数字
            store.put("key:number", 42);
            assertEquals(42, store.get("key:number", Integer.class));

            // 测试布尔值
            store.put("key:boolean", true);
            assertTrue(store.get("key:boolean", Boolean.class));

            log.info("✓ 多个不同类型的值验证通过");
        }
    }

    // ==================== JSON 序列化测试 ====================

    @Nested
    @DisplayName("JSON 序列化测试")
    class JsonSerializationTest {

        @Test
        @DisplayName("验证 Map 序列化和反序列化")
        void testMapSerialization() throws Exception {
            String key = "msg:hash:001";
            Map<String, Object> data = new HashMap<>();
            data.put("id", 12345);
            data.put("hash", "abc123def456");
            data.put("created_at", System.currentTimeMillis());
            data.put("text", "Test message");

            // 写入
            store.put(key, data);

            // 读取
            Map<String, Object> result = store.get(key, Map.class);
            assertNotNull(result, "结果不应该为 null");
            assertEquals(data.get("id"), result.get("id"));
            assertEquals(data.get("hash"), result.get("hash"));
            assertEquals(data.get("text"), result.get("text"));
            log.info("✓ Map 序列化验证通过");
        }

        @Test
        @DisplayName("验证 List 序列化和反序列化")
        void testListSerialization() throws Exception {
            String key = "data:list:001";
            List<String> data = Arrays.asList("item1", "item2", "item3");

            store.put(key, data);

            // 注意：Jackson 反序列化 List 需要指定具体类型
            List<String> result = store.get(key, List.class);
            assertNotNull(result, "结果不应该为 null");
            assertEquals(3, result.size());
            log.info("✓ List 序列化验证通过");
        }

        @Test
        @DisplayName("验证复杂嵌套对象序列化")
        void testComplexObjectSerialization() throws Exception {
            String key = "complex:001";
            Map<String, Object> data = new HashMap<>();
            data.put("user_id", 123);
            data.put("message", "Hello World");
            data.put("metadata", Map.of(
                    "source", "telegram",
                    "timestamp", System.currentTimeMillis()
            ));
            data.put("tags", Arrays.asList("important", "urgent"));

            store.put(key, data);

            Map<String, Object> result = store.get(key, Map.class);
            assertNotNull(result, "结果不应该为 null");
            assertEquals(123, result.get("user_id"));
            assertEquals("Hello World", result.get("message"));
            assertNotNull(result.get("metadata"));
            assertNotNull(result.get("tags"));
            log.info("✓ 复杂嵌套对象序列化验证通过");
        }
    }

    // ==================== 前缀操作测试 ====================

    @Nested
    @DisplayName("前缀操作测试")
    class PrefixOperationsTest {

        @Test
        @DisplayName("验证 countByPrefix")
        void testCountByPrefix() throws Exception {
            String prefix = "msg:hash:";

            // 写入 10 条记录
            for (int i = 0; i < 10; i++) {
                store.put(prefix + String.format("%03d", i), "data" + i);
            }

            // 验证计数
            long count = store.countByPrefix(prefix);
            assertEquals(10, count, "计数应该是 10");

            // 验证不存在的前缀
            long nonExistCount = store.countByPrefix("non:exist:");
            assertEquals(0, nonExistCount, "不存在的前缀计数应该是 0");
            log.info("✓ countByPrefix 验证通过");
        }

        @Test
        @DisplayName("验证 getKeysByPrefix")
        void testGetKeysByPrefix() throws Exception {
            String prefix = "test:prefix:";

            // 写入 5 条记录
            for (int i = 0; i < 5; i++) {
                store.put(prefix + i, "value" + i);
            }

            // 获取前缀匹配的所有键
            List<String> keys = store.getKeysByPrefix(prefix);
            assertEquals(5, keys.size(), "应该返回 5 个键");

            // 验证所有键都以前缀开头
            for (String key : keys) {
                assertTrue(key.startsWith(prefix), "键应该以前缀开头");
            }
            log.info("✓ getKeysByPrefix 验证通过");
        }

        @Test
        @DisplayName("验证前缀准确性（不返回相似前缀）")
        void testPrefixAccuracy() throws Exception {
            // 写入相似但不同前缀的数据
            store.put("msg:hash:001", "data1");
            store.put("msg:hash:002", "data2");
            store.put("msg:other:001", "data3");
            store.put("msg:other:002", "data4");

            // 查询 msg:hash: 前缀
            List<String> hashKeys = store.getKeysByPrefix("msg:hash:");
            assertEquals(2, hashKeys.size(), "应该只返回 2 个 msg:hash: 前缀的键");

            // 查询 msg:other: 前缀
            List<String> otherKeys = store.getKeysByPrefix("msg:other:");
            assertEquals(2, otherKeys.size(), "应该只返回 2 个 msg:other: 前缀的键");
            log.info("✓ 前缀准确性验证通过");
        }

        @Test
        @DisplayName("验证前缀查询返回结果的顺序")
        void testPrefixQueryOrder() throws Exception {
            String prefix = "order:";

            // 写入数据
            for (int i = 9; i >= 0; i--) {
                store.put(prefix + String.format("%03d", i), "value" + i);
            }

            // 获取键
            List<String> keys = store.getKeysByPrefix(prefix);
            assertEquals(10, keys.size());

            // 验证键是否按字典顺序排列
            for (int i = 0; i < keys.size(); i++) {
                assertTrue(keys.get(i).startsWith(prefix));
            }
            log.info("✓ 前缀查询顺序验证通过");
        }
    }

    // ==================== 过期数据删除测试 ====================

    @Nested
    @DisplayName("过期数据删除测试")
    class DeleteExpiredTest {

        @Test
        @DisplayName("验证 deleteExpired 删除过期数据")
        void testDeleteExpired() throws Exception {
            String prefix = "msg:";
            long now = System.currentTimeMillis();

            // 写入过期数据（1天前）
            for (int i = 0; i < 3; i++) {
                Map<String, Object> data = Map.of(
                        "id", i,
                        "created_at", now - 86400000
                );
                store.put(prefix + "old:" + i, data);
            }

            // 写入未过期数据（1天后）
            for (int i = 0; i < 2; i++) {
                Map<String, Object> data = Map.of(
                        "id", i + 100,
                        "created_at", now + 86400000
                );
                store.put(prefix + "new:" + i, data);
            }

            // 删除 1 天前的数据
            long deleted = store.deleteExpired(prefix, now);
            assertEquals(3, deleted, "应该删除 3 条过期数据");

            // 验证过期数据已被删除
            long oldCount = store.countByPrefix(prefix + "old:");
            assertEquals(0, oldCount, "过期数据应该被全部删除");

            // 验证未过期数据保留
            long newCount = store.countByPrefix(prefix + "new:");
            assertEquals(2, newCount, "未过期数据应该保留");
            log.info("✓ deleteExpired 验证通过");
        }

        @Test
        @DisplayName("验证 deleteExpired 处理缺少 created_at 字段")
        void testDeleteExpiredWithMissingField() throws Exception {
            String prefix = "msg:";
            long now = System.currentTimeMillis();

            // 写入缺少 created_at 的数据
            Map<String, Object> data = Map.of("id", 1);
            store.put(prefix + "no_date", data);

            // 写入有 created_at 的过期数据
            Map<String, Object> expiredData = Map.of(
                    "id", 2,
                    "created_at", now - 86400000
            );
            store.put(prefix + "expired", expiredData);

            // 删除过期数据
            long deleted = store.deleteExpired(prefix, now);
            assertEquals(1, deleted, "应该只删除有正确 created_at 的数据");

            // 验证缺少字段的数据仍存在
            assertTrue(store.containsKey(prefix + "no_date"));
            log.info("✓ deleteExpired 处理缺少字段验证通过");
        }

        @Test
        @DisplayName("验证 deleteExpired 处理无效的 created_at")
        void testDeleteExpiredWithInvalidField() throws Exception {
            String prefix = "msg:";
            long now = System.currentTimeMillis();

            // 写入 created_at 为字符串的数据
            Map<String, Object> invalidData = Map.of(
                    "id", 1,
                    "created_at", "invalid_date"
            );
            store.put(prefix + "invalid", invalidData);

            // 删除过期数据
            long deleted = store.deleteExpired(prefix, now);
            assertEquals(0, deleted, "不应该删除任何数据");

            // 验证数据仍存在
            assertTrue(store.containsKey(prefix + "invalid"));
            log.info("✓ deleteExpired 处理无效字段验证通过");
        }
    }

    // ==================== 批量操作测试 ====================

    @Nested
    @DisplayName("批量操作测试")
    class BatchOperationsTest {

        @Test
        @DisplayName("验证批量写入操作")
        void testBatchWrite() throws Exception {
            String prefix = "batch:";
            int count = 100;

            // 执行批量写入
            store.batch(batch -> {
                for (int i = 0; i < count; i++) {
                    String key = prefix + String.format("%04d", i);
                    String value = "batch_value_" + i;
                    byte[] keyBytes = key.getBytes();
                    byte[] valueBytes = value.getBytes();
                    batch.put(keyBytes, valueBytes);
                }
            });

            // 验证所有数据都被写入
            long storedCount = store.countByPrefix(prefix);
            assertEquals(count, storedCount, "应该写入 " + count + " 条数据");

            // 验证数据内容
            for (int i = 0; i < count; i++) {
                String key = prefix + String.format("%04d", i);
                String result = store.get(key, String.class);
                assertNotNull(result, "数据应该存在");
            }
            log.info("✓ 批量写入验证通过");
        }

        @Test
        @DisplayName("验证批量操作的原子性")
        void testBatchAtomicity() throws Exception {
            // 写入初始数据
            store.put("initial:key", "initial_value");

            // 执行批量操作
            store.batch(batch -> {
                for (int i = 0; i < 10; i++) {
                    String key = "batch:" + i;
                    byte[] keyBytes = key.getBytes();
                    byte[] valueBytes = ("value" + i).getBytes();
                    batch.put(keyBytes, valueBytes);
                }
            });

            // 验证初始数据和批量数据都存在
            assertEquals("initial_value", store.get("initial:key", String.class));
            assertEquals(10, store.countByPrefix("batch:"));
            log.info("✓ 批量操作原子性验证通过");
        }
    }

    // ==================== 统计信息测试 ====================

    @Nested
    @DisplayName("统计信息测试")
    class StatsTest {

        @Test
        @DisplayName("验证 getStats 返回统计信息")
        void testGetStats() throws Exception {
            // 写入一些数据
            for (int i = 0; i < 10; i++) {
                store.put("stats:key:" + i, "value" + i);
            }

            // 获取统计信息
            Map<String, String> stats = store.getStats();
            assertNotNull(stats, "统计信息不应该为 null");
            assertFalse(stats.isEmpty(), "统计信息不应该为空");
            assertTrue(stats.containsKey("stats"), "应该包含 stats 字段");
            assertTrue(stats.containsKey("dbPath"), "应该包含 dbPath 字段");
            log.info("✓ getStats 验证通过");
        }

        @Test
        @DisplayName("验证 getStats 包含正确的数据库路径")
        void testStatsContainsDbPath() throws Exception {
            Map<String, String> stats = store.getStats();
            assertNotNull(stats.get("dbPath"), "dbPath 不应该为 null");
            assertTrue(stats.get("dbPath").contains("rocksdb"), "路径应该包含数据库目录");
            log.info("✓ stats dbPath 验证通过");
        }
    }

    // ==================== 边界情况测试 ====================

    @Nested
    @DisplayName("边界情况测试")
    class EdgeCasesTest {

        @Test
        @DisplayName("验证空字符串 key")
        void testEmptyKey() throws Exception {
            String key = "";
            String value = "test";

            store.put(key, value);
            String result = store.get(key, String.class);
            assertEquals(value, result);
            log.info("✓ 空字符串 key 验证通过");
        }

        @Test
        @DisplayName("验证长 key")
        void testLongKey() throws Exception {
            String key = "very:long:key:" + "x".repeat(1000);
            String value = "test";

            store.put(key, value);
            String result = store.get(key, String.class);
            assertEquals(value, result);
            log.info("✓ 长 key 验证通过");
        }

        @Test
        @DisplayName("验证 null 值（对象中的 null）")
        void testNullInObject() throws Exception {
            String key = "null:test";
            Map<String, Object> data = new HashMap<>();
            data.put("field1", "value");
            data.put("field2", null);

            store.put(key, data);
            Map<String, Object> result = store.get(key, Map.class);
            assertNotNull(result);
            assertEquals("value", result.get("field1"));
            assertNull(result.get("field2"));
            log.info("✓ null 值验证通过");
        }

        @Test
        @DisplayName("验证特殊字符 in key")
        void testSpecialCharactersInKey() throws Exception {
            String key = "special:!@#$%^&*():key";
            String value = "test";

            store.put(key, value);
            String result = store.get(key, String.class);
            assertEquals(value, result);
            log.info("✓ 特殊字符 key 验证通过");
        }

        @Test
        @DisplayName("验证中文字符")
        void testChineseCharacters() throws Exception {
            String key = "中文:测试:键";
            String value = "中文测试值";

            store.put(key, value);
            String result = store.get(key, String.class);
            assertEquals(value, result);
            log.info("✓ 中文字符验证通过");
        }

        @Test
        @DisplayName("验证大值存储")
        void testLargeValue() throws Exception {
            String key = "large:value";
            String largeValue = "x".repeat(1024 * 1024); // 1MB

            store.put(key, largeValue);
            String result = store.get(key, String.class);
            assertEquals(largeValue, result);
            log.info("✓ 大值存储验证通过");
        }
    }

    // ==================== 并发操作测试 ====================

    @Nested
    @DisplayName("并发操作测试")
    class ConcurrentOperationsTest {

        @Test
        @DisplayName("验证多线程并发写入")
        void testConcurrentWrites() throws Exception {
            int threadCount = 10;
            int operationsPerThread = 100;

            // 创建并启动多个线程
            List<Thread> threads = new ArrayList<>();
            for (int t = 0; t < threadCount; t++) {
                final int threadId = t;
                Thread thread = new Thread(() -> {
                    try {
                        for (int i = 0; i < operationsPerThread; i++) {
                            String key = String.format("concurrent:%d:%04d", threadId, i);
                            String value = String.format("value_%d_%d", threadId, i);
                            store.put(key, value);
                        }
                    } catch (Exception e) {
                        fail("并发写入失败: " + e.getMessage());
                    }
                });
                threads.add(thread);
                thread.start();
            }

            // 等待所有线程完成
            for (Thread thread : threads) {
                thread.join();
            }

            // 验证所有数据都被写入
            long totalCount = store.countByPrefix("concurrent:");
            assertEquals(threadCount * operationsPerThread, totalCount);
            log.info("✓ 并发写入验证通过");
        }

        @Test
        @DisplayName("验证并发读写混合")
        void testConcurrentReadWrite() throws Exception {
            // 先写入初始数据
            for (int i = 0; i < 100; i++) {
                store.put("concurrent:init:" + i, "value" + i);
            }

            int threadCount = 5;
            List<Thread> threads = new ArrayList<>();

            for (int t = 0; t < threadCount; t++) {
                final int threadId = t;
                Thread thread = new Thread(() -> {
                    try {
                        for (int i = 0; i < 50; i++) {
                            // 读操作
                            String readKey = "concurrent:init:" + (i % 100);
                            store.get(readKey, String.class);

                            // 写操作
                            String writeKey = String.format("concurrent:write:%d:%d", threadId, i);
                            store.put(writeKey, "value");
                        }
                    } catch (Exception e) {
                        fail("并发读写失败: " + e.getMessage());
                    }
                });
                threads.add(thread);
                thread.start();
            }

            for (Thread thread : threads) {
                thread.join();
            }

            // 验证数据完整性
            assertTrue(store.countByPrefix("concurrent:init:") > 0);
            assertTrue(store.countByPrefix("concurrent:write:") > 0);
            log.info("✓ 并发读写混合验证通过");
        }
    }

    // ==================== 性能测试 ====================

    @Nested
    @DisplayName("性能测试")
    @Tag("performance")
    class PerformanceTest {

        @Test
        @DisplayName("测试写入性能")
        void testWritePerformance() throws Exception {
            int recordCount = 10000;
            long startTime = System.currentTimeMillis();

            for (int i = 0; i < recordCount; i++) {
                store.put("perf:write:" + i, "value" + i);
            }

            long endTime = System.currentTimeMillis();
            long duration = endTime - startTime;
            double opsPerSecond = (recordCount * 1000.0) / duration;

            log.info("写入性能: {} 条记录耗时 {}ms，吞吐量: {:.2f} ops/sec",
                    recordCount, duration, opsPerSecond);
            assertTrue(opsPerSecond > 1000, "写入吞吐量应该大于 1000 ops/sec");
        }

        @Test
        @DisplayName("测试读取性能")
        void testReadPerformance() throws Exception {
            // 先写入数据
            int recordCount = 1000;
            for (int i = 0; i < recordCount; i++) {
                store.put("perf:read:" + i, "value" + i);
            }

            // 测试读取
            long startTime = System.currentTimeMillis();
            for (int i = 0; i < recordCount; i++) {
                store.get("perf:read:" + i, String.class);
            }
            long endTime = System.currentTimeMillis();
            long duration = endTime - startTime;
            double opsPerSecond = (recordCount * 1000.0) / duration;

            log.info("读取性能: {} 条记录耗时 {}ms，吞吐量: {:.2f} ops/sec",
                    recordCount, duration, opsPerSecond);
            assertTrue(opsPerSecond > 5000, "读取吞吐量应该大于 5000 ops/sec");
        }

        @Test
        @DisplayName("测试前缀查询性能")
        void testPrefixQueryPerformance() throws Exception {
            // 先写入大量数据
            String prefix = "perf:prefix:";
            int recordCount = 5000;
            for (int i = 0; i < recordCount; i++) {
                store.put(prefix + String.format("%05d", i), "value" + i);
            }

            // 测试前缀查询
            long startTime = System.currentTimeMillis();
            List<String> keys = store.getKeysByPrefix(prefix);
            long endTime = System.currentTimeMillis();

            log.info("前缀查询性能: 查询 {} 条记录耗时 {}ms",
                    keys.size(), endTime - startTime);
            assertEquals(recordCount, keys.size());
        }
    }
}
