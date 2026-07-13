package com.volunteer.common.core.utils.minio;


import com.google.common.collect.Multimap;
import com.volunteer.common.core.config.MinioConfig;
import com.volunteer.common.core.exception.ServiceException;
import com.volunteer.common.core.utils.DateUtils;
import com.volunteer.common.core.utils.StringUtils;
import io.minio.*;
import io.minio.credentials.Credentials;
import io.minio.errors.*;
import io.minio.http.Method;
import io.minio.messages.DeleteObject;
import io.minio.messages.Item;
import io.minio.messages.Part;
import jakarta.annotation.Resource;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import okhttp3.HttpUrl;
import okhttp3.Request;
import org.apache.commons.io.IOUtils;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.text.SimpleDateFormat;
import java.time.ZonedDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * @Author: Zyt81
 * @Date: 2024/05/14 10:17:21
 * @Version: 1.0
 * @Remark: minio控制器
 */
@Component
@Slf4j
public class MinioUtils extends MinioClient {
    // 10MB
    private static final int CHUNK_SIZE = 10 * 1024 * 1024;
    // 3000个文件
    private static final int MAX_SPLIT_SIZE = 3000;

    private static final String PUBLIC_BASE_URL = "http://do:9001/";


    public MinioUtils(@Qualifier("minioClient") MinioClient minioClient) {
        super(minioClient);
    }

    @Resource
    private MinioClient minioClient;

    @Resource
    private MinioConfig minioConfig;

    @Resource
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;

    public String getBucketName() {
        return minioConfig.getBucketName();
    }


    /**
     * 是否存在Bucket
     *
     * @param name 名字
     * @return boolean
     * @Description description: 判断bucket是否存在，不存在则创建
     * @Author Zyt81
     * @Date 2024/05/14 10:17:21
     */
    public boolean existBucket(String name) {
        boolean exists;
        try {
            exists = minioClient.bucketExists(BucketExistsArgs.builder().bucket(name).build());
            log.info("存在该数据库:{},结果是:{}", name, exists);
        } catch (Exception e) {
            log.error(e.getMessage(), e.getClass());
            exists = false;
        }
        return exists;
    }

    /**
     * 依据bucketName创建bucket
     *
     * @param bucketName 存储bucket名称
     * @return {@link Boolean }
     * @Description 创建存储bucket
     * @Author Zyt81
     * @Date 2024/05/14 10:17:21
     */
    public Boolean makeBucket(String bucketName) {
        try {
            minioClient.makeBucket(MakeBucketArgs.builder()
                    .bucket(bucketName)
                    .build());
        } catch (Exception e) {
            log.error(e.getMessage(), e.getClass());
            return false;
        }
        return true;
    }

