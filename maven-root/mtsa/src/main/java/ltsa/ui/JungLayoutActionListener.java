package ltsa.ui;

import java.awt.Container;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;

import ltsa.jung.LTSJUNGCanvas;
import ltsa.jung.LTSJUNGCanvas.EnumLayout;

public class JungLayoutActionListener implements ActionListener {
	protected LTSLayoutWindow layouts;
	
	public JungLayoutActionListener(LTSLayoutWindow layouts){
		this.layouts	= layouts;
	}
	
	public void actionPerformed(ActionEvent e) {
		final JFrame f = new JFrame("Layout parameters");
		f.setResizable(false);
		f.setSize(300, 600);
		f.setLocationRelativeTo(null);
		Container container = f.getContentPane();
		container.setLayout(new BoxLayout(container, BoxLayout.Y_AXIS));
		JPanel content = new JPanel();
		content.setLayout(new GridLayout(0,1));

		JPanel kkpanel = new JPanel();
		kkpanel.setBorder(BorderFactory.createTitledBorder(EnumLayout.KamadaKawai.toString()));
		kkpanel.setLayout(new GridLayout(0,2));

		kkpanel.add(new JLabel("Length factor"));
		final JSpinner KK_length_factor_spinner = new JSpinner(new SpinnerNumberModel(LTSJUNGCanvas.KK_length_factor,0.1,10.0,0.1));
		kkpanel.add(KK_length_factor_spinner);

		kkpanel.add(new JLabel("Max iterations"));
		final JSpinner kk_it_spinner = new JSpinner(new SpinnerNumberModel(LTSJUNGCanvas.KK_max_iterations,1,10000,1));
		kkpanel.add(kk_it_spinner);

		container.add(kkpanel);

		JPanel frpanel = new JPanel();
		frpanel.setBorder(BorderFactory.createTitledBorder(EnumLayout.FruchtermanReingold.toString()));
		frpanel.setLayout(new GridLayout(0,2));

		frpanel.add(new JLabel("Attraction"));
		final JSpinner fr_attraction_spinner = new JSpinner(new SpinnerNumberModel(LTSJUNGCanvas.FR_attraction,0.1,10.0,0.05));
		frpanel.add(fr_attraction_spinner);

		frpanel.add(new JLabel("Repulsion"));
		final JSpinner fr_repulsion_spinner = new JSpinner(new SpinnerNumberModel(LTSJUNGCanvas.FR_repulsion,0.1,10.0,0.05));
		frpanel.add(fr_repulsion_spinner);

		frpanel.add(new JLabel("Max iterations"));
		final JSpinner fr_it_spinner = new JSpinner(new SpinnerNumberModel(LTSJUNGCanvas.FR_max_iterations,1,10000,1));
		frpanel.add(fr_it_spinner);

		container.add(frpanel);


		final JButton okbutton = new JButton("Ok");
		final JButton cancelbutton = new JButton("Cancel");
		final JButton applybutton = new JButton("Apply");

		class ButtonOptionListener implements ActionListener {
			public void actionPerformed(ActionEvent e) {
				if (e.getSource() == applybutton) {
					updateValues();
					if (layouts != null) {
						layouts.refresh();
					}
				} else if (e.getSource() == okbutton) {
					updateValues();
					f.dispose();
				} else if (e.getSource() == cancelbutton) {
					f.dispose();
				}
			}

			private void updateValues() {
				try {
					Object o = KK_length_factor_spinner.getValue();
					if (o==null) return;
					LTSJUNGCanvas.KK_length_factor = Double.parseDouble(o.toString()) < 0 ? 0 : (Double.parseDouble(o.toString()) > 10 ? 10 : Double.parseDouble(o.toString()));
				} catch(NumberFormatException ignored) {}

				try {
					Object o = kk_it_spinner.getValue();
					if (o==null) return;
					LTSJUNGCanvas.KK_max_iterations = Integer.parseInt(o.toString()) < 0 ? 0 : (Integer.parseInt(o.toString()) > 10000 ? 10000 : Integer.parseInt(o.toString()));
				} catch(NumberFormatException ignored) {}
				try {
					Object o = fr_attraction_spinner.getValue();
					if (o==null) return;
					LTSJUNGCanvas.FR_attraction = Double.parseDouble(o.toString()) < 0 ? 0 : (Double.parseDouble(o.toString()) > 10 ? 10 : Double.parseDouble(o.toString()));
				} catch(NumberFormatException ignored) {}
				try {
					Object o = fr_repulsion_spinner.getValue();
					if (o==null) return;
					LTSJUNGCanvas.FR_repulsion = Double.parseDouble(o.toString()) < 0 ? 0 : (Double.parseDouble(o.toString()) > 10 ? 10 : Double.parseDouble(o.toString()));
				} catch(NumberFormatException ignored) {}
				try {
					Object o = fr_it_spinner.getValue();
					if (o==null) return;
					LTSJUNGCanvas.FR_max_iterations = Integer.parseInt(o.toString()) < 0 ? 0 : (Integer.parseInt(o.toString()) > 10000 ? 10000 : Integer.parseInt(o.toString()));
				} catch(NumberFormatException ignored) {}

			}
		}

		JPanel buttonpanel = new JPanel();
		buttonpanel.setLayout(new GridLayout(0,3));

		applybutton.addActionListener(new ButtonOptionListener());
		okbutton.addActionListener(new ButtonOptionListener());
		cancelbutton.addActionListener(new ButtonOptionListener());
		buttonpanel.add(applybutton);
		buttonpanel.add(okbutton);
		buttonpanel.add(cancelbutton);

		container.add(buttonpanel);

		f.pack();
		f.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
		f.setVisible(true);


	}
}