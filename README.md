# Screenreader Automation

This project automates screenreader testing for Android applications using BrowserStack and Java. It provides automated test scripts to validate accessibility features and generate reports for screenreader compatibility.

Learn more about BrowserStack Screenreader Automation:
- [Screen Reader Automation](https://www.browserstack.com/docs/app-accessibility/screen-reader-automation)
- [Get Started with Screen Reader Automation](https://www.browserstack.com/docs/app-accessibility/screen-reader-automation/get-started-with-screen-reader-automation)

## Features
- Automated screenreader testing for Android apps
- Integration with BrowserStack
- Generates detailed accessibility reports
- Sample test included for Wikipedia app

## Prerequisites
- Java (JDK 8 or above)
- Maven
- BrowserStack account

## Setup
1. Clone this repository:
   ```sh
   git clone <repo-url>
   ```
2. Navigate to the project directory:
   ```sh
   cd screenreader-automation
   ```
3. Configure your BrowserStack credentials in `browserstack.yml`.
4. Place your APK file in the project root (e.g., `WikipediaSample.apk`).

## Running Tests
Run the following command to execute the tests:
```sh
mvn clean test
```

## Test Reports
- Test results and accessibility reports are generated in the `target/surefire-reports/` directory.
- CSV and HTML reports are available for review.

## Project Structure
- `src/test/java/com/browserstack/FirstTest.java`: Sample test script
- `src/test/resources/screenreader_testing_report.csv`: Accessibility report
- `browserstack.yml`: BrowserStack configuration
- `WikipediaSample.apk`: Sample APK for testing

## License
This project is licensed under the MIT License.
