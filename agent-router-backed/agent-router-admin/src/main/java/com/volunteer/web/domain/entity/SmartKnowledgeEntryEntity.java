package com.volunteer.web.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 知识库表
 *
 * @author zhongzheng
 * @since 2026-04-13 10:36:26
 */
@Data
@TableName("smart_knowledge_entry")
public class SmartKnowledgeEntryEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 用户ID
     */
    private String userId;

    /**
     * 知识条目标题
     */
    private String title;

    /**
     * 知识类型（文档、问答、规则、示例）
     *
     * @see com.volunteer.common.core.enums.KnowledgeTypeEnum
     */
    private Integer type;

    /**
     * 分类（设计规范、技术问答、控制规则、示例展示）
     *
     * @see com.volunteer.common.core.enums.KnowledgeCategoryEnum
     */
    private Integer category;

    /**
     * 标签（多个标签用逗号分隔，如：照明,设计,规范）
     */
    private String tags;

    /**
     * 知识内容（手动填写，或由 Python 解析文件后自动填充）
     */
    private String content;

    /**
     * 文件地址（MinIO URL）。上传文件后 Python 会自动解析并将摘要写入 content 字段
     */
    private String fileUrl;

    /**
     * 来源（如：国家标准、技术手册号）
     */
    private String source;

    /**
     * 向量数（可选，记录内容的向量化数量）
     */
    private Integer vectorCount;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;

    /**
     * 逻辑删除 0-未删除 1-已删除
     */
    private Integer deleted;
}
