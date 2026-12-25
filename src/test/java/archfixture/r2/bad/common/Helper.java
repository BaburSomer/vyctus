package archfixture.r2.bad.common;

import archfixture.r2.bad.alpha.api.AlphaApi;

/** common depends on a module: violation. */
public class Helper {

	AlphaApi alpha;
}
