package com.cjlabs.tgwatcher.service;

import com.cjlabs.tgwatcher.domain.bo.TgWatcherProperties;
import lombok.extern.slf4j.Slf4j;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * 群组和关键词匹配器
 * 负责根据配置匹配消息中的关键词，确定目标推送群组
 */
@Slf4j
public class GroupKeywordMatcher {

    private final Map<String, GroupMapping> groupMappings = new ConcurrentHashMap<>();

    /**
     * 群组映射信息
     */
    private static class GroupMapping {
        String sourceGroupId;
        String groupName;
        Set<String> targetGroups;
        Set<KeywordPattern> keywordPatterns;

        GroupMapping(String sourceGroupId, String groupName) {
            this.sourceGroupId = sourceGroupId;
            this.groupName = groupName;
            this.targetGroups = new HashSet<>();
            this.keywordPatterns = new HashSet<>();
        }
    }

    /**
     * 关键词模式（支持普通字符串和正则表达式）
     */
    private static class KeywordPattern {
        String keyword;
        Pattern regex;
        boolean isCaseSensitive;

        KeywordPattern(String keyword, boolean caseSensitive) {
            this.keyword = keyword;
            this.isCaseSensitive = caseSensitive;
            
            // 尝试作为正则表达式编译
            try {
                int flags = caseSensitive ? 0 : Pattern.CASE_INSENSITIVE;
                this.regex = Pattern.compile(keyword, flags);
                log.trace("关键词 '{}' 编译为正则表达式，区分大小写: {}", keyword, caseSensitive);
            } catch (PatternSyntaxException e) {
                // 如果不是有效的正则表达式，则作为普通字符串处理
                this.regex = null;
                log.trace("关键词 '{}' 作为普通字符串处理，区分大小写: {}", keyword, caseSensitive);
            }
        }

        boolean matches(String text) {
            if (text == null || text.isEmpty()) {
                return false;
            }
            
            if (regex != null) {
                // 使用正则表达式匹配
                return regex.matcher(text).find();
            } else {
                // 使用普通字符串匹配
                String textToMatch = isCaseSensitive ? text : text.toLowerCase();
                String patternToMatch = isCaseSensitive ? keyword : keyword.toLowerCase();
                return textToMatch.contains(patternToMatch);
            }
        }
    }

    /**
     * 添加群组映射配置
     */
    public void addGroupMapping(String sourceGroupId, TgWatcherProperties.GroupConfig groupConfig) {
        GroupMapping mapping = new GroupMapping(sourceGroupId, groupConfig.getName());
        mapping.targetGroups.addAll(groupConfig.getTargetGroups());

        // 添加关键词模式（支持大小写敏感配置）
        boolean caseSensitive = groupConfig.isCaseSensitive();
        groupConfig.getKeywords().forEach(keyword -> {
            KeywordPattern pattern = new KeywordPattern(keyword, caseSensitive);
            mapping.keywordPatterns.add(pattern);
        });

        groupMappings.put(sourceGroupId, mapping);
        log.debug("添加群组映射: {}({}) -> {} 个目标群, {} 个关键词, 区分大小写: {}",
            sourceGroupId, groupConfig.getName(),
            groupConfig.getTargetGroups().size(),
            groupConfig.getKeywords().size(),
            caseSensitive);
    }

    /**
     * 根据消息内容匹配目标群组
     * 
     * @param sourceGroupId 来源群组ID
     * @param messageContent 消息内容
     * @return 匹配到的目标群组ID集合，如果没有匹配则返回空集合
     */
    public Set<String> findTargetGroups(String sourceGroupId, String messageContent) {
        Set<String> result = new HashSet<>();

        GroupMapping mapping = groupMappings.get(sourceGroupId);
        if (mapping == null) {
            log.debug("未找到群组 {} 的映射配置", sourceGroupId);
            return result;
        }

        // 检查消息是否匹配任何关键词
        for (KeywordPattern pattern : mapping.keywordPatterns) {
            if (pattern.matches(messageContent)) {
                result.addAll(mapping.targetGroups);
                log.debug("消息匹配关键词: {}, 源群组: {}, 推送到 {} 个目标群",
                    pattern.keyword, sourceGroupId, mapping.targetGroups.size());
                break;  // 匹配到一个关键词就推送到所有目标群
            }
        }

        return result;
    }

    /**
     * 获取源群组的所有目标群组
     */
    public Set<String> getTargetGroups(String sourceGroupId) {
        GroupMapping mapping = groupMappings.get(sourceGroupId);
        return mapping != null ? new HashSet<>(mapping.targetGroups) : new HashSet<>();
    }

    /**
     * 检查源群组是否已配置
     */
    public boolean hasGroupMapping(String sourceGroupId) {
        return groupMappings.containsKey(sourceGroupId);
    }

    /**
     * 获取所有已配置的源群组ID
     */
    public Set<String> getAllSourceGroups() {
        return new HashSet<>(groupMappings.keySet());
    }
}
