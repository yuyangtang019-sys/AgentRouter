package com.volunteer.web.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.volunteer.common.core.domain.R;
import com.volunteer.common.core.utils.StringUtils;
import com.volunteer.common.core.utils.minio.FileUtil;
import com.volunteer.common.core.utils.minio.MinioUtils;
import com.volunteer.common.satoken.utils.LoginHelper;
import com.volunteer.web.domain.entity.SmartKnowledgeEntryEntity;
import com.volunteer.web.domain.param.SmartKnowledgeEntryAddParam;
import com.volunteer.web.domain.param.SmartKnowledgeEntryUpdateParam;
import com.volunteer.web.service.SmartKnowledgeEntryService;
import com.volunteer.web.util.PageParams;
import io.swagger.annotations.Api;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 知识库相关接口
 *
 * @author zhongzheng
 * @since 2026-04-13 10:36:26
 */
@Slf4j
@RestController
@RequestMapping("/api/smartKnowledgeEntry")
@Api(tags = "知识库相关接口")
public class SmartKnowledgeEntryController {

    private static final String PYTHON_PARSE_URL = "http://localhost:8022/api/knowledge-base/parse/";

    @Autowired
    private SmartKnowledgeEntryService smartKnowledgeEntryService;

    @Autowired
    private RestTemplate restTemplate;

    @Resource
    private MinioUtils minioUtils;

    /**
     * 分页查询
     */
    @PostMapping("/findPage")
    public R<Page<SmartKnowledgeEntryEntity>> findPage(@RequestBody PageParams<SmartKnowledgeEntryEntity> params) {
        return R.ok(smartKnowledgeEntryService.findPage(params));
    }

    /**
     * 列表查询
     */
    @PostMapping("/findList")
    public R<List<SmartKnowledgeEntryEntity>> findList(@RequestBody SmartKnowledgeEntryEntity params) {
        return R.ok(smartKnowledgeEntryService.findList(params));
    }

    /**
     * 查询
     */
    @GetMapping("/{id}")
    public R<SmartKnowledgeEntryEntity> findById(@PathVariable("id") Long id) {
        return R.ok(smartKnowledgeEntryService.findById(id));
    }

    /**
     * 文件上传到 Minio，返回 objectName
     */
    @PostMapping("/uploadFile")
    public R<String> uploadFile(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return R.fail("请选择要上传的文件");
        }
        String objectName = FileUtil.extractFilename(file.getOriginalFilename());
        try (InputStream inputStream = file.getInputStream()) {
            minioUtils.uploadFile("", objectName, inputStream, file.getSize(), file.getContentType());
            return R.ok("文件上传成功", objectName);
        } catch (Exception e) {
            log.error("知识库文件上传失败，fileName={}: {}", file.getOriginalFilename(), e.getMessage(), e);
            return R.fail("文件上传失败，请检查 MinIO 服务和存储桶配置");
        }
    }

    /**
     * 新增：保存成功后，若携带 fileUrl 则异步触发 Python 解析
     */
    @PostMapping("/add")
    public R<Boolean> add(@RequestBody SmartKnowledgeEntryAddParam param) {
        SmartKnowledgeEntryEntity entity = new SmartKnowledgeEntryEntity();
        BeanUtils.copyProperties(param,entity);
        entity.setUserId(LoginHelper.getUserIdStr());
        boolean result = smartKnowledgeEntryService.add(entity);
        if (StringUtils.isNotEmpty(entity.getFileUrl())) {
            triggerPythonParse(entity.getId());
        }
        return R.ok(result);
    }

    /**
     * 批量新增
     */
    @PostMapping("/insertBatch")
    public R<Boolean> insertBatch(@RequestBody List<SmartKnowledgeEntryEntity> list) {
        smartKnowledgeEntryService.insertBatch(list);
        return R.ok(true);
    }

    /**
     * 修改：若更新了 fileUrl 且 content 为空，重新触发解析
     */
    @PostMapping("/update")
    public R<Boolean> update(@RequestBody SmartKnowledgeEntryUpdateParam param) {
        SmartKnowledgeEntryEntity entity = new SmartKnowledgeEntryEntity();
        BeanUtils.copyProperties(param,entity);
        boolean result = smartKnowledgeEntryService.update(entity);
        if (StringUtils.isNotEmpty(entity.getFileUrl())) {
            triggerPythonParse(entity.getId());
        }
        return R.ok(result);
    }

    /**
     * 批量修改
     */
    @PutMapping("/updateBatch")
    public R<Boolean> updateBatch(@RequestBody List<SmartKnowledgeEntryEntity> list) {
        smartKnowledgeEntryService.updateBatch(list);
        return R.ok(true);
    }

    /**
     * 删除（单条，逻辑删除）
     */
    @DeleteMapping("/{id}")
    public R<Boolean> deleteById(@PathVariable("id") Long id) {
        return R.ok(smartKnowledgeEntryService.deleteById(id));
    }

    /**
     * 批量删除（逻辑删除）
     */
    @DeleteMapping("/batch")
    public R<Boolean> deleteBatch(@RequestBody List<Long> ids) {
        return R.ok(smartKnowledgeEntryService.deleteBatch(ids));
    }

    /**
     * 异步调用 Python 解析接口，不阻塞当前请求
     */
    private void triggerPythonParse(Long entryId) {
        java.util.concurrent.CompletableFuture.runAsync(() -> {
            try {
                restTemplate.postForEntity(PYTHON_PARSE_URL + entryId, null, String.class);
                log.info("知识库条目 {} 已触发 Python 解析", entryId);
            } catch (Exception e) {
                log.warn("触发 Python 解析失败，entryId={}: {}", entryId, e.getMessage());
            }
        });
    }

    @GetMapping("/download/{id}")
    public void download(@PathVariable("id") Long id, HttpServletResponse response) throws Exception {
        SmartKnowledgeEntryEntity entity = smartKnowledgeEntryService.findById(id);
        if (entity == null || StringUtils.isEmpty(entity.getFileUrl())) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "文件不存在");
            return;
        }
        String objectName = entity.getFileUrl();
        String originalFileName = objectName.substring(objectName.lastIndexOf('/') + 1);
        try (InputStream in = minioUtils.getObject(null, objectName)) {
            response.setContentType("application/octet-stream");
            response.setHeader("Content-Disposition",
                "attachment; filename*=UTF-8''" + URLEncoder.encode(originalFileName, "UTF-8"));
            byte[] buf = new byte[8192];
            int len;
            while ((len = in.read(buf)) != -1) {
                response.getOutputStream().write(buf, 0, len);
            }
        } catch (Exception e) {
            log.error("文件下载失败 id={}: {}", id, e.getMessage());
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "文件下载失败");
        }
    }
}
