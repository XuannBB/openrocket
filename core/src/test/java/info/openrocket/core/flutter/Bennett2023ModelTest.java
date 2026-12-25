package info.openrocket.core.flutter;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import info.openrocket.core.flutter.FinFlutterResult.Estimate;
import info.openrocket.core.flutter.FinFlutterResult.Problem;

class Bennett2023ModelTest {
	private final FinFlutterModel model = new Bennett2023Model();

	@Test
	void publishedExample() {
		// Bennett pp. 7–9. Published pressure and temperature are rounded.
		double inch = 0.0254;
		double psi = 6894.757293;
		FinFlutterInput input = new FinFlutterInput(7.5 * inch, 2.5 * inch, 3 * inch,
				4.285 * inch, 0.125 * inch, 600000 * psi, (459.67 - 6.86) / 1.8, 7.2 * psi, true);
		Estimate result = assertInstanceOf(Estimate.class, model.evaluate(input));
		assertEquals(1425, result.velocity() / 0.3048, 1);
		assertEquals(1425 / 1043.36, result.mach(), 0.001);
	}

	@Test
	void symmetricPlateAndTemperature() {
		Estimate cold = assertInstanceOf(Estimate.class, model.evaluate(
				new FinFlutterInput(1, 1, 1, 0, 0.01, 1e9, 200, 100000, true)));
		Estimate hot = assertInstanceOf(Estimate.class, model.evaluate(
				new FinFlutterInput(1, 1, 1, 0, 0.01, 1e9, 400, 100000, true)));
		assertEquals(Math.sqrt(0.03 / (39.294 / 14.696)), cold.mach(), 0.00001);
		assertEquals(cold.mach(), hot.mach());
		assertEquals(Math.sqrt(2), hot.velocity() / cold.velocity(), 1e-10);
	}

	@Test
	void rejectsInvalidInputs() {
		assertEquals(Problem.PROFILE, model.evaluate(new FinFlutterInput(1, 1, 1, 0, .01, 1e9, 300, 1e5, false)));
		assertEquals(Problem.OFFSET, model.evaluate(new FinFlutterInput(1, 1, 1, -1, .01, 1e9, 300, 1e5, true)));
		for (double bad : new double[]{0, -1, Double.NaN, Double.POSITIVE_INFINITY}) {
			assertEquals(Problem.MATERIAL, model.evaluate(new FinFlutterInput(1, 1, 1, 0, .01, bad, 300, 1e5, true)));
			assertEquals(Problem.GEOMETRY, model.evaluate(new FinFlutterInput(1, 1, bad, 0, .01, 1e9, 300, 1e5, true)));
			assertEquals(Problem.ATMOSPHERE, model.evaluate(new FinFlutterInput(1, 1, 1, 0, .01, 1e9, bad, 1e5, true)));
			assertEquals(Problem.ATMOSPHERE, model.evaluate(new FinFlutterInput(1, 1, 1, 0, .01, 1e9, 300, bad, true)));
		}
	}
}
