package org.vgstd.blogsystem.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.io.File;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Value("${app.upload.path:./uploads/}")
    private String uploadPath;

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOriginPatterns("*")
                .allowedMethods("*")
                .allowedHeaders("*")
                .allowCredentials(true);
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 与 ArticleController 保持一致的路径解析：相对路径基于 user.dir
        String path = uploadPath;
        File f = new File(path);
        if (!f.isAbsolute()) {
            path = new File(System.getProperty("user.dir"), path).getAbsolutePath();
        }
        if (!path.endsWith(File.separator)) {
            path += File.separator;
        }
        // 转换为 file: URL 格式（需使用正斜杠）
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations("file:" + path.replace("\\", "/"));
    }
}

