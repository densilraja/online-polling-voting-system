package com.raja.Backend.config;

import java.nio.file.Paths;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    // Folder where uploaded files are stored (UPLOAD_DIR)
    @Value("${app.upload.dir}")
    private String uploadDir;

    // Serve uploaded files: /uploads/abc.jpg -> <uploadDir>/abc.jpg
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {

        String uploadLocation = Paths.get(uploadDir)
                .toAbsolutePath()
                .normalize()
                .toUri()
                .toString();

        // Resource locations must end with "/" (toUri only adds it
        // when the folder already exists)
        if (!uploadLocation.endsWith("/")) {
            uploadLocation += "/";
        }

        registry.addResourceHandler("/uploads/**")
                .addResourceLocations(uploadLocation);
    }
}
