package SGUWebTest_Google.ImageTest;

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

public class BrokenImagesRelativeTestClass {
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
    public void brokenImagesTest2() {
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

        try{
            //Формируем список ссылок на картинки
            List<WebElement> image_list = driver.findElements(By.tagName("img"));

            //Идем по ссылкам
            for(WebElement image : image_list){

                //Проверяем, что картинка работает
                if(image != null){
                    if(image.getAttribute("naturalWidth").equals("0")){
                        String errorMessage = image + " не работает ";
                        System.out.println(errorMessage);
                        brokenImages.add(errorMessage);
                    }
                    else{
                        String validMessage = image+ " работает ";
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
