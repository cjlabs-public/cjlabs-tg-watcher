package com.cjlabs.tgwatcher.config;

import com.cjlabs.tgwatcher.dedup.RocksDbDeduplicator;
import com.cjlabs.tgwatcher.storage.RocksDbStore;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 应用关闭钩子
 * 确保 RocksDB 和其他资源在应用关闭时正确清理
 */
@Slf4j
@Configuration
public class ShutdownHook {

    /**
     * 注册关闭钩子
     */
    @Bean
    @ConditionalOnBean(RocksDbStore.class)
    public ShutdownHookHandler shutdownHookHandler(RocksDbStore rocksDbStore) {
        return new ShutdownHookHandler(rocksDbStore);
    }

    public static class ShutdownHookHandler {
        private final RocksDbStore rocksDbStore;

        public ShutdownHookHandler(RocksDbStore rocksDbStore) {
            this.rocksDbStore = rocksDbStore;
            
            // 注册 JVM 关闭钩子
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                log.info("应用关闭，清理 RocksDB 资源...");
                try {
                    if (rocksDbStore != null) {
                        rocksDbStore.close();
                    }
                } catch (Exception e) {
                    log.error("关闭 RocksDB 时出错", e);
                }
            }, "RocksDB-Shutdown-Hook"));
            
            log.info("应用关闭钩子已注册");
        }
    }
}
