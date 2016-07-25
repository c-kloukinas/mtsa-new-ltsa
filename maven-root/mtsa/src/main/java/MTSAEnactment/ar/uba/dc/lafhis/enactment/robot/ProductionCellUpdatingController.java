package MTSAEnactment.ar.uba.dc.lafhis.enactment.robot;

import MTSAEnactment.ar.uba.dc.lafhis.enactment.TransitionEvent;
import org.springframework.core.env.SystemEnvironmentPropertySource;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;


/**
 * Created by lnahabedian on 18/07/16.
 */
public class ProductionCellUpdatingController<State, Action> extends
        RobotAdapter<State, Action> {

    JFrame simulationWindow = new JFrame("Simulation");

    // controllable
    protected Action gPaint1, gPaint2;
    protected Action drill1, drill2;
    protected Action dry1, dry2;
    protected Action out1, out2;

    // uncontrollable
    protected Action in1, in2;
    protected Action drillOk1, drillOk2;
    protected Action drillNOk1, drillNOk2;
    protected Action gPaintOk1, gPaintOk2;
    protected Action gPaintNOk1, gPaintNOk2;
    protected Action dryOk1, dryOk2;
    protected Action dryNOk1, dryNOk2;
    protected Action reset1, reset2;

    // new controllable
    protected Action mPaint1, mPaint2;
    protected Action varnish1, varnish2;

    // new uncontrollable
    protected Action mPaintOk1, mPaintOk2;
    protected Action mPaintNOk1, mPaintNOk2;
    protected Action varnishOk1, varnishOk2;
    protected Action varnishNOk1, varnishNOk2;


    public ProductionCellUpdatingController(String name, Action success, Action failure, Action lost, Action gPaint1, Action gPaint2, Action drill1, Action drill2, Action dry1, Action dry2, Action out1, Action out2, Action in1, Action in2, Action drillOk1, Action drillOk2, Action drillNOk1, Action drillNOk2, Action gPaintOk1, Action gPaintOk2, Action gPaintNOk1, Action gPaintNOk2, Action dryOk1, Action dryOk2, Action dryNOk1, Action dryNOk2, Action reset1, Action reset2, Action mPaint1, Action mPaint2, Action varnish1, Action varnish2, Action mPaintOk1, Action mPaintOk2, Action mPaintNOk1, Action mPaintNOk2, Action varnishOk1, Action varnishOk2, Action varnishNOk1, Action varnishNOk2) {
        super(name, success, failure, lost);
        this.gPaint1 = gPaint1;
        this.gPaint2 = gPaint2;
        this.drill1 = drill1;
        this.drill2 = drill2;
        this.dry1 = dry1;
        this.dry2 = dry2;
        this.out1 = out1;
        this.out2 = out2;
        this.in1 = in1;
        this.in2 = in2;
        this.drillOk1 = drillOk1;
        this.drillOk2 = drillOk2;
        this.drillNOk1 = drillNOk1;
        this.drillNOk2 = drillNOk2;
        this.gPaintOk1 = gPaintOk1;
        this.gPaintOk2 = gPaintOk2;
        this.gPaintNOk1 = gPaintNOk1;
        this.gPaintNOk2 = gPaintNOk2;
        this.dryOk1 = dryOk1;
        this.dryOk2 = dryOk2;
        this.dryNOk1 = dryNOk1;
        this.dryNOk2 = dryNOk2;
        this.reset1 = reset1;
        this.reset2 = reset2;
        this.mPaint1 = mPaint1;
        this.mPaint2 = mPaint2;
        this.varnish1 = varnish1;
        this.varnish2 = varnish2;
        this.mPaintOk1 = mPaintOk1;
        this.mPaintOk2 = mPaintOk2;
        this.mPaintNOk1 = mPaintNOk1;
        this.mPaintNOk2 = mPaintNOk2;
        this.varnishOk1 = varnishOk1;
        this.varnishOk2 = varnishOk2;
        this.varnishNOk1 = varnishNOk1;
        this.varnishNOk2 = varnishNOk2;
    }

    @Override
    protected void primitiveHandleTransitionEvent(
            TransitionEvent<Action> transitionEvent) throws Exception {
//        if (transitionEvent.getAction().equals(in1)) {
//            simulationWindow.add(new PartialProductImg());
//            simulationWindow.setVisible(true);
//            if (drone.takeoff()) {
//                System.out.println("SuccessTakeOff");
//                // Success
//            } else {
//                System.out.println("FailTakeOff");
//                // Failure
//            }
//            drone.hover(5000);
//        } else if (transitionEvent.getAction().equals(land)) {
//            System.out.println("LAND");
//            drone.landing();
//            drone.wait(10000);
//        } else if (transitionEvent.getAction().equals(blink)) {
//            System.out.println("BLINK");
//            if (drone.blinkLED("ORANGE")) {
//                System.out.println("SuccessBlink");
//            } else {
//                System.out.println("FailBlink");
//            }
//            drone.hover(500);
//        } else if (transitionEvent.getAction().equals(read)) {
//            System.out.println("READ");
//            int times = 200;
//            tWin.text = "";
//      //      while (times > 0 && isLabel(tWin.text)) {
//                // bottomWin.image = drone.takeBottomPicture();
//                // bottomWin.repaint();
//                frontWin.image = drone.takeFrontPicture();
//                frontWin.repaint();
//
//                tWin.text = drone.readFront();
//                tWin.repaint();
//                drone.hover(500);
//                // if(!isLabel(tWin.text)){
//                // System.out.println("BOTTOM");
//                // tWin.text = drone.readBottom();
//                // tWin.repaint();
//                // drone.hover(500);
//                // }
//                times--;
//
////            }
////            interpretate(tWin.text);
//
//        } else if (transitionEvent.getAction().equals(readValue0)) {
//            System.out.println("READ VALUE 0");
//        } else if (transitionEvent.getAction().equals(readValue1)) {
//            System.out.println("READ VALUE 1");
//        } else if (transitionEvent.getAction().equals(readValue2)) {
//            System.out.println("READ VALUE 2");
//        } else if (transitionEvent.getAction().equals(lowBattery)) {
//            System.out.println("LOW BATTERY");
//            drone.blinkLED("RED");
//        } else if (transitionEvent.getAction().equals(charge)) {
//            System.out.println("CHARGE");
//            drone.blinkLED("GREEN");
//        }
    }
        @Override
        public void setUp () {
            System.out.println("SET UP");

            System.out.println("Created GUI on EDT? " + SwingUtilities.isEventDispatchThread());
            simulationWindow.setDefaultCloseOperation(JFrame.HIDE_ON_CLOSE);
            simulationWindow.setSize(400, 300);
            simulationWindow.add(new ProductionCellArm());
            simulationWindow.setVisible(true);

        }
//        if (frontWin == null) {
//            frontWin = new PicWindow();
//        } else {
//            frontWin.setVisible(true);
//        }
//        // if(bottomWin==null){
//        // bottomWin = new PicWindow();
//        // }else{
//        // bottomWin.setVisible(true);
//        // }
//        if (tWin == null) {
//            tWin = new TextWindow();
//        } else {
//            tWin.setVisible(true);
//        }
//        drone = new DroneAPI();
//        drone.start();

        @Override
        public void tearDown () {
            System.out.println("TEAR DOWN");
//        drone.stop();
//        frontWin.setVisible(false);
//        // bottomWin.setVisible(false);
//        tWin.setVisible(false);
        }
    }


    class ProductionCellArm extends JPanel {

        private BufferedImage image;
        String path = "src/main/java/resources/ProductionCellUpdateImg/Robotic-arm.png";

        public ProductionCellArm() {
            try {
                image = ImageIO.read(new File(path));
            } catch (IOException ex) {
                System.out.println("Image " + path + " not found");
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            g.drawImage(image, 0, 0, getWidth(), getHeight(), this);
        }
    }
//
//
//    class PartialProductImg extends JPanel {
//
//        private BufferedImage image;
//        String path = "src/main/java/resources/ProductionCellUpdateImg/";
//
//        public PartialProductImg() {
//            try {
//                image = ImageIO.read(new File(path));
//            } catch (IOException ex) {
//                System.out.println("Image " + path + " not found");
//            }
//        }
//
//        @Override
//        protected void paintComponent(Graphics g) {
//            super.paintComponent(g);
//            g.drawImage(image, 0, 0, getWidth(), getHeight(), this);
//        }
//    }





