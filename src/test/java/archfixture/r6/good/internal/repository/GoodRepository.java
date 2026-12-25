package archfixture.r6.good.internal.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface GoodRepository extends Repository<Object, Long> {

	@Query("SELECT 1")
	List<Object> listAllThings();

	@Query("SELECT 1")
	Optional<Object> findThingByCode(String code);

	@Query("SELECT 1")
	List<Object> retrieveThingsForOwner(Long owner);

	long countByOwner(Long owner);
}
