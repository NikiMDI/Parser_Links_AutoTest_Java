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
import org.openqa.selenium.WebDriver;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.*;

public class ParsingVisitBrokenLinksBFSTestClass {
    //Объявляем переменную типа драйвер
    public static WebDriver driver;
    //Список посещенных страниц
    private static Set<String> visitedPages = new HashSet<String>();
    //Очередь URL
    private static Queue<String> queue = new LinkedList<>();
    //Список корректных ссылок
    private static List<String> validLinks = new ArrayList<String>();
    //Список сломанных ссылок
    private static List<String> brokenLinks = new ArrayList<String>();
    //Ссылка на главную страницу
    private static final String homePage = "https://www.sgu.ru/struktura/computersciences";

    @BeforeAll
    public static void setUp() {
        // Инициализация перед выполнением всех тестов
        System.out.println("=== НАЧАЛО ТЕСТОВ ===");
        visitedPages.clear();
        validLinks.clear();
        brokenLinks.clear();
    }

    @Test
    public void VisitBrokenLinksBFS() {
        System.out.println("=== ЗАПУСК ОБХОДА СТРАНИЦ ===");
        crawlPage(homePage);

        writeToFile("valid_links2.txt", validLinks);
        writeToFile("broken_links2.txt", brokenLinks);
    }

    private static void crawlPage(String url) {
        //Добавляем начальную страницу в очередь
        queue.add(url);
        //Сразу помечаем как посещенную
        visitedPages.add(url);

        while (!queue.isEmpty()) {
            //Извлекаем ссылку на страницу из очереди
            String currentUrl = queue.poll();
            System.out.println("\n=== ОБХОД СТРАНИЦЫ === : " + currentUrl);

            try {
                //Считываем HTML страницу и помещаем в JSON-документ
                Document document = Jsoup.connect(currentUrl)
                        .timeout(10_000)
                        .followRedirects(true)
                        .ignoreHttpErrors(true)
                        .get();
                //Формируем список ссылок
                Elements links = document.select("a[href]");

                //Идем по ссылкам
                for (Element link : links) {
                    //Формируем страницу ввиде строки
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

                    if (href.endsWith(".pdf") || href.endsWith(".doc") || href.endsWith(".docx") ||
                            href.endsWith(".xls") || href.endsWith(".xlsx") || href.endsWith(".pptx") ||
                            href.endsWith(".mp4") || href.endsWith(".p7s")) {
                        continue;
                    }

                    if(isImageUrl(href)){
                        continue;
                    }

                    //Если ссылка принадлежит домашнему домену
                    if (href.contains(homePage)) {
                        //Проверяем, не посещали ли мы уже эту страницу
                        if (!visitedPages.contains(href)) {
                            //Помечаем как посещенную ДО добавления в очередь
                            visitedPages.add(href);
                            //Проверяем ссылку и добавляем её в очередь
                            checkLink(href, currentUrl);
                            queue.add(href);
                        } else {
                            System.out.println("Ссылка уже посещена: " + href);
                        }
                    } else {
                        System.out.println("Внешняя ссылка: " + href);
                    }
                }
            } catch (IOException e) {
                System.err.println("Ошибка при загрузке страницы: " + currentUrl);
                e.printStackTrace();
            }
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
                String message = file_url + " (код: " + statusCode + ")";
                if (statusCode >= 400) {
                    String errorMessage = "Ошибка на сайте: " + home_url + " | Нерабочая ссылка: " + message;
                    System.out.println(errorMessage);
                    brokenLinks.add(errorMessage);
                } else {
                    System.out.println("Рабочая ссылка: " + message);
                    validLinks.add(message);
                }
            }
        } catch (URISyntaxException e) {
            String errorMessage = "Ошибка на сайте: " + home_url + " | Некорректный URL: " + file_url;
            System.err.println(errorMessage);
            brokenLinks.add(errorMessage);
        } catch (IOException e) {
            String errorMessage = "Ошибка на сайте: " + home_url + " | Ошибка при проверке ссылки: " + file_url;
            System.err.println(errorMessage);
            brokenLinks.add(errorMessage);
            e.printStackTrace();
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
            // Удаляем параметры запроса
            String normalizedUrl = new URI(uri.getScheme(), uri.getAuthority(), uri.getPath(), null, null).toString();
            return normalizedUrl;
        } catch (URISyntaxException e) {
            return url; // Возвращаем исходный URL в случае ошибки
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
