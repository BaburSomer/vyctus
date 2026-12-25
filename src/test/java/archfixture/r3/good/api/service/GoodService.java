package archfixture.r3.good.api.service;

import java.util.List;
import java.util.Optional;

import archfixture.r3.good.api.model.ThingDTO;

public interface GoodService {

	Optional<ThingDTO> findThing();

	List<ThingDTO> saveThings(List<ThingDTO> things);
}
