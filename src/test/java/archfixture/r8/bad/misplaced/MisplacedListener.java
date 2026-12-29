package archfixture.r8.bad.misplaced;

import org.springframework.context.event.EventListener;

public class MisplacedListener {

	@EventListener
	public void onEvent(String event) {
	}
}
