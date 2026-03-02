package com.cjlabs.tgwatcher.storage;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.rocksdb.RocksDB;
import org.rocksdb.RocksIterator;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.stream.Collectors;

/**
 * RocksDB 数据查看工具
 * 用于读取和显示 RocksDB 中的所有 key 和 value
 */
@Slf4j
@DisplayName("RocksDB 数据查看")
class RocksDbDataViewerTest {

    private static final String DB_PATH = System.getProperty("user.home") + "/rocksdb/cjlabs-tg-watcher-dev";
    private static final ObjectMapper mapper = new ObjectMapper();

    @Test
    @DisplayName("读取并显示所有 RocksDB 数据")
    void viewAllData() throws Exception {
        // 检查数据库是否存在
        if (!Files.exists(Paths.get(DB_PATH))) {
            log.error("数据库不存在: {}", DB_PATH);
            return;
        }

        try {
            RocksDB db = RocksDB.openReadOnly(DB_PATH);
            log.info("✓ 数据库打开成功");

            // 读取所有数据
            List<Map<String, Object>> allData = new ArrayList<>();
            try (RocksIterator iterator = db.newIterator()) {
                int count = 0;
                for (iterator.seekToFirst(); iterator.isValid(); iterator.next()) {
                    count++;
                    String key = new String(iterator.key(), StandardCharsets.UTF_8);
                    String value = new String(iterator.value(), StandardCharsets.UTF_8);

                    Map<String, Object> record = new LinkedHashMap<>();
                    record.put("序号", count);
                    record.put("Key", key);

                    // 尝试解析 JSON 值
                    try {
                        Object jsonValue = mapper.readValue(value, Object.class);
                        record.put("Value", jsonValue);
                    } catch (Exception e) {
                        record.put("Value", value);
                    }

                    allData.add(record);
                }

                // 输出数据
                log.info("\n========== RocksDB 数据总览 ==========");
                log.info("总记录数: {}", count);
                log.info("\n========== 详细数据 ==========");

                for (Map<String, Object> record : allData) {
                    log.info("\n记录 #{}:", record.get("序号"));
                    log.info("  Key: {}", record.get("Key"));
                    log.info("  Value: {}", mapper.writerWithDefaultPrettyPrinter().writeValueAsString(record.get("Value")));
                }

                log.info("\n========== 数据统计 ==========");
                logStatistics(allData);
            }

            db.close();
        } catch (Exception e) {
            log.error("读取数据库失败: {}", e.getMessage(), e);
            throw e;
        }
    }

    @Test
    @DisplayName("按前缀读取数据")
    void viewDataByPrefix() throws Exception {
        if (!Files.exists(Paths.get(DB_PATH))) {
            log.error("数据库不存在: {}", DB_PATH);
            return;
        }

        String[] prefixes = {"msg:hash:", "dedup:", "message:", "cache:"};

        try {
            RocksDB db = RocksDB.openReadOnly(DB_PATH);
            log.info("✓ 数据库打开成功");

            for (String prefix : prefixes) {
                log.info("\n========== 前缀: {} ==========", prefix);
                viewByPrefix(db, prefix);
            }

            db.close();
        } catch (Exception e) {
            log.error("读取数据库失败: {}", e.getMessage(), e);
            throw e;
        }
    }

    @Test
    @DisplayName("读取特定前缀的数据并导出")
    void viewAndExportPrefixData() throws Exception {
        if (!Files.exists(Paths.get(DB_PATH))) {
            log.error("数据库不存在: {}", DB_PATH);
            return;
        }

        try {
            RocksDB db = RocksDB.openReadOnly(DB_PATH);
            log.info("✓ 数据库打开成功");

            String prefix = "msg:hash:";
            Map<String, Map<String, Object>> prefixData = new LinkedHashMap<>();

            log.info("\n========== 读取前缀: {} ==========", prefix);
            try (RocksIterator iterator = db.newIterator()) {
                byte[] prefixBytes = prefix.getBytes(StandardCharsets.UTF_8);
                iterator.seek(prefixBytes);

                int count = 0;
                while (iterator.isValid() && isPrefixMatch(iterator.key(), prefixBytes)) {
                    count++;
                    String key = new String(iterator.key(), StandardCharsets.UTF_8);
                    String value = new String(iterator.value(), StandardCharsets.UTF_8);

                    try {
                        Map<String, Object> jsonValue = mapper.readValue(value, Map.class);
                        prefixData.put(key, jsonValue);
                    } catch (Exception e) {
                        Map<String, Object> record = new HashMap<>();
                        record.put("raw_value", value);
                        prefixData.put(key, record);
                    }

                    iterator.next();
                }

                log.info("找到 {} 条记录", count);

                // 输出为 JSON 格式
                log.info("\n========== 数据导出（JSON格式）==========");
                log.info(mapper.writerWithDefaultPrettyPrinter().writeValueAsString(prefixData));
            }

            db.close();
        } catch (Exception e) {
            log.error("读取数据库失败: {}", e.getMessage(), e);
            throw e;
        }
    }

