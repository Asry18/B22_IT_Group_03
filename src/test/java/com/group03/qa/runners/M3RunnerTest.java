package com.group03.qa.runners;

import org.junit.platform.suite.api.ConfigurationParameter;
import org.junit.platform.suite.api.IncludeEngines;
import org.junit.platform.suite.api.SelectClasspathResource;
import org.junit.platform.suite.api.Suite;

import static io.cucumber.junit.platform.engine.Constants.GLUE_PROPERTY_NAME;

/**
 * JUnit 5 Platform Suite runner for Module M3 (Admin Sales Management).
 * Ends with *Test so Maven Surefire discovers it automatically.
 * Glue is limited to the packages M3 uses: loading all of com.group03.qa currently fails
 * because M2 and M6 both define "I am authenticated as Client via API".
 */
@Suite
@IncludeEngines("cucumber")
@SelectClasspathResource("features/m3_sales")
@ConfigurationParameter(key = GLUE_PROPERTY_NAME, value =
        "com.group03.qa.hooks,com.group03.qa.steps.m2_plants,com.group03.qa.steps.m3_sales")
public class M3RunnerTest {
}
