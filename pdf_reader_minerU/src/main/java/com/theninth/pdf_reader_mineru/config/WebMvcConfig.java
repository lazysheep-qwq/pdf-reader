package com.theninth.pdf_reader_mineru.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.*;

import java.nio.file.Path;
import java.nio.file.Paths;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    private final String uploadDir;

    public WebMvcConfig(@Value("${app.file.upload-dir:./uploads}") String uploadDir) {
        // make absolute path
        Path p = Paths.get(uploadDir).toAbsolutePath().normalize();
        this.uploadDir = p.toString() + "/";
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // map /uploads/** to file system path
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations("file:" + this.uploadDir)
                .setCachePeriod(3600)
                .resourceChain(true);
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        // 简单允许前端跨域（开发用），生产请限制 origin
        registry.addMapping("/**")
                .allowedOrigins("*")
                .allowedMethods("*");
    }
}
