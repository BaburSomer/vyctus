package archfixture.r3.bad.api.service;

import java.util.Optional;

import archfixture.r3.bad.internal.entity.Thing;

public interface ReturnsWrappedEntityService {

	Optional<Thing> findThing();
}
