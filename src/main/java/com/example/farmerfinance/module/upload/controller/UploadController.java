package com.example.farmerfinance.module.upload.controller;

import com.example.farmerfinance.common.exception.BusinessException;
import com.example.farmerfinance.common.result.Result;
import com.example.farmerfinance.common.util.FileUtil;
import com.example.farmerfinance.module.product.mapper.ProductImageMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 图片上传
 *
 * 图片本身写磁盘，数据库只存这里返回的相对路径。
 * 发布商品时前端把 url 数组一起提交，后端写入 product_image 表（最多 2 张）。
 */
@RestController
@RequestMapping("/api/upload")
public class UploadController {

    private static final Logger log = LoggerFactory.getLogger(UploadController.class);

    /** 单张原图上限 5MB，application.properties 里的 10MB 是更外层的兜底 */
    private static final long MAX_SIZE = 5L * 1024 * 1024;

    /** JDK 的 ImageIO 只能解 jpg/png/gif/bmp，WebP 需要额外解码库，本期不支持 */
    private static final Set<String> ALLOWED_EXT = Set.of("jpg", "jpeg", "png");

    /** 单个文档上限 20MB */
    private static final long MAX_DOC_SIZE = 20L * 1024 * 1024;

    /** 融资材料允许的文件类型：文档 + 表格 + 图片 */
    private static final Set<String> ALLOWED_DOC_EXT =
            Set.of("doc", "docx", "pdf", "xls", "xlsx", "txt", "jpg", "jpeg", "png");

    @Value("${app.upload-path}")
    private String uploadRoot;

    private final ProductImageMapper productImageMapper;

    public UploadController(ProductImageMapper productImageMapper) {
        this.productImageMapper = productImageMapper;
    }

    /**
     * 上传单张商品图片
     * 入参：multipart/form-data，字段名 file
     * 返回：{ code:200, message:"上传成功", data:{ url:"/upload/product/U.../2026/11/I....jpg", size:123456 } }
     */
    @PostMapping("/image")
    public Result<Map<String, Object>> uploadImage(
            @RequestParam("file") MultipartFile file,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {

        if (userId == null || userId.isBlank()) {
            return Result.fail("请先登录后再上传图片");
        }
        if (file == null || file.isEmpty()) {
            return Result.fail("请选择要上传的图片");
        }
        if (file.getSize() > MAX_SIZE) {
            return Result.fail("图片不能超过 5MB");
        }

        String ext = extensionOf(file.getOriginalFilename());
        if (!ALLOWED_EXT.contains(ext)) {
            return Result.fail("只支持 jpg、png 格式的图片");
        }

        File tmp = null;
        try {
            // 先落临时文件再解码，避免只改扩展名的文件绕过校验
            tmp = File.createTempFile("upload-", "." + ext);
            file.transferTo(tmp);

            String url = FileUtil.saveProductImage(tmp, userId.trim(), uploadRoot);

            Map<String, Object> data = new LinkedHashMap<>();
            data.put("url", url);
            data.put("size", file.getSize());
            return Result.ok("上传成功", data);
        } catch (BusinessException e) {
            throw e;
        } catch (IOException e) {
            log.warn("图片保存失败 userId={} name={} size={}", userId, file.getOriginalFilename(), file.getSize(), e);
            return Result.fail("图片保存失败，请稍后重试");
        } finally {
            if (tmp != null && tmp.exists() && !tmp.delete()) {
                tmp.deleteOnExit();
            }
        }
    }

    /**
     * 上传融资材料文档
     * 入参：multipart/form-data，字段名 file
     * 说明：先存临时目录 tmp，提交融资申请时才正式落到 finance_resources，
     *      中途放弃提交不会污染正式目录。
     * 返回：{ code:200, data:{ url:"/upload/tmp/U.../2026/12/DOC....docx", name:"原始文件名", size:123456 } }
     */
    @PostMapping("/doc")
    public Result<Map<String, Object>> uploadDoc(
            @RequestParam("file") MultipartFile file,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {

        if (userId == null || userId.isBlank()) {
            return Result.fail("请先登录后再上传文件");
        }
        if (file == null) {
            return Result.fail("请选择要上传的文件");
        }
        if (file.isEmpty()) {
            return Result.fail("文件内容为空，请选择有效的文件");
        }
        if (file.getSize() > MAX_DOC_SIZE) {
            return Result.fail("文件不能超过 20MB");
        }

        String ext = extensionOf(file.getOriginalFilename());
        if (!ALLOWED_DOC_EXT.contains(ext)) {
            return Result.fail("仅支持 doc、docx、pdf、xls、xlsx、txt、图片 格式");
        }

        File tmp = null;
        try {
            tmp = File.createTempFile("upload-", "." + ext);
            file.transferTo(tmp);

            String url = FileUtil.saveDocTemp(tmp, userId.trim(), uploadRoot, ext);

            Map<String, Object> data = new LinkedHashMap<>();
            data.put("url", url);
            data.put("name", file.getOriginalFilename());
            data.put("size", file.getSize());
            return Result.ok("上传成功", data);
        } catch (IOException e) {
            log.warn("文档保存失败 userId={} name={} size={}", userId, file.getOriginalFilename(), file.getSize(), e);
            return Result.fail("文件保存失败，请稍后重试");
        } finally {
            if (tmp != null && tmp.exists() && !tmp.delete()) {
                tmp.deleteOnExit();
            }
        }
    }

    /**
     * 删除一张还没被商品使用的图片
     *
     * 场景：农户在发布页删掉某张图、或重新裁剪换了图，这些图还没入库，
     * 不清理就会一直留在磁盘上。已被商品引用的图片不能这样删，必须先删商品。
     */
    @DeleteMapping("/image")
    public Result<Map<String, Object>> deleteImage(
            @RequestParam("url") String url,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {

        if (userId == null || userId.isBlank()) {
            return Result.fail("请先登录");
        }
        String uid = userId.trim();

        Path file = FileUtil.resolveOwnedPath(url, uid, uploadRoot);
        if (file == null) {
            return Result.fail("图片路径不合法");
        }
        if (productImageMapper.countByUrl(url) > 0) {
            return Result.fail("该图片已用于商品，请先删除对应商品");
        }

        boolean removed = FileUtil.deleteByUrl(url, uid, uploadRoot);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("removed", removed);
        return Result.ok(removed ? "图片已删除" : "图片已不存在", data);
    }

    private String extensionOf(String fileName) {
        if (fileName == null) {
            return "";
        }
        int dot = fileName.lastIndexOf('.');
        if (dot < 0 || dot == fileName.length() - 1) {
            return "";
        }
        return fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
    }
}