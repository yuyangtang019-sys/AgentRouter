package com.volunteer.demo.controller;

import com.volunteer.common.core.domain.R;
import com.volunteer.common.core.utils.minio.FileUtil;
import com.volunteer.common.core.utils.minio.MinioUtils;
import io.minio.ObjectWriteResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

/**
 * Minio Demo 文件上传
 */
@RestController
@RequestMapping("/demo/api/minio")
@Tag(name = "Minio Demo 文件上传")
public class MinioDemoController {

    @Resource
    private MinioUtils minioUtils;

    /**
     * 小文件上传
     * 传输文件小于50M,通过这方法上传。
     */
    @PostMapping("/upload")
    public R<Object> upload(@RequestParam("file") MultipartFile multipartFile, @RequestParam("id")Long id) throws IOException {

        String objectName = FileUtil.extractFilename(multipartFile.getOriginalFilename());
        //上传文件
        ObjectWriteResponse objectWriteResponse = minioUtils.uploadFile("", objectName, multipartFile.getInputStream());

        return R.ok(objectName);
    }

    /**
     * 小文件下载
     * 传输文件小于50M,通过这方法下载。
     */
    @GetMapping("/download")
    public R<Object> download(@RequestParam("fileUrl")String fileUrl) throws IOException {
        String url = minioUtils.getUrl(fileUrl, 180, TimeUnit.SECONDS);
        // 返回文件下载路径
        return R.ok(url);
    }

}
