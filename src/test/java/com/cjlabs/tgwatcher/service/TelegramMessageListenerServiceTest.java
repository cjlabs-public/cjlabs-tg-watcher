package com.cjlabs.tgwatcher.service;

import com.cjlabs.tgwatcher.config.TelegramBotConfig;
import com.cjlabs.tgwatcher.domain.bo.TgWatcherProperties;
import com.cjlabs.tgwatcher.storage.RocksDbStore;
import com.cjlabs.tgwatcher.storage.RocksDbStoreConfig;
import com.cjlabs.tgwatcher.service.TelegramMessageListenerService.*;
import com.cjlabs.tgwatcher.watch.domain.db.MessageRecordDB;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.rocksdb.RocksDBException;

import java.nio.file.Path;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Telegram 消息监听服务测试
 * 验证消息接收、过滤、去重、匹配和转发的完整流程
 */
@Slf4j
@DisplayName("Telegram 消息监听服务测试")
class TelegramMessageListenerServiceTest {

    @TempDir
    Path tempDir;

    private TelegramMessageListenerService listenerService;
    private RocksDbStore rocksDbStore;
    private MessageFilter messageFilter;
    private GroupKeywordMatcher groupKeywordMatcher;
    private TgWatcherProperties tgWatcherProperties;
    private TelegramBotConfig botConfig;

    @BeforeEach
    void setUp() throws RocksDBException {
        // 初始化 RocksDbStore
        RocksDbStoreConfig dbConfig = RocksDbStoreConfig.builder()
                .compression(true)
                .blockCacheMb(32)
                .writeBufferMb(16)
                .walRetentionDays(1)
                .build();
        rocksDbStore = new RocksDbStore(tempDir.toString(), dbConfig);

        // 初始化 TgWatcherProperties
        tgWatcherProperties = new TgWatcherProperties();
        tgWatcherProperties.setFilter(new TgWatcherProperties.FilterConfig());
        tgWatcherProperties.getFilter().setIgnoreUserIds(new HashSet<>(Arrays.asList(1087968824L)));
        tgWatcherProperties.getFilter().setIgnoreGroupIds(new HashSet<>());
        tgWatcherProperties.getFilter().setMinMessageLength(5);
        tgWatcherProperties.getFilter().setMaxMessageLength(5000);
        tgWatcherProperties.getFilter().setFilterForwardedMessages(false);

        // 初始化 MessageFilter
        messageFilter = new MessageFilter(
                tgWatcherProperties.getFilter().getIgnoreUserIds(),
                tgWatcherProperties.getFilter().getIgnoreGroupIds(),
                tgWatcherProperties.getFilter().getMinMessageLength(),
                tgWatcherProperties.getFilter().getMaxMessageLength(),
                tgWatcherProperties.getFilter().isFilterForwardedMessages()
        );

        // 初始化 GroupKeywordMatcher
        groupKeywordMatcher = new GroupKeywordMatcher();
        TgWatcherProperties.GroupConfig groupConfig = new TgWatcherProperties.GroupConfig();
        groupConfig.setName("Test Group");
        groupConfig.setTargetGroups(new HashSet<>(Arrays.asList("target1", "target2")));
        groupConfig.setKeywords(new HashSet<>(Arrays.asList("java", "spring", "test")));
        groupConfig.setEnabled(true);
        groupConfig.setCaseSensitive(false);
        groupKeywordMatcher.addGroupMapping("-100001", groupConfig);

        // 初始化 TelegramBotConfig
        botConfig = new TelegramBotConfig();
        botConfig.setToken("123456789:ABCdefGHIjklmnoPQRstuvWXYZ");
        botConfig.setFullName("Test Bot");
        botConfig.setUserName("@test_bot");

        // 初始化监听服务
        listenerService = new TelegramMessageListenerService(
                tgWatcherProperties,
                botConfig,
                rocksDbStore,
                messageFilter,
                groupKeywordMatcher
        );

        log.info("测试环境初始化完成");
    }

    @AfterEach
    void tearDown() {
        if (rocksDbStore != null) {
            rocksDbStore.close();
        }
        listenerService.resetStatistics();
    }

    // ==================== 基础消息处理测试 ====================

    @Nested
    @DisplayName("基础消息处理测试")
    class BasicMessageProcessingTest {

        @Test
        @DisplayName("验证正常消息处理流程")
        void testProcessNormalMessage() {
            long msgId = 1001L;
            long userId = 123456L;
            String groupId = "-100001";
            String text = "This is a test message about java";

            MessageProcessResult result = listenerService.processMessage(
                    msgId, userId, groupId, text, false, System.currentTimeMillis()
            );

            assertTrue(result.isReceived(), "消息应该被接收");
            assertFalse(result.isFiltered(), "消息不应该被过滤");
            assertTrue(result.isMatched(), "消息应该匹配关键词");
            assertTrue(result.isSaved(), "消息应该被保存");
            assertTrue(result.isProcessed(), "消息应该被处理");
            assertEquals(2, result.getTargetGroups().size(), "应该有 2 个目标群组");
            log.info("✓ 正常消息处理验证通过");
        }

