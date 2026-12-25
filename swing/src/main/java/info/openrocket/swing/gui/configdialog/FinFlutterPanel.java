package info.openrocket.swing.gui.configdialog;

import java.awt.Component;
import java.awt.Font;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import info.openrocket.core.database.Databases;
import info.openrocket.core.document.OpenRocketDocument;
import info.openrocket.core.document.Simulation;
import info.openrocket.core.document.events.DocumentChangeListener;
import info.openrocket.core.document.events.SimulationChangeEvent;
import info.openrocket.core.material.Material;
import info.openrocket.core.flutter.Bennett2023Model;
import info.openrocket.core.flutter.FinFlutterInput;
import info.openrocket.core.flutter.FinFlutterModel;
import info.openrocket.core.flutter.FinFlutterResult;
import info.openrocket.core.rocketcomponent.ComponentChangeListener;
import info.openrocket.core.rocketcomponent.FinSet;
import info.openrocket.core.rocketcomponent.TrapezoidFinSet;
import info.openrocket.core.startup.Application;
import info.openrocket.core.unit.Unit;
import info.openrocket.core.unit.UnitGroup;
import info.openrocket.swing.gui.components.UnitSelector;
import info.openrocket.swing.gui.util.URLUtil;
import net.miginfocom.swing.MigLayout;

final class FinFlutterPanel extends JPanel {
	private static final String PAPER = "https://www.nakka-rocketry.net/articles/Calculating_Fin_Flutter_Velocity_Bennett-12-23.pdf";
	private final FinFlutterModel model = new Bennett2023Model();
	private final TrapezoidFinSet fin;
	private final OpenRocketDocument document;
	private final ComponentChangeListener listener = event -> updateMaximum();
	private final DocumentChangeListener simulationListener = event -> {
		if (event instanceof SimulationChangeEvent) {
			updateMaximum();
		}
	};
	private final Quantity maximum = new Quantity(UnitGroup.UNITS_VELOCITY);
	private final JCheckBox manual = new JCheckBox(label("manualSpeed"));
	private final JLabel margin = new JLabel();
	private final JLabel marginLabel = new JLabel();
	private final JLabel source = new JLabel();
	private final Quantity modulus = new Quantity(UnitGroup.UNITS_SHEAR_MODULUS);
	private Material currentMaterial;
	private double materialModulus;
	private boolean databaseValue;
	private final JLabel speedLabel = new JLabel();
	private final JLabel machLabel = new JLabel();
	private final JLabel notice = new JLabel();
	private final JLabel velocity = new JLabel();
	private final JLabel mach = new JLabel();
	private final JLabel status = new JLabel();
	private final UnitSelector speedUnit = new UnitSelector(UnitGroup.UNITS_VELOCITY);
	private final Quantity temperature = new Quantity(UnitGroup.UNITS_TEMPERATURE);
	private final Quantity pressure = new Quantity(UnitGroup.UNITS_PRESSURE);

	FinFlutterPanel(OpenRocketDocument document, TrapezoidFinSet fin, List<Component> order) {
		super(new MigLayout("fillx, insets 4 8 6 8, wrap 6", "[][grow,fill][]unrel[][grow,fill][]"));
		this.document = document;
		this.fin = fin;
		setBorder(BorderFactory.createTitledBorder(label("tab") + " (Bennett 2023)"));
		velocity.setName("flutterVelocity");
		mach.setName("flutterMach");
		velocity.setFont(velocity.getFont().deriveFont(Font.BOLD));
		mach.setFont(mach.getFont().deriveFont(Font.BOLD));
		add(speedLabel);
		add(velocity, "wmin 60lp");
		add(speedUnit);
		add(machLabel);
		add(mach, "span 2, wrap");
		add(new JLabel(label("temperature")));
		add(temperature.field);
		add(temperature.selector);
		add(new JLabel(label("pressure")));
		add(pressure.field);
		add(pressure.selector);
		add(new JLabel(label("modulus")));
		modulus.field.setName("flutterModulus");
		add(modulus.field);
		add(modulus.selector);
		add(status, "span 3, wrap");
		maximum.field.setName("maxRocketSpeed");
		maximum.field.setEditable(false);
		manual.setName("manualSpeed");
		margin.setName("safetyMargin");
		margin.setFont(margin.getFont().deriveFont(Font.BOLD));
		margin.setToolTipText(label("ratioHelp"));
		marginLabel.setToolTipText(label("ratioHelp"));
		add(new JLabel(label("maximum")));
		add(maximum.field);
		add(maximum.selector);
		add(marginLabel);
		add(margin, "span 2, wrap");
		add(manual, "span 2");
		add(source, "span 4, wrap");
		manual.addActionListener(e -> {
			maximum.field.setEditable(manual.isSelected());
			if (manual.isSelected()) {
				maximum.set(Double.NaN);
				maximum.field.requestFocusInWindow();
			}
			updateMaximum();
		});
		notice.setName("flutterNotice");
		add(notice, "span 6, wrap");

		JButton reference = new JButton(label("reference"));
		reference.addActionListener(e -> {
			if (!URLUtil.openWebpage(PAPER)) {
				JOptionPane.showMessageDialog(this, PAPER);
			}
		});
		JButton limits = new JButton(label("limits"));
		limits.addActionListener(e -> JOptionPane.showMessageDialog(this, label("details"),
				label("limits"), JOptionPane.INFORMATION_MESSAGE));
		JButton reset = new JButton(label("reset"));
		reset.setName("resetAtmosphere");
		reset.addActionListener(e -> reset());
		add(reference, "span 6, split 3");
		add(limits);
		add(reset);
		order.addAll(List.of(speedUnit, temperature.field, temperature.selector, pressure.field,
				pressure.selector, modulus.field, modulus.selector, maximum.field, maximum.selector, manual,
				reference, limits, reset));
		speedUnit.addItemListener(e -> refresh());
		reset();
	}

