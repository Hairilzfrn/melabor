package com.example.melabor.web;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Gives each feature a clean URL while the HTML still lives in its own folder. */
@Configuration
public class PageRoutes implements WebMvcConfigurer {

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addViewController("/library").setViewName("forward:/library/page.html");
        registry.addViewController("/roi").setViewName("forward:/roi/page.html");
        registry.addViewController("/compare").setViewName("forward:/compare/page.html");
        registry.addViewController("/recommend").setViewName("forward:/recommend/page.html");
        registry.addViewController("/chatbot").setViewName("forward:/chatbot/page.html");
    }
}
