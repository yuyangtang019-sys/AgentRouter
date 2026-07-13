package com.volunteer.web.domain.param;

import lombok.Data;

/**
 * 修改知识库条目请求参数
 *
 * @author zhongzheng
 * @since 2026-04-13 10:36:26
 */
@Data
public class SmartKnowledgeEntryUpdateParam {

    /**
     * 主键ID
     */
    private Long id;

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
     * 来源（如：国家标准、技术手册号）
     */
    private String source;

    /**
     * 文件地址（MinIO URL）。上传文件后 Python 会自动解析并将摘要写入 content 字段
     */
    private String fileUrl;
}
