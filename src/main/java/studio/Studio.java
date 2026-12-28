package studio;

import jakarta.servlet.MultipartConfigElement;
import org.apache.catalina.startup.Tomcat;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.SqlSessionFactoryBean;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.*;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.jdbc.datasource.*;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.multipart.support.StandardServletMultipartResolver;
import org.springframework.web.servlet.DispatcherServlet;
import org.springframework.web.servlet.config.annotation.*;

import javax.sql.DataSource;
import java.nio.file.*;

@Configuration
@ComponentScan("studio")
@MapperScan(basePackages = "studio", annotationClass = Mapper.class)
@EnableWebMvc
@EnableTransactionManagement
public class Studio implements WebMvcConfigurer {
    public static void main(String[] args) throws Exception {
        var server = new Tomcat();
        server.setBaseDir(Path.of("target/tomcat").toAbsolutePath().toString());
        server.setPort(Integer.parseInt(System.getenv().getOrDefault("PORT", "8080")));
        server.getConnector().setProperty("address", "127.0.0.1");
        var root = server.addContext("", Files.createDirectories(Path.of("target/root")).toAbsolutePath().toString());
        root.setUseHttpOnly(true);
        root.setSessionCookieName("STUDIOSESSION");
        root.setSessionTimeout(240);
        var spring = new AnnotationConfigWebApplicationContext();
        spring.register(Studio.class);
        var servlet = Tomcat.addServlet(root, "mvc", new DispatcherServlet(spring));
        servlet.setMultipartConfigElement(new MultipartConfigElement("", 100L << 20, 102L << 20, 0));
        servlet.setLoadOnStartup(1);
        root.addServletMappingDecoded("/", "mvc");
        ((org.apache.catalina.core.StandardContext) root).setFailCtxIfServletStartFails(true);
        server.start();
        if (!root.getState().isAvailable()) throw new IllegalStateException("应用未启动");
        server.getServer().await();
    }

    @Bean DataSource dataSource() {
        String url = "jdbc:mysql://127.0.0.1:33306/studio?connectionTimeZone=Asia/Shanghai&characterEncoding=UTF-8&allowPublicKeyRetrieval=true";
        return new DriverManagerDataSource(url, "studio", System.getenv().getOrDefault("DB_PASSWORD","studio-local"));
    }

    @Bean DataSourceTransactionManager transactionManager(DataSource db) {
        return new DataSourceTransactionManager(db);
    }

    @Bean SqlSessionFactory sqlSessionFactory(DataSource db) throws Exception {
        var factory = new SqlSessionFactoryBean();
        factory.setDataSource(db);
        var config = new org.apache.ibatis.session.Configuration();
        config.setCallSettersOnNulls(true);
        factory.setConfiguration(config);
        factory.setMapperLocations(new PathMatchingResourcePatternResolver().getResources("classpath*:mappers/*.xml"));
        return factory.getObject();
    }

    @Bean StandardServletMultipartResolver multipartResolver() {
        return new StandardServletMultipartResolver();
    }

    @Override public void addViewControllers(ViewControllerRegistry registry) {
        registry.addViewController("/").setViewName("forward:/index.html");
    }

    @Override public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/**").addResourceLocations(Path.of("web/dist").toUri().toString().replaceFirst("/?$", "/"));
    }

    @Override public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new ApiGuard()).addPathPatterns("/api/**");
    }
}
