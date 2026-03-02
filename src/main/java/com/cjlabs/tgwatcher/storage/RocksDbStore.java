package com.cjlabs.tgwatcher.storage;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.rocksdb.*;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Collectors;

/**
 * RocksDB 存储核心类
 * 负责 RocksDB 的初始化、读写、删除等操作
 */
@Slf4j
public class RocksDbStore implements AutoCloseable {

    private final RocksDB db;
    private final ObjectMapper objectMapper;
    private final String dbPath;
    private static final long DEFAULT_CACHE_SIZE = 100 * 1024 * 1024;  // 100MB

    public RocksDbStore(String dbPath, RocksDbStoreConfig config) throws RocksDBException {
        this.dbPath = dbPath;
        this.objectMapper = new ObjectMapper();

        // 确保目录存在
        File dbDir = new File(dbPath);
        if (!dbDir.exists()) {
            if (!dbDir.mkdirs()) {
                throw new RuntimeException("Failed to create RocksDB directory: " + dbPath);
            }
        }

        // 初始化 RocksDB
        this.db = initRocksDB(config);
        log.info("RocksDB 数据库已初始化: path={}", dbPath);
    }

    /**
     * 初始化 RocksDB 数据库
     */
    private RocksDB initRocksDB(RocksDbStoreConfig config) throws RocksDBException {
        DBOptions dbOptions = new DBOptions().setCreateIfMissing(true);

        // 配置日志
        dbOptions.setInfoLogLevel(InfoLogLevel.WARN_LEVEL);

        // 配置压缩
        if (config.isCompression()) {
            dbOptions.setCompressionType(CompressionType.LZ4_COMPRESSION);
            dbOptions.setCompactionStyle(CompactionStyle.LEVEL);
        }

        // 配置块缓存
        BlockBasedTableConfig tableConfig = new BlockBasedTableConfig();
        long blockCacheSize = (long) config.getBlockCacheMb() * 1024 * 1024;
        tableConfig.setBlockCache(new LRUCache(blockCacheSize));
        tableConfig.setBlockSize(4096);

        // 配置写缓冲
        long writeBufferSize = (long) config.getWriteBufferMb() * 1024 * 1024;
        dbOptions.setWriteBufferSize(writeBufferSize);
        dbOptions.setMaxWriteBufferNumber(2);
        dbOptions.setMinWriteBufferNumberToMerge(1);

        // 配置 WAL（预写日志）
        dbOptions.setWalDir(dbPath + "/wal");

        ColumnFamilyOptions columnFamilyOptions = new ColumnFamilyOptions();
        columnFamilyOptions.setTableFormatConfig(tableConfig);

        return RocksDB.open(dbOptions, dbPath);
    }

    /**
     * 存储键值对
     */
    public <T> void put(String key, T value) throws Exception {
        byte[] keyBytes = key.getBytes(StandardCharsets.UTF_8);
        String jsonValue = objectMapper.writeValueAsString(value);
        byte[] valueBytes = jsonValue.getBytes(StandardCharsets.UTF_8);
        db.put(keyBytes, valueBytes);
    }

    /**
     * 获取值
     */
    public <T> T get(String key, Class<T> type) throws Exception {
        byte[] keyBytes = key.getBytes(StandardCharsets.UTF_8);
        byte[] valueBytes = db.get(keyBytes);
        
        if (valueBytes == null) {
            return null;
        }
        
        String jsonValue = new String(valueBytes, StandardCharsets.UTF_8);
        return objectMapper.readValue(jsonValue, type);
    }

    /**
     * 检查键是否存在
     */
    public boolean containsKey(String key) throws RocksDBException {
        byte[] keyBytes = key.getBytes(StandardCharsets.UTF_8);
        byte[] valueBytes = db.get(keyBytes);
        return valueBytes != null;
    }

    /**
     * 删除键值对
     */
    public void delete(String key) throws RocksDBException {
        byte[] keyBytes = key.getBytes(StandardCharsets.UTF_8);
        db.delete(keyBytes);
    }

    /**
     * 批量删除（前缀匹配）
     */
    public long deleteExpired(String prefix, long cutoffTimestamp) throws Exception {
        long count = 0;
        byte[] prefixBytes = prefix.getBytes(StandardCharsets.UTF_8);
        
        try (RocksIterator iterator = db.newIterator()) {
            iterator.seek(prefixBytes);
            
            List<byte[]> keysToDelete = new ArrayList<>();
            
            while (iterator.isValid() && isPrefixMatch(iterator.key(), prefixBytes)) {
                String value = new String(iterator.value(), StandardCharsets.UTF_8);
                
                try {
                    Map<String, Object> data = objectMapper.readValue(value, Map.class);
                    Object createdAtObj = data.get("created_at");
                    
                    if (createdAtObj instanceof Number) {
                        long createdAt = ((Number) createdAtObj).longValue();
                        if (createdAt < cutoffTimestamp) {
                            keysToDelete.add(iterator.key());
                        }
                    }
                } catch (Exception e) {
                    log.warn("解析消息记录失败，跳过删除: {}", e.getMessage());
                }
                
                iterator.next();
            }
            
            // 批量删除
            for (byte[] key : keysToDelete) {
                db.delete(key);
                count++;
            }
        }
        
        return count;
    }

    /**
     * 统计前缀匹配的键数量
     */
    public long countByPrefix(String prefix) throws RocksDBException {
        long count = 0;
        byte[] prefixBytes = prefix.getBytes(StandardCharsets.UTF_8);
        
        try (RocksIterator iterator = db.newIterator()) {
            iterator.seek(prefixBytes);
            
            while (iterator.isValid() && isPrefixMatch(iterator.key(), prefixBytes)) {
                count++;
                iterator.next();
            }
        }
        
        return count;
    }

    /**
     * 获取前缀匹配的所有键
     */
    public List<String> getKeysByPrefix(String prefix) throws RocksDBException {
        List<String> keys = new ArrayList<>();
        byte[] prefixBytes = prefix.getBytes(StandardCharsets.UTF_8);
        
        try (RocksIterator iterator = db.newIterator()) {
            iterator.seek(prefixBytes);
            
            while (iterator.isValid() && isPrefixMatch(iterator.key(), prefixBytes)) {
                keys.add(new String(iterator.key(), StandardCharsets.UTF_8));
                iterator.next();
            }
        }
        
        return keys;
    }

    /**
     * 检查键是否匹配前缀
     */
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

    /**
     * 批量操作
     */
    public void batch(BatchOperation operation) throws Exception {
        try (WriteBatch writeBatch = new WriteBatch()) {
            operation.execute(writeBatch);
            db.write(new WriteOptions(), writeBatch);
        }
    }

    /**
     * 获取数据库统计信息
     */
    public Map<String, String> getStats() {
        try {
            String stats = db.getProperty("rocksdb.stats");
            Map<String, String> result = new HashMap<>();
            result.put("stats", stats);
            result.put("dbPath", dbPath);
            return result;
        } catch (RocksDBException e) {
            log.error("获取数据库统计信息失败", e);
            return Collections.emptyMap();
        }
    }

    @Override
    public void close() {
        if (db != null) {
            db.close();
            log.info("RocksDB 数据库已关闭");
        }
    }

    /**
     * 批量操作接口
     */
    @FunctionalInterface
    public interface BatchOperation {
        void execute(WriteBatch batch) throws Exception;
    }
}
