package nl.donuthud.client;

/** The four kinds of money movement the HUD tracks. */
public enum Kind {
	RECEIVED("Payment received", true),
	SENT("Payment sent", false),
	SOLD("Sold", true),
	BOUGHT("Bought", false);

	public final String title;
	public final boolean positive;

	Kind(String title, boolean positive) {
		this.title = title;
		this.positive = positive;
	}
}
