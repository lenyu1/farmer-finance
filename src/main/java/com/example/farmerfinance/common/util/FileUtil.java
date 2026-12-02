package com.example.farmerfinance.common.util;

import com.example.farmerfinance.common.exception.BusinessException;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.Iterator;

/**
 * 图片保存工具
 *
 * 目录结构：{app.upload-path}/product/{userId}/{年}/{月}/{IK}.jpg
 * 按 userId 分一级目录，磁盘上就能看出图片是谁的；
 * 统一压成 JPEG，长边不超过 MAX_EDGE，体积控制在 100-200KB。
 */
public final class FileUtil {

    /** 压缩后长边上限，详情页放大看也够清晰 */
    private static final int MAX_EDGE = 1000;

    /** JPEG 压缩质量，0.82 在体积与清晰度之间比较平衡 */
    private static final float QUALITY = 0.82f;

    private FileUtil() {
    }

    /**
     * 保存并压缩商品图片
     *
     * @param source     已落盘的临时文件
     * @param userId     上传人ID，作为一级目录
     * @param uploadRoot 上传根目录，取自 app.upload-path
     * @return 可直接存库的相对路径，如 /upload/product/U261113140012345/2026/11/I261113140012678.jpg
     */
    public static String saveProductImage(File source, String userId, String uploadRoot) throws IOException {
        LocalDate today = LocalDate.now();
        String year = String.valueOf(today.getYear());
        String month = String.format("%02d", today.getMonthValue());
        String fileName = IdUtil.next("I") + ".jpg";

        Path dir = Paths.get(uploadRoot).toAbsolutePath().normalize()
                .resolve("product").resolve(userId).resolve(year).resolve(month);
        Files.createDirectories(dir);

        writeCompressed(source, dir.resolve(fileName).toFile());

        return "/upload/product/" + userId + "/" + year + "/" + month + "/" + fileName;
    }

    /**
     * 融资材料文档先存到临时目录（doc/pdf/xls 等，原样落盘，不做压缩）。
     *
     * 提交融资申请前，文件只放在 tmp 下；提交时才由 promoteDoc 正式移到
     * finance_resources 目录，这样农户中途放弃提交不会污染正式目录。
     *
     * @param source     已落盘的临时文件
     * @param userId     上传人ID，作为一级目录
     * @param uploadRoot 上传根目录，取自 app.upload-path
     * @param ext        原始扩展名（不含点），如 docx
     * @return 临时相对路径，如 /upload/tmp/U261201114647500/2026/12/DOC261201114647500.docx
     */
    public static String saveDocTemp(File source, String userId, String uploadRoot, String ext) throws IOException {
        LocalDate today = LocalDate.now();
        String year = String.valueOf(today.getYear());
        String month = String.format("%02d", today.getMonthValue());
        String fileName = IdUtil.next("DOC") + "." + ext;

        Path dir = Paths.get(uploadRoot).toAbsolutePath().normalize()
                .resolve("tmp").resolve(userId).resolve(year).resolve(month);
        Files.createDirectories(dir);

        Files.copy(source.toPath(), dir.resolve(fileName), StandardCopyOption.REPLACE_EXISTING);

        return "/upload/tmp/" + userId + "/" + year + "/" + month + "/" + fileName;
    }

    /**
     * 提交融资申请后，把临时文档从 tmp 正式移到 finance_resources 目录。
     * 路径必须是自己 tmp 目录下的文件，且最终仍落在上传根目录内，防止越权或路径穿越。
     *
     * @param tempUrl    上传接口返回的临时路径，如 /upload/tmp/U.../2026/12/DOC....docx
     * @param userId     提交人ID
     * @param uploadRoot 上传根目录，取自 app.upload-path
     * @return 正式相对路径，如 /upload/finance_resources/U.../2026/12/DOC....docx
     */
    public static String promoteDoc(String tempUrl, String userId, String uploadRoot) throws IOException {
        String prefix = "/upload/tmp/" + userId + "/";
        if (tempUrl == null || !tempUrl.startsWith(prefix)) {
            throw new BusinessException("材料路径不合法");
        }
        String rest = tempUrl.substring(prefix.length());
        if (rest.isEmpty() || rest.contains("..") || !rest.matches("^[A-Za-z0-9._/-]+$")) {
            throw new BusinessException("材料路径不合法");
        }

        Path root = Paths.get(uploadRoot).toAbsolutePath().normalize();
        Path src = root.resolve("tmp").resolve(userId).resolve(rest).normalize();
        if (!src.startsWith(root) || !Files.exists(src)) {
            throw new BusinessException("材料文件不存在或已被清理");
        }

        Path dest = root.resolve("finance_resources").resolve(userId).resolve(rest).normalize();
        if (!dest.startsWith(root)) {
            throw new BusinessException("材料路径不合法");
        }
        Files.createDirectories(dest.getParent());
        Files.move(src, dest, StandardCopyOption.REPLACE_EXISTING);

        return "/upload/finance_resources/" + userId + "/" + rest;
    }