    /**
     * 确保存储桶存在。本地 MinIO 首次启动时通常是空实例，上传前需要自动创建默认 bucket。
     */
    @SneakyThrows(Exception.class)
    public void ensureBucketExists(String bucketName) {
        if (StringUtils.isEmpty(bucketName)) {
            bucketName = minioConfig.getBucketName();
        }
        boolean exists = minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucketName).build());
        if (!exists) {
            minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucketName).build());
            log.info("MinIO bucket 不存在，已自动创建: {}", bucketName);
        }
    }

    /**
     * 删除bucketName
     *
     * @param bucketName 存储bucket名称
     * @return {@link Boolean }
     * @Description 删除存储bucket
     * @Author Zyt81
     * @Date 2024/05/14 10:17:21
     */
    public Boolean removeBucket(String bucketName) {
        try {
            minioClient.removeBucket(RemoveBucketArgs.builder()
                    .bucket(bucketName)
                    .build());
        } catch (Exception e) {
            log.error(e.getMessage(), e.getClass());
            return false;
        }
        return true;
    }

    /**
     * 获取上传文件临时签名，作用是：前端获取到签名信息后可以直接将文件上传到minio
     *
     * @param fileName 文件名称
     * @param time     时间
     * @return {@link Map }
     * @Description 获取上传临时签名
     * @Author Zyt81
     * @Date 2024/05/14 10:17:21
     */

    public Map<String, String> getPolicy(String fileName, ZonedDateTime time) {
        PostPolicy postPolicy = new PostPolicy(minioConfig.getBucketName(), time);
        postPolicy.addEqualsCondition("key", fileName);
        try {
            Map<String, String> map = minioClient.getPresignedPostFormData(postPolicy);
            HashMap<String, String> map1 = new HashMap<>();
            map.forEach((k, v) -> {
                map1.put(k.replaceAll("-", ""), v);
            });
            map1.put("host", minioConfig.getUrl() + "/" + minioConfig.getBucketName());
            return map1;
        } catch (ErrorResponseException | InsufficientDataException | InternalException | InvalidKeyException |
                 InvalidResponseException | IOException | NoSuchAlgorithmException | ServerException |
                 XmlParserException e) {
            log.error(e.getMessage(), e.getClass());
        }
        return null;
    }

    /**
     * 获取上传文件的url
     *
     * @param objectName 对象名称
     * @param method     方法
     * @param time       时间
     * @param timeUnit   时间单位
     * @return {@link String }
     * @Description 获取上传文件的url
     * @Author Zyt81
     * @Date 2024/05/14 10:17:21
     */
    public String getPolicyUrl(String objectName, Method method, int time, TimeUnit timeUnit, Map<String, String> reqParams) {
        try {
            GetPresignedObjectUrlArgs.Builder expiry = GetPresignedObjectUrlArgs.builder()
                    .method(method)
                    .bucket(minioConfig.getBucketName())
                    .object(objectName)
                    .expiry(time, timeUnit);
            if (reqParams != null) {
                expiry.extraQueryParams(reqParams);
            }
            return minioClient.getPresignedObjectUrl(expiry.build());

        } catch (ErrorResponseException | InsufficientDataException | InternalException | InvalidKeyException |
                 InvalidResponseException | IOException | NoSuchAlgorithmException | XmlParserException |
                 ServerException e) {
            log.error(e.getMessage(), e.getClass());
        }
        return null;
    }


    /**
     * 上传文件到Bucket中
     *
     * @param file     文件
     * @param fileName 文件名称
     * @Description 上传文件
     * @Author Zyt81
     * @Date 2024/05/14 10:17:21
     */
    public void upload(MultipartFile file, String fileName) {
        // 使用putObject上传一个文件到存储桶中。
        try {
            InputStream inputStream = file.getInputStream();
            ObjectWriteResponse objectWriteResponse = minioClient.putObject(PutObjectArgs.builder()
                    .bucket(minioConfig.getBucketName())
                    .object(fileName)
                    .stream(inputStream, file.getSize(), -1)
                    .contentType(file.getContentType())
                    .build());
        } catch (ErrorResponseException | InsufficientDataException | InternalException | InvalidKeyException |
                 InvalidResponseException | IOException | NoSuchAlgorithmException | ServerException |
                 XmlParserException e) {
            log.error(e.getMessage(), e.getClass());
        }
    }


    /**
     * 上传文件到Bucket中
     *
     * @param file     文件
     * @param fileName 文件名称
     * @Description 上传文件
     * @Author Zyt81
     * @Date 2024/05/14 10:17:21
     */
    public ObjectWriteResponse upload(File file, String fileName) {
        // 使用putObject上传一个文件到存储桶中。
        try {
            InputStream inputStream = Files.newInputStream(file.toPath());
            String[] split = file.getName().split(",");
            ObjectWriteResponse objectWriteResponse = minioClient.putObject(PutObjectArgs.builder()
                    .bucket(minioConfig.getBucketName())
                    .object(fileName)
                    .stream(inputStream, file.length(), -1)
                    .contentType(split[split.length - 1])
                    .build());
            log.info("上传回馈:{}", objectWriteResponse.etag());
            return objectWriteResponse;
        } catch (ErrorResponseException | InsufficientDataException | InternalException | InvalidKeyException |
                 InvalidResponseException | IOException | NoSuchAlgorithmException | ServerException |
                 XmlParserException e) {
            log.error(e.getMessage(), e.getClass());
            throw new ServiceException("文件上传失败");
        }
    }

    /**
     * 获取公网临时访问地址
     *
     * @param args 参数
     * @return 结果
     */
    private String getPresignedObjectPublicUrl(GetPresignedObjectUrlArgs args) {
        return getPresignedObjectUrl(args, PUBLIC_BASE_URL);
    }

    /**
     * 获取临时访问地址，可以指定baseurl
     *
     * @param args     参数
     * @param endpoint 接口
     * @return 结果
     */
    private String getPresignedObjectUrl(GetPresignedObjectUrlArgs args, String endpoint) {
        checkArgs(args);

        byte[] body = (args.method() == Method.PUT || args.method() == Method.POST) ? EMPTY_BODY : null;

        Multimap<String, String> queryParams = newMultimap(args.extraQueryParams());
        if (args.versionId() != null) {
            queryParams.put("versionId", args.versionId());
        }
        try {
            String region = getRegion(args.bucket(), args.region());
            if (provider == null) {
                HttpUrl url = buildUrl(args.method(), args.bucket(), args.object(), region, queryParams);
                return url.toString();
            }

            Credentials creds = provider.fetch();
            if (creds.sessionToken() != null) {
                queryParams.put("X-Amz-Security-Token", creds.sessionToken());
            }
            HttpUrl url = buildUrl(args.method(), args.bucket(), args.object(), region, queryParams);
            // 这部分修改访问地址，修改方式就是直接将baseurl替换成自定义的地址
            if (endpoint != null) {
                url = url.newBuilder(url.toString().replace(baseUrl.toString(), endpoint)).build();
            }
            Request request =
                    createRequest(
                            url,
                            args.method(),
                            args.extraHeaders() == null ? null : httpHeaders(args.extraHeaders()),
                            body,
                            0,
                            creds);
            url = Signer.presignV4(request, region, creds.accessKey(), creds.secretKey(), args.expiry());
            return url.toString();
        } catch (ServerException | InsufficientDataException | ErrorResponseException | IOException |
                 NoSuchAlgorithmException | InvalidKeyException | InvalidResponseException | XmlParserException |
                 InternalException e) {
            throw new RuntimeException(e);
        }

    }

    /**
     * 获取文件链接并设置有效期
     *
     * @param objectName 对象名称
     * @param time       时间
     * @param timeUnit   时间单位
     * @return {@link String }
     * @Description 根据filename获取文件访问地址
     * @Author Zyt81
     * @Date 2024/05/14 10:18:28
     */
    public String getUrl(String objectName, int time, TimeUnit timeUnit) {
        String url = null;
        try {
            url = minioClient.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
                    .method(Method.GET)
                    .bucket(minioConfig.getBucketName())
                    .object(objectName)
                    .expiry(time, timeUnit).build());
        } catch (ErrorResponseException | InvalidResponseException | InvalidKeyException | IOException |
                 NoSuchAlgorithmException | XmlParserException | ServerException | InternalException |
                 InsufficientDataException e) {
            log.error(e.getMessage(), e.getClass());
        }
        return url;
    }

    /**
     * 获取指定桶中文件的临时url （配置中默认的公网地址）
     *
     * @param filename 文件名称
     * @param seconds  有效期 s
     */
    @SneakyThrows(Exception.class)
    public String getPresignedObjectPublicUrl(String filename, int seconds) {
        GetPresignedObjectUrlArgs build = GetPresignedObjectUrlArgs.builder()
                .method(Method.GET)
                .bucket(minioConfig.getBucketName())
                .object(filename)
                .expiry(seconds)
                .build();
        return getPresignedObjectPublicUrl(build);
    }

    /**
     * 下载文件
     *
     * @param fileName 文件名
     * @return {@link ResponseEntity }<{@link byte[] }>
     * @Description description: 下载文件
     * @Author Zyt81
     * @Date 2024/05/14 10:20:33
     */
    public ResponseEntity<byte[]> download(String fileName) {
        ResponseEntity<byte[]> responseEntity = null;
        InputStream in = null;
        ByteArrayOutputStream out = null;
        try {
            in = minioClient.getObject(GetObjectArgs.builder().bucket(minioConfig.getBucketName()).object(fileName).build());
            out = new ByteArrayOutputStream();
            IOUtils.copy(in, out);
            //封装返回值
            byte[] bytes = out.toByteArray();
            HttpHeaders headers = new HttpHeaders();
            try {
                headers.add("Content-Disposition", "attachment;filename=" + URLEncoder.encode(fileName, "UTF-8"));
            } catch (UnsupportedEncodingException e) {
                log.error(e.getMessage(), e.getClass());
            }
            headers.setContentLength(bytes.length);
            headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
            headers.setAccessControlExposeHeaders(Collections.singletonList("*"));
            responseEntity = new ResponseEntity<byte[]>(bytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            log.error(e.getMessage(), e.getClass());
        } finally {
            try {
                if (in != null) {
                    try {
                        in.close();
                    } catch (IOException e) {
                        log.error(e.getMessage(), e.getClass());
                    }
                }
                if (out != null) {
                    out.close();
                }
            } catch (IOException e) {
                log.error(e.getMessage(), e.getClass());
            }
        }
        return responseEntity;
    }


    /**
     * 下载文件
     *
     * @param fileName 文件名
     * @Description description: 下载文件到本地指定位置
     * @Author Zyt81
     * @Date 2024/05/14 10:20:33
     */
    public void downloadFile(String fileName) {

        InputStream in = null;
        FileOutputStream out = null;
        try {
            in = minioClient.getObject(GetObjectArgs.builder().bucket(minioConfig.getBucketName()).object(fileName).build());
            //获取日期，设置保存文件地址
            fileName = fileName.split("/")[fileName.split("/").length - 1];
            String format = new SimpleDateFormat("yyyy/MM/dd").format(new Date(System.currentTimeMillis()));
            File file = new File(minioConfig.getSite() + File.separator + format);
            if (!file.exists()) {
                boolean mkdirs = file.mkdirs();
                log.info("该日期:{} 的文件创建:{}", format, mkdirs);
            }
            fileName = minioConfig.getSite() + File.separator + format + File.separator + fileName;

            out = new FileOutputStream(fileName);

            byte[] bytes = IOUtils.toByteArray(in);
            out.write(bytes);
            log.info("文件生成完毕");
        } catch (Exception e) {
            log.error(e.getMessage(), e.getClass());
        } finally {
            log.info("文件流关闭开始");
            try {
                if (in != null) {
                    try {
                        in.close();
                    } catch (IOException e) {
                        log.error(e.getMessage(), e.getClass());
                    }
                }
                if (out != null) {
                    out.close();
                }
            } catch (IOException e) {
                log.error(e.getMessage(), e.getClass());
            }
            log.info("文件流关闭结束");
        }
    }

    public void downloadFile(String fileName, String folderName) {

        InputStream in = null;
        FileOutputStream out = null;
        try {
            in = minioClient.getObject(GetObjectArgs.builder().bucket(minioConfig.getBucketName()).object(fileName).build());
            //获取日期，设置保存文件地址
            fileName = fileName.split("/")[fileName.split("/").length - 1];
            String format = new SimpleDateFormat("yyyy/MM/dd").format(new Date(System.currentTimeMillis()));
            File file = new File(File.separator + folderName);
            if (!file.exists()) {
                boolean mkdirs = file.mkdirs();
                log.info("该日期:{} 的文件创建:{}", format, mkdirs);
            }
            fileName = File.separator + folderName + File.separator + fileName;

            out = new FileOutputStream(fileName);

            byte[] bytes = IOUtils.toByteArray(in);
            out.write(bytes);
            log.info("文件生成完毕");
        } catch (Exception e) {
            log.error(e.getMessage(), e.getClass());
        } finally {
            log.info("文件流关闭开始");
            try {
                if (in != null) {
                    try {
                        in.close();
                    } catch (IOException e) {
                        log.error(e.getMessage(), e.getClass());
                    }
                }
                if (out != null) {
                    out.close();
                }
            } catch (IOException e) {
                log.error(e.getMessage(), e.getClass());
            }
            log.info("文件流关闭结束");
        }
    }

    public String downloadMinioFile(String fileName) {

        InputStream in = null;
        FileOutputStream out = null;
        try {
            in = minioClient.getObject(GetObjectArgs.builder().bucket(minioConfig.getBucketName()).object(fileName).build());
            //获取日期，设置保存文件地址
            fileName = fileName.split("/")[fileName.split("/").length - 1];
            String format = new SimpleDateFormat("yyyy/MM/dd").format(new Date(System.currentTimeMillis()));
            File file = new File(minioConfig.getSite() + File.separator + format);
            if (!file.exists()) {
                boolean mkdirs = file.mkdirs();
                log.info("该日期:{} 的文件创建:{}", format, mkdirs);
            }
            fileName = minioConfig.getSite() + File.separator + format + File.separator + fileName;

            out = new FileOutputStream(fileName);

            byte[] bytes = IOUtils.toByteArray(in);
            out.write(bytes);
            log.info("文件生成完毕");
        } catch (Exception e) {
            log.error(e.getMessage(), e.getClass());
        } finally {
            log.info("文件流关闭开始");
            try {
                if (in != null) {
                    try {
                        in.close();
                    } catch (IOException e) {
                        log.error(e.getMessage(), e.getClass());
                    }
                }
                if (out != null) {
                    out.close();
                }
            } catch (IOException e) {
                log.error(e.getMessage(), e.getClass());
            }
            log.info("文件流关闭结束");
        }
        return fileName;
    }

    // 参数文件下载
    public String downloadParamMinioFile(String fileName) { // 2024/10/11/ff802551-657c-44a8-ac58-987688441491_20241011153806A001_/Box/SO.Z_6/B-4DDHC5I5V8.stp

        InputStream in = null;
        FileOutputStream out = null;
        try {
            in = minioClient.getObject(GetObjectArgs.builder().bucket(minioConfig.getBucketName()).object(fileName).build());
            //获取日期，设置保存文件地址

            int i = 4;
            String fileNameLast = fileName.split("/")[fileName.split("/").length - 1];
            String[] fileNames = fileName.split("/");
            String paramName = "";
            if (fileNames.length > 3) {
                for (; i < fileNames.length - 1; i++) {
                    paramName = paramName + fileNames[i] + File.separator;
                }
            }

            String format = new SimpleDateFormat("yyyy/MM/dd").format(new Date(System.currentTimeMillis()));
            //File file = new File(minioConfig.getSite() + File.separator + format + File.separator + paramName);
            File file = new File(format + File.separator + paramName);
            if (!file.exists()) {
                boolean mkdirs = file.mkdirs();
                log.info("该日期:{} 的文件创建:{}", format, mkdirs);
            }
            //fileName = minioConfig.getSite() + File.separator + format + File.separator + paramName + fileNameLast;
            fileName = format + File.separator + paramName + fileNameLast;

            out = new FileOutputStream(fileName);

            byte[] bytes = IOUtils.toByteArray(in);
            out.write(bytes);
            log.info("文件生成完毕");
        } catch (Exception e) {
            log.error(e.getMessage(), e.getClass());
        } finally {
            log.info("文件流关闭开始");
            try {
                if (in != null) {
                    try {
                        in.close();
                    } catch (IOException e) {
                        log.error(e.getMessage(), e.getClass());
                    }
                }
                if (out != null) {
                    out.close();
                }
            } catch (IOException e) {
                log.error(e.getMessage(), e.getClass());
            }
            log.info("文件流关闭结束");
        }
        return fileName;
    }

    // 主文件带参数文件下载
    public String downloadParamMinioFiles(String paramUrl, String fileName) { // 2024/10/11/ff802551-657c-44a8-ac58-987688441491_20241011153806A001_/Box/SO.Z_6/B-4DDHC5I5V8.stp

        InputStream in = null;
        FileOutputStream out = null;
        try {
            in = minioClient.getObject(GetObjectArgs.builder().bucket(minioConfig.getBucketName()).object(paramUrl).build());
            //获取日期，设置保存文件地址

            int i = 4;
            String fileNameLast = paramUrl.split("/")[paramUrl.split("/").length - 1];
            String[] fileNames = paramUrl.split("/");
            String paramName = "";
            if (fileNames.length > 3) {
                for (; i < fileNames.length - 1; i++) {
                    paramName = paramName + fileNames[i] + File.separator;
                }
            }
            paramName = fileName + File.separator + paramName;

            String format = new SimpleDateFormat("yyyy/MM/dd").format(new Date(System.currentTimeMillis()));
            //File file = new File(minioConfig.getSite() + File.separator + format + File.separator + paramName);
            File file = new File(format + File.separator + paramName);
            if (!file.exists()) {
                boolean mkdirs = file.mkdirs();
                log.info("该日期:{} 的文件创建:{}", format, mkdirs);
            }
            //fileName = minioConfig.getSite() + File.separator + format + File.separator + paramName + fileNameLast;
            paramUrl = format + File.separator + paramName + fileNameLast;

            out = new FileOutputStream(paramUrl);

            byte[] bytes = IOUtils.toByteArray(in);
            out.write(bytes);
            log.info("文件生成完毕");
        } catch (Exception e) {
            log.error(e.getMessage(), e.getClass());
        } finally {
            log.info("文件流关闭开始");
            try {
                if (in != null) {
                    try {
                        in.close();
                    } catch (IOException e) {
                        log.error(e.getMessage(), e.getClass());
                    }
                }
                if (out != null) {
                    out.close();
                }
            } catch (IOException e) {
                log.error(e.getMessage(), e.getClass());
            }
            log.info("文件流关闭结束");
        }
        return paramUrl;
    }

    /**
     * 获取文件url
     *
     * @param objectFile 对象文件
     * @return {@link String }
     * @Description 根据文件名和桶获取文件路径
     * @Author Zyt81
     * @Date 2024/05/14 10:21:12
     */
    public String getFileUrl(String objectFile) {
        try {

            return minioClient.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
                    .method(Method.GET)
                    .bucket(minioConfig.getBucketName())
                    .object(objectFile)
                    .build()
            );
        } catch (Exception e) {
            log.error(e.getMessage(), e.getClass());
        }

        return null;
    }

    //文件下载----------------------------------

    /**
     * 桶里文件信息
     *
     * @param filename 文件名
     * @return 文件流信息
     */
    public StatObjectResponse getStatObjectResponse(String filename) {
        StatObjectResponse statObjectResponse;
        try {
            statObjectResponse = minioClient.statObject(
                    StatObjectArgs.builder()
                            .bucket(minioConfig.getBucketName())
                            .object(filename)
                            .build());
        } catch (ErrorResponseException | InsufficientDataException | InternalException | InvalidKeyException |
                 InvalidResponseException | IOException | NoSuchAlgorithmException | ServerException |
                 XmlParserException e) {
            throw new RuntimeException(e);
        }
        return statObjectResponse;
    }

    /**
     * 获取文件流
     *
     * @param statObjectResponse 桶里文件信息
     * @param startByte          开始下载位置
     * @param contentLength      要下载的长度  endByte - startByte + 1;
     * @return 文件流
     */
    public GetObjectResponse getGetObjectResponse(StatObjectResponse statObjectResponse, long startByte, long contentLength) {
        GetObjectResponse stream;
        try {
            stream = minioClient.getObject(
                    GetObjectArgs.builder()
                            .bucket(statObjectResponse.bucket())
                            .object(statObjectResponse.object())
                            .offset(startByte)
                            .length(contentLength)
                            .build());
        } catch (ErrorResponseException | InsufficientDataException | InternalException | InvalidKeyException |
                 InvalidResponseException | IOException | NoSuchAlgorithmException | ServerException |
                 XmlParserException e) {
            throw new RuntimeException(e);
        }

        return stream;
    }

    // 文件上传-----------------------

    /**
     * 创建分片上传请求,即返回每个分片对应Id及上传的url。
     *
     * @param bucketName       存储桶
     * @param region           区域
     * @param objectName       对象名
     * @param headers          消息头
     * @param extraQueryParams 额外查询参数
     */
    public String initMultiPartUpload(String bucketName, String region, String objectName, Multimap<String, String> headers, Multimap<String, String> extraQueryParams) throws IOException, InvalidKeyException, NoSuchAlgorithmException, InsufficientDataException, ServerException, InternalException, XmlParserException, InvalidResponseException, ErrorResponseException {
        if (StringUtils.isEmpty(bucketName)) {
            bucketName = minioConfig.getBucketName();
        }
        CreateMultipartUploadResponse response = this.createMultipartUpload(bucketName, region, objectName, headers, extraQueryParams);

        return response.result().uploadId();
    }

    /**
     * 完成分片上传，执行合并文件
     *
     * @param bucketName       存储桶
     * @param region           区域
     * @param objectName       对象名
     * @param uploadId         上传ID
     * @param parts            分片
     * @param extraHeaders     额外消息头
     * @param extraQueryParams 额外查询参数
     */
    public ObjectWriteResponse mergeMultipartUpload(String bucketName, String region, String objectName, String uploadId, Part[] parts, Multimap<String, String> extraHeaders, Multimap<String, String> extraQueryParams) throws IOException, InvalidKeyException, NoSuchAlgorithmException, InsufficientDataException, ServerException, InternalException, XmlParserException, InvalidResponseException, ErrorResponseException {
        if (StringUtils.isEmpty(bucketName)) {
            bucketName = minioConfig.getBucketName();
        }
        return this.completeMultipartUpload(bucketName, region, objectName, uploadId, parts, extraHeaders, extraQueryParams);
    }

    /**
     * 查询分片数据
     *
     * @param bucketName       存储桶
     * @param region           区域
     * @param objectName       对象名
     * @param maxParts         最大分片
     * @param partNumberMarker 分片数
     * @param uploadId         上传ID
     * @param extraHeaders     额外消息头
     * @param extraQueryParams 额外查询参数
     */
    public ListPartsResponse listMultipart(String bucketName, String region, String objectName, Integer maxParts, Integer partNumberMarker, String uploadId, Multimap<String, String> extraHeaders, Multimap<String, String> extraQueryParams) throws NoSuchAlgorithmException, InsufficientDataException, IOException, InvalidKeyException, ServerException, XmlParserException, ErrorResponseException, InternalException, InvalidResponseException {
        if (StringUtils.isEmpty(bucketName)) {
            bucketName = minioConfig.getBucketName();
        }
        return this.listParts(bucketName, region, objectName, maxParts, partNumberMarker, uploadId, extraHeaders, extraQueryParams);
    }


    /**
     * 将URLDecoder编码转成UTF8
     *
     * @param str 字符串
     * @return 结果
     */
    public String getUtf8Decoder(String str) {
        String url = str.replaceAll("%(?![0-9a-fA-F]{2})", "%25");
        try {
            return URLDecoder.decode(url, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            log.error("信息错误:{}", e.toString());
            throw new RuntimeException(e);
        }
    }

    /**
     * 删除文件
     *
     * @param bucketName 存储桶
     * @param objectName 文件名称
     */
    @SneakyThrows(Exception.class)
    public void removeFile(String bucketName, String objectName) {
        if (StringUtils.isEmpty(bucketName)) {
            bucketName = minioConfig.getBucketName();
        }
        minioClient.removeObject(RemoveObjectArgs.builder().bucket(bucketName).object(objectName).build());
    }

    /**
     * 批量删除文件 只能删除指定Bucket中的数据
     *
     * @param bucketName 存储桶
     * @param keys       需要删除的文件列表
     */
    public void removeFiles(String bucketName, List<String> keys) {

        List<DeleteObject> objects = new LinkedList<>();
        keys.forEach(s -> {
            objects.add(new DeleteObject(s));
            try {
                removeFile(minioConfig.getBucketName(), s);
            } catch (Exception e) {
                log.error("[Minio工具类]>>>> 批量删除文件，异常：", e);
            }
        });
    }

    /**
     * 拷贝文件
     *
     * @param bucketName    存储桶
     * @param objectName    文件名
     * @param srcBucketName 目标存储桶
     * @param srcObjectName 目标文件名
     */
    @SneakyThrows(Exception.class)
    public ObjectWriteResponse copyFile(String bucketName, String objectName, String srcBucketName, String srcObjectName) {
        if (StringUtils.isEmpty(bucketName)) {
            bucketName = minioConfig.getBucketName();
        }
        return minioClient.copyObject(CopyObjectArgs.builder().source(CopySource.builder().bucket(bucketName).object(objectName).build()).bucket(srcBucketName).object(srcObjectName).build());
    }

    /**
     * 获取文件信息, 如果抛出异常则说明文件不存在
     *
     * @param bucketName 存储桶
     * @param objectName 文件名称
     * @return 结果
     */
    @SneakyThrows(Exception.class)
    public String getFileStatusInfo(String bucketName, String objectName) {
        if (StringUtils.isEmpty(bucketName)) {
            bucketName = minioConfig.getBucketName();
        }
        return minioClient.statObject(StatObjectArgs.builder().bucket(bucketName).object(objectName).build()).toString();
    }

    /**
     * 通过流上传文件
     *
     * @param bucketName  存储桶
     * @param objectName  文件对象
     * @param inputStream 文件流
     * @return 结果
     */
    @SneakyThrows(Exception.class)
    public ObjectWriteResponse uploadFile(String bucketName, String objectName, InputStream inputStream) {
        if (StringUtils.isEmpty(bucketName)) {
            bucketName = minioConfig.getBucketName();
        }
        ensureBucketExists(bucketName);
        return minioClient.putObject(PutObjectArgs.builder().bucket(bucketName).object(objectName).stream(inputStream, inputStream.available(), -1).build());
    }

    /**
     * 通过流上传文件，并显式指定文件大小和类型。
     */
    @SneakyThrows(Exception.class)
    public ObjectWriteResponse uploadFile(String bucketName, String objectName, InputStream inputStream, long size, String contentType) {
        if (StringUtils.isEmpty(bucketName)) {
            bucketName = minioConfig.getBucketName();
        }
        ensureBucketExists(bucketName);
        PutObjectArgs.Builder builder = PutObjectArgs.builder()
                .bucket(bucketName)
                .object(objectName)
                .stream(inputStream, size, -1);
        if (StringUtils.isNotEmpty(contentType)) {
            builder.contentType(contentType);
        }
        return minioClient.putObject(builder.build());
    }

    /**
     * 获取文件流
     *
     * @param bucketName 存储桶
     * @param objectName 文件名
     * @return 二进制流
     */
    @SneakyThrows(Exception.class)
    public InputStream getObject(String bucketName, String objectName) {
        if (bucketName == null || StringUtils.isEmpty(bucketName)) {
            bucketName = minioConfig.getBucketName();
        }
        return minioClient.getObject(GetObjectArgs.builder().bucket(bucketName).object(objectName).build());
    }

    /**
     * 断点下载
     *
     * @param bucketName 存储桶
     * @param objectName 文件名称
     * @param offset     起始字节的位置
     * @param length     要读取的长度
     * @return 二进制流
     */
    @SneakyThrows(Exception.class)
    public InputStream getObject(String bucketName, String objectName, long offset, long length) {
        return minioClient.getObject(GetObjectArgs.builder().bucket(bucketName).object(objectName).offset(offset).length(length).build());
    }

    /**
     * 获取路径下文件列表
     *
     * @param bucketName 存储桶
     * @param prefix     文件名称
     * @param recursive  是否递归查找，false：模拟文件夹结构查找
     * @return 二进制流
     */
    public Iterable<Result<Item>> listObjects(String bucketName, String prefix, boolean recursive) {
        return minioClient.listObjects(ListObjectsArgs.builder().bucket(bucketName).prefix(prefix).recursive(recursive).build());
    }

    /**
     * 根据文件前置查询文件
     *
     * @param bucketName 存储桶
     * @param prefix     前缀
     * @param recursive  是否使用递归查询
     * @return MinioItem 列表
     */
    @SneakyThrows(Exception.class)
    public List<Item> getAllObjectsByPrefix(String bucketName, String prefix, boolean recursive) {
        List<Item> list = new ArrayList<>();
        Iterable<Result<Item>> objectsIterator = minioClient.listObjects(ListObjectsArgs.builder().bucket(bucketName).prefix(prefix).recursive(recursive).build());
        if (objectsIterator != null) {
            for (Result<Item> o : objectsIterator) {
                Item item = o.get();
                list.add(item);
            }
        }
        return list;
    }


    public void downloadSplit(String bucketName, String objectName, String localFilePath) {

        try {

            InputStream objectStream = minioClient.getObject(GetObjectArgs.builder().bucket(bucketName).object(objectName).build());

            List<String> partFiles = new ArrayList<>();
            int partNumber = 1;

            while (true) {
                byte[] chunk = new byte[CHUNK_SIZE];
                int bytesRead = objectStream.read(chunk);
                if (bytesRead == -1) {
                    break;
                }

                String partFilePath = localFilePath + ".part" + partNumber;
                partFiles.add(partFilePath);

                try (FileOutputStream fos = new FileOutputStream(partFilePath)) {
                    fos.write(chunk, 0, bytesRead);
                }

                partNumber++;
            }

            // Merge part files into one file
            OutputStream out = new BufferedOutputStream(Files.newOutputStream(Paths.get(localFilePath)));
            for (String partFile : partFiles) {
                Files.copy(Paths.get(partFile), out);
                Files.delete(Paths.get(partFile));
            }


            log.info("File downloaded successfully and merged into:{} ", localFilePath);
        } catch (MinioException | IOException | NoSuchAlgorithmException | InvalidKeyException e) {
            log.error(e.toString());
        }
    }


    //--------------------->分片上传文件可见性开始

    /**
     * 上传文件到Bucket中
     *
     * @param filePath 本地地址
     * @Description 上传文件
     * @Author Zyt81
     * @Date 2024/05/14 10:17:21
     */
    public void upload(String filePath) {
        File chunkFolder = new File(filePath);
        // 按照文件名排序
        List<File> collect = Arrays.stream(Objects.requireNonNull(chunkFolder.listFiles())).sorted(Comparator.comparingInt(o -> Integer.parseInt(o.getName().split("_")[0]))).collect(Collectors.toList());

        //将分块文件上传至minio
        threadPoolTaskExecutor.execute(() -> {
            for (int i = 0; i < collect.size() / 2; i++) {
                try {
                    minioClient.uploadObject(UploadObjectArgs.builder()
                            .bucket(minioConfig.getBucketName())
                            //文件名，注意加.后缀文件类型
                            .object(DateUtils.datePath() + "/chunk/" + i)
                            //文件所在位置，本地磁盘路径
                            .filename(collect.get(i).getAbsolutePath())
                            .build());
                    log.info("多线程1上传分块成功:{}", i);
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        });

        threadPoolTaskExecutor.execute(() -> {
            for (int i = collect.size() / 2; i < collect.size(); i++) {
                try {
                    minioClient.uploadObject(UploadObjectArgs.builder()
                            .bucket(minioConfig.getBucketName())
                            //文件名，注意加.后缀文件类型
                            .object(DateUtils.datePath() + "/chunk/" + i)
                            //文件所在位置，本地磁盘路径
                            .filename(collect.get(i).getAbsolutePath())
                            .build());
                    log.info("多线程2上传分块成功:{}", i);
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        });

    }

    /**
     * 合并分片
     *
     * @param objectName 文件名
     */
    public void mergeUploadSplit(String objectName, Integer fileSplitCount) {
        List<ComposeSource> sources = Stream.iterate(0, i -> ++i)
                .limit(fileSplitCount)
                .map(i -> ComposeSource.builder()
                        .bucket(minioConfig.getBucketName())
                        .object(DateUtils.datePath() + "/chunk/".concat(Integer.toString(i)))
                        .build())
                .collect(Collectors.toList());

        ComposeObjectArgs composeObjectArgs = ComposeObjectArgs.builder()
                .bucket(minioConfig.getBucketName())
                .object(DateUtils.datePath() + "/" + objectName)
                .sources(sources)
                .build();
        try {
            ObjectWriteResponse objectWriteResponse = minioClient.composeObject(composeObjectArgs);
            log.info("完毕:{}", objectWriteResponse.toString());
        } catch (ErrorResponseException | InsufficientDataException | InternalException | InvalidKeyException |
                 InvalidResponseException | IOException | NoSuchAlgorithmException | ServerException |
                 XmlParserException e) {
            throw new RuntimeException(e);
        }
    }
    //---------------------<分片上传文件可见性结束


}
