package SGUWebTest_Google.TellMail;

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
import java.util.regex.Pattern;

public class TelMailParsingVisitBrokenDFSTestClass {
    private static Set<String> checkedTelMail = new HashSet<>();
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

        writeToFile("valid_telmail.txt", validLinks);
        writeToFile("broken_telmail.txt", brokenLinks);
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
            //Считываем HTML страницу и помещаем в JSON-документ
            Document document = Jsoup.connect(url)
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

                if (href == null || href.isEmpty()) {
                    continue;
                }

                href = normalizeUrl(href);

                //Если это ссылка на телефон или электронную почту, проверяем её
                if(href.contains("tel:") || href.contains("mailto")) {
                    if(checkedTelMail.contains(href)) {
                        continue;
                    } else {
                        checkLink(href, url);
                        checkedTelMail.add(href);
                    }
                }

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

    private static void checkLink(String file_url, String home_url) {
        //Если ссылка начинается с телефона
        if (file_url.startsWith("tel:")) {
            //Проверяем её
            if (isValidPhone(file_url)) {
                System.out.println("Корректный телефон: " + file_url);
                validLinks.add(file_url);
            } else {
                String errorMessage = "Ошибка на сайте: " + home_url + " | Нерабочая ссылка: " + file_url;
                System.out.println(errorMessage);
                brokenLinks.add(errorMessage);
            }
            //Если ссылка начинается с почты
        } else if (file_url.startsWith("mailto:")) {
            //Проверяем её
            if (isValidEmail(file_url)) {
                System.out.println("Корректный email: " + file_url);
                validLinks.add(file_url);
            } else {
                String errorMessage = "Ошибка на сайте: " + home_url + " | Нерабочая ссылка: " + file_url;
                System.out.println(errorMessage);
                brokenLinks.add(errorMessage);
            }
        }
    }

    private static boolean isValidPhone(String phone) {
        //Проверка формата телефона
        String phoneRegex = "tel:\\+?[0-9]+";
        return Pattern.matches(phoneRegex, phone);
    }

    private static boolean isValidEmail(String email) {
        //Проверка формата email
        String emailRegex = "mailto:[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,6}";
        return Pattern.matches(emailRegex, email);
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