    /**
     * 删除某张已上传的图片
     *
     * 只允许删自己目录下的文件：路径必须以 /upload/product/{userId}/ 开头，
     * 且最终解析结果仍在上传根目录内，避免被人用 ../ 删到别处。
     *
     * @return true 表示文件确实被删除，false 表示路径不合法或文件已不存在
     */
    public static boolean deleteByUrl(String url, String userId, String uploadRoot) {
        Path file = resolveOwnedPath(url, userId, uploadRoot);
        if (file == null) {
            return false;
        }
        try {
            return Files.deleteIfExists(file);
        } catch (IOException e) {
            // 删不掉不应影响业务，图片残留最多占几百 KB
            return false;
        }
    }

    /**
     * 把相对路径解析成磁盘路径，并校验归属与安全性；不合法返回 null
     */
    public static Path resolveOwnedPath(String url, String userId, String uploadRoot) {
        if (url == null || userId == null || userId.isBlank()) {
            return null;
        }
        String prefix = "/upload/product/" + userId + "/";
        if (!url.startsWith(prefix)) {
            return null;
        }
        String rest = url.substring(prefix.length());
        if (rest.isEmpty() || rest.contains("..")) {
            return null;
        }
        // 只放行路径安全字符，挡掉空字节、反斜杠、URL 编码残留等
        if (!rest.matches("^[A-Za-z0-9._/-]+$")) {
            return null;
        }

        Path root = Paths.get(uploadRoot).toAbsolutePath().normalize();
        Path target = root.resolve("product").resolve(userId).resolve(rest).normalize();
        if (!target.startsWith(root)) {
            return null;
        }
        return target;
    }

    /**
     * 读取原图、按比例缩放、重新编码为 JPEG
     * 用 JDK 自带的 ImageIO 实现，不引入第三方依赖
     */
    private static void writeCompressed(File source, File target) throws IOException {
        BufferedImage src;
        try {
            src = ImageIO.read(source);
        } catch (IOException e) {
            // 扩展名是 jpg/png，但内容并不是一张能解码的图片（截断、改后缀、下载未完成）
            // 这种情况重试同一张图也不会成功，要给用户一个能指导下一步的提示
            throw new BusinessException("图片无法识别或已损坏，请换一张原图重试");
        }
        if (src == null) {
            // 扩展名是 jpg/png，但内容解不出图像，说明是伪造或损坏的文件
            throw new BusinessException("图片格式不支持或文件已损坏");
        }

        int width = src.getWidth();
        int height = src.getHeight();
        double ratio = Math.min(1.0, (double) MAX_EDGE / Math.max(width, height));
        int w = Math.max(1, (int) Math.round(width * ratio));
        int h = Math.max(1, (int) Math.round(height * ratio));

        // 统一用 RGB，避免 PNG 透明通道转 JPEG 后变成黑底
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        try {
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, w, h);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.drawImage(src, 0, 0, w, h, null);
        } finally {
            g.dispose();
        }

        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpg");
        if (!writers.hasNext()) {
            throw new IOException("当前运行环境不支持 JPEG 编码");
        }
        ImageWriter writer = writers.next();
        try (ImageOutputStream os = ImageIO.createImageOutputStream(target)) {
            writer.setOutput(os);
            ImageWriteParam param = writer.getDefaultWriteParam();
            param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            param.setCompressionQuality(QUALITY);
            writer.write(null, new IIOImage(out, null, null), param);
        } finally {
            writer.dispose();
        }
    }
}
