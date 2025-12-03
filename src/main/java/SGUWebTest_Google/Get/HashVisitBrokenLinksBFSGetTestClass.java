package SGUWebTest_Google.Get;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.math.BigInteger;
import java.net.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

public class HashVisitBrokenLinksBFSGetTestClass {
    //Объявляем переменную типа драйвер
    public static WebDriver driver;
    //Хеши посещенных страниц
    private Set<Long> visitedHashes = new HashSet<>();
    //Очередь URL
    private final Queue<String> queue = new LinkedList<>();
    //Список корректных ссылок
    private List<String> validLinks = new ArrayList<String>();
    //Список сломанных ссылок
    private List<String> brokenLinks = new ArrayList<String>();
    //Ссылка на главную страницу
    private final String homePage = "https://www.sgu.ru/struktura/computersciences";
    //Алфавит символов
    private static final int R = 256;
    //Число для предотвращения коллизии
    private static final long Q = longRandomPrime();

    private static long longRandomPrime() {
        return BigInteger.probablePrime(31, new Random()).longValue();
    }

    //Предварительно инициализируем драйвер
    @BeforeAll
    public static void setUP() {
        System.setProperty("webdriver.chrome.driver", "C:\\Users\\Nikita\\IdeaProjects\\Diplom\\chromedriver-win32\\chromedriver.exe");
        driver = new ChromeDriver();
    }

    @Test
    public void HashVisitBrokenLinksBFS(){
        //Делаем размер окна максимального размера
        driver.manage().window().maximize();
        //Задержка для загрузки окна
        driver.manage().timeouts().implicitlyWait(5, TimeUnit.SECONDS);
        //Начинаем с главной страницы

        crawlPage(homePage);

        writeToFile("valid_links.txt", validLinks);
        writeToFile("broken_links.txt", brokenLinks);
    }

    //Хеширование ссылки
    private long hash(String key) {
        long h = 0;
        for(int j = 0; j < key.length(); j++){
            h = (R * h + key.charAt(j)) % Q;
        }
        return h;
    }

    private void crawlPage(String url) {
        driver.manage().timeouts().pageLoadTimeout(20, TimeUnit.SECONDS);
        //Добавляем начальную страницу в очередь
        queue.add(url);
        //Сразу помечаем как посещенную
        long urlh = hash(url);
        visitedHashes.add(urlh);

        //Пока очередь не пуста
        while (!queue.isEmpty()) {
            //Извлекаем ссылку на страницу из очереди
            String currentUrl = queue.poll();
            System.out.println("\n=== ОБХОД СТРАНИЦЫ === : " + currentUrl);

            try {
                //Открываем страницу
                driver.get(currentUrl);
                //Собираем все ссылки по тегу a
                List<WebElement> links = driver.findElements(By.tagName("a"));

                //Идем по ссылкам
                for (WebElement link : links) {
                    //Преобразовываем ссылку в строку
                    String href = link.getAttribute("href");
                    System.out.println(href);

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

                    href = normalizeUrl(href);

                    if (shouldIgnoreUrl(href)) {
                        System.out.println("Игнорируем ссылку: " + href);
                        continue;
                    }
                    //Хешируем ссылку
                    long hrefHash = hash(href);

                    //Если ссылка принадлежит домашнему домену
                    if (href.contains(homePage)) {
                        //И при этом не была просмотрена
                        if (!visitedHashes.contains(hrefHash)) {
                            visitedHashes.add(hrefHash);
                            //Проверяем страницу и добавляем в очередь
                            checkLink(href, currentUrl);
                            queue.add(href);
                        } else {
                            System.out.println("Ссылка уже посещена: " + href);
                        }
                    } else {
                        System.out.println("Внешняя ссылка: " + href);
                    }
                }
            } catch (Exception e) {
                System.out.println("Ошибка при обработке страницы: " + currentUrl);
            }
        }
    }

    private void checkLink(String url, String home_url) {
        try{
            //Инициализируем переменную, для отправки HTTP запроса и получения кода ответа на запрос
            HttpURLConnection huc = (HttpURLConnection) (new URL(url).openConnection());
            //Отключаем авто-редиректы
            huc.setInstanceFollowRedirects(false);
            //Устанавливаем тип запроса GET
            huc.setRequestMethod("GET");
            // 20 секунд на соединение
            huc.setConnectTimeout(20000);
            // 20 секунд на чтение
            huc.setReadTimeout(20000);
            //Устанавливаем фактическое соединение с URL-адресом и отправляем запрос
            huc.connect();
            //Получаем код ответа на запрос
            int respCode = huc.getResponseCode();

            if (respCode == 301 || respCode == 302){
                String redirectUrl = huc.getHeaderField("Location");
                if(normalizeUrl(redirectUrl).equals(normalizeUrl(url))){
                    System.out.println("Зацикленный редикерс: " + url);
                    return;
                }
            }

            String message = url + " (код: " + respCode + ")";
            if (respCode >= 400) {
                String errorMessage = "Ошибка на сайте: " + home_url + " | Нерабочая ссылка: " + message;
                System.out.println(errorMessage);
                brokenLinks.add(errorMessage);
            } else {
                System.out.println("Рабочая ссылка: " + message);
                validLinks.add(message);
            }

        } catch (MalformedURLException e) {
            System.out.println("Некорректный URL: " + url);
        } catch (IOException e) {
            System.out.println("Ошибка соединения с: " + url);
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

    //Проводим нормализацию ссылок, убираем параметры, фрагменты #, sessionID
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
    private void writeToFile(String fileName, List<String> data) {
        try {
            BufferedWriter writer = new BufferedWriter(new FileWriter(fileName));
            for(String line : data){
                writer.write(line);
                writer.newLine();
            }
            writer.close();
            System.out.println("Файл " + fileName + " успешно создан.");
        } catch (IOException e) {
            System.out.println("Ошибка записи в файл: " + fileName);
        }
    }

    //После выполнения теста закрываем браузер
    @AfterAll
    public static void off_open()
    {
        driver.quit();
    }
}
