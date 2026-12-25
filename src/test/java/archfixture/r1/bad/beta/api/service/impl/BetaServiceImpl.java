package archfixture.r1.bad.beta.api.service.impl;

import archfixture.r1.bad.alpha.internal.entity.AlphaThing;

/** Uses another module's internal package: violation. */
public class BetaServiceImpl {

	AlphaThing thing;
}
