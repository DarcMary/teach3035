package br.com.teach3035.courses;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class CourseControlApplication {
    public static void main(String[] args) {
        try (var context = SpringApplication.run(CourseControlApplication.class, args)) {
            context.getBean(ConsoleMenu.class).run();
        }
    }
}
