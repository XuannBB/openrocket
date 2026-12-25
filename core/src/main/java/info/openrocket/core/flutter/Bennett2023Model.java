package info.openrocket.core.flutter;

import info.openrocket.core.flutter.FinFlutterResult.Problem;
import info.openrocket.core.models.atmosphere.AtmosphericConditions;

/** Bennett, Fin Flutter Analysis Revisited (Again), December 2023, pp. 1–9. */
public final class Bennett2023Model implements FinFlutterModel {
	@Override
	public FinFlutterResult evaluate(FinFlutterInput f) {
		Problem issue = FinFlutterValidation.check(f);
		if (issue != null) {
			return issue;
		}

		double taper = f.tip() / f.root();
		double aspect = 2 * f.span() / (f.root() + f.tip());
		double centroid = (1 + taper + taper * taper + f.sweep() / f.root() * (1 + 2 * taper))
				/ (3 * (1 + taper));
		double epsilon = centroid - 0.25;
		if (!FinFlutterValidation.positive(epsilon)) {
			return Problem.OFFSET;
		}

		// DN times p/p0 cancels p0. Include the taper factor's 1/2 only once.
		double gamma = AtmosphericConditions.GAMMA;
		double denominator = 12 * gamma * epsilon / Math.PI * f.pressure() * (1 + taper);
		double mach = Math.sqrt(f.shearModulus() / denominator * (aspect + 2)
				* Math.pow(f.thickness() / f.root() / aspect, 3));
		double velocity = mach * Math.sqrt(gamma * AtmosphericConditions.R * f.temperature());
		if (!FinFlutterValidation.positive(mach) || !FinFlutterValidation.positive(velocity)) {
			return Problem.RANGE;
		}
		return new FinFlutterResult.Estimate(velocity, mach);
	}
}
