package org.unitego.lobecorp.api.virtue;

public enum VirtueRating {
	I(1), II(30), III(45), IV(65), V(85), EX(101);

	private final int minimum;

	VirtueRating(int minimum) {
		this.minimum = minimum;
	}

	public static VirtueRating of(double points) {
		var ratings = values();
		for (int i = ratings.length - 1; i >= 0; i--) {
			if (points >= ratings[i].minimum) {
				return ratings[i];
			}
		}

		return I;
	}
}
