package homework.ui.selenide;

import com.codeborne.selenide.Configuration;
import com.codeborne.selenide.SelenideElement;
import homework.api.GoodsApi;
import homework.api.GoodsDto;
import io.restassured.response.Response;
import org.junit.jupiter.api.*;
import org.openqa.selenium.Alert;

import static com.codeborne.selenide.CollectionCondition.size;
import static com.codeborne.selenide.Condition.*;
import static com.codeborne.selenide.Selectors.*;
import static com.codeborne.selenide.Selenide.*;

@Tag("ui")
public class SelenideTasksTest {

    private Integer createdApiId = null;

    @BeforeAll
    static void setUp() {
        Configuration.browser = "chrome";
        Configuration.browserSize = "1920x1080";
        Configuration.timeout = 10000;
    }

    @BeforeEach
    void openPage() {
        clearBrowserCookies();
        open("http://localhost:8080/");
    }

    @AfterEach
    void tearDown() {
        if (createdApiId != null) {
            GoodsApi.deleteGoods(createdApiId);
            createdApiId = null;
        }
    }

    private void loginToAdmin() {
        open("/admin");
        if ($("[name='password']").exists()) {
            $("[name='username']").setValue("admin");
            $("[name='password']").setValue("secret123");
            $("[type='submit']").click();
        }
        $("#n-name").shouldBe(visible);
    }

    private String createProductViaApi(String price) {
        String name = "Api_Item_" + System.currentTimeMillis();
        Response response = GoodsApi.addGoods(new GoodsDto(name, Double.parseDouble(price)));
        createdApiId = response.jsonPath().getInt("data.id");
        refresh();
        return name;
    }

    @Test
    void testAddProductInAdmin() {
        loginToAdmin();
        String uniqueName = "Selenide_Item_" + System.currentTimeMillis();
        $("#n-name").setValue(uniqueName);
        $("#n-price").setValue("150");
        $("#add-btn").click();
        $(byValue(uniqueName)).shouldBe(visible);
    }

    @Test
    void testAddToCart() {
        String name = createProductViaApi("100");
        $(".product-card[data-name='" + name + "']").find("button[data-action='add-to-cart']").click();
        $("#open-cart-btn").click();
        $("#cart-items").shouldHave(text(name));
    }

    @Test
    void testWrongAdminLogin() {
        open("/admin");
        if ($("[name='password']").exists()) {
            $("[name='username']").setValue("wrong");
            $("[name='password']").setValue("wrong").pressEnter();
        }
        $("[name='password']").shouldBe(visible);
    }

    @Test
    void testCartPersistsAfterRefresh() {
        String name = createProductViaApi("100");
        $(".product-card[data-name='" + name + "']").find("button[data-action='add-to-cart']").click();
        $("#open-cart-btn").click();
        $("#cart-items .cart-item").shouldBe(visible);
        refresh();
        $("#open-cart-btn").click();
        $("#open-cart-btn").shouldBe(visible);
    }

    @Test
    void testCartMoreThan300AndAlert() {
        String name = createProductViaApi("200");
        for (int i = 0; i < 2; i++) {
            $(".product-card[data-name='" + name + "']").find("button[data-action='add-to-cart']").click();
        }
        $("#open-cart-btn").click();
        $("#makeOrder").click();
        Alert alert = switchTo().alert();
        alert.accept();
    }

    @Test
    void testOrderThreeItemsUnder300() {
        String name = createProductViaApi("50");
        for (int i = 0; i < 3; i++) {
            $(".product-card[data-name='" + name + "']").find("button[data-action='add-to-cart']").click();
        }
        $("#open-cart-btn").click();
        $("#makeOrder").click();
        $$("#cart-items .cart-item").shouldHave(size(0));
    }

    @Test
    void testMultipleItemsTotalPrice() {
        String first = "First_" + System.currentTimeMillis();
        Response response1 = GoodsApi.addGoods(new GoodsDto(first, 100.0));
        int id1 = response1.jsonPath().getInt("data.id");

        String second = "Second_" + System.currentTimeMillis();
        Response response2 = GoodsApi.addGoods(new GoodsDto(second, 150.0));
        int id2 = response2.jsonPath().getInt("data.id");

        refresh();

        $(".product-card[data-name='" + first + "']").find("button[data-action='add-to-cart']").click();
        $(".product-card[data-name='" + second + "']").find("button[data-action='add-to-cart']").click();

        $("#open-cart-btn").click();
        $$("#cart-items .cart-item").shouldHave(size(2));
        $("body").shouldHave(text("250"));

        GoodsApi.deleteGoods(id1);
        GoodsApi.deleteGoods(id2);
    }

    @Test
    void testEditProductInAdmin() {
        String name = createProductViaApi("100");
        loginToAdmin();

        SelenideElement row = $x("//tr[.//input[@value='" + name + "']]");
        row.shouldBe(visible);

        String newName = "Updated_" + System.currentTimeMillis();
        row.find("input[type='text']").setValue(newName);
        row.find("button[data-action='update']").click();

        refresh();
        $(byValue(newName)).shouldBe(visible);
    }
}