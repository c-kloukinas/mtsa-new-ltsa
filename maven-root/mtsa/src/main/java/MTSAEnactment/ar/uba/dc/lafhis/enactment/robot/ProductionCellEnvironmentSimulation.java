package MTSAEnactment.ar.uba.dc.lafhis.enactment.robot;

import javax.swing.*;
import java.awt.*;

/**
 * Created by lnahabedian on 08/08/16.
 */
public class ProductionCellEnvironmentSimulation extends JFrame{

    protected JPanel actualEnvironmentActionsPanel;
    protected JPanel animation;
    protected JSplitPane splitted;

    private JLabel arm1;
    private JLabel arm2;
    private JLabel product1;
    private JLabel product2;


    public ProductionCellEnvironmentSimulation(String name, JLabel arm1, JLabel arm2, JLabel labelFailed1, JLabel labelFailed2) {
        super(name);

        this.arm1 = arm1;
        this.arm2 = arm2;
        product1 = new JLabel();
        product2 = new JLabel();

        setDefaultCloseOperation(JFrame.HIDE_ON_CLOSE);
        setSize(1000, 400);

        animation = new JPanel();
        animation.setBackground(Color.WHITE);
        animation.setLayout(new GridLayout(1,4,0,0));
        animation.add(this.arm1);
        animation.add(product1);
        animation.add(product2);
        animation.add(this.arm2);
        animation.setSize(800,400);

        setVisible(true);

        animation.add(labelFailed1);
        animation.add(labelFailed2);

        splitted = new JSplitPane();
        //splitted.setResizeWeight(0.7);
        splitted.setOrientation(JSplitPane.HORIZONTAL_SPLIT);

        splitted.setLeftComponent(animation);

        actualEnvironmentActionsPanel = new JPanel();
        actualEnvironmentActionsPanel.setLayout(new BoxLayout(actualEnvironmentActionsPanel, BoxLayout.Y_AXIS));

        actualEnvironmentActionsPanel.setBackground(Color.LIGHT_GRAY);
        JScrollPane scrollPane = new JScrollPane(actualEnvironmentActionsPanel);
        splitted.setRightComponent(scrollPane);

        add(splitted);

    }

    public void addProduct(int line, JLabel product){

        if (line == 1){
            product1 = product;
        } else {
            product2 = product;
        }
    }
}