    @Test
    @DisplayName("分析数据库大小和统计信息")
    void analyzeDatabase() throws Exception {
        if (!Files.exists(Paths.get(DB_PATH))) {
            log.error("数据库不存在: {}", DB_PATH);
            return;
        }

        try {
            RocksDB db = RocksDB.openReadOnly(DB_PATH);
            log.info("✓ 数据库打开成功");

            Map<String, Long> keyStats = new HashMap<>();
            long totalSize = 0;
            int totalRecords = 0;
            long maxValueSize = 0;
            long minValueSize = Long.MAX_VALUE;

            try (RocksIterator iterator = db.newIterator()) {
                for (iterator.seekToFirst(); iterator.isValid(); iterator.next()) {
                    totalRecords++;
                    String key = new String(iterator.key(), StandardCharsets.UTF_8);
                    byte[] value = iterator.value();

                    // 统计前缀
                    String prefix = extractPrefix(key);
                    keyStats.put(prefix, keyStats.getOrDefault(prefix, 0L) + 1);

                    // 统计大小
                    long size = key.getBytes(StandardCharsets.UTF_8).length + value.length;
                    totalSize += size;
                    maxValueSize = Math.max(maxValueSize, value.length);
                    minValueSize = Math.min(minValueSize, value.length);
                }
            }

            // 输出分析结果
            log.info("\n========== 数据库分析报告 ==========");
            log.info("总记录数: {}", totalRecords);
            log.info("总大小: {}", formatSize(totalSize));
            log.info("最大值大小: {} bytes", maxValueSize);
            log.info("最小值大小: {} bytes", minValueSize);
            log.info("平均记录大小: {} bytes", totalSize / Math.max(1, totalRecords));

            log.info("\n========== 前缀统计 ==========");
            keyStats.entrySet().stream()
                    .sorted((a, b) -> b.getValue().compareTo(a.getValue()))
                    .forEach(entry -> {
                        log.info("前缀 '{}': {} 条记录", entry.getKey(), entry.getValue());
                    });

            log.info("\n========== 文件系统信息 ==========");
            long dbDirSize = getDirectorySize(Paths.get(DB_PATH));
            log.info("数据库目录大小: {}", formatSize(dbDirSize));

            db.close();
        } catch (Exception e) {
            log.error("分析数据库失败: {}", e.getMessage(), e);
            throw e;
        }
    }

    @Test
    @DisplayName("搜索特定的 key")
    void searchByKey() throws Exception {
        if (!Files.exists(Paths.get(DB_PATH))) {
            log.error("数据库不存在: {}", DB_PATH);
            return;
        }

        String searchKey = "msg:hash:";  // 修改这个值来搜索不同的 key

        try {
            RocksDB db = RocksDB.openReadOnly(DB_PATH);
            log.info("✓ 数据库打开成功");

            log.info("\n========== 搜索键: {} ==========", searchKey);
            byte[] value = db.get(searchKey.getBytes(StandardCharsets.UTF_8));

            if (value != null) {
                String stringValue = new String(value, StandardCharsets.UTF_8);
                log.info("找到键: {}", searchKey);
                log.info("值: {}", stringValue);

                try {
                    Object jsonValue = mapper.readValue(stringValue, Object.class);
                    log.info("解析后的 JSON:\n{}", mapper.writerWithDefaultPrettyPrinter().writeValueAsString(jsonValue));
                } catch (Exception e) {
                    log.info("无法解析为 JSON");
                }
            } else {
                log.info("未找到键: {}", searchKey);
            }

            db.close();
        } catch (Exception e) {
            log.error("搜索失败: {}", e.getMessage(), e);
            throw e;
        }
    }

