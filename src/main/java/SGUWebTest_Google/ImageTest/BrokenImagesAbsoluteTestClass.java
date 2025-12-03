package SGUWebTest_Google.ImageTest;

import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.impl.client.CloseableHttpClient;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;

import org.apache.http.impl.client.HttpClientBuilder;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;

import org.apache.http.client.methods.HttpGet;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class BrokenImagesAbsoluteTestClass {
    //Объявляем переменную типа драйвер
    public static WebDriver driver;
    //Ссылка на главную страницу
    private final String homePage = "https://www.sgu.ru/";

    //Предварительно инициализируем драйвер
    @BeforeAll
    public static void setUP() {
        System.setProperty("webdriver.chrome.driver", "C:\\Users\\Nikita\\IdeaProjects\\Diplom\\chromedriver-win32\\chromedriver.exe");
        driver = new ChromeDriver();
    }

    @Test
    public void brokenImagesTest() {
        //Список сломанных ссылок
        List<String> brokenImages = new ArrayList<String>();
        //Список нормальных ссылок
        List<String> validImages = new ArrayList<>();

        //Делаем размер окна максимального размера
        driver.manage().window().maximize();
        //Задержка для загрузки окна
        driver.manage().timeouts().implicitlyWait(5, TimeUnit.SECONDS);
        //Открываем главную страницу
        driver.get(homePage);

        try {
            //Формируем список ссылок на изображения
            List<WebElement> image_list = driver.findElements(By.tagName("img"));

            //Идем по ссылкам
            for (WebElement image : image_list) {
                //Формируем ссылку ввиде строки
                String image_url = image.getAttribute("src");

                if (image_url != null && !image_url.isEmpty()) {

                    //Со стороны клиента делаем запрос на сервер и формируем ответ.
                    CloseableHttpClient client = HttpClientBuilder.create().build();
                    CloseableHttpResponse response = client.execute(new HttpGet(image_url));

                    //Считываем полученный статус запроса на сервер
                    int statusCode = response.getStatusLine().getStatusCode();
                    if (statusCode >= 400) {
                        String errorMessage = image_url + " не работает (код: " + statusCode + ")";
                        System.out.println(errorMessage);
                        brokenImages.add(errorMessage);
                    } else {
                        String validMessage = image_url + " работает (код: " + statusCode + ")";
                        System.out.println(validMessage);
                        validImages.add(validMessage);
                    }
                }
            }
        }catch (Exception e){
            e.printStackTrace();
            System.out.println(e.getMessage());
        }
        writeToFile("valid_images.txt", validImages);
        writeToFile("broken_images.txt", brokenImages);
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
