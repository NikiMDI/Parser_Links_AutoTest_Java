package SGUWebTest_Google.fileTest;

import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClientBuilder;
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
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class BrokenLinksFileTestClass {
    //Объявляем переменную типа драйвер
    public static WebDriver driver;
    //Ссылка на главную страницу
    private final String homePage = "https://www.sgu.ru/sveden/document";

    //Предварительно инициализируем драйвер
    @BeforeAll
    public static void setUP() {
        System.setProperty("webdriver.chrome.driver", "C:\\Users\\Nikita\\IdeaProjects\\Diplom\\chromedriver-win32\\chromedriver.exe");
        driver = new ChromeDriver();
    }

    @Test
    public void brokenLinksFileTest() {
        //Список сломанных ссылок
        List<String> brokenFile = new ArrayList<String>();
        //Список нормальных ссылок
        List<String> validFile = new ArrayList<>();

        //Делаем размер окна максимального размера
        driver.manage().window().maximize();
        //Задержка для загрузки окна
        driver.manage().timeouts().implicitlyWait(5, TimeUnit.SECONDS);
        //Открываем главную страницу
        driver.get(homePage);

        try {
            //Считываем все ссылки на картинки с главной страницы
            List<WebElement> file_list = driver.findElements(By.tagName("a"));

            //Идем по ссылка
            for (WebElement file : file_list) {
                //Формируем ссылку в виде строки
                String file_url = file.getAttribute("href");

                //Если ссылка корректная и заканчивается на один из форматов файла
                if (file_url != null && (file_url.endsWith(".pdf") || file_url.endsWith(".doc") || file_url.endsWith(".docx"))) {

                    //Формируем со стороны клиента запрос на сервер и формируем ответ
                    CloseableHttpClient client = HttpClientBuilder.create().build();
                    CloseableHttpResponse response = client.execute(new HttpGet(file_url));

                    //Получаем статус запроса со стороны сервера
                    int statusCode = response.getStatusLine().getStatusCode();
                    if (statusCode >= 400) {
                        String errorMessage = file_url + " не работает (код: " + statusCode + ")";
                        System.out.println(errorMessage);
                        brokenFile.add(errorMessage);
                    } else {
                        String validMessage = file_url + " работает (код: " + statusCode + ")";
                        System.out.println(validMessage);
                        validFile.add(validMessage);
                    }
                }
            }
        }catch (Exception e){
            e.printStackTrace();
            System.out.println(e.getMessage());
        }
        writeToFile("valid_files.txt", validFile);
        writeToFile("broken_files.txt", brokenFile);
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
