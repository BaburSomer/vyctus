package archfixture.r10.bad;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class InstanceLogger {

	private final Logger log = LoggerFactory.getLogger(InstanceLogger.class);

	public void act() {
		log.info("Done");
	}
}
