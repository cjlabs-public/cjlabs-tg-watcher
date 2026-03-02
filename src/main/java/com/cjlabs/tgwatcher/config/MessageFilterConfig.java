package com.cjlabs.tgwatcher.config;

import com.cjlabs.tgwatcher.domain.bo.TgWatcherProperties;
import com.cjlabs.tgwatcher.service.MessageFilter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 消息过滤器配置
 * 负责初始化消息过滤器，用于过滤不需要处理的消息
 */
@Slf4j
@Configuration
public class MessageFilterConfig {

    /**
     * 初始化消息过滤器
     * 根据配置创建消息过滤规则
     */
    @Bean
    public MessageFilter messageFilter(TgWatcherProperties properties) {
        log.info("========== 初始化消息过滤器 ==========");
        
        TgWatcherProperties.FilterConfig filterConfig = properties.getFilter();
        
        // 验证配置
        if (filterConfig.getMinMessageLength() < 0) {
            log.warn("最小消息长度不能为负数，已重置为0");
            filterConfig.setMinMessageLength(0);
        }
        
        if (filterConfig.getMaxMessageLength() < filterConfig.getMinMessageLength()) {
            log.warn("最大消息长度不能小于最小消息长度，已重置为10000");
            filterConfig.setMaxMessageLength(10000);
        }
        
        MessageFilter filter = new MessageFilter(
            filterConfig.getIgnoreUserIds(),
            filterConfig.getIgnoreGroupIds(),
            filterConfig.getMinMessageLength(),
            filterConfig.getMaxMessageLength(),
            filterConfig.isFilterForwardedMessages()
        );
        
        log.info("消息过滤器配置:");
        log.info("  - 忽略用户: {} 个", filterConfig.getIgnoreUserIds().size());
        log.info("  - 忽略群组: {} 个", filterConfig.getIgnoreGroupIds().size());
        log.info("  - 消息长度范围: [{} - {}] 字符", 
            filterConfig.getMinMessageLength(),
            filterConfig.getMaxMessageLength());
        log.info("  - 过滤转发消息: {}", filterConfig.isFilterForwardedMessages());
        
        log.info("========== 消息过滤器初始化完成 ==========");
        
        return filter;
    }
}
