package se.locutus.departuredata;

/**
 * Exception telling something is wrong with SL.
 */
public final class SlApiError extends RuntimeException {

	public SlApiError(String msg) {
		super(msg);
	}

	public static void checkState(boolean condition, String format, Object ... params) {
		if (condition) return;
		throw new SlApiError(String.format(format, params));
	}
	
	private static final long serialVersionUID = 123;

}
