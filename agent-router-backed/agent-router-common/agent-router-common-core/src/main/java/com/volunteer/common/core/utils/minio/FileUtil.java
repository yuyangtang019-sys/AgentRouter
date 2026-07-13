package com.volunteer.common.core.utils.minio;

import cn.hutool.core.util.IdUtil;
import com.volunteer.common.core.utils.DateUtils;
import com.volunteer.common.core.utils.StringUtils;
import com.volunteer.common.core.utils.uuid.Seq;
import org.apache.commons.io.FileUtils;
import org.apache.commons.io.FilenameUtils;
import org.apache.commons.io.IOUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.SecureRandom;
import java.util.Arrays;

/**
 * @Author: Zyt81
 * @Date: 2024/05/23 09:49:48
 * @Version: 1.0
 * @Remark: 文件工具类
 */
public class FileUtil {

    private static final Logger logger = LoggerFactory.getLogger(FileUtil.class);

    private static final String CHARACTERS = "0123456789abcdefghijklmnopqrstuvwxyz";
    private static final int PASSWORD_LENGTH = 6;
    private static final SecureRandom random = new SecureRandom();

    /**
     * 生成文件分享密码
     * @return
     */
    public static String generatePassword() {
        StringBuilder password = new StringBuilder(PASSWORD_LENGTH);
        for (int i = 0; i < PASSWORD_LENGTH; i++) {
            int index = random.nextInt(CHARACTERS.length());
            password.append(CHARACTERS.charAt(index));
        }
        return password.toString();
    }

    public static String txtToStr(String txtPath) throws IOException {
        StringBuilder buffer = new StringBuilder();
        BufferedReader bf = null;
        try {
            bf = new BufferedReader(new InputStreamReader(new FileInputStream(txtPath), "UTF-8"));
            String str = null;
            while ((str = bf.readLine()) != null) {// 使用readLine方法，一次读一行
                buffer.append(new String(str.getBytes(), "UTF-8"));
            }
        } finally {
            if (null != bf) {
                bf.close();
            }
        }
        String xml = buffer.toString();

        return xml;
    }

//    public static void downloadNet(String urlPath, String filePath) throws Exception {
//        DownloadClient.beginDowanload(0, urlPath, filePath);
//
//    }

    public static void downloadBytes(byte[] bytes, String filePath) throws Exception {
        File file = new File(filePath);
        if (!file.exists()) {
            file.createNewFile();
        }
        FileOutputStream fs = null;
        try {
            fs = new FileOutputStream(filePath);
            fs.write(bytes);
        } finally {
            fs.close();
        }
    }

    public static void appendFile(byte[] bytes, String fileName) throws IOException {
        // 打开一个随机访问文件流，按读写方式
        RandomAccessFile randomFile = new RandomAccessFile(fileName, "rw");
        // 文件长度，字节数
        long fileLength = randomFile.length();
        // 将写文件指针移到文件尾。
        randomFile.seek(fileLength);
        randomFile.write(bytes);
        randomFile.close();
    }

    public static String getTmpDir() {
        String tmpDir = "/tmp/";
        String os = System.getProperty("os.name");
        if (os.toLowerCase().contains("windows")) {
            tmpDir = "D://tmp/";
            File file = new File(tmpDir);
            if (!file.exists()) {
                file.mkdir();
            }
        }
        return tmpDir;
    }

    public static void mkdir(String path) {
        File file = new File(path);
        if (!file.exists()) {
            file.mkdir();
        } else if (!file.isDirectory()) {
            file.mkdir();
        }
    }

    public static void deleteDir(String dirPath) {
        File file = new File(dirPath);
        File[] fileList = file.listFiles();
        for (File f : fileList) {
            if (f.exists()) {
                if (f.isDirectory()) {
                    deleteDir(f.getAbsolutePath());
                } else {
                    f.delete();
                }
            }
        }
        if (file.exists()) {
            file.delete();
        }
    }

