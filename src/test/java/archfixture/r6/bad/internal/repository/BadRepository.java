package archfixture.r6.bad.internal.repository;

import java.util.List;

import org.springframework.data.repository.Repository;

public interface BadRepository extends Repository<Object, Long> {

	List<Object> retrieveThingsForOwner(Long owner);
}
