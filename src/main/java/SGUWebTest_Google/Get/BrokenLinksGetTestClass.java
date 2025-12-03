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
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.URL;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class BrokenLinksGetTestClass {
    //Объявляем переменную типа драйвер
    public static WebDriver driver;

    //Предварительно инициализируем драйвер
    @BeforeAll
    public static void setUP() {
        System.setProperty("webdriver.chrome.driver", "C:\\Users\\Nikita\\IdeaProjects\\Diplom\\chromedriver-win32\\chromedriver.exe");
        driver = new ChromeDriver();
    }

    @Test
    public void test_brokenlink_get(){
        //Ссылка на главную страницу
        String homePage = "https://www.sgu.ru/";
        //Инициализация переменных
        String url = "";
        HttpURLConnection huc = null;
        int respCode = 200;

        //Делаем размер окна максимального размера
        driver.manage().window().maximize();
        //Задержка для загрузки окна
        driver.manage().timeouts().implicitlyWait(5, TimeUnit.SECONDS);
        //Открываем главную страницу
        driver.get(homePage);

        //Список ссылок на веб-странице
        List<WebElement> links = driver.findElements(By.tagName("a"));
        //Итератор для перемещения по списку
        Iterator<WebElement> it = links.iterator();

        //Список корректных ссылок
        List<String> validLinks = new ArrayList<String>();
        //Список сломанных ссылок
        List<String> brokenLinks = new ArrayList<String>();

        while (it.hasNext()) {
            //Задаем адрес документа, на который следует перейти.
            url = it.next().getAttribute("href");
            System.out.println(url);

            //Проверяем, является ли URL-адрес пустым или нулевым
            if(url == null || url.isEmpty()){
                brokenLinks.add("URL пустой или нулевой: " + url);
                System.out.println("URL-адрес является нулевым или пустым");
                continue;
            }

            if(url.startsWith("tel:") || url.startsWith("mailto")){
                System.out.println("Невозможно проверить: " + url);
                continue;
            }

            //Проверяем, принадлежит ли URL-адрес домашнему домену
            boolean isExternal = !url.startsWith(homePage);

            try {
                //Инициализируем переменную, для отправки HTTP запроса и получения кода ответа на запрос
                huc = (HttpURLConnection)(new URL(url).openConnection());

                //Устанавливаем тип запроса GET
                huc.setRequestMethod("GET");

                //Устанавливаем фактическое соединение с URL-адресом и отправляем запрос
                huc.connect();

                //Получаем код ответа на запрос
                respCode = huc.getResponseCode();

                String message = isExternal ? "(Сторонний домен) " : "(Внутренний домен) ";

                //Проверяем статус ссылки
                if(respCode >= 400){
                    brokenLinks.add("Сломанная ссылка: " + url + " " + message + "(HTTP " + respCode + ")");
                    System.out.println("Сломанная ссылка: " + url + " " + message + "(HTTP " + respCode + ")");
                }
                else{
                    validLinks.add("(Корректная ссылка: " + url + " " + message + "(HTTP " + respCode + ")");
                    System.out.println("(Корректная ссылка: " + url + " " + message + "(HTTP " + respCode + ")");
                }

            } catch (MalformedURLException e){
                brokenLinks.add("Некорректный URL: " + url);
                e.printStackTrace();
            } catch (IOException e) {
                brokenLinks.add("Ошибка соединения: " + url);
                e.printStackTrace();
            }
        }
        writeToFile("valid_links.txt", validLinks);
        writeToFile("broken_links.txt", brokenLinks);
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