    /**
     * @param in       源file 流
     * @param fileName 源文件名称
     * @param endDir   目标文件目录
     * @param byteNum  分割大小(字节)
     */
    public static void cutFile(InputStream in, String fileName, String endDir, int byteNum) {
        try {
            // 创建规定大小的byte数组
            byte[] b = new byte[byteNum];
            int len = 0;
            // name为以后的小文件命名做准备
            int nameNum = 1;
            // 遍历将大文件读入byte数组中，当byte数组读满后写入对应的小文件中
            while ((len = in.read(b)) != -1) {
                File nameDir = new File(endDir + nameNum + "/");
                if (!nameDir.exists()) {
                    nameDir.mkdirs();
                }
                // 分别找到原大文件的文件名和文件类型，为下面的小文件命名做准备
                FileOutputStream fos = new FileOutputStream(endDir + nameNum + "/" + fileName);
                // 将byte数组写入对应的小文件中
                fos.write(b, 0, len);
                // 结束资源
                fos.close();
                nameNum++;
            }
        } catch (IOException e) {
            e.printStackTrace();
        } finally {
            try {
                if (in != null) {
                    // 结束资源
                    in.close();
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    /**
     * @param targetFileName 目标文件路径
     * @param saveDir        存放的目录
     * @param saveFileName   生成文件的前缀名
     * @param suffix         生成文件的后缀名
     * @param splitSize      每一个文件 多少行数据
     */
    public static void splitFile(String targetFileName, String saveDir, String saveFileName, String suffix, long splitSize) throws Exception {
        if (!saveDir.endsWith("\\")) {
            saveDir += File.separator;
        }
        File saveDirFile = new File(saveDir);
        if (!saveDirFile.exists()) {
            saveDirFile.mkdirs();
        }
        File targetFile = new File(targetFileName);
        if (!targetFile.exists()) {
            throw new Exception("目标路径：[ " + targetFileName + " ] 有错误...");
        }
        //输入缓冲流
        BufferedReader reader = new BufferedReader(new InputStreamReader(Files.newInputStream(Paths.get(targetFileName)), StandardCharsets.UTF_8));
        String str = null;
        //行数
        long len = 0;
        System.out.println("开始写入......请等待......");
        long startTime = System.currentTimeMillis();
        //输出缓冲流
        BufferedWriter writer = null;
        while ((str = reader.readLine()) != null) {
            //当前行文件
            long txtSize = (len / splitSize) + 1;
            String fileName = saveDir + saveFileName + txtSize + "." + suffix;
            //使用BufferedWriter如果 不进行 flush或者close 写入不了内容。
            writer = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(fileName, true)));
            writer.write(str + System.lineSeparator());
            writer.flush();
            len++;
        }
        assert writer != null;
        writer.close();
        reader.close();
    }

    /**
     * 切割指定源文件
     *
     * @param srcFile   指定要切割的源文件
     * @param outputDir 指定输出目录
     * @param size      切割大小
     * @param prefix    件名前缀
     * @param suffix    文件名后缀
     * @throws IOException 有异常时抛出，由调用者处理
     */
    public static void split(File srcFile, String outputDir, String prefix, String suffix, int size) throws IOException {
        File outFile = new File(outputDir);
        if (!outFile.exists()) {
            outFile.mkdirs();
        }
        try (FileInputStream inputStream = FileUtils.openInputStream(srcFile);) {
            byte[] buffer = new byte[size];
            int len = 0;
            for (int i = 0; (len = IOUtils.read(inputStream, buffer)) > 0; i++) {
                String fileName = suffix + i + "." + suffix;
                logger.info("开始执行切割文件fileName=" + fileName);
                File temp = FileUtils.getFile(outputDir, fileName);
                FileUtils.writeByteArrayToFile(temp, buffer, 0, len);
                logger.info("结束执行切割文件fileName=" + fileName);
            }
        }
    }


    /**
     * 合并文件
     *
     * @param inputDir 碎片输入目录
     * @param destDir  合并目标文件目录
     * @param destName 合并后文件名称
     * @throws IOException 有异常时抛出，由调用者处理
     */
    public static void combine(String inputDir, String destDir, String destName) throws IOException {
        File destDirFile = new File(destDir);
        if (!destDirFile.exists()) {
            destDirFile.mkdirs();
        }
        File inputPath = FileUtils.getFile(inputDir);
        String[] files = inputPath.list();
        try (FileOutputStream outputStream = FileUtils.openOutputStream(new File(destDir + destName))) {
            // 按文件名排序
            assert files != null;
            Arrays.sort(files);
            for (String fileName : files) {
                logger.info("combineFormChips遍历指定目录的文件fileName=" + fileName);
                File file = FileUtils.getFile(inputPath, fileName);
                byte[] data = FileUtils.readFileToByteArray(file);
                IOUtils.write(data, outputStream);
            }
        } catch (Exception e) {
            logger.info("合并文件异常{}", e.toString());
        }
    }

    /**
     * 编码文件名
     */
    public static final String extractFilename(String originFileName) {
        return StringUtils.format("{}/{}_{}_/{}", DateUtils.datePath(),
                FilenameUtils.getBaseName(IdUtil.fastUUID()), Seq.getId(Seq.uploadSeqType), originFileName);
    }
}
