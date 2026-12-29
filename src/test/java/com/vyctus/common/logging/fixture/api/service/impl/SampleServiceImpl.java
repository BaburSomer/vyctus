package com.vyctus.common.logging.fixture.api.service.impl;

/** Lies in a package of service implementations, for MethodLoggingAspectTest. No Spring bean. */
public class SampleServiceImpl {

	public String greet(String name) {
		return "Hello " + name;
	}

	public void reject(String name) {
		throw new IllegalArgumentException("Rejected " + name);
	}
}
