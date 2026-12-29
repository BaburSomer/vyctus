package archfixture.r8.bad.internal.listener;

import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;

@Async
public class AsyncClassListener {

	@EventListener
	public void onEvent(String event) {
	}
}
