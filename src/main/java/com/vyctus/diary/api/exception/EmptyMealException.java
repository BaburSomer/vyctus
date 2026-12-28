/**
 * @Autor: 	 Babür Somer
 * @Date:	 28.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.diary.api.exception;

/**
 * Thrown when a meal without items is inserted.
 */
public class EmptyMealException extends IllegalArgumentException {

	private static final long serialVersionUID = 1L;

	public EmptyMealException() {
		super("A meal must have at least one item");
	}
}
