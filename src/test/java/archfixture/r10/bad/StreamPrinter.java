package archfixture.r10.bad;

public class StreamPrinter {

	public void out() {
		System.out.println("Done");
	}

	public void err() {
		System.err.println("Failed");
	}

	public void stackTrace(Exception e) {
		e.printStackTrace();
	}
}
