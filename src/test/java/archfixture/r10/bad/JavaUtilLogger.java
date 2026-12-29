package archfixture.r10.bad;

import java.util.logging.Logger;

public class JavaUtilLogger {

	private static final Logger log = Logger.getLogger("fixture");

	public void act() {
		log.info("Done");
	}
}
