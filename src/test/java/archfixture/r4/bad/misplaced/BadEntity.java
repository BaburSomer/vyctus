package archfixture.r4.bad.misplaced;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class BadEntity {

	@Id
	Long id;
}
