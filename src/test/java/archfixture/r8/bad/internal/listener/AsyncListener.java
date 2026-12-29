package archfixture.r8.bad.internal.listener;

import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;

public class AsyncListener {

	@Async
	@EventListener
	public void onEvent(String event) {
	}
}
