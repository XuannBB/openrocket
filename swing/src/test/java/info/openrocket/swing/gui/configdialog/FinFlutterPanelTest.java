package info.openrocket.swing.gui.configdialog;

import java.util.ArrayList;
import java.util.Arrays;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import info.openrocket.core.database.Databases;
import info.openrocket.core.document.OpenRocketDocumentFactory;
import info.openrocket.core.document.Simulation;
import info.openrocket.core.document.events.SimulationChangeEvent;
import info.openrocket.core.simulation.FlightData;
import info.openrocket.core.material.Material;
import info.openrocket.core.rocketcomponent.FinSet;
import info.openrocket.core.rocketcomponent.AxialStage;
import info.openrocket.core.rocketcomponent.BodyTube;
import info.openrocket.core.rocketcomponent.Rocket;
import info.openrocket.core.rocketcomponent.TrapezoidFinSet;
import info.openrocket.core.unit.UnitGroup;
import info.openrocket.swing.gui.components.UnitSelector;
import info.openrocket.swing.util.BaseTestCase;

class FinFlutterPanelTest extends BaseTestCase {
	@Test
	void updatesAndClearsResults() throws Exception {
		SwingUtilities.invokeAndWait(() -> {
			Rocket rocket = new Rocket();
			AxialStage stage = new AxialStage();
			BodyTube body = new BodyTube();
			TrapezoidFinSet fin = new TrapezoidFinSet();
			rocket.addChild(stage);
			stage.addChild(body);
			body.addChild(fin);
			rocket.enableEvents();
			fin.setFinShape(.1, .05, .03, .05, .002);
			fin.setMaterial(Material.newMaterial(Material.Type.BULK, "Test", 1000, 1e9, true, false));
			var document = OpenRocketDocumentFactory.createDocumentFromRocket(rocket);
			FinFlutterPanel panel = new FinFlutterPanel(document, fin, new ArrayList<>());
			panel.addNotify();
			try {
				var components = Arrays.asList(panel.getComponents());
				var fields = components.stream().filter(JTextField.class::isInstance).map(JTextField.class::cast).toList();
				var units = components.stream().filter(UnitSelector.class::isInstance).map(UnitSelector.class::cast).toList();
				JLabel speed = (JLabel) components.stream().filter(c -> "flutterVelocity".equals(c.getName()))
						.findFirst().orElseThrow();
				JLabel mach = (JLabel) components.stream().filter(c -> "flutterMach".equals(c.getName()))
						.findFirst().orElseThrow();
				JLabel ratio = (JLabel) components.stream().filter(c -> "safetyMargin".equals(c.getName()))
						.findFirst().orElseThrow();
				JCheckBox manualSpeed = (JCheckBox) components.stream().filter(c -> "manualSpeed".equals(c.getName()))
						.findFirst().orElseThrow();
				assertEquals("—", ratio.getText());
				manualSpeed.doClick();
				units.get(4).setSelectedUnit(UnitGroup.UNITS_VELOCITY.getUnit("m/s"));
				fields.get(3).setText("0");
				assertEquals("—", ratio.getText());
				fields.get(3).setText("100");
				String at100 = ratio.getText();
				assertTrue(at100.endsWith("%"));
				units.get(4).setSelectedUnit(UnitGroup.UNITS_VELOCITY.getUnit("ft/s"));
				assertEquals(at100, ratio.getText());
				manualSpeed.doClick();
				assertEquals("—", ratio.getText());

				var id = document.getSelectedConfiguration().getFlightConfigurationID();
				var sim = mock(Simulation.class);
				var data = mock(FlightData.class);
				when(sim.getId()).thenReturn(id);
				when(sim.getFlightConfigurationId()).thenReturn(id);
				when(sim.getStatus()).thenReturn(Simulation.Status.UPTODATE);
				when(sim.getSimulatedData()).thenReturn(data);
				when(data.getMaxVelocity()).thenReturn(100.0);
				document.addSimulation(sim);
				assertEquals(at100, ratio.getText());
				when(sim.getStatus()).thenReturn(Simulation.Status.OUTDATED);
				document.fireDocumentChangeEvent(new SimulationChangeEvent(sim));
				assertEquals("—", ratio.getText());
				when(sim.getStatus()).thenReturn(Simulation.Status.UPTODATE);
				document.fireDocumentChangeEvent(new SimulationChangeEvent(sim));
				assertEquals(at100, ratio.getText());
				String initialMach = mach.getText();
				String initial = speed.getText();
				units.get(0).setSelectedUnit(UnitGroup.UNITS_VELOCITY.getUnit("ft/s"));
				assertEquals(initialMach, mach.getText());
				units.get(0).setSelectedUnit(UnitGroup.UNITS_VELOCITY.getDefaultUnit());
				assertNotEquals("—", initial);
				units.get(1).setSelectedUnit(UnitGroup.UNITS_TEMPERATURE.getUnit("K"));
				units.get(2).setSelectedUnit(UnitGroup.UNITS_PRESSURE.getUnit("atm"));
				assertEquals(initial, speed.getText());
				fields.get(1).setText("0");
				assertEquals("—", ratio.getText());
				assertEquals("—", speed.getText());
				components.stream().filter(c -> "resetAtmosphere".equals(c.getName()))
						.map(JButton.class::cast).findFirst().orElseThrow().doClick();
				assertEquals(initial, speed.getText());
				fin.setThickness(.003);
				assertNotEquals(at100, ratio.getText());
				assertTrue(ratio.getText().endsWith("%"));
				assertNotEquals(initial, speed.getText());
				assertNotEquals(initialMach, mach.getText());
				fin.setMaterial(Material.newMaterial(Material.Type.BULK, "Unknown", 1000, 0, true, false));
				assertEquals("—", speed.getText());
				assertTrue(fields.get(2).isEditable());
				units.get(3).setSelectedUnit(UnitGroup.UNITS_SHEAR_MODULUS.getUnit("GPa"));
				fields.get(2).setText("1");
				String manual = speed.getText();
				assertNotEquals("—", manual);
				fin.setHeight(.06);
				assertNotEquals(manual, speed.getText());
				assertNotEquals("—", speed.getText());
				fin.setMaterial(Material.newMaterial(Material.Type.BULK, "Other", 900, 0, true, false));
				assertEquals("", fields.get(2).getText());
				assertEquals("—", mach.getText());
				Material balsa = Databases.findMaterial(Material.Type.BULK, "Balsa");
				Material legacy = Material.fromStorableString("BULK|" + balsa.getName() + "|" + balsa.getDensity(), false);
				fin.setMaterial(legacy);
				assertNotEquals("—", speed.getText(), "Missing modulus on a legacy database material");
				assertFalse(fields.get(2).isEditable());
				String recovered = speed.getText();
				fin.setMaterial(balsa);
				assertEquals(recovered, speed.getText());
				fin.setRootChord(.15);
				assertNotEquals(recovered, speed.getText());
				fin.setMaterial(Databases.findMaterial(Material.Type.BULK, "Carbon fiber"));
				JLabel notice = (JLabel) components.stream().filter(c -> "flutterNotice".equals(c.getName()))
						.findFirst().orElseThrow();
				String standardNotice = notice.getText();
				for (var profile : new FinSet.CrossSection[]{FinSet.CrossSection.AIRFOIL, FinSet.CrossSection.ROUNDED}) {
					String plateSpeed = speed.getText();
					String plateMach = mach.getText();
					assertNotEquals("—", plateSpeed);
					fin.setCrossSection(profile);
					assertNotEquals(standardNotice, notice.getText());
					assertEquals(plateSpeed, speed.getText());
					assertEquals(plateMach, mach.getText());
					fin.setThickness(fin.getThickness() + .001);
					assertNotEquals(plateSpeed, speed.getText());
					assertNotEquals(plateMach, mach.getText());
					assertNotEquals("—", speed.getText());
					assertNotEquals("—", mach.getText());
					assertEquals(profile, fin.getCrossSection());
					fin.setCrossSection(FinSet.CrossSection.SQUARE);
					assertEquals(standardNotice, notice.getText());
				}
			} finally {
				panel.removeNotify();
			}
		});
	}
}
