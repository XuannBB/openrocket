package info.openrocket.core.flutter;

import info.openrocket.core.flutter.FinFlutterResult.Problem;

final class FinFlutterValidation {
	private FinFlutterValidation() {}

	static Problem check(FinFlutterInput f) {
		if (!f.flatPlate()) {
			return Problem.PROFILE;
		}
		if (!positive(f.root()) || !positive(f.span()) || !positive(f.thickness())
				|| !Double.isFinite(f.sweep()) || !Double.isFinite(f.tip()) || f.tip() < 0) {
			return Problem.GEOMETRY;
		}
		if (!positive(f.shearModulus())) {
			return Problem.MATERIAL;
		}
		if (!positive(f.temperature()) || !positive(f.pressure())) {
			return Problem.ATMOSPHERE;
		}
		return null;
	}

	static boolean positive(double value) {
		return Double.isFinite(value) && value > 0;
	}
}
