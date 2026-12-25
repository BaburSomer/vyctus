package archfixture.r1.good.alpha.api.service.impl;

import archfixture.r1.good.alpha.api.service.AlphaService;
import archfixture.r1.good.alpha.internal.entity.AlphaThing;

/** Uses its own module's internal package: allowed. */
public class AlphaServiceImpl implements AlphaService {

	AlphaThing thing;
}
