package archfixture.r10.bad;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class OtherNameLogger {

	private static final Logger LOGGER = LoggerFactory.getLogger(OtherNameLogger.class);

	public void act() {
		LOGGER.info("Done");
	}
}
