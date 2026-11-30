package br.com.teach3035.courses;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;

import br.com.teach3035.courses.ui.ConsoleMenu;

@SpringBootApplication
public class CourseControlApplication {
    public static void main(String[] args) {
        ConfigurableApplicationContext context;
        try {
            context = SpringApplication.run(CourseControlApplication.class, args);
        } catch (RuntimeException ex) {
            System.err.println("""
                    Não foi possível iniciar a aplicação.
                    Verifique se o PostgreSQL está em execução e se DB_URL, DB_USER e DB_PASSWORD estão corretos.
                    Para ver os detalhes, execute novamente com LOG_LEVEL=info.""");
            System.exit(1);
            return;
        }
        try (context) {
            context.getBean(ConsoleMenu.class).run();
        }
    }
}
