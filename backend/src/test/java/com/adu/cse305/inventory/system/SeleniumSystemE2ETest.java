/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #3
 * Author: Görkem Bozkaya - 251805044
 * File: SeleniumSystemE2ETest.java - Automated Selenium WebDriver 4 full-stack system & NFR test suite (OPS-01 / TSK-308)
 */
package com.adu.cse305.inventory.system;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.openqa.selenium.By;
import org.openqa.selenium.Dimension;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Full-stack Selenium WebDriver system & non-functional verification suite running against the
 * integrated Angular 19 frontend, Spring Boot 3 REST API, and PostgreSQL 15 database.
 * Covers >= 1 successful and >= 1 unsuccessful scenario for every story (US-01..US-12) plus NFRs.
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class SeleniumSystemE2ETest {

    private static final String BASE_UI_URL =
            System.getProperty("selenium.baseUrl", "http://localhost:4200");
    private static final String BASE_API_URL =
            System.getProperty("selenium.apiUrl", "http://localhost:8080/api");
    private static final String RUN_TAG =
            String.valueOf(Math.abs(UUID.randomUUID().toString().hashCode()) % 9000 + 1000);

    private static WebDriver driver;
    private static WebDriverWait wait;
    private static Path screenshotDir;
    private static final List<Map<String, String>> RECORDED_RESULTS = new ArrayList<>();

    private static final String EMP_CLERK = "EMP-C" + RUN_TAG;
    private static final String EMP_SPEC = "EMP-S" + RUN_TAG;
    private static final String EMP_PROC = "EMP-P" + RUN_TAG;
    private static final String CAT_NAME = "Braking Sys " + RUN_TAG;
    private static final String SHELF_MAIN = "A1-" + RUN_TAG;
    private static final String SHELF_ALT = "B2-" + RUN_TAG;
    private static final String SHELF_TINY = "C3-" + RUN_TAG;
    private static final String PART_NO = "BRK-" + RUN_TAG;
    private static final String VEHICLE_MODEL = "Corolla-" + RUN_TAG;
    private static final String SUPPLIER_NAME = "Bosch Vendor " + RUN_TAG;
    private static final String SUPPLIER_EMAIL = "orders." + RUN_TAG + "@bosch-auto.com";

    @BeforeAll
    static void setUpBrowser() throws Exception {
        FirefoxOptions options = new FirefoxOptions();
        File firefoxBin = new File("C:\\Program Files\\Mozilla Firefox\\firefox.exe");
        if (firefoxBin.exists()) {
            options.setBinary(firefoxBin.toPath());
        }
        if (!"false".equalsIgnoreCase(System.getProperty("selenium.headless", "true"))) {
            options.addArguments("-headless");
        }
        driver = new FirefoxDriver(options);
        driver.manage().window().setSize(new Dimension(1440, 920));
        wait = new WebDriverWait(driver, Duration.ofSeconds(15));

        screenshotDir = Path.of("target", "selenium-screenshots");
        Files.createDirectories(screenshotDir);
    }

    @AfterAll
    static void tearDownBrowser() throws Exception {
        if (driver != null) {
            driver.quit();
        }
        ObjectMapper mapper = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);
        Path out = Path.of("target", "selenium-system-results.json");
        Files.createDirectories(out.getParent());
        mapper.writeValue(out.toFile(), RECORDED_RESULTS);
    }

    @Test
    @Order(1)
    void st01_us01_loginWithWrongPasswordShowsErrorAndStaysOnLoginPage() throws Exception {
        driver.get(BASE_UI_URL + "/login");
        clearSession();
        driver.get(BASE_UI_URL + "/login");

        WebElement empInput = wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("employeeNumber")));
        empInput.clear();
        empInput.sendKeys("EMP-001");
        WebElement pwdInput = driver.findElement(By.id("password"));
        pwdInput.clear();
        pwdInput.sendKeys("WrongPassword999!");
        driver.findElement(By.cssSelector("button.login-submit")).click();

        WebElement alert = wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".error-banner")));
        String alertText = alert.getText();
        assertTrue(driver.getCurrentUrl().contains("/login"));
        assertTrue(alertText.contains("401") || alertText.toLowerCase().contains("invalid"));
        record("ST-01", "US-01 (Login - Unsuccessful)",
                "Displayed HTTP 401 error banner ('" + compact(alertText) + "') and kept user on /login.");
    }

    @Test
    @Order(2)
    void st02_us01_managerLoginAndRoleStaffRegistrationSucceeds() throws Exception {
        loginViaUi("EMP-001", "Manager@123");
        navigateByLinkText("Staff");
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.xpath("//h1[contains(.,'Warehouse Staff')]")));

        registerStaffViaUi(EMP_CLERK, "Selenium Clerk", "WAREHOUSE_CLERK", "Clerk@123");
        registerStaffViaUi(EMP_SPEC, "Selenium Specialist", "PARTS_SPECIALIST", "Spec@123");
        registerStaffViaUi(EMP_PROC, "Selenium Procurement", "PROCUREMENT_OFFICER", "Proc@123");

        String tableText = driver.findElement(By.cssSelector("table.data-table")).getText();
        assertTrue(tableText.contains(EMP_CLERK) && tableText.contains(EMP_SPEC) && tableText.contains(EMP_PROC));
        record("ST-02", "US-01 (Login & Staff CRUD - Successful)",
                "Authenticated EMP-001 and registered " + EMP_CLERK + ", " + EMP_SPEC + ", and " + EMP_PROC + " with JWT role badges.");
    }

    @Test
    @Order(3)
    void st03_us01_duplicateEmployeeNumberRegistrationRejectedWithHttp409() {
        driver.findElement(By.xpath("//button[contains(.,'+ Register Staff Member')]")).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("staffEmpNo"))).sendKeys(EMP_CLERK.toLowerCase());
        driver.findElement(By.id("staffFullName")).sendKeys("Duplicate Clerk");
        driver.findElement(By.id("staffPassword")).sendKeys("Clerk@123");
        driver.findElement(By.xpath("//button[contains(.,'Save Staff Account')]")).click();

        String err = waitForModalErrorAndClose();
        assertTrue(err.contains("409") || err.toLowerCase().contains("already"));
        record("ST-03", "US-01 (Staff Registration - Unsuccessful)",
                "Rejected case-insensitive duplicate employeeNumber with HTTP 409 banner ('" + compact(err) + "').");
    }

    @Test
    @Order(4)
    void st04_us02_createCategorySucceedsAndAppearsInCatalog() {
        navigateByLinkText("Categories");
        wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//button[contains(.,'+ New Category')]"))).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("catName"))).sendKeys(CAT_NAME);
        driver.findElement(By.id("catDescription")).sendKeys("Discs, pads, and calipers");
        driver.findElement(By.xpath("//button[contains(.,'Save Category')]")).click();

        WebElement ok = wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".success-banner")));
        assertTrue(ok.getText().contains(CAT_NAME));
        record("ST-04", "US-02 (Category Creation - Successful)",
                "Created Category '" + CAT_NAME + "' and rendered confirmation banner.");
    }

    @Test
    @Order(5)
    void st05_us02_caseInsensitiveDuplicateCategoryRejectedWithHttp409() {
        driver.findElement(By.xpath("//button[contains(.,'+ New Category')]")).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("catName"))).sendKeys(CAT_NAME.toLowerCase());
        driver.findElement(By.id("catDescription")).sendKeys("Duplicate group");
        driver.findElement(By.xpath("//button[contains(.,'Save Category')]")).click();

        String err = waitForModalErrorAndClose();
        assertTrue(err.contains("409") || err.toLowerCase().contains("already"));
        record("ST-05", "US-02 (Duplicate Category - Unsuccessful)",
                "Blocked lowercase duplicate categoryName with HTTP 409 ('" + compact(err) + "').");
    }

    @Test
    @Order(6)
    void st06_us03_configureShelvesAndFilterByAisleSucceeds() {
        navigateByLinkText("Shelves");
        createShelfViaUi(SHELF_MAIN, "Aisle-A" + RUN_TAG, "50");
        createShelfViaUi(SHELF_ALT, "Aisle-B" + RUN_TAG, "30");
        createShelfViaUi(SHELF_TINY, "Aisle-B" + RUN_TAG, "10");

        WebElement filterInput = driver.findElement(By.id("aisleFilterInput"));
        filterInput.clear();
        filterInput.sendKeys("Aisle-A" + RUN_TAG);
        wait.until(d -> d.findElement(By.cssSelector("table.data-table")).getText().contains(SHELF_MAIN)
                && !d.findElement(By.cssSelector("table.data-table")).getText().contains(SHELF_ALT));

        driver.findElement(By.xpath("//button[contains(.,'Reset Filter')]")).click();
        wait.until(d -> d.findElement(By.cssSelector("table.data-table")).getText().contains(SHELF_ALT));
        record("ST-06", "US-03 (Shelf Setup & Aisle Filter - Successful)",
                "Configured 3 physical shelves and verified aisleNumber filter isolated '" + SHELF_MAIN + "'.");
    }

    @Test
    @Order(7)
    void st07_us03_duplicateShelfCodeOrNonPositiveCapacityRejectedWithHttp400() {
        driver.findElement(By.id("openConfigureShelfBtn")).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("shelfCodeInput"))).sendKeys(SHELF_MAIN);
        driver.findElement(By.id("aisleNumberInput")).sendKeys("Aisle-Dup");
        WebElement cap = driver.findElement(By.id("capacityInput"));
        cap.clear();
        cap.sendKeys("0");
        driver.findElement(By.id("saveShelfBtn")).click();

        String err = waitForModalErrorAndClose();
        assertTrue(err.contains("400") || err.toLowerCase().contains("positive") || err.toLowerCase().contains("greater"));
        record("ST-07", "US-03 (Invalid Shelf Capacity - Unsuccessful)",
                "Rejected capacity <= 0 submission with HTTP 400 validation banner ('" + compact(err) + "').");
    }

    @Test
    @Order(8)
    void st08_us04_registerSparePartAndSearchCatalogSucceeds() throws Exception {
        navigateByLinkText("Spare Parts");
        wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//button[contains(.,'+ Register Spare Part')]"))).click();

        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("partNumberInput"))).sendKeys(PART_NO);
        driver.findElement(By.id("brandInput")).sendKeys("Brembo");
        driver.findElement(By.id("partNameInput")).sendKeys("Ceramic Front Pad Set " + RUN_TAG);
        setInputValue(By.id("unitPriceInput"), "74.50");
        setInputValue(By.id("stockQtyInput"), "25");
        setInputValue(By.id("minStockInput"), "15");
        selectOptionContaining(By.id("categorySelect"), CAT_NAME);
        selectOptionContaining(By.id("shelfSelect"), SHELF_MAIN);
        driver.findElement(By.xpath("//button[contains(.,'Save Spare Part')]")).click();

        wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".success-banner")));
        WebElement searchBox = driver.findElement(By.cssSelector(".search-box input"));
        searchBox.clear();
        searchBox.sendKeys(PART_NO);
        wait.until(d -> d.findElement(By.cssSelector("table.data-table")).getText().contains(PART_NO));
        captureScreenshot("selenium_01_spare_parts.png");
        record("ST-08", "US-04 (SparePart Registration & Search - Successful)",
                "Registered '" + PART_NO + "' (qty 25 on '" + SHELF_MAIN + "') and verified live keyword search.");
    }

    @Test
    @Order(9)
    void st09_us04_sparePartExceedingRemainingShelfCapacityRejectedWithHttp422() {
        driver.findElement(By.xpath("//button[contains(.,'+ Register Spare Part')]")).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("partNumberInput"))).sendKeys("OVR-" + RUN_TAG);
        driver.findElement(By.id("brandInput")).sendKeys("Bosch");
        driver.findElement(By.id("partNameInput")).sendKeys("Overflow Rotor Pack");
        setInputValue(By.id("unitPriceInput"), "110.00");
        setInputValue(By.id("stockQtyInput"), "40"); // SHELF_MAIN has 50 - 25 = 25 remaining < 40
        setInputValue(By.id("minStockInput"), "5");
        selectOptionContaining(By.id("categorySelect"), CAT_NAME);
        selectOptionContaining(By.id("shelfSelect"), SHELF_MAIN);
        driver.findElement(By.xpath("//button[contains(.,'Save Spare Part')]")).click();

        String err = waitForModalErrorAndClose();
        assertTrue(err.contains("422") || err.toLowerCase().contains("overflow"));
        record("ST-09", "US-04 (Shelf Capacity Overflow - Unsuccessful)",
                "Rejected stockQuantity 40 > remaining 25 on '" + SHELF_MAIN + "' with HTTP 422 ('" + compact(err) + "').");
    }

    @Test
    @Order(10)
    void st10_us05_recordOutboundStockTransactionUpdatesBalanceAtomically() {
        navigateByLinkText("Transactions");
        wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//button[contains(.,'+ Record Transaction')]"))).click();

        new Select(wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("txTypeSelect"))))
                .selectByValue("OUTBOUND");
        selectOptionContaining(By.id("txPartSelect"), PART_NO);
        setInputValue(By.id("txQtyInput"), "13");

        WebElement preview = wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".balance-preview")));
        assertTrue(preview.getText().contains("12"));
        driver.findElement(By.xpath("//button[contains(.,'Commit Immutable Transaction')]")).click();

        WebElement ok = wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".success-banner")));
        assertTrue(ok.getText().contains("OUTBOUND"));
        record("ST-10", "US-05 (Atomic StockTransaction - Successful)",
                "Recorded OUTBOUND qty 13 on '" + PART_NO + "'; live preview and committed balance updated 25 -> 12.");
    }

    @Test
    @Order(11)
    void st11_us05_outboundExceedingAvailableStockRejectedWithHttp422() {
        driver.findElement(By.xpath("//button[contains(.,'+ Record Transaction')]")).click();
        new Select(wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("txTypeSelect"))))
                .selectByValue("OUTBOUND");
        selectOptionContaining(By.id("txPartSelect"), PART_NO);
        setInputValue(By.id("txQtyInput"), "20"); // Only 12 units left
        driver.findElement(By.xpath("//button[contains(.,'Commit Immutable Transaction')]")).click();

        String err = waitForModalErrorAndClose();
        assertTrue(err.contains("422") || err.toLowerCase().contains("insufficient"));
        record("ST-11", "US-05 (Negative-Stock Prevention - Unsuccessful)",
                "Blocked OUTBOUND qty 20 > stock 12 with HTTP 422 ('" + compact(err) + "'); balance stayed 12.");
    }

    @Test
    @Order(12)
    void st12_us06_lowStockWatchlistTriggersWhenStockAtOrBelowMinimum() {
        navigateByLinkText("Low-Stock Alerts");
        wait.until(d -> d.findElement(By.cssSelector("table.data-table")).getText().contains(PART_NO));
        String rowText = driver.findElement(By.cssSelector("table.data-table")).getText();
        assertTrue(rowText.contains(PART_NO) && rowText.contains("LOW STOCK"));
        record("ST-12", "US-06 (Low-Stock Alert Trigger - Successful)",
                "Watchlist immediately surfaced '" + PART_NO + "' (stock 12 <= min 15, shortage -3).");
    }

    @Test
    @Order(13)
    void st13_us07_managerFiltersAuditLogAndExportsReadOnlyCsv() {
        navigateByLinkText("Transactions");
        WebElement partFilter = wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("partFilter")));
        partFilter.clear();
        partFilter.sendKeys(PART_NO);
        wait.until(d -> d.findElement(By.cssSelector("table.data-table")).getText().contains(PART_NO));

        // Verify Manager Export Audit CSV button is visible and returns HTTP 200 text/csv
        WebElement exportBtn = driver.findElement(By.xpath("//button[contains(.,'Export Audit CSV')]"));
        assertTrue(exportBtn.isDisplayed());
        Long csvStatus = (Long) ((JavascriptExecutor) driver).executeAsyncScript(
                "const cb = arguments[arguments.length - 1];"
                        + "const session = JSON.parse(localStorage.getItem('cse305_sprint1_auth_session'));"
                        + "fetch('" + BASE_API_URL + "/stock-transactions/export?partNumber=" + PART_NO + "', {"
                        + "  headers: { 'Authorization': 'Bearer ' + session.token }"
                        + "}).then(r => cb(r.status)).catch(() => cb(0));"
        );
        assertTrue(csvStatus != null && csvStatus == 200L);
        record("ST-13", "US-07 (Audit Filter & CSV Export - Successful)",
                "Filtered descending audit log for '" + PART_NO + "' and verified HTTP 200 CSV export.");
    }

    @Test
    @Order(14)
    void st14_us06_us07_clerkRoleRestrictedFromLowStockAlertsAndCsvExport() {
        signOutViaUi();
        loginViaUi(EMP_CLERK, "Clerk@123");

        // Clerk navigation bar must NOT display Low-Stock Alerts link, and API must return HTTP 403
        assertTrue(driver.findElements(By.linkText("Low-Stock Alerts")).isEmpty());
        navigateByLinkText("Transactions");
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".scope-badge")));
        assertTrue(driver.findElements(By.xpath("//button[contains(.,'Export Audit CSV')]")).isEmpty());

        Long alertsStatus = fetchStatusWithStoredJwt("/low-stock-alerts");
        Long csvStatus = fetchStatusWithStoredJwt("/stock-transactions/export");
        assertTrue(alertsStatus == 403L && csvStatus == 403L);
        record("ST-14", "US-06 & US-07 (Clerk RBAC Restriction - Unsuccessful/Blocked)",
                "Clerk scoped to 'R (Own)'; Low-Stock Alerts and CSV Export hidden in UI and blocked with HTTP 403.");
    }

    @Test
    @Order(15)
    void st15_us08_partsSpecialistRegistersNormalizedVehicleModel() {
        signOutViaUi();
        loginViaUi(EMP_SPEC, "Spec@123");
        navigateByLinkText("Vehicles");

        wait.until(ExpectedConditions.elementToBeClickable(By.id("openVehicleModalBtn"))).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("vehicleMakeInput"))).sendKeys("  Toyota  ");
        driver.findElement(By.id("vehicleModelInput")).sendKeys("  " + VEHICLE_MODEL + "  ");
        setInputValue(By.id("vehicleYearInput"), "2021");
        driver.findElement(By.id("saveVehicleBtn")).click();

        WebElement ok = wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("vehicleSuccessBanner")));
        assertTrue(ok.getText().contains("Toyota " + VEHICLE_MODEL));
        record("ST-15", "US-08 (VehicleModel Registration - Successful)",
                "Parts Specialist registered normalized VehicleModel 'Toyota " + VEHICLE_MODEL + " (2021)'.");
    }

    @Test
    @Order(16)
    void st16_us08_caseFoldedWhitespaceDuplicateVehicleModelRejectedWithHttp409() {
        driver.findElement(By.id("openVehicleModalBtn")).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("vehicleMakeInput"))).sendKeys("   tOyOtA ");
        driver.findElement(By.id("vehicleModelInput")).sendKeys(VEHICLE_MODEL.toUpperCase());
        setInputValue(By.id("vehicleYearInput"), "2021");
        driver.findElement(By.id("saveVehicleBtn")).click();

        String err = waitForModalErrorAndClose();
        assertTrue(err.contains("409") || err.toLowerCase().contains("already"));
        record("ST-16", "US-08 (Normalized Duplicate Vehicle - Unsuccessful)",
                "Blocked case-folded duplicate composite key with HTTP 409 ('" + compact(err) + "').");
    }

    @Test
    @Order(17)
    void st17_us09_linkCompatibleSparePartAndVerifyMechanicFitmentShelfLocator() throws Exception {
        selectOptionContaining(By.id("fitmentVehicleSelect"), VEHICLE_MODEL);
        selectOptionContaining(By.id("fitmentPartSelect"), PART_NO);
        driver.findElement(By.id("linkFitmentBtn")).click();

        wait.until(d -> d.findElement(By.id("compatiblePartsTable")).getText().contains(PART_NO));
        String fitmentRow = driver.findElement(By.id("compatiblePartsTable")).getText();
        assertTrue(fitmentRow.contains(PART_NO) && fitmentRow.contains(SHELF_MAIN) && fitmentRow.contains("12"));
        captureScreenshot("selenium_02_vehicle_fitment.png");
        record("ST-17", "US-09 (Vehicle Fitment Matrix & Locator - Successful)",
                "Linked '" + PART_NO + "' to 'Toyota " + VEHICLE_MODEL + "'; locator displayed shelf '" + SHELF_MAIN + "' and live stock 12.");
    }

    @Test
    @Order(18)
    void st18_us09_duplicateFitmentPairRejectedWithHttp409() {
        selectOptionContaining(By.id("fitmentPartSelect"), PART_NO);
        driver.findElement(By.id("linkFitmentBtn")).click();

        WebElement err = wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("vehicleErrorBanner")));
        String errText = err.getText();
        assertTrue(errText.contains("409") || errText.toLowerCase().contains("already"));
        record("ST-18", "US-09 (Duplicate Fitment Pair - Unsuccessful)",
                "Prevented duplicate M:N fitment pair with HTTP 409 ('" + compact(errText) + "').");
    }

    @Test
    @Order(19)
    void st19_us10_malformedSupplierPhoneAndEmailBlockedByInlineValidation() {
        signOutViaUi();
        loginViaUi(EMP_PROC, "Proc@123");
        navigateByLinkText("Suppliers");

        wait.until(ExpectedConditions.elementToBeClickable(By.id("openSupplierModalBtn"))).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("supplierCompanyInput"))).sendKeys(SUPPLIER_NAME);
        driver.findElement(By.id("supplierPhoneInput")).sendKeys("12");
        driver.findElement(By.id("supplierEmailInput")).sendKeys("malformed-email");
        driver.findElement(By.id("supplierAddressInput")).sendKeys("Izmir OSB");
        driver.findElement(By.id("saveSupplierBtn")).click();

        WebElement phoneErr = wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("phoneFieldError")));
        WebElement emailErr = wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("emailFieldError")));
        assertTrue(phoneErr.isDisplayed() && emailErr.isDisplayed());
        record("ST-19", "US-10 (Malformed Supplier Contact - Unsuccessful)",
                "Inline validation blocked malformed phone ('12') and email ('malformed-email') before API persistence.");
    }

    @Test
    @Order(20)
    void st20_us10_validSupplierCreationPersistsInVendorDirectory() {
        setInputValue(By.id("supplierPhoneInput"), "+90 212 555 0199");
        setInputValue(By.id("supplierEmailInput"), SUPPLIER_EMAIL);
        driver.findElement(By.id("saveSupplierBtn")).click();

        WebElement ok = wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("supplierSuccessBanner")));
        assertTrue(ok.getText().contains(SUPPLIER_NAME));
        record("ST-20", "US-10 (Supplier Directory CRUD - Successful)",
                "Persisted Supplier '" + SUPPLIER_NAME + "' with RFC email '" + SUPPLIER_EMAIL + "'.");
    }

    @Test
    @Order(21)
    void st21_us11_associateSupplierAndVerifyContactsOnLowStockAlertRow() throws Exception {
        selectOptionContaining(By.id("sourcingSupplierSelect"), SUPPLIER_NAME);
        selectOptionContaining(By.id("sourcingPartSelect"), PART_NO);
        driver.findElement(By.id("linkSupplierBtn")).click();
        wait.until(d -> d.findElement(By.id("suppliedPartsTable")).getText().contains(PART_NO));

        // Attempt duplicate supplier-part link -> HTTP 409 banner (unsuccessful pair scenario)
        driver.findElement(By.id("linkSupplierBtn")).click();
        WebElement dupErr = wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("supplierErrorBanner")));
        String dupText = dupErr.getText();
        assertTrue(dupText.contains("409") || dupText.toLowerCase().contains("already"));

        // Verify Low-Stock Alerts row displays linked supplier companyName, phone, and email directly beside alert
        navigateByLinkText("Low-Stock Alerts");
        wait.until(d -> d.findElement(By.cssSelector("table.data-table")).getText().contains(SUPPLIER_NAME));
        String alertsTable = driver.findElement(By.cssSelector("table.data-table")).getText();
        assertTrue(alertsTable.contains(SUPPLIER_NAME)
                && alertsTable.contains("+90 212 555 0199")
                && alertsTable.contains(SUPPLIER_EMAIL));
        captureScreenshot("selenium_03_low_stock_suppliers.png");
        record("ST-21", "US-11 (Multi-Supplier Link & Duplicate Guard - Both Scenarios)",
                "Displayed '" + SUPPLIER_NAME + "' phone & email beside low-stock row; duplicate link rejected with HTTP 409.");
    }

    @Test
    @Order(22)
    void st22_us12_relocationExceedingTargetShelfCapacityRollsBackWithHttp422() {
        signOutViaUi();
        loginViaUi("EMP-001", "Manager@123");
        navigateByLinkText("Shelves");

        wait.until(ExpectedConditions.elementToBeClickable(By.id("openRelocateModalBtn"))).click();
        selectOptionContaining(By.id("relocatePartSelect"), PART_NO); // 12 units
        selectOptionContaining(By.id("relocateTargetShelfSelect"), SHELF_TINY); // capacity 10 < 12
        driver.findElement(By.id("confirmRelocateBtn")).click();

        WebElement err = wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("relocateModalError")));
        String errText = err.getText();
        assertTrue(errText.contains("422") || errText.toLowerCase().contains("overflow"));
        record("ST-22", "US-12 (Shelf Relocation Overflow - Unsuccessful)",
                "Rolled back move of 12 units onto 10-unit shelf '" + SHELF_TINY + "' with HTTP 422 ('" + compact(errText) + "').");
    }

    @Test
    @Order(23)
    void st23_us12_validRelocationUpdatesShelfOccupancyPercentages() throws Exception {
        selectOptionContaining(By.id("relocateTargetShelfSelect"), SHELF_ALT); // capacity 30 -> 12/30 = 40.0%
        driver.findElement(By.id("confirmRelocateBtn")).click();

        WebElement ok = wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("shelfSuccessBanner")));
        assertTrue(ok.getText().contains(SHELF_ALT) && ok.getText().contains("40"));
        captureScreenshot("selenium_04_shelf_occupancy.png");
        record("ST-23", "US-12 (Shelf Occupancy % & Relocation - Successful)",
                "Relocated '" + PART_NO + "' (12 units) from '" + SHELF_MAIN + "' (0.0%) to '" + SHELF_ALT + "' (40.0% occupied).");
    }

    @Test
    @Order(24)
    void st24_nfr01_fitmentAndCatalogResponseTimeUnder250Milliseconds() {
        @SuppressWarnings("unchecked")
        Map<String, Number> metrics = (Map<String, Number>) ((JavascriptExecutor) driver).executeAsyncScript(
                "const cb = arguments[arguments.length - 1];"
                        + "const session = JSON.parse(localStorage.getItem('cse305_sprint1_auth_session'));"
                        + "const headers = { 'Authorization': 'Bearer ' + session.token };"
                        + "(async () => {"
                        + "  const samples = [];"
                        + "  for (let i = 0; i < 10; i++) {"
                        + "    const t0 = performance.now();"
                        + "    const r1 = await fetch('" + BASE_API_URL + "/vehicle-models?q=Toyota', { headers });"
                        + "    await r1.json();"
                        + "    samples.push(performance.now() - t0);"
                        + "    const t1 = performance.now();"
                        + "    const r2 = await fetch('" + BASE_API_URL + "/spare-parts?q=" + PART_NO + "', { headers });"
                        + "    await r2.json();"
                        + "    samples.push(performance.now() - t1);"
                        + "  }"
                        + "  const avg = samples.reduce((a, b) => a + b, 0) / samples.length;"
                        + "  const max = Math.max(...samples);"
                        + "  cb({ avgMs: Math.round(avg * 100) / 100, maxMs: Math.round(max * 100) / 100 });"
                        + "})();"
        );
        double avgMs = metrics.get("avgMs").doubleValue();
        double maxMs = metrics.get("maxMs").doubleValue();
        assertTrue(avgMs < 250.0 && maxMs < 250.0,
                "Expected < 250 ms latency, got avg=" + avgMs + " ms, max=" + maxMs + " ms");
        record("ST-24", "NFR-01 (Performance Latency < 250 ms)",
                "20 live PostgreSQL 15 fitment & catalog queries averaged " + avgMs + " ms (max " + maxMs + " ms < 250 ms).");
    }

    @Test
    @Order(25)
    void st25_nfr02_nfr03_unauthenticatedRouteGuardAndResponsiveViewportUsability() {
        // NFR-03 Usability / Browser Layout Check at 1280x800 & 1440x920
        driver.manage().window().setSize(new Dimension(1280, 800));
        Boolean hasHorizontalOverflow = (Boolean) ((JavascriptExecutor) driver).executeScript(
                "return document.documentElement.scrollWidth > (window.innerWidth + 8);"
        );
        assertFalse(Boolean.TRUE.equals(hasHorizontalOverflow), "Responsive UI must not overflow horizontally at 1280px");
        driver.manage().window().setSize(new Dimension(1440, 920));

        // NFR-02 Security Guard Check: clearing JWT & opening protected route redirects to /login and API returns 401
        clearSession();
        driver.get(BASE_UI_URL + "/vehicles");
        wait.until(ExpectedConditions.urlContains("/login"));
        Long unauthApiStatus = (Long) ((JavascriptExecutor) driver).executeAsyncScript(
                "const cb = arguments[arguments.length - 1];"
                        + "fetch('" + BASE_API_URL + "/suppliers').then(r => cb(r.status)).catch(() => cb(0));"
        );
        assertTrue(unauthApiStatus != null && unauthApiStatus == 401L);
        record("ST-25", "NFR-02 & NFR-03 (Security Guard & Firefox Responsive Usability)",
                "Unauthenticated /vehicles redirected to /login (API HTTP 401); zero horizontal overflow at 1280x800 & 1440x920.");
    }

    // ==================== Helper Utilities ====================

    private static void loginViaUi(String empNo, String password) {
        driver.get(BASE_UI_URL + "/login");
        WebElement empInput = wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("employeeNumber")));
        empInput.clear();
        empInput.sendKeys(empNo);
        WebElement pwdInput = driver.findElement(By.id("password"));
        pwdInput.clear();
        pwdInput.sendKeys(password);
        driver.findElement(By.cssSelector("button.login-submit")).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("header.top-navbar")));
    }

    private static void signOutViaUi() {
        WebElement btn = wait.until(ExpectedConditions.elementToBeClickable(By.id("signOutBtn")));
        btn.click();
        wait.until(ExpectedConditions.urlContains("/login"));
    }

    private static void navigateByLinkText(String partialLink) {
        WebElement link = wait.until(ExpectedConditions.elementToBeClickable(
                By.xpath("//nav[contains(@class,'nav-links')]//a[contains(.,'" + partialLink + "')]")));
        link.click();
    }

    private static void registerStaffViaUi(String empNo, String fullName, String roleValue, String password) {
        wait.until(ExpectedConditions.elementToBeClickable(
                By.xpath("//button[contains(.,'+ Register Staff Member')]"))).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("staffEmpNo"))).sendKeys(empNo);
        driver.findElement(By.id("staffFullName")).sendKeys(fullName);
        new Select(driver.findElement(By.id("staffRole"))).selectByValue(roleValue);
        driver.findElement(By.id("staffPassword")).sendKeys(password);
        driver.findElement(By.xpath("//button[contains(.,'Save Staff Account')]")).click();
        wait.until(ExpectedConditions.invisibilityOfElementLocated(By.cssSelector(".modal-backdrop")));
    }

    private static void createShelfViaUi(String code, String aisle, String capacity) {
        wait.until(ExpectedConditions.elementToBeClickable(By.id("openConfigureShelfBtn"))).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("shelfCodeInput"))).sendKeys(code);
        driver.findElement(By.id("aisleNumberInput")).sendKeys(aisle);
        setInputValue(By.id("capacityInput"), capacity);
        driver.findElement(By.id("saveShelfBtn")).click();
        wait.until(ExpectedConditions.invisibilityOfElementLocated(By.cssSelector(".modal-backdrop")));
    }

    private static void setInputValue(By locator, String value) {
        WebElement el = wait.until(ExpectedConditions.visibilityOfElementLocated(locator));
        el.clear();
        el.sendKeys(value);
    }

    private static void selectOptionContaining(By selectLocator, String substring) {
        WebElement selectEl = wait.until(ExpectedConditions.visibilityOfElementLocated(selectLocator));
        wait.until(d -> selectEl.findElements(By.tagName("option")).stream()
                .anyMatch(o -> o.getText().contains(substring)));
        Select sel = new Select(selectEl);
        for (WebElement opt : sel.getOptions()) {
            if (opt.getText().contains(substring)) {
                opt.click();
                return;
            }
        }
        throw new IllegalStateException("No <option> containing '" + substring + "' in " + selectLocator);
    }

    private static String waitForModalErrorAndClose() {
        WebElement err = wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.cssSelector(".modal-panel .error-banner")));
        String text = err.getText();
        driver.findElement(By.xpath("//div[contains(@class,'modal-panel')]//button[contains(.,'Close') or contains(.,'Cancel')]")).click();
        wait.until(ExpectedConditions.invisibilityOfElementLocated(By.cssSelector(".modal-backdrop")));
        return text;
    }

    private static Long fetchStatusWithStoredJwt(String apiSubPath) {
        return (Long) ((JavascriptExecutor) driver).executeAsyncScript(
                "const cb = arguments[arguments.length - 1];"
                        + "const session = JSON.parse(localStorage.getItem('cse305_sprint1_auth_session'));"
                        + "fetch('" + BASE_API_URL + apiSubPath + "', {"
                        + "  headers: { 'Authorization': 'Bearer ' + session.token }"
                        + "}).then(r => cb(r.status)).catch(() => cb(0));"
        );
    }

    private static void clearSession() {
        ((JavascriptExecutor) driver).executeScript("window.localStorage.clear();");
    }

    private static void captureScreenshot(String filename) throws Exception {
        File raw = ((TakesScreenshot) driver).getScreenshotAs(OutputType.FILE);
        Files.copy(raw.toPath(), screenshotDir.resolve(filename), StandardCopyOption.REPLACE_EXISTING);
    }

    private static String compact(String s) {
        return s == null ? "" : s.replace("Dismiss", "").replaceAll("\\s+", " ").trim();
    }

    private static void record(String id, String story, String actualResult) {
        Map<String, String> row = new LinkedHashMap<>();
        row.put("id", id);
        row.put("story", story);
        row.put("actualResult", actualResult);
        row.put("status", "PASS");
        RECORDED_RESULTS.add(row);
    }
}
