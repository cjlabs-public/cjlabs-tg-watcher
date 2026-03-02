package com.cjlabs.tgwatcher.config;

import com.cjlabs.tgwatcher.domain.bo.TgWatcherProperties;
import com.cjlabs.tgwatcher.service.GroupKeywordMatcher;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * 群组和关键词配置
 * 负责初始化群组关键词匹配器
 */
@Slf4j
@Configuration
public class GroupAndKeywordConfig {

    /**
     * 初始化群组和关键词匹配器
     * 从配置文件加载所有群组映射关系
     */
    @Bean
    public GroupKeywordMatcher groupKeywordMatcher(TgWatcherProperties properties) {
        log.info("========== 初始化群组和关键词匹配器 ==========");
        
        GroupKeywordMatcher matcher = new GroupKeywordMatcher();
        
        // 只加载已启用的群组配置
        List<TgWatcherProperties.GroupConfig> enabledGroups = properties.getEnabledGroups();
        
        if (enabledGroups.isEmpty()) {
            log.warn("没有启用的群组配置，匹配器将不会转发任何消息");
            return matcher;
        }
        
        // 加载所有已启用的群组配置
        enabledGroups.forEach(groupConfig -> {
            log.info("加载群组配置: groupId={}, name={}, 关键词数={}",
                groupConfig.getId(), 
                groupConfig.getName(), 
                groupConfig.getKeywords().size());
            
            if (groupConfig.getKeywords().isEmpty()) {
                log.warn("群组 {}({}) 没有配置关键词，将跳过", groupConfig.getId(), groupConfig.getName());
                return;
            }
            
            matcher.addGroupMapping(groupConfig.getId(), groupConfig);
        });
        
        log.info("群组和关键词匹配器初始化完成，共配置 {} 个源群组", matcher.getAllSourceGroups().size());
        log.info("========== 匹配器初始化完成 ==========");
        
        return matcher;
    }
}