        @Test
        @DisplayName("验证消息接收统计")
        void testMessageReceptionStatistics() {
            long msgId = 2001L;
            long userId = 123456L;
            String groupId = "-100001";
            String text = "Test message";

            listenerService.processMessage(msgId, userId, groupId, text, false, System.currentTimeMillis());

            ListenerStatistics stats = listenerService.getStatistics();
            assertEquals(1, stats.getTotalReceived(), "应该接收 1 条消息");
            log.info("✓ 消息接收统计验证通过");
        }
    }

    // ==================== 消息过滤测试 ====================

    @Nested
    @DisplayName("消息过滤测试")
    class MessageFilteringTest {

        @Test
        @DisplayName("验证被忽略用户的消息被过滤")
        void testFilterIgnoredUser() {
            long msgId = 3001L;
            long userId = 1087968824L;  // 被忽略的用户
            String groupId = "-100001";
            String text = "This is a test message about java";

            MessageProcessResult result = listenerService.processMessage(
                    msgId, userId, groupId, text, false, System.currentTimeMillis()
            );

            assertTrue(result.isFiltered(), "来自被忽略用户的消息应该被过滤");
            assertFalse(result.isMatched(), "被过滤的消息不应该匹配关键词");
            log.info("✓ 被忽略用户过滤验证通过");
        }

        @Test
        @DisplayName("验证过短消息被过滤")
        void testFilterShortMessage() {
            long msgId = 3002L;
            long userId = 123456L;
            String groupId = "-100001";
            String text = "Hi";  // 太短

            MessageProcessResult result = listenerService.processMessage(
                    msgId, userId, groupId, text, false, System.currentTimeMillis()
            );

            assertTrue(result.isFiltered(), "过短的消息应该被过滤");
            log.info("✓ 过短消息过滤验证通过");
        }

        @Test
        @DisplayName("验证过长消息被过滤")
        void testFilterLongMessage() {
            long msgId = 3003L;
            long userId = 123456L;
            String groupId = "-100001";
            String text = "a".repeat(6000);  // 太长

            MessageProcessResult result = listenerService.processMessage(
                    msgId, userId, groupId, text, false, System.currentTimeMillis()
            );

            assertTrue(result.isFiltered(), "过长的消息应该被过滤");
            log.info("✓ 过长消息过滤验证通过");
        }

        @Test
        @DisplayName("验证空消息被过滤")
        void testFilterEmptyMessage() {
            long msgId = 3004L;
            long userId = 123456L;
            String groupId = "-100001";
            String text = "   ";  // 空白字符

            MessageProcessResult result = listenerService.processMessage(
                    msgId, userId, groupId, text, false, System.currentTimeMillis()
            );

            assertTrue(result.isFiltered(), "空消息应该被过滤");
            log.info("✓ 空消息过滤验证通过");
        }

        @Test
        @DisplayName("验证过滤统计")
        void testFilteringStatistics() {
            // 发送被过滤的消息
            listenerService.processMessage(4001L, 1087968824L, "-100001", "java test", false, System.currentTimeMillis());
            // 发送正常消息
            listenerService.processMessage(4002L, 123456L, "-100001", "java test message", false, System.currentTimeMillis());

            ListenerStatistics stats = listenerService.getStatistics();
            assertEquals(2, stats.getTotalReceived(), "应该接收 2 条消息");
            assertEquals(1, stats.getTotalFiltered(), "应该过滤 1 条消息");
            log.info("✓ 过滤统计验证通过");
        }
    }

    // ==================== 消息去重测试 ====================

    @Nested
    @DisplayName("消息去重测试")
    class MessageDeduplicationTest {

        @Test
        @DisplayName("验证相同消息被去重")
        void testDuplicateMessageDedup() {
            long msgId = 5001L;
            long userId = 123456L;
            String groupId = "-100001";
            String text = "java spring test";
            long timestamp = System.currentTimeMillis();

            // 处理第一次
            MessageProcessResult result1 = listenerService.processMessage(
                    msgId, userId, groupId, text, false, timestamp
            );
            assertTrue(result1.isMatched(), "第一次应该匹配");

            // 处理第二次（相同消息）
            MessageProcessResult result2 = listenerService.processMessage(
                    msgId, userId, groupId, text, false, timestamp
            );
            assertTrue(result2.isDeduped(), "第二次应该被去重");
            log.info("✓ 消息去重验证通过");
        }

