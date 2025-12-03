package SGUWebTest_Google.ImageTest;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClientBuilder;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class VisitBrokenImagesDFSTestClass {
    private static Set<String> visitedPages = new HashSet<>();
    private static Set<String> checkedImages = new HashSet<>(); // Список проверенных изображений
    private static List<String> validImages = new ArrayList<>();
    private static List<String> brokenImages = new ArrayList<>();
    private static final String homePage = "https://www.sgu.ru/";

    @BeforeAll
    public static void setUp() {
        System.out.println("=== НАЧАЛО ТЕСТОВ ===");
        visitedPages.clear();
        checkedImages.clear();
        validImages.clear();
        brokenImages.clear();
    }

    @Test
    public void VisitBrokenImagesDFS() {
        System.out.println("=== ЗАПУСК ОБХОДА СТРАНИЦ ===");
        crawlPage(homePage);

        writeToFile("valid_images.txt", validImages);
        writeToFile("broken_images.txt", brokenImages);
    }

    private static void crawlPage(String url) {
        if (visitedPages.contains(url)) {
            System.out.println("Страница уже посещена: " + url);
            return;
        }

        visitedPages.add(url);
        System.out.println("\n=== ОБХОД СТРАНИЦЫ === : " + url);

        try {
            Document document = Jsoup.connect(url)
                    .timeout(10_000)
                    .followRedirects(true)
                    .ignoreHttpErrors(true)
                    .get();

            // Поиск всех изображений на странице
            Elements images = document.select("img[src]");
            for (Element img : images) {
                String src = img.attr("abs:src");
                System.out.println("Печатаем URL изображения: " + src);

                if (src == null || src.isEmpty()) {
                    continue;
                }

                src = normalizeUrl(src);

                if (shouldIgnoreUrl(src) || checkedImages.contains(src)) {
                    System.out.println("Игнорируем или уже проверили изображение: " + src);
                    continue;
                }

                checkImage(src, url);
                checkedImages.add(src); // Добавляем изображение в список проверенных
            }

            // Поиск всех ссылок на странице
            Elements links = document.select("a[href]");
            for (Element link : links) {
                String href = link.attr("abs:href");
                System.out.println("Печатаем URL ссылки: " + href);

                if (href == null || href.isEmpty() || href.startsWith("tel:") || href.startsWith("mailto")) {
                    continue;
                }

                href = normalizeUrl(href);

                if (shouldIgnoreUrl(href)) {
                    System.out.println("Игнорируем ссылку: " + href);
                    continue;
                }

                //Если ссылка принадлежит домашнему домену
                if (href.contains(homePage)) {
                    //И при этом не просматривали её
                    if (!visitedPages.contains(href)) {
                        //Проверяем ссылку и запускаем обход
                        crawlPage(href);
                    } else {
                        System.out.println("Ссылка уже посещена: " + href);
                    }
                } else {
                    System.out.println("Внешняя ссылка: " + href);
                }
            }
        } catch (IOException e) {
            System.err.println("Ошибка при загрузке страницы: " + url);
            e.printStackTrace();
        }
    }

    private static void checkImage(String image_url, String home_url) {
        try {
            URI uri = new URI(image_url);

            try (CloseableHttpClient client = HttpClientBuilder.create().build();
                 CloseableHttpResponse response = client.execute(new HttpGet(uri))) {

                int statusCode = response.getStatusLine().getStatusCode();
                String message = image_url + " | " + statusCode;
                if (statusCode >= 400) {
                    String errorMessage = home_url + " | " + message;
                    System.out.println(errorMessage);
                    brokenImages.add(errorMessage);
                } else {
                    System.out.println("Рабочая ссылка: " + message);
                    validImages.add(message);
                }
            }
        } catch (URISyntaxException | IOException e) {
            String errorMessage = home_url + " | " + image_url;
            System.err.println(errorMessage);
            brokenImages.add(errorMessage);
        }
    }

    private static boolean shouldIgnoreUrl(String url) {
        if (url == null || url.isEmpty()) {
            return false;
        }

        try {
            URI uri = new URI(url);
            String host = uri.getHost();

            if (host == null) {
                return true;
            }

            // Игнорировать все внешние ссылки
            if (!host.endsWith("sgu.ru")) {
                return true;
            }

            // Игнорировать ссылки на /en
            if (host.equals("www.sgu.ru")) {
                String path = uri.getPath();
                if (path != null && path.startsWith("/en")) {
                    return true;
                }
            }
        } catch (URISyntaxException e) {
            System.err.println("Некорректный URL: " + url);
            return true;
        }

        return false;
    }

    private static String normalizeUrl(String url) {
        try {
            URI uri = new URI(url);
            return new URI(uri.getScheme(), uri.getAuthority(), uri.getPath(), null, null).toString();
        } catch (URISyntaxException e) {
            return url;
        }
    }

    private static void writeToFile(String fileName, List<String> data) {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(fileName))) {
            for (String line : data) {
                writer.write(line);
                writer.newLine();
            }
            System.out.println("Файл " + fileName + " успешно создан.");
        } catch (IOException e) {
            System.err.println("Ошибка записи в файл: " + fileName);
        }
    }

    @AfterAll
    public static void tearDown() {
        System.out.println("=== ОКОНЧАНИЕ ТЕСТОВ ===");
        visitedPages.clear();
        checkedImages.clear();
        validImages.clear();
        brokenImages.clear();
    }
}
