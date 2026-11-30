package com.example.farmerfinance.common.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Paths;

/**
 * 把上传目录映射成可访问的静态资源
 *
 * 浏览器访问 /upload/product/xxx.jpg
 * 实际读取 {app.upload-path}/product/xxx.jpg
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Value("${app.upload-path}")
    private String uploadRoot;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 转成 file:///... 形式，Windows 与 Linux 都能正确解析
        // uploadRoot 可能是相对路径（如 upload），先转绝对路径再取 URI，避免静态资源映射失效
        String location = Paths.get(uploadRoot).toAbsolutePath().normalize().toUri().toString();
        if (!location.endsWith("/")) {
            location = location + "/";
        }
        registry.addResourceHandler("/upload/**").addResourceLocations(location);
    }
}
