package archfixture.r5.good.api.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class GoodServiceImpl {

	private record Helper(int value) {
	}
}
