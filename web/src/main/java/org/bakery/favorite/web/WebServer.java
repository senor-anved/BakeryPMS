package org.bakery.favorite.web;

import org.apache.catalina.startup.Tomcat;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Встроенный Tomcat 11 для разработки: {@code ./gradlew :web:run}.
 *
 * <p>Поднимает не исходники, а распакованный WAR из {@code build/exploded}:
 * там та же структура, что и в боевом развёртывании — классы в
 * {@code WEB-INF/classes}, библиотеки в {@code WEB-INF/lib}. Так JSTL и JSP
 * работают точно так же, как в установленном Tomcat.
 */
public class WebServer {

    private static final int DEFAULT_PORT = 8080;

    public static void main(String[] args) throws Exception {
        int port = Integer.parseInt(System.getProperty("port", String.valueOf(DEFAULT_PORT)));
        Path docBase = Path.of("build/exploded").toAbsolutePath();
        if (!Files.isDirectory(docBase)) {
            System.out.println("Нет build/exploded. Запустите через Gradle: ./gradlew :web:run");
            return;
        }

        Path baseDir = Path.of("build/tomcat").toAbsolutePath();
        Files.createDirectories(baseDir);

        Tomcat tomcat = new Tomcat();
        tomcat.setBaseDir(baseDir.toString());
        tomcat.setPort(port);
        tomcat.getConnector();
        tomcat.addWebapp("", docBase.toString());

        tomcat.start();
        System.out.println("BakeryPMS: http://localhost:" + port + "/");
        tomcat.getServer().await();
    }
}