        @Test
        @DisplayName("验证去重统计")
        void testDeduplicationStatistics() {
            long msgId = 6001L;
            long userId = 123456L;
            String groupId = "-100001";
            String text = "java spring test";

            // 处理 3 次相同消息
            for (int i = 0; i < 3; i++) {
                listenerService.processMessage(msgId, userId, groupId, text, false, System.currentTimeMillis());
            }

            ListenerStatistics stats = listenerService.getStatistics();
            assertEquals(3, stats.getTotalReceived(), "应该接收 3 条消息");
            assertEquals(2, stats.getTotalDeduped(), "应该去重 2 条消息");
            log.info("✓ 去重统计验证通过");
        }
    }

    // ==================== 关键词匹配测试 ====================

    @Nested
    @DisplayName("关键词匹配测试")
    class KeywordMatchingTest {

        @Test
        @DisplayName("验证消息匹配单个关键词")
        void testMatchSingleKeyword() {
            long msgId = 7001L;
            long userId = 123456L;
            String groupId = "-100001";
            String text = "Let me discuss java programming";

            MessageProcessResult result = listenerService.processMessage(
                    msgId, userId, groupId, text, false, System.currentTimeMillis()
            );

            assertTrue(result.isMatched(), "消息应该匹配 'java' 关键词");
            assertEquals(2, result.getTargetGroups().size(), "应该有 2 个目标群组");
            log.info("✓ 单个关键词匹配验证通过");
        }

        @Test
        @DisplayName("验证消息匹配多个关键词")
        void testMatchMultipleKeywords() {
            long msgId = 7002L;
            long userId = 123456L;
            String groupId = "-100001";
            String text = "java and spring framework test";

            MessageProcessResult result = listenerService.processMessage(
                    msgId, userId, groupId, text, false, System.currentTimeMillis()
            );

            assertTrue(result.isMatched(), "消息应该匹配多个关键词");
            assertEquals(2, result.getTargetGroups().size(), "应该有 2 个目标群组");
            log.info("✓ 多个关键词匹配验证通过");
        }

        @Test
        @DisplayName("验证消息不匹配关键词")
        void testNoKeywordMatch() {
            long msgId = 7003L;
            long userId = 123456L;
            String groupId = "-100001";
            String text = "This is a random message";

            MessageProcessResult result = listenerService.processMessage(
                    msgId, userId, groupId, text, false, System.currentTimeMillis()
            );

            assertFalse(result.isMatched(), "消息不应该匹配任何关键词");
            assertTrue(result.getTargetGroups().isEmpty(), "不应该有目标群组");
            log.info("✓ 无关键词匹配验证通过");
        }

        @Test
        @DisplayName("验证大小写不敏感匹配")
        void testCaseInsensitiveMatching() {
            long msgId = 7004L;
            long userId = 123456L;
            String groupId = "-100001";
            String text = "JAVA programming SPRING framework";

            MessageProcessResult result = listenerService.processMessage(
                    msgId, userId, groupId, text, false, System.currentTimeMillis()
            );

            assertTrue(result.isMatched(), "消息应该匹配关键词（不分大小写）");
            log.info("✓ 大小写不敏感匹配验证通过");
        }

        @Test
        @DisplayName("验证匹配统计")
        void testMatchingStatistics() {
            // 匹配的消息
            listenerService.processMessage(8001L, 123456L, "-100001", "java test", false, System.currentTimeMillis());
            // 不匹配的消息
            listenerService.processMessage(8002L, 123456L, "-100001", "random message", false, System.currentTimeMillis());
            // 匹配的消息
            listenerService.processMessage(8003L, 123456L, "-100001", "spring framework", false, System.currentTimeMillis());

            ListenerStatistics stats = listenerService.getStatistics();
            assertEquals(3, stats.getTotalReceived(), "应该接收 3 条消息");
            assertEquals(2, stats.getTotalMatched(), "应该匹配 2 条消息");
            assertTrue(stats.getSuccessRate() > 50 && stats.getSuccessRate() < 75, "成功率应该约为 66.67%");
            log.info("✓ 匹配统计验证通过");
        }
    }

    // ==================== 批量处理测试 ====================

    @Nested
    @DisplayName("批量处理测试")
    class BatchProcessingTest {

        @Test
        @DisplayName("验证批量消息处理")
        void testBatchProcessing() {
            List<TelegramMessage> messages = new ArrayList<>();
            for (int i = 0; i < 10; i++) {
                TelegramMessage msg = new TelegramMessage(
                        (long) i,
                        123456L,
                        "-100001",
                        i % 2 == 0 ? "java test" : "random message",
                        false,
                        System.currentTimeMillis()
                );
                messages.add(msg);
            }

            List<MessageProcessResult> results = listenerService.processMessages(messages);

            assertEquals(10, results.size(), "应该处理 10 条消息");
            long matchedCount = results.stream().filter(MessageProcessResult::isMatched).count();
            assertEquals(5, matchedCount, "应该有 5 条消息匹配");
            log.info("✓ 批量处理验证通过");
        }

