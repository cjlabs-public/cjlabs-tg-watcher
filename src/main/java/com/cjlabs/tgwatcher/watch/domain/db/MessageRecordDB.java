package com.cjlabs.tgwatcher.watch.domain.db;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.Set;

/**
 * 消息记录模型（RocksDB 存储）
 * 使用 JSON 序列化存储到 RocksDB
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MessageRecordDB implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 消息哈希值（SHA256），用于去重和主键
     */
    @JsonProperty("message_hash")
    private String messageHash;

    /**
     * 消息在 Telegram 的唯一ID
     */
    @JsonProperty("telegram_message_id")
    private Long telegramMessageId;

    /**
     * 来源群组ID
     */
    @JsonProperty("source_group_id")
    private String sourceGroupId;

    /**
     * 来源群组名称
     */
    @JsonProperty("source_group_name")
    private String sourceGroupName;

    /**
     * 发送者用户ID
     */
    @JsonProperty("user_id")
    private Long userId;

    /**
     * 发送者用户名
     */
    @JsonProperty("username")
    private String username;

    /**
     * 消息内容（可选，用于调试）
     */
    @JsonProperty("message_content")
    private String messageContent;

    /**
     * 推送的目标群组集合
     */
    @JsonProperty("target_groups")
    private Set<String> targetGroups;

    /**
     * 匹配的关键词
     */
    @JsonProperty("matched_keyword")
    private String matchedKeyword;

    /**
     * 是否为转发消息
     */
    @JsonProperty("is_forwarded")
    private Boolean isForwarded = false;

    /**
     * 消息状态：pending, processing, success, failed
     */
    @JsonProperty("status")
    private String status = "pending";

    /**
     * 处理失败原因
     */
    @JsonProperty("error_message")
    private String errorMessage;

    /**
     * 消息创建时间（时间戳，毫秒）
     */
    @JsonProperty("created_at")
    private Long createdAt;

    /**
     * 消息更新时间（时间戳，毫秒）
     */
    @JsonProperty("updated_at")
    private Long updatedAt;

    /**
     * 备注
     */
    @JsonProperty("remark")
    private String remark;

    /**
     * 初始化创建时间和更新时间
     */
    public void initTimestamps() {
        long now = System.currentTimeMillis();
        if (this.createdAt == null) {
            this.createdAt = now;
        }
        this.updatedAt = now;
    }

    /**
     * 更新时间戳
     */
    public void updateTimestamp() {
        this.updatedAt = System.currentTimeMillis();
    }
}
