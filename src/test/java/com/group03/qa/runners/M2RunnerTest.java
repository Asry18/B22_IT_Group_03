package com.group03.qa.runners;

import org.junit.platform.suite.api.ConfigurationParameter;
import org.junit.platform.suite.api.IncludeEngines;
import org.junit.platform.suite.api.SelectClasspathResource;
import org.junit.platform.suite.api.Suite;

import static io.cucumber.junit.platform.engine.Constants.GLUE_PROPERTY_NAME;

/**
 * JUnit 5 Platform Suite runner for Module M2 (Admin Plant Management).
 * Ends with *Test so Maven Surefire discovers it automatically.
 */
@Suite
@IncludeEngines("cucumber")
@SelectClasspathResource("features/m2_plants")
@ConfigurationParameter(key = GLUE_PROPERTY_NAME, value = "com.group03.qa")
public class M2RunnerTest {
}
