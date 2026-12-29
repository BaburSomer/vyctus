/**
 * @Autor: 	 Babür Somer
 * @Date:	 29.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.common.logging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.boot.logging.LogLevel;
import org.springframework.boot.logging.LoggingSystem;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RestController;

import com.vyctus.common.logging.fixture.api.service.impl.SampleServiceImpl;
import com.vyctus.common.logging.fixture.internal.listener.SampleListener;

@ExtendWith(OutputCaptureExtension.class)
class MethodLoggingAspectTest {

	private static final String LOGGER = "com.vyctus.common.logging";

	private final LoggingSystem loggingSystem = LoggingSystem.get(getClass().getClassLoader());

	@BeforeEach
	void setUp() {
		loggingSystem.setLogLevel(LOGGER, LogLevel.DEBUG);
	}

	@AfterEach
	void tearDown() {
		loggingSystem.setLogLevel(LOGGER, null);
	}

	@Test
	void shouldLogEnteringAndExitingOfService(CapturedOutput output) {
		assertThat(proxy(new SampleServiceImpl()).greet("Ada")).isEqualTo("Hello Ada");

		assertThat(linesOf(output, "SampleServiceImpl")).hasSize(2).allMatch(line -> line.contains("DEBUG"))
				.satisfiesExactly(line -> assertThat(line).endsWith("entering greet"),
						line -> assertThat(line).endsWith("exiting greet"));
	}

	@Test
	void shouldNotLogParametersAndResult(CapturedOutput output) {
		proxy(new SampleServiceImpl()).greet("Ada");

		assertThat(output.getAll()).contains("greet").doesNotContain("Ada");
	}

	@Test
	void shouldLogTypeButNoMessageOfException(CapturedOutput output) {
		SampleServiceImpl service = proxy(new SampleServiceImpl());

		assertThatThrownBy(() -> service.reject("Ada")).isInstanceOf(IllegalArgumentException.class)
				.hasMessage("Rejected Ada");

		assertThat(linesOf(output, "SampleServiceImpl")).last().asString()
				.endsWith("exiting reject with IllegalArgumentException");
		assertThat(output.getAll()).doesNotContain("Rejected Ada");
	}

	@Test
	void shouldLogEnteringAndExitingOfListener(CapturedOutput output) {
		proxy(new SampleListener()).onSample("event");

		assertThat(output.getAll()).contains("entering onSample", "exiting onSample");
	}

	@Test
	void shouldLogEnteringAndExitingOfControllers(CapturedOutput output) {
		proxy(new PageController()).showPage();
		proxy(new JsonController()).readJson();

		assertThat(output.getAll()).contains("entering showPage", "exiting showPage", "entering readJson",
				"exiting readJson");
	}

	@Test
	void shouldNotLogOtherClasses(CapturedOutput output) {
		proxy(new Helper()).help();

		assertThat(output.getAll()).doesNotContain("help");
	}

	@Test
	void shouldLogNothingWhenDebugIsOff(CapturedOutput output) {
		loggingSystem.setLogLevel(LOGGER, LogLevel.INFO);

		assertThat(proxy(new SampleServiceImpl()).greet("Ada")).isEqualTo("Hello Ada");

		assertThat(output.getAll()).doesNotContain("greet");
	}

	private static List<String> linesOf(CapturedOutput output, String logger) {
		return output.getAll().lines().filter(line -> line.contains(logger)).toList();
	}

	private static <T> T proxy(T target) {
		AspectJProxyFactory factory = new AspectJProxyFactory(target);
		factory.setProxyTargetClass(true);
		factory.addAspect(new MethodLoggingAspect());
		return factory.getProxy();
	}

	@Controller
	static class PageController {

		public String showPage() {
			return "page";
		}
	}

	@RestController
	static class JsonController {

		public String readJson() {
			return "{}";
		}
	}

	static class Helper {

		public void help() {
			// nothing to do
		}
	}
}
