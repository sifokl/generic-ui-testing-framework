package org.uitest.bootstrap;

import org.junit.jupiter.api.Test;
import org.springframework.boot.Banner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import static org.junit.jupiter.api.Assertions.*;

class SpringCompatibilityTest {
    @Configuration(proxyBeanMethods = false)
    static class ProbeConfiguration {
        @Bean
        String probeValue() {
            return "ready";
        }
    }

    @Test
    void nonWebContextCreatesBeanAndCloses() {
        var application = new SpringApplication(ProbeConfiguration.class);
        application.setWebApplicationType(WebApplicationType.NONE);
        application.setBannerMode(Banner.Mode.OFF);
        application.setRegisterShutdownHook(false);
        var context = application.run();
        try (context) {
            assertTrue(context.isActive());
            assertEquals("ready", context.getBean("probeValue"));
        }
        assertFalse(context.isActive());
    }
}
