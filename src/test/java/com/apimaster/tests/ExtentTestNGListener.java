package com.apimaster.tests;

import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.reporter.ExtentSparkReporter;
import org.testng.ISuite;
import org.testng.ISuiteListener;
import org.testng.ITestListener;
import org.testng.ITestResult;
import org.testng.ITestContext;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ConcurrentHashMap;

public class ExtentTestNGListener implements ITestListener, ISuiteListener {
    private static ExtentReports extent;
    private static final ConcurrentHashMap<String, ExtentTest> testMap = new ConcurrentHashMap<>();

    private ExtentReports getExtent() {
        if (extent == null) {
            String timestamp = LocalDateTime.now()
                    .format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));

            Path reportPath = Path.of("target", "extent-report",
                    "extent-" + timestamp + ".html");

            ExtentSparkReporter spark = new ExtentSparkReporter(reportPath.toFile());
            spark.config().setReportName("API Test Master Report");

            extent = new ExtentReports();
            extent.attachReporter(spark);
        }
        return extent;
    }

    // ========== SUITE EVENTS ==========

    @Override
    public void onStart(ISuite suite) {
        getExtent();
    }

    @Override
    public void onFinish(ISuite suite) {
        if (extent != null) {
            extent.flush();
        }
    }

    // ========== TEST EVENTS ==========

    @Override
    public void onTestStart(ITestResult result) {
        ExtentTest test = getExtent().createTest(getTestName(result));
        testMap.put(getKey(result), test);
    }

    @Override
    public void onTestSuccess(ITestResult result) {
        ExtentTest test = testMap.get(getKey(result));
        if (test != null) {
            test.pass("Test Passed");
        }
    }

    @Override
    public void onTestFailure(ITestResult result) {
        ExtentTest test = testMap.get(getKey(result));
        if (test != null) {
            test.fail(result.getThrowable());
        }
    }

    @Override
    public void onTestSkipped(ITestResult result) {
        ExtentTest test = testMap.get(getKey(result));
        if (test != null) {
            test.skip("Test Skipped");
        }
    }

    @Override public void onTestFailedButWithinSuccessPercentage(ITestResult result) {}
    @Override public void onStart(ITestContext context) {}
    @Override public void onFinish(ITestContext context) {}

    private String getKey(ITestResult result) {
        return result.getTestClass().getName() + "."
                + result.getMethod().getMethodName();
    }

    private String getTestName(ITestResult result) {
        return result.getTestClass().getName() + "."
                + result.getMethod().getMethodName();
    }
}
