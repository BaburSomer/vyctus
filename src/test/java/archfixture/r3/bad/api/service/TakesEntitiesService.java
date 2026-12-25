package archfixture.r3.bad.api.service;

import java.util.List;

import archfixture.r3.bad.internal.entity.Thing;

public interface TakesEntitiesService {

	void saveThings(List<Thing> things);
}
