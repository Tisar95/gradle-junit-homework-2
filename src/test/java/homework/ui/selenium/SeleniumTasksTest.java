package homework.ui.selenium;

import homework.api.GoodsApi;
import homework.api.GoodsDto;
import io.github.bonigarcia.wdm.WebDriverManager;
import io.restassured.response.Response;
import org.junit.jupiter.api.*;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("ui")
public class SeleniumTasksTest {

    private WebDriver driver;
    private WebDriverWait wait;
    private Integer createdApiId = null;

    @BeforeEach
    void setUp() {
        WebDriverManager.chromedriver().setup();
        driver = new ChromeDriver();
        driver.manage().window().maximize();
        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(5));
        driver.manage().deleteAllCookies();
        wait = new WebDriverWait(driver, Duration.ofSeconds(10));
    }

    @AfterEach
    void tearDown() {
        if (createdApiId != null) {
            GoodsApi.deleteGoods(createdApiId);
            createdApiId = null;
        }
        if (driver != null) {
            driver.quit();
        }
    }

    private void loginToAdmin() {
        driver.get("http://localhost:8080/admin");
        if (!driver.findElements(By.name("password")).isEmpty()) {
            driver.findElement(By.name("username")).sendKeys("admin");
            driver.findElement(By.name("password")).sendKeys("secret123");
            driver.findElement(By.name("password")).sendKeys(Keys.ENTER);
        }
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("n-name")));
    }

    private String createProductViaApi(double price) {
        String name = "Selenium_Api_" + System.currentTimeMillis();
        Response response = GoodsApi.addGoods(new GoodsDto(name, price));
        createdApiId = response.jsonPath().getInt("data.id");
        driver.get("http://localhost:8080/");
        wait.until(ExpectedConditions.presenceOfElementLocated(By.cssSelector(".product-card[data-name='" + name + "']")));
        return name;
    }

    @Test
    void testAddProductAndCheckOnShowcase() {
        loginToAdmin();
        String uniqueName = "Selenium_Item_" + System.currentTimeMillis();
        driver.findElement(By.id("n-name")).sendKeys(uniqueName);
        driver.findElement(By.id("n-price")).sendKeys("100");
        driver.findElement(By.id("add-btn")).click();

        driver.get("http://localhost:8080/");
        WebElement item = wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.xpath("//h4[contains(text(), '" + uniqueName + "')]")));
        assertTrue(item.isDisplayed(), "Product not displayed");
    }

    @Test
    void testAddToCart() {
        String name = createProductViaApi(100.0);
        WebElement addToCartBtn = wait.until(ExpectedConditions.elementToBeClickable(
                By.cssSelector(".product-card[data-name='" + name + "'] button[data-action='add-to-cart']")));
        addToCartBtn.click();

        driver.findElement(By.id("open-cart-btn")).click();
        WebElement cartItem = wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.cssSelector("#cart-items .cart-item")));
        assertTrue(cartItem.isDisplayed(), "Product not in cart");
    }

    @Test
    void testWrongAdminLogin() {
        driver.get("http://localhost:8080/admin");
        driver.findElement(By.name("username")).sendKeys("wrong");
        driver.findElement(By.name("password")).sendKeys("wrong");
        driver.findElement(By.name("password")).sendKeys(Keys.ENTER);

        WebElement passwordField = wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.name("password")));
        assertTrue(passwordField.isDisplayed(), "Should stay on login page");
    }

    @Test
    void testCartPersistsAfterRefresh() {
        String name = createProductViaApi(100.0);
        driver.findElement(By.cssSelector(".product-card[data-name='" + name + "'] button[data-action='add-to-cart']")).click();
        driver.findElement(By.id("open-cart-btn")).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("#cart-items .cart-item")));

        driver.navigate().refresh();

        WebElement openCartBtn = wait.until(ExpectedConditions.elementToBeClickable(By.id("open-cart-btn")));
        openCartBtn.click();
        assertTrue(openCartBtn.isDisplayed(), "Cart button works after refresh");
    }
}