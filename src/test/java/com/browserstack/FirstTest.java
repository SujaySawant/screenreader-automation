package com.browserstack;

import java.net.URL;
import java.time.Duration;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.HashMap;
import java.util.List;
import java.util.Collections;
import java.util.Arrays;
import java.util.ArrayList;

import org.openqa.selenium.MutableCapabilities;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import io.appium.java_client.AppiumBy;
import io.appium.java_client.android.AndroidDriver;
import io.appium.java_client.android.options.UiAutomator2Options;

import com.google.gson.Gson;
import java.lang.reflect.Type;
import com.google.gson.reflect.TypeToken;

import java.io.FileWriter;
import java.io.PrintWriter;

/**
 * Automated Screen Reader Accessibility Testing for Android Apps
 *
 * This class provides comprehensive accessibility testing by enabling TalkBack,
 * navigating through all focusable elements, and generating detailed reports
 * about the screen reader experience.
 */
public class FirstTest {

    // Constants
    private static final int INITIAL_WAIT_TIMEOUT = 30;
    private static final int GESTURE_SLEEP_MS = 2500;
    private static final int SPOKEN_OUTPUT_SLEEP_MS = 2000;
    private static final int ITERATION_SLEEP_MS = 1000;

    private AndroidDriver driver;
    private ScreenReaderUtils screenReader;

    @BeforeMethod(alwaysRun = true)
    public void setUp() throws Exception {
        MutableCapabilities capabilities = new UiAutomator2Options();
        driver = new AndroidDriver(new URL("http://127.0.0.1:4723/wd/hub"), capabilities);
        System.out.println("✅ Appium driver initialized.");
    }

    @AfterMethod(alwaysRun = true)
    public void tearDown() throws Exception {
        if (screenReader != null) {
            screenReader.disableScreenReader();
        }
        if (driver != null) {
            driver.quit();
            System.out.println("✅ Appium driver quit.");
        }
    }

    /**
     * Screen Reader Utility Class
     *
     * Handles all TalkBack interactions including enabling/disabling,
     * gesture execution, and spoken output capture.
     */
    public static class ScreenReaderUtils {
        private final AndroidDriver driver;
        private final Gson gson = new Gson();
        private boolean isScreenReaderEnabled = false;

        // System messages that should be filtered out from meaningful content
        private static final List<String> SYSTEM_MESSAGES = Arrays.asList(
            "TalkBack on", "TalkBack off",
            "New gestures in TalkBack",
            "Tap to learn how to use TalkBack faster with new gestures",
            "New alpha update available",
            "Tap to download",
            "Screen reader on", "Screen reader off"
        );

        public ScreenReaderUtils(AndroidDriver driver) {
            this.driver = driver;
        }

        /**
         * Enables TalkBack screen reader
         */
        public void enableScreenReader() {
            try {
                driver.executeScript("browserstack_executor: {\"action\":\"screenReader\",\"arguments\":{\"enable\":\"true\"}}");
                isScreenReaderEnabled = true;
                Thread.sleep(3000); // Increased to 3 seconds to allow TalkBack to fully initialize
                System.out.println("✅ TalkBack enabled.");
            } catch (Exception e) {
                System.err.println("❌ Failed to enable screen reader: " + e.getMessage());
            }
        }

        /**
         * Disables TalkBack screen reader
         */
        public void disableScreenReader() {
            try {
                driver.executeScript("browserstack_executor: {\"action\":\"screenReader\",\"arguments\":{\"enable\":\"false\"}}");
                isScreenReaderEnabled = false;
                System.out.println("✅ TalkBack disabled.");
            } catch (Exception e) {
                System.err.println("❌ Failed to disable screen reader: " + e.getMessage());
            }
        }

        /**
         * Activates the current app to bring it to foreground
         * This ensures the app is ready for screen reader interaction
         */
        public void activateApp() {
            try {
                driver.activateApp(driver.getCurrentPackage());
                Thread.sleep(1500);
                System.out.println("✅ App activated and brought to foreground.");
            } catch (Exception e) {
                System.err.println("❌ Failed to activate app: " + e.getMessage());
            }
        }

        /**
         * Sets the device orientation to portrait mode
         * This ensures consistent testing conditions
         */
        public void setPortraitOrientation() {
            try {
                driver.rotate(org.openqa.selenium.ScreenOrientation.PORTRAIT);
                Thread.sleep(1500);
                System.out.println("✅ Device orientation set to portrait mode.");
            } catch (Exception e) {
                System.err.println("❌ Failed to set portrait orientation: " + e.getMessage());
            }
        }

        /**
         * Performs a TalkBack gesture and returns the response for parsing
         *
         * @param gesture The gesture to perform (e.g., "navigate_next")
         * @return Response object containing element information
         */
        public Object performGestureWithResponse(String gesture) {
            try {
                Object response = driver.executeScript(
                    "browserstack_executor: {\"action\":\"screenReaderGesture\",\"arguments\":{\"gesture\":\"" + gesture + "\"}}"
                );
                Thread.sleep(GESTURE_SLEEP_MS);
                return response;
            } catch (Exception e) {
                System.err.println("❌ Failed to perform gesture: " + e.getMessage());
                return null;
            }
        }

        /**
         * Captures the spoken output from TalkBack for a specific element
         *
         * @param resourceId The Android resource ID of the element
         * @return Filtered meaningful spoken content
         */
        public String captureSpokenOutput(String resourceId) {
            if (!isScreenReaderEnabled) return "";

            try {
                Map<String, Object> executorArgs = createSpokenOutputRequest(resourceId);
                Object rawOutput = driver.executeScript("browserstack_executor: " + gson.toJson(executorArgs));

                System.out.println("Raw spoken output: " + rawOutput.toString());

                return parseSpokenOutput(rawOutput);

            } catch (Exception e) {
                System.err.println("❌ Exception in captureSpokenOutput: " + e.getMessage());
                return "";
            }
        }

        /**
         * Creates the request object for capturing spoken output
         */
        private Map<String, Object> createSpokenOutputRequest(String resourceId) {
            Map<String, Object> executorArgs = new HashMap<>();
            executorArgs.put("action", "screenReaderSpokenDescription");

            Map<String, String> innerArgs = new HashMap<>();
            innerArgs.put("resourceId", resourceId == null || resourceId.isEmpty() ? "null" : resourceId);
            executorArgs.put("arguments", innerArgs);

            return executorArgs;
        }

        /**
         * Parses the raw spoken output response and extracts meaningful content
         */
        private String parseSpokenOutput(Object rawOutput) {
            if (rawOutput == null || rawOutput.toString().isEmpty()) {
                System.out.println("⚠️ No spoken output received.");
                return "";
            }

            Type type = new TypeToken<Map<String, Object>>() {}.getType();
            Map<String, Object> parsed = gson.fromJson(rawOutput.toString(), type);
            Object spokenData = parsed.get("spoken_description");

            if (spokenData instanceof List) {
                List<String> spokenList = (List<String>) spokenData;
                Collections.reverse(spokenList);
                return filterMeaningfulSpokenContent(spokenList);
            }

            return "";
        }

        /**
         * Filters out system messages and returns meaningful spoken content
         */
        private String filterMeaningfulSpokenContent(List<String> spokenList) {
            if (spokenList == null || spokenList.isEmpty()) return "";

            for (String spoken : spokenList) {
                if (spoken == null) continue;

                String trimmed = spoken.trim();
                if (trimmed.isEmpty()) continue;

                // Skip generic non-informative words
                if (isGenericWord(trimmed)) continue;

                // Skip known system messages
                if (isSystemMessage(trimmed)) continue;

                return trimmed;
            }

            return "";
        }

        private boolean isGenericWord(String text) {
            return text.equalsIgnoreCase("button") || text.equalsIgnoreCase("selected");
        }

        private boolean isSystemMessage(String text) {
            return SYSTEM_MESSAGES.stream()
                .anyMatch(msg -> text.toLowerCase().contains(msg.toLowerCase()));
        }
    }

    /**
     * Data class to hold element information extracted from navigate_next response
     */
    public static class ElementInfo {
        public String resourceId = "";
        public String text = "";
        public String className = "";
        public String bounds = "";
        public String elementKey = "";
        public String spokenOutput = "";

        public String getUniqueKey() {
            return resourceId + "|" + text + "|" + className + "|" + bounds + "|" + spokenOutput;
        }

        public boolean isEmpty() {
            return resourceId.isEmpty() && text.isEmpty() && className.isEmpty();
        }
    }

    /**
     * Main accessibility test that navigates through all elements until cycle is detected
     */
    @Test
    public void captureFirstScreenAccessibilityInfo() throws Exception {
        initializeTest();

        Set<String> visitedElements = new HashSet<>();
        int stepCount = 0;
        List<String[]> reportRows = initializeCsvReport();

        System.out.println("\n--- Navigating until element is repeated ---\n");

        while (true) {
            stepCount++;
            System.out.println("Step " + stepCount + ":");
            ElementInfo elementInfo = performNavigationStep();

            // Capture spoken output BEFORE checking for duplicates since it's part of the unique key
            captureSpokenOutputForElement(elementInfo);

            // Update element key with spoken output included
            elementInfo.elementKey = elementInfo.getUniqueKey();

            if (shouldStopNavigation(stepCount, visitedElements, elementInfo)) {
                break;
            }

            visitedElements.add(elementInfo.elementKey);
            addToReport(reportRows, stepCount, elementInfo);

            Thread.sleep(ITERATION_SLEEP_MS);
        }

        finalizeTesting(visitedElements, stepCount, reportRows);
    }

    /**
     * Initialize the test environment and screen reader
     */
    private void initializeTest() throws InterruptedException {
        screenReader = new ScreenReaderUtils(driver);
        screenReader.enableScreenReader();
        screenReader.setPortraitOrientation(); // Set portrait mode for consistency
        Thread.sleep(2000);
    }

    /**
     * Wait for the initial screen to load with focusable elements
     */
    private void waitForInitialScreen() {
        try {
            new WebDriverWait(driver, Duration.ofSeconds(INITIAL_WAIT_TIMEOUT)).until(
                ExpectedConditions.presenceOfElementLocated(
                    AppiumBy.xpath("//*[@clickable='true' or @focusable='true']")
                )
            );
        } catch (Exception e) {
            System.err.println("⚠️ No clickable/focusable elements found; proceeding anyway.");
        }
    }

    /**
     * Initialize CSV report with headers
     */
    private List<String[]> initializeCsvReport() {
        List<String[]> reportRows = new ArrayList<>();
        reportRows.add(new String[] {
            "Step", "Resource ID", "Text", "Class Name", "Bounds", "Spoken Output", "Element Key"
        });
        return reportRows;
    }

    /**
     * Perform a single navigation step and extract element information
     */
    private ElementInfo performNavigationStep() {
        Object response = screenReader.performGestureWithResponse("navigate_next");
        try {
            Thread.sleep(GESTURE_SLEEP_MS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return parseNavigationResponse(response);
    }

    private ElementInfo performNavigatePreviousStep() {
        Object response = screenReader.performGestureWithResponse("navigate_previous");
        try {
            Thread.sleep(GESTURE_SLEEP_MS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return parseNavigationResponse(response);
    }

    /**
     * Parse the response from navigate_next gesture into ElementInfo
     */
    private ElementInfo parseNavigationResponse(Object response) {
        ElementInfo elementInfo = new ElementInfo();

        if (response == null) {
            System.out.println("  ⚠️ Null response from navigate_next");
            elementInfo.elementKey = "NULL_RESPONSE_STEP_" + System.nanoTime();
            return elementInfo;
        }

        try {
            Type mapType = new TypeToken<Map<String, Object>>() {}.getType();
            Map<String, Object> responseMap = screenReader.gson.fromJson(response.toString(), mapType);

            if (responseMap != null && responseMap.containsKey("element_description")) {
                Map<String, Object> elementDesc = (Map<String, Object>) responseMap.get("element_description");
                parseElementDescription(elementDesc, elementInfo);
            } else {
                handleMissingElementDescription(responseMap, elementInfo);
            }
        } catch (Exception e) {
            handleParsingError(response, elementInfo, e);
        }

        printElementDetails(elementInfo);
        return elementInfo;
    }

    /**
     * Parse element description from the response
     */
    private void parseElementDescription(Map<String, Object> elementDesc, ElementInfo elementInfo) {
        if (elementDesc != null) {
            System.out.println("    🔍 Full element description keys: " + elementDesc.keySet());
            System.out.println("    🔍 Full element description: " + elementDesc);

            elementInfo.resourceId = extractStringValue(elementDesc, "resourceId");
            elementInfo.text = extractStringValue(elementDesc, "text");
            elementInfo.className = extractStringValue(elementDesc, "className");
            elementInfo.bounds = extractBoundsValue(elementDesc);
            elementInfo.elementKey = elementInfo.getUniqueKey();
        } else {
            System.out.println("  ⚠️ elementDesc is null");
            elementInfo.elementKey = "NULL_ELEMENT_DESC_" + System.nanoTime();
        }
    }

    /**
     * Extract bounds information from element description
     */
    private String extractBoundsValue(Map<String, Object> elementDesc) {
        if (!elementDesc.containsKey("bounds")) {
            System.out.println("    ⚠️ No bounds key found in element description");
            return "";
        }

        Object boundsObj = elementDesc.get("bounds");
        System.out.println("    📍 Raw bounds object: " + boundsObj + " (type: " + (boundsObj != null ? boundsObj.getClass().getSimpleName() : "null") + ")");

        if (boundsObj instanceof Map) {
            Map<String, Object> boundsMap = (Map<String, Object>) boundsObj;
            System.out.println("    📍 Bounds map contents: " + boundsMap);

            String left = String.valueOf(boundsMap.getOrDefault("left", "0"));
            String top = String.valueOf(boundsMap.getOrDefault("top", "0"));
            String right = String.valueOf(boundsMap.getOrDefault("right", "0"));
            String bottom = String.valueOf(boundsMap.getOrDefault("bottom", "0"));

            String boundsStr = left + "," + top + "," + right + "," + bottom;
            System.out.println("    📍 Formatted bounds: " + boundsStr);
            return boundsStr;
        }

        String boundsStr = String.valueOf(boundsObj);
        System.out.println("    📍 Bounds as string: " + boundsStr);
        return boundsStr;
    }

    /**
     * Extract string value from map, handling null values
     */
    private String extractStringValue(Map<String, Object> map, String key) {
        if (!map.containsKey(key)) return "";

        String value = String.valueOf(map.get(key));
        return "null".equals(value) ? "" : value;
    }

    /**
     * Handle case where element_description is missing from response
     */
    private void handleMissingElementDescription(Map<String, Object> responseMap, ElementInfo elementInfo) {
        System.out.println("  ⚠️ No element_description found in response");
        System.out.println("  Raw response: " + responseMap);
        elementInfo.elementKey = "NO_ELEMENT_DESC_" + System.nanoTime();
    }

    /**
     * Handle parsing errors
     */
    private void handleParsingError(Object response, ElementInfo elementInfo, Exception e) {
        System.err.println("  ❌ Failed to parse response: " + e.getMessage());
        System.out.println("  Raw response string: " + response.toString());
        elementInfo.elementKey = "ERROR_STEP_" + System.nanoTime();
    }

    /**
     * Print element details to console
     */
    private void printElementDetails(ElementInfo elementInfo) {
        System.out.println("  Element Description:");
        System.out.println("    resourceId: " + (elementInfo.resourceId.isEmpty() ? "[none]" : elementInfo.resourceId));
        System.out.println("    text: " + (elementInfo.text.isEmpty() ? "[none]" : elementInfo.text));
        System.out.println("    className: " + (elementInfo.className.isEmpty() ? "[none]" : elementInfo.className));
        System.out.println("    bounds: " + (elementInfo.bounds.isEmpty() ? "[none]" : elementInfo.bounds));
        System.out.println("  Generated element key: '" + elementInfo.elementKey + "'");
    }

    /**
     * Determine if navigation should stop based on cycle detection
     */
    private boolean shouldStopNavigation(int stepCount, Set<String> visitedElements, ElementInfo elementInfo) {
        if (visitedElements.contains(elementInfo.elementKey)) {
            System.out.println("🔁 Element repeated! Stopping navigation.");
            System.out.println("  Repeated element key: " + elementInfo.elementKey);
            return true;
        }
        return false;
    }

    /**
     * Capture spoken output for the current element
     */
    private void captureSpokenOutputForElement(ElementInfo elementInfo) throws InterruptedException {
        Thread.sleep(SPOKEN_OUTPUT_SLEEP_MS);

        if (!elementInfo.resourceId.isEmpty()) {
            elementInfo.spokenOutput = screenReader.captureSpokenOutput(elementInfo.resourceId);
        } else {
            elementInfo.spokenOutput = screenReader.captureSpokenOutput("");
        }

        System.out.println("  Spoken Output: \"" + elementInfo.spokenOutput + "\"");
        System.out.println("------------------------------------");
    }

    /**
     * Add current element information to CSV report
     */
    private void addToReport(List<String[]> reportRows, int stepCount, ElementInfo elementInfo) {
        reportRows.add(new String[] {
            String.valueOf(stepCount),
            elementInfo.resourceId.isEmpty() ? "[none]" : elementInfo.resourceId,
            elementInfo.text.isEmpty() ? "[none]" : elementInfo.text,
            elementInfo.className.isEmpty() ? "[none]" : elementInfo.className,
            elementInfo.bounds.isEmpty() ? "[none]" : elementInfo.bounds,
            elementInfo.spokenOutput.isEmpty() ? "[none]" : elementInfo.spokenOutput,
            elementInfo.elementKey
        });
    }

    /**
     * Finalize testing by generating report and cleanup
     */
    private void finalizeTesting(Set<String> visitedElements, int stepCount, List<String[]> reportRows) {
        printSummary(visitedElements, stepCount);
        generateCsvReport(reportRows);
        screenReader.disableScreenReader();
    }

    /**
     * Print navigation summary
     */
    private void printSummary(Set<String> visitedElements, int stepCount) {
        System.out.println("\n--- Navigation Complete ---");
        System.out.println("Total elements visited: " + visitedElements.size());
        System.out.println("Total navigation steps: " + stepCount);
    }

    /**
     * Generate and save CSV report
     */
    private void generateCsvReport(List<String[]> reportRows) {
        String csvFilePath = "src/test/resources/screenreader_testing_report.csv";

        try (PrintWriter writer = new PrintWriter(new FileWriter(csvFilePath))) {
            for (String[] row : reportRows) {
                writer.println(String.join(",", quoteFields(row)));
            }
            System.out.println("📁 Screen reader report saved: " + csvFilePath);
        } catch (Exception e) {
            System.err.println("❌ Failed to write CSV report: " + e.getMessage());
        }
    }

    /**
     * Quote CSV fields to handle commas and quotes properly
     */
    private String[] quoteFields(String[] fields) {
        String[] quoted = new String[fields.length];
        for (int i = 0; i < fields.length; i++) {
            quoted[i] = "\"" + fields[i].replace("\"", "\"\"") + "\"";
        }
        return quoted;
    }
}