        @Test
        @DisplayName("验证大批量处理性能")
        void testLargeBatchProcessing() {
            List<TelegramMessage> messages = new ArrayList<>();
            for (int i = 0; i < 1000; i++) {
                TelegramMessage msg = new TelegramMessage(
                        (long) i,
                        123456L,
                        "-100001",
                        i % 10 == 0 ? "java test message" : "random message number " + i,
                        false,
                        System.currentTimeMillis()
                );
                messages.add(msg);
            }

            long startTime = System.currentTimeMillis();
            List<MessageProcessResult> results = listenerService.processMessages(messages);
            long duration = System.currentTimeMillis() - startTime;

            assertEquals(1000, results.size(), "应该处理 1000 条消息");
            long matchedCount = results.stream().filter(MessageProcessResult::isMatched).count();
            assertEquals(100, matchedCount, "应该有 100 条消息匹配");
            log.info("处理 1000 条消息耗时: {}ms, 吞吐量: {:.2f} msg/ms",
                    duration, 1000.0 / duration);
            log.info("✓ 大批量处理性能验证通过");
        }
    }

    // ==================== 统计信息测试 ====================

    @Nested
    @DisplayName("统计信息测试")
    class StatisticsTest {

        @Test
        @DisplayName("验证统计信息收集")
        void testStatisticsCollection() {
            // 处理不同的消息
            listenerService.processMessage(9001L, 123456L, "-100001", "java test", false, System.currentTimeMillis());
            listenerService.processMessage(9002L, 123456L, "-100001", "java test", false, System.currentTimeMillis());  // 去重
            listenerService.processMessage(9003L, 123456L, "-100001", "random", false, System.currentTimeMillis());

            ListenerStatistics stats = listenerService.getStatistics();
            
            assertEquals(3, stats.getTotalReceived());
            assertEquals(1, stats.getTotalDeduped());
            assertEquals(1, stats.getTotalMatched());
            assertTrue(stats.getSuccessRate() > 0);
            
            log.info("统计信息: {}", stats);
            log.info("✓ 统计信息收集验证通过");
        }

        @Test
        @DisplayName("验证群组消息统计")
        void testGroupStatistics() {
            for (int i = 0; i < 5; i++) {
                listenerService.processMessage(
                        10000L + i,
                        123456L,
                        "-100001",
                        "java message " + i,
                        false,
                        System.currentTimeMillis()
                );
            }

            long groupCount = listenerService.getGroupMessageCount("-100001");
            assertTrue(groupCount > 0, "群组消息统计应该大于 0");
            log.info("✓ 群组消息统计验证通过");
        }

        @Test
        @DisplayName("验证统计信息重置")
        void testStatisticsReset() {
            listenerService.processMessage(11001L, 123456L, "-100001", "java test", false, System.currentTimeMillis());
            
            ListenerStatistics statsBefore = listenerService.getStatistics();
            assertTrue(statsBefore.getTotalReceived() > 0);
            
            listenerService.resetStatistics();
            
            ListenerStatistics statsAfter = listenerService.getStatistics();
            assertEquals(0, statsAfter.getTotalReceived());
            assertEquals(0, statsAfter.getTotalMatched());
            log.info("✓ 统计信息重置验证通过");
        }
    }

    // ==================== 错误处理测试 ====================

    @Nested
    @DisplayName("错误处理测试")
    class ErrorHandlingTest {

        @Test
        @DisplayName("验证 null 消息内容处理")
        void testNullMessageContent() {
            long msgId = 12001L;
            long userId = 123456L;
            String groupId = "-100001";

            MessageProcessResult result = listenerService.processMessage(
                    msgId, userId, groupId, null, false, System.currentTimeMillis()
            );

            assertTrue(result.isFiltered(), "null 消息应该被过滤");
            log.info("✓ null 消息内容处理验证通过");
        }

        @Test
        @DisplayName("验证转发消息处理")
        void testForwardedMessage() {
            long msgId = 12002L;
            long userId = 123456L;
            String groupId = "-100001";
            String text = "This is a forwarded message about java";

            MessageProcessResult result = listenerService.processMessage(
                    msgId, userId, groupId, text, true, System.currentTimeMillis()
            );

            // 根据配置，转发消息不被过滤
            assertFalse(result.isFiltered(), "转发消息不应该被过滤");
            log.info("✓ 转发消息处理验证通过");
        }
    }
}
