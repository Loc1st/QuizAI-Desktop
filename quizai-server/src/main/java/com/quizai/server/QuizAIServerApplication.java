package com.quizai.server;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class QuizAIServerApplication {
    public static void main(String[] args) {
        var application = new SpringApplication(QuizAIServerApplication.class);
        var local = LocalDemoConfiguration.defaults(args);
        if (!local.isEmpty()) {
            var environment = new org.springframework.core.env.StandardEnvironment();
            environment.getPropertySources().addFirst(new org.springframework.core.env.MapPropertySource("quizaiLocal", local));
            application.setEnvironment(environment);
        }
        application.run(args);
    }
}
