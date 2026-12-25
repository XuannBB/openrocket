# Static fin flutter estimate

Open a trapezoidal fin set and look below the design controls on **General**. The **Fin Flutter** section updates speed and Mach as the geometry or material changes. The panel reads the current geometry and bulk material. Select units before entering the local air temperature and absolute pressure. Reset restores 288.15 K and 101325 Pa. The values last only for this editor session. No design file, simulation data or flight warnings are changed.

## Safety Margin (%)

The displayed ratio is 100 × estimated flutter speed / max rocket velocity. Equal speeds give 100%. This compares a static estimate at the entered atmosphere with a peak speed, without matching the atmosphere along the trajectory. For rounded and airfoil sections the ratio is also a flat-plate reference.

The panel selects the highest finite positive peak among current simulations of the selected flight configuration. The source is shown below the result. If none is available, run a simulation or select **Manual speed** and enter a positive speed. Manual input lasts only while selected in this editor. Invalid inputs clear the ratio.

## Interpretation

This is a preliminary estimate for one exposed, uniform, constant-thickness flat plate with a square cross section. It does not model tabs, fillets, joint compliance, variable thickness, laminate orientation or changes along a trajectory. Material database values are approximate. The in-plane shear modulus is a proxy for the effective modulus. The estimate cannot establish structural safety or flight clearance.

For Airfoil and Rounded sections, the two outputs are labeled as flat-plate references. They describe a separate plate with the same planform, nominal thickness and material. The actual profile flutter is unknown. The editor leaves the design and simulation unchanged.

The panel clears both results for missing or nonpositive modulus, invalid dimensions, nonpositive absolute temperature or pressure, a nonpositive centroid offset or a nonfinite result. For older built-in materials with a zero modulus, the panel looks for the same material name and density in the built-in database. If no usable value is available, enter the modulus in the editable field. Manual values apply only to the current material in this editor and clear when switching materials. No default modulus is substituted.

## Model and verification

See [J. K. Bennett, Fin Flutter Analysis Revisited (Again), December 2023](https://www.nakka-rocketry.net/articles/Calculating_Fin_Flutter_Velocity_Bennett-12-23.pdf).

- Pages 1–6 cover the pressure normalization and correction. The model uses SI throughout and applies the taper factor once.
- Pages 6–7 define the centroid offset relative to the root quarter chord. Sweep is the signed axial displacement of the tip leading edge. Span is the exposed height of one fin.
- Pages 7–9 give a worked example. The published rounded atmosphere gives about 1424.7 ft/s against the printed 1425 ft/s. The regression test allows 1 ft/s for rounding. The model uses the dry-air ideal-gas sound speed with OpenRocket's air constants.
- Pages 9–10 discuss limitations. Agreement with this example checks the implementation only.

Run the focused tests from the repository root with JDK 17.

```powershell
.\gradlew.bat :core:test --tests "*Bennett2023ModelTest" :swing:test --tests "*FinFlutterPanelTest"
```