	private static String label(String key) {
		return Application.getTranslator().get("FinFlutter." + key);
	}

	@Override
	public void addNotify() {
		super.addNotify();
		fin.addComponentChangeListener(listener);
		document.addDocumentChangeListener(simulationListener);
		updateMaximum();
	}

	@Override
	public void removeNotify() {
		document.removeDocumentChangeListener(simulationListener);
		fin.removeComponentChangeListener(listener);
		super.removeNotify();
	}

	private void reset() {
		temperature.set(288.15);
		pressure.set(101325);
		refresh();
	}

	private void updateMaximum() {
		if (manual.isSelected()) {
			source.setText(label("manualHint"));
		} else {
			var id = document.getSelectedConfiguration().getFlightConfigurationID();
			double fastest = 0;
			String name = null;
			for (Simulation sim : document.getSimulations()) {
				if (!id.equals(sim.getFlightConfigurationId()) || sim.getSimulatedData() == null
						|| !Simulation.isStatusUpToDate(sim.getStatus())) {
					continue;
				}
				double speed = sim.getSimulatedData().getMaxVelocity();
				if (Double.isFinite(speed) && speed > fastest) {
					fastest = speed;
					name = sim.getName();
				}
			}
			maximum.set(fastest > 0 ? fastest : Double.NaN);
			source.setText(fastest > 0 ? label("simulation") + " " + name : label("noSpeed"));
		}
		refresh();
	}

	private void refresh() {
		Material material = fin.getMaterial();
		double stored = material.getInPlaneShearModulus();
		if (material != currentMaterial || Double.compare(stored, materialModulus) != 0) {
			currentMaterial = material;
			materialModulus = stored;
			databaseValue = false;
			// Legacy preferences stored only the name and density. Never match by density alone.
			if (stored == 0 && !material.isUserDefined()) {
				for (Material candidate : Databases.BULK_MATERIAL) {
					if (!candidate.isUserDefined() && candidate.getName().equalsIgnoreCase(material.getName())
							&& candidate.getDensity() == material.getDensity()
							&& candidate.getInPlaneShearModulus() > 0) {
						stored = candidate.getInPlaneShearModulus();
						databaseValue = true;
						break;
					}
				}
			}
			boolean missing = !Double.isFinite(stored) || stored <= 0;
			modulus.field.setEditable(missing);
			modulus.set(missing ? Double.NaN : stored);
		}
		boolean referenceOnly = fin.getCrossSection() != FinSet.CrossSection.SQUARE;
		marginLabel.setText(label(referenceOnly ? "plateMargin" : "margin"));
		speedLabel.setText(label(referenceOnly ? "plateSpeed" : "velocity"));
		machLabel.setText(label(referenceOnly ? "plateMach" : "mach"));
		notice.setText(referenceOnly ? String.format(label("plateNotice"), fin.getCrossSection()) : label("notice"));

		// For non-square sections, evaluate a separate uniform plate of the same nominal thickness.
		// The selected fin profile and its simulation properties stay unchanged.
		double g = modulus.si;
		FinFlutterResult result = model.evaluate(new FinFlutterInput(fin.getRootChord(), fin.getTipChord(),
				fin.getSpan(), fin.getSweep(), fin.getThickness(), g, temperature.si, pressure.si, true));
		margin.setText("—");
		if (result instanceof FinFlutterResult.Estimate value) {
			if (Double.isFinite(maximum.si) && maximum.si > 0) {
				double percent = value.velocity() / maximum.si * 100;
				if (Double.isFinite(percent)) {
					margin.setText(String.format("%.1f%%", percent));
				}
			}
			velocity.setText(speedUnit.getSelectedUnit().toString(value.velocity()));
			mach.setText(String.format("%.3f", value.mach()));
			status.setText(label(databaseValue ? "database" : modulus.field.isEditable() ? "manual" : "estimate"));
		} else {
			velocity.setText("—");
			mach.setText("—");
			status.setText(label(((FinFlutterResult.Problem) result).name()));
		}
	}

	// Retain the unrounded SI value across display unit changes.
	private final class Quantity implements DocumentListener {
		final JTextField field = new JTextField(10);
		final UnitSelector selector;
		double si = Double.NaN;
		boolean formatting;

		Quantity(UnitGroup group) {
			selector = new UnitSelector(group);
			selector.addItemListener(e -> {
				if (Double.isFinite(si)) {
					set(si);
				}
			});
			field.getDocument().addDocumentListener(this);
		}

		void set(double value) {
			si = value;
			formatting = true;
			try {
				field.setText(Double.isFinite(value) ? selector.getSelectedUnit().toString(value) : "");
			} finally {
				formatting = false;
			}
		}

		private void changed() {
			if (formatting) {
				return;
			}
			Unit unit = selector.getSelectedUnit();
			try {
				si = unit.fromUnit(Double.parseDouble(field.getText().trim().replace(',', '.')));
			} catch (NumberFormatException ex) {
				si = Double.NaN;
			}
			refresh();
		}

		public void insertUpdate(DocumentEvent e) { changed(); }
		public void removeUpdate(DocumentEvent e) { changed(); }
		public void changedUpdate(DocumentEvent e) { changed(); }
	}
}
