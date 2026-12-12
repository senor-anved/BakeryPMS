package org.bakery.favorite.web;

import org.apache.catalina.WebResourceRoot;
import org.apache.catalina.core.StandardContext;
import org.apache.catalina.startup.Tomcat;
import org.apache.catalina.webresources.DirResourceSet;
import org.apache.catalina.webresources.StandardRoot;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Встроенный Tomcat 11 для разработки: {@code ./gradlew :web:run}.
 *
 * <p>Это тот же контейнер и тот же API, что и в боевом Tomcat, просто
 * не установленный в систему. Для сдачи собирается обычный WAR
 * ({@code :web:war}) и кладётся в {@code webapps} контейнера.
 *
 * <p>Классы приложения лежат не в WAR, а в {@code build/classes}: мы добавляем их
 * контейнеру как ресурс {@code /WEB-INF/classes}, иначе Tomcat их не увидит.
 */
public class WebServer {

    private static final int DEFAULT_PORT = 8080;

    public static void main(String[] args) throws Exception {
        int port = Integer.parseInt(System.getProperty("port", String.valueOf(DEFAULT_PORT)));

        Path webappDir = Path.of("src/main/webapp").toAbsolutePath();
        Path classesDir = Path.of("build/classes/java/main").toAbsolutePath();
        if (!Files.isDirectory(webappDir) || !Files.isDirectory(classesDir)) {
            System.out.println("Запустите через Gradle из модуля web: ./gradlew :web:run");
            return;
        }

        Path baseDir = Path.of("build/tomcat").toAbsolutePath();
        Files.createDirectories(baseDir);

        Tomcat tomcat = new Tomcat();
        tomcat.setBaseDir(baseDir.toString());
        tomcat.setPort(port);
        tomcat.getConnector();

        StandardContext context = (StandardContext) tomcat.addWebapp("", webappDir.toString());
        WebResourceRoot resources = new StandardRoot(context);
        resources.addPreResources(new DirResourceSet(resources, "/WEB-INF/classes",
                classesDir.toString(), "/"));
        context.setResources(resources);

        tomcat.start();
        System.out.println("BakeryPMS: http://localhost:" + port + "/");
        tomcat.getServer().await();
    }
}
