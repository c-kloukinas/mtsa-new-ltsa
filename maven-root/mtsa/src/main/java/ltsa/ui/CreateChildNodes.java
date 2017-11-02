package ltsa.ui;

import javax.swing.tree.DefaultMutableTreeNode;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

public class CreateChildNodes implements Runnable {

    private DefaultMutableTreeNode root;

    private URL fileRoot;

    public CreateChildNodes(URL fileRoot,
                            DefaultMutableTreeNode root) {
        this.fileRoot = fileRoot;
        this.root = root;
    }

    @Override
    public void run() {
        try {
            createChildren(fileRoot, root);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void createChildren(URL fileRoot,
                                DefaultMutableTreeNode node) throws IOException {
        String top = fileRoot.getPath().replace(this.getClass().getClassLoader().getResource(".").getPath(), "");
        List<String> filesList = getResourceFiles(top);
        if (filesList == null) return;

        for (String resource : filesList) {
            if (resource.endsWith("lts")) {
                node.add(new DefaultMutableTreeNode(resource));
            } else {
                DefaultMutableTreeNode category = new DefaultMutableTreeNode(resource);
                URL newTop = this.getClass().getClassLoader().getResource(top + resource + "/");
//                if (newTop.toURI().getPath() != null) {
//                    node.add(category);
//                    createChildren(newTop, category);
//                }
            }
        }
    }


    private List<String> getResourceFiles(String path) throws IOException {
        List<String> filenames = new ArrayList<>();

        try (
                InputStream in = getResourceAsStream(path);
                BufferedReader br = new BufferedReader(new InputStreamReader(in))) {
            String resource;

            while ((resource = br.readLine()) != null) {
                filenames.add(resource);
            }
        }

        return filenames;
    }

    private InputStream getResourceAsStream(String resource) {
        final InputStream in
                = getContextClassLoader().getResourceAsStream(resource);

        return in == null ? getClass().getResourceAsStream(resource) : in;
    }

    private ClassLoader getContextClassLoader() {
        return Thread.currentThread().getContextClassLoader();
    }

}
