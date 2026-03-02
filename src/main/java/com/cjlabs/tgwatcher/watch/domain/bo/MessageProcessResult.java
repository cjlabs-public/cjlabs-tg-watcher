package com.cjlabs.tgwatcher.watch.domain.bo;

import lombok.Data;

/**
 * 消息处理结果
 */
@Data
public class MessageProcessResult {
    private Long messageId;
    private Long userId;
    private String sourceGroupId;
    private boolean received;
    private boolean filtered;
    private boolean deduped;
    private boolean matched;
    private boolean saved;
    private boolean processed;
    private String saveError;
}