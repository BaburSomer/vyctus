/**
 * @Autor: 	 Babür Somer
 * @Date:	 28.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.diary.api.exception;

import java.util.List;
import java.util.UUID;

/**
 * Thrown when a meal update contains unknown or repeated item oids while items of the meal are missing.
 */
public class UnknownMealItemException extends IllegalArgumentException {

	private static final long serialVersionUID = 1L;

	private final UUID       mealOid;
	private final List<UUID> itemOids;

	public UnknownMealItemException(UUID mealOid, List<UUID> itemOids) {
		super("Unknown or repeated items for meal " + mealOid + ": " + itemOids);
		this.mealOid  = mealOid;
		this.itemOids = List.copyOf(itemOids);
	}

	public UUID getMealOid() {
		return mealOid;
	}

	public List<UUID> getItemOids() {
		return itemOids;
	}
}
