/**
 * @Autor: 	 Babür Somer
 * @Date:	 29.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.auth.api.event;

import java.util.UUID;

/**
 * Published in the transaction that deletes a user. A module that stores data of users deletes it in an
 * {@code @EventListener}: it runs in the same transaction, and an exception keeps the user.
 */
public record UserDeletedEvent(UUID userOid) {
}
