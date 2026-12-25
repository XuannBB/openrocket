package info.openrocket.core.flutter;

/** Single exposed trapezoidal fin in SI units. Sweep is the axial leading-edge offset. */
public record FinFlutterInput(double root, double tip, double span, double sweep, double thickness,
		double shearModulus, double temperature, double pressure, boolean flatPlate) {
}
