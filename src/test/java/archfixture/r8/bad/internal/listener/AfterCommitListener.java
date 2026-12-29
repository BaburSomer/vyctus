package archfixture.r8.bad.internal.listener;

import org.springframework.transaction.event.TransactionalEventListener;

public class AfterCommitListener {

	@TransactionalEventListener
	public void onEvent(String event) {
	}
}
