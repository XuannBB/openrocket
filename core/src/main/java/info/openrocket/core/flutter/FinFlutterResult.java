package info.openrocket.core.flutter;

public sealed interface FinFlutterResult {
	record Estimate(double velocity, double mach) implements FinFlutterResult {}

	enum Problem implements FinFlutterResult {
		PROFILE, GEOMETRY, MATERIAL, ATMOSPHERE, OFFSET, RANGE
	}
}
