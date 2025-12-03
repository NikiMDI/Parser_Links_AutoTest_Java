package SGUWebTest_Google.head;

import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClientBuilder;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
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

public class ParsingVisitBrokenLinksDFSTestCLass {
    //Список посещенных страниц
    private static Set<String> visitedPages = new HashSet<>();
    //Список корректных ссылок
    private static List<String> validLinks = new ArrayList<>();
    //Список сломанных ссылок
    private static List<String> brokenLinks = new ArrayList<>();
    //Ссылка на главную страницу
    private static final String homePage = "https://www.sgu.ru/";
    

    @BeforeAll
    public static void setUp() {
        // Инициализация перед выполнением всех тестов
        System.out.println("=== НАЧАЛО ТЕСТОВ ===");
        visitedPages.clear();
        validLinks.clear();
        brokenLinks.clear();
    }

    @Test
    public void VisitBrokenLinksDFS() {
        System.out.println("=== ЗАПУСК ОБХОДА СТРАНИЦ ===");
        crawlPage(homePage);

        writeToFile("valid_links.txt", validLinks);
        writeToFile("broken_links.txt", brokenLinks);
    }

    private static void crawlPage(String url) {
        //Если страница была просмотрена, пропускаем
        if (visitedPages.contains(url)) {
            System.out.println("Страница уже посещена: " + url);
            return;
        }

        //Помечаем страницу как посещенную
        visitedPages.add(url);
        System.out.println("\n=== ОБХОД СТРАНИЦЫ === : " + url);

        try {
            Document document = Jsoup.connect(url)
                    .timeout(10_000)
                    .followRedirects(true)
                    .ignoreHttpErrors(true)
                    .get();
            //Формируем список ссылок
            Elements links = document.select("a[href]");

            //Идем по ссылкам
            for (Element link : links) {
                //Формируем ссылку ввиде строки
                String href = link.attr("abs:href");
                System.out.println("Печатаем URL: " + href);

                if (href == null || href.isEmpty() || href.startsWith("tel:") || href.startsWith("mailto")) {
                    continue;
                }

                href = normalizeUrl(href);

                if (shouldIgnoreUrl(href)) {
                    System.out.println("Игнорируем ссылку: " + href);
                    continue;
                }

                if (href.endsWith(".pdf") || href.endsWith(".doc") || href.endsWith(".docx") || href.endsWith(".xls") || href.endsWith(".xlsx") || href.endsWith(".pptx") || href.endsWith(".mp4") || href.endsWith(".p7s")) {
                    continue;
                }

                if(isImageUrl(href)){
                    continue;
                }

                //Если ссылка принадлежит домашнему домену
                if (href.contains(homePage)) {
                    //И при этом не просматривали её
                    if (!visitedPages.contains(href)) {
                        //Проверяем ссылку и запускаем обход
                        checkLink(href, url);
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

    private static void checkLink(String file_url, String home_url) {
        try {
            // Формируем объект ссылки
            URI uri = new URI(file_url);

            //Со стороны клиента делаем запрос на сервер и формируем ответ.
            try (CloseableHttpClient client = HttpClientBuilder.create().build();
                 CloseableHttpResponse response = client.execute(new HttpGet(uri))) {

                //Считываем полученный статус запроса на сервер
                int statusCode = response.getStatusLine().getStatusCode();
                String message = file_url + " | " + statusCode;
                if (statusCode >= 400) {
                    String errorMessage = home_url + " | " + message;
                    System.out.println(errorMessage);
                    brokenLinks.add(errorMessage);
                } else {
                    System.out.println("Рабочая ссылка: " + message);
                    validLinks.add(message);
                }
            }
        } catch (URISyntaxException | IOException e) {
            String errorMessage = home_url + " | " + file_url;
            System.err.println(errorMessage);
            brokenLinks.add(errorMessage);
        }
    }

    private static boolean isImageUrl(String url) {
        // Удаляем параметры запроса, если они есть
        int queryIndex = url.indexOf('?');
        if (queryIndex != -1) {
            url = url.substring(0, queryIndex);
        }

        // Проверяем расширение файла
        return url.matches("(?i).*\\.(jpg|jpeg|png|gif|bmp|svg)$");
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
            // Удаляем параметры запроса
            String normalizedUrl = new URI(uri.getScheme(), uri.getAuthority(), uri.getPath(), null, null).toString();
            return normalizedUrl;
        } catch (URISyntaxException e) {
            return url; // Возвращаем исходный URL в случае ошибки
        }
    }

    //Метод для записи результатов в файл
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
        // Очистка после выполнения всех тестов
        System.out.println("=== ОКОНЧАНИЕ ТЕСТОВ ===");
        visitedPages.clear();
        validLinks.clear();
        brokenLinks.clear();
    }
}