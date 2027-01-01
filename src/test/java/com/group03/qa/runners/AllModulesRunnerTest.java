package com.group03.qa.runners;

import org.junit.platform.suite.api.ConfigurationParameter;
import org.junit.platform.suite.api.IncludeEngines;
import org.junit.platform.suite.api.SelectClasspathResource;
import org.junit.platform.suite.api.Suite;

import static io.cucumber.junit.platform.engine.Constants.GLUE_PROPERTY_NAME;

/**
 * Combined JUnit 5 Platform Suite runner for all Group 03 modules (M1-M6).
 * Used when Jenkins runs MODULE_TAG=all so all modules write into a single Cucumber JSON report.
 */
@Suite
@IncludeEngines("cucumber")
@SelectClasspathResource("features")
@ConfigurationParameter(key = GLUE_PROPERTY_NAME, value = "com.group03.qa")
public class AllModulesRunnerTest {
}