    @Test
    @DisplayName("导出所有数据为 JSON 文件格式")
    void exportAllDataAsJson() throws Exception {
        if (!Files.exists(Paths.get(DB_PATH))) {
            log.error("数据库不存在: {}", DB_PATH);
            return;
        }

        try {
            RocksDB db = RocksDB.openReadOnly(DB_PATH);
            log.info("✓ 数据库打开成功");

            Map<String, Object> allData = new LinkedHashMap<>();
            List<Map<String, Object>> records = new ArrayList<>();

            try (RocksIterator iterator = db.newIterator()) {
                int count = 0;
                for (iterator.seekToFirst(); iterator.isValid(); iterator.next()) {
                    count++;
                    String key = new String(iterator.key(), StandardCharsets.UTF_8);
                    String value = new String(iterator.value(), StandardCharsets.UTF_8);

                    Map<String, Object> record = new LinkedHashMap<>();
                    record.put("key", key);

                    try {
                        record.put("value", mapper.readValue(value, Object.class));
                    } catch (Exception e) {
                        record.put("value", value);
                    }

                    records.add(record);

                    if (count % 1000 == 0) {
                        log.info("已处理 {} 条记录...", count);
                    }
                }
            }

            allData.put("total_count", records.size());
            allData.put("records", records);

            String jsonOutput = mapper.writerWithDefaultPrettyPrinter().writeValueAsString(allData);
            log.info("\n========== 导出的 JSON 数据 ==========");
            log.info(jsonOutput);

            db.close();
        } catch (Exception e) {
            log.error("导出失败: {}", e.getMessage(), e);
            throw e;
        }
    }

    // ==================== 辅助方法 ====================

    private void viewByPrefix(RocksDB db, String prefix) throws Exception {
        byte[] prefixBytes = prefix.getBytes(StandardCharsets.UTF_8);
        int count = 0;

        try (RocksIterator iterator = db.newIterator()) {
            iterator.seek(prefixBytes);

            while (iterator.isValid() && isPrefixMatch(iterator.key(), prefixBytes)) {
                count++;
                String key = new String(iterator.key(), StandardCharsets.UTF_8);
                String value = new String(iterator.value(), StandardCharsets.UTF_8);

                log.info("\n记录 #{}:", count);
                log.info("  Key: {}", key);

                try {
                    Object jsonValue = mapper.readValue(value, Object.class);
                    log.info("  Value: {}", mapper.writerWithDefaultPrettyPrinter().writeValueAsString(jsonValue));
                } catch (Exception e) {
                    log.info("  Value: {}", value);
                }

                iterator.next();
            }
        }

        if (count == 0) {
            log.info("未找到以 '{}' 开头的数据", prefix);
        } else {
            log.info("\n总计: {} 条记录", count);
        }
    }

    private boolean isPrefixMatch(byte[] key, byte[] prefix) {
        if (key.length < prefix.length) {
            return false;
        }
        for (int i = 0; i < prefix.length; i++) {
            if (key[i] != prefix[i]) {
                return false;
            }
        }
        return true;
    }

    private String extractPrefix(String key) {
        int colonIndex = key.indexOf(':');
        if (colonIndex > 0) {
            int secondColonIndex = key.indexOf(':', colonIndex + 1);
            if (secondColonIndex > 0) {
                return key.substring(0, secondColonIndex + 1);
            }
        }
        return key;
    }

    private String formatSize(long bytes) {
        if (bytes <= 0) return "0 B";
        final String[] units = new String[]{"B", "KB", "MB", "GB"};
        int digitGroups = (int) (Math.log10(bytes) / Math.log10(1024));
        return String.format("%.2f %s", bytes / Math.pow(1024, digitGroups), units[digitGroups]);
    }

    private long getDirectorySize(Path path) throws Exception {
        return Files.walk(path)
                .mapToLong(p -> {
                    try {
                        return Files.size(p);
                    } catch (Exception e) {
                        return 0;
                    }
                })
                .sum();
    }

    private void logStatistics(List<Map<String, Object>> data) {
        if (data.isEmpty()) {
            log.info("无数据");
            return;
        }

        log.info("记录总数: {}", data.size());

        // 按 key 前缀分组统计
        Map<String, Long> prefixCount = new HashMap<>();
        for (Map<String, Object> record : data) {
            String key = (String) record.get("Key");
            String prefix = extractPrefix(key);
            prefixCount.put(prefix, prefixCount.getOrDefault(prefix, 0L) + 1);
        }

        log.info("前缀统计:");
        prefixCount.entrySet().stream()
                .sorted((a, b) -> b.getValue().compareTo(a.getValue()))
                .forEach(entry -> {
                    log.info("  '{}': {} 条", entry.getKey(), entry.getValue());
                });
    }
}
