package archfixture.r10.bad;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PublicLogger {

	public static final Logger log = LoggerFactory.getLogger(PublicLogger.class);

	public void act() {
		log.info("Done");
	}
}
