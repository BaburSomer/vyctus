/**
 * @Autor: 	 Babür Somer
 * @Date:	 29.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.common.logging;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.aop.support.AopUtils;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Logs entering and exiting of every public method of services, controllers and listeners at DEBUG (#75). Parameters,
 * results and exception messages are left out, because they can contain personal data.
 * <p>
 * The order puts the aspect around the transaction: for the outermost call "exiting" means that the commit is over. A call
 * that joins a transaction, e.g. of a listener, exits before the commit.
 */
@Aspect
@Component
@Order(0)
public class MethodLoggingAspect {

	@Around("""
			execution(public * com.vyctus..*.*(..))
			&& (within(com.vyctus..api.service.impl..*)
			|| within(com.vyctus..internal.listener..*)
			|| @within(org.springframework.stereotype.Controller)
			|| @within(org.springframework.web.bind.annotation.RestController))""")
	public Object logMethod(ProceedingJoinPoint joinPoint) throws Throwable {
		Logger logger = LoggerFactory.getLogger(AopUtils.getTargetClass(joinPoint.getTarget()));
		if (!logger.isDebugEnabled()) {
			return joinPoint.proceed();
		}

		String method = joinPoint.getSignature().getName();
		logger.debug("entering {}", method);
		try {
			Object result = joinPoint.proceed();
			logger.debug("exiting {}", method);
			return result;
		} catch (Throwable e) {
			logger.debug("exiting {} with {}", method, e.getClass().getSimpleName());
			throw e;
		}
	}
}
