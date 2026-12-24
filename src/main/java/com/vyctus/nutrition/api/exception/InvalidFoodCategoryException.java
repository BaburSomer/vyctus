package com.vyctus.nutrition.api.exception;

/**
 * Thrown when a food category is unknown or disabled in the nutrition module.
 */
public class InvalidFoodCategoryException extends IllegalArgumentException {

	private static final long serialVersionUID = 1L;

	private final String foodCategory;

	public InvalidFoodCategoryException(String foodCategory) {
		super("Invalid food category: " + foodCategory);
		this.foodCategory = foodCategory;
	}

	public String getFoodCategory() {
		return foodCategory;
	}
}
