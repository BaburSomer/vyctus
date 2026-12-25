package archfixture.r4.bad.misplaced;

import org.springframework.data.repository.Repository;

import archfixture.r4.bad.misplaced.BadEntity;

public interface BadRepository extends Repository<BadEntity, Long> {
}
