package ltsa.ui;

import javax.swing.*;
import javax.swing.event.TreeSelectionEvent;
import javax.swing.event.TreeSelectionListener;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.TreeNode;
import javax.swing.tree.TreeSelectionModel;
import java.awt.*;
import java.net.URL;

public class TreeDemo extends JPanel
        implements TreeSelectionListener {

    private JTree tree;
    private JFrame frame;


    //Optionally play with line styles.  Possible values are
    //"Angled" (the default), "Horizontal", and "None".
    private static boolean playWithLineStyle = false;
    private static String lineStyle = "Horizontal";



    public TreeDemo(JFrame frame, URL fileroot) {
        super(new GridLayout(1, 0));

        this.frame = frame;

        //Create the nodes.
        DefaultMutableTreeNode top =
                new DefaultMutableTreeNode("examples");
        createNodes(fileroot, top);

        //Create a tree that allows one selection at a time.
        tree = new JTree(top);
        tree.getSelectionModel().setSelectionMode
                (TreeSelectionModel.SINGLE_TREE_SELECTION);

        //Listen for when the selection changes.
        tree.addTreeSelectionListener(this);


        if (playWithLineStyle) {
            System.out.println("line style = " + lineStyle);
            tree.putClientProperty("JTree.lineStyle", lineStyle);
        }

        //Create the scroll pane and add the tree to it.
        JScrollPane treeView = new JScrollPane(tree);

//        //Create the HTML viewing pane.
//        htmlPane = new JEditorPane();
//        htmlPane.setEditable(false);
////        initHelp();
//        JScrollPane htmlView = new JScrollPane(htmlPane);

        //Add the scroll panes to a split pane.
        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT);
        splitPane.setTopComponent(treeView);
//        splitPane.setBottomComponent(htmlView);

        Dimension minimumSize = new Dimension(100, 50);
//        htmlView.setMinimumSize(minimumSize);
        treeView.setMinimumSize(minimumSize);
        splitPane.setDividerLocation(100);
        splitPane.setPreferredSize(new Dimension(500, 300));

        //Add the split pane to this panel.
        add(splitPane);
    }

    private String toPlainString(TreeNode[] path) {
        String res = "";
        for (int i = 0; i < path.length - 1; i++) {
            res = res + String.valueOf(path[i]) + "/";
        }
        return res;
    }


    /**
     * Required by TreeSelectionListener interface.
     */
    public void valueChanged(TreeSelectionEvent e) {
        DefaultMutableTreeNode node = (DefaultMutableTreeNode)
                tree.getLastSelectedPathComponent();

        if (node == null) return;

        String mySelection = node.getUserObject().toString();
        TreeNode[] path = node.getPath();
        String plainPath = toPlainString(path);

        if (node.isLeaf()) {
            if (mySelection.endsWith("lts"))
                HPWindow.instance.newExample(plainPath, mySelection);
        }

        frame.setVisible(false);
        frame.dispose();

    }



    private void createNodes(URL fileroot, DefaultMutableTreeNode top) {
        CreateChildNodes create = new CreateChildNodes(fileroot, top);
        new Thread(create).start();
    }


}