package ltsa.MultiCore;

import MTSAClient.ac.ic.doc.mtsa.MTSCompiler;
import jargs.gnu.CmdLineParser;
import ltsa.lts.CompositeState;
import ltsa.lts.FileInput;
import ltsa.lts.PrintTransitions;
import ltsa.ui.FileOutput;
import org.apache.commons.io.FilenameUtils;
import org.apache.commons.lang.StringUtils;

import java.io.File;
import java.io.IOException;

/**
 * Created by Virginia Brassesco on 11/2/16.
 */
public class MTSACommandLineExecutor {

    public static void main(String[] args) {

        CmdLineParser cmdParser = new CmdLineParser();
        CmdLineParser.Option fileInput = cmdParser.addStringOption('f', "file");
        CmdLineParser.Option directoryInput = cmdParser.addStringOption('d', "directory");
        CmdLineParser.Option modelName = cmdParser.addStringOption('m', "model");

        if (args.length > 0) {
            try {
                cmdParser.parse(args);

                File file = new File(String.valueOf(cmdParser.getOptionValue(fileInput)));
                File directory = new File(String.valueOf(cmdParser.getOptionValue(directoryInput)));

                String modelToCompose = String.valueOf(cmdParser.getOptionValue(modelName));

                String model = StringUtils.defaultIfEmpty(modelToCompose, "C");

                if (directory.exists() && directory.isDirectory()) {
                    iterateDirectory(directory, model);
                } else if (file.exists()) {
                    buildControllerWithNWorkers(file, model);
                }

            } catch (CmdLineParser.OptionException e) {
                showUsage();
                System.exit(0);
            }
        } else {
            showUsage();
            System.exit(0);
        }
    }

    private static void buildControllerWithNWorkers(File inputFile, String model) {

        FileInput inputLTS;
        try {
            inputLTS = new FileInput(inputFile);
        } catch (IOException e) {
            e.printStackTrace();
            return;
        }
        try {
            FileOutput file = new FileOutput("transitions."+inputFile.getName());
            FileOutput outputFile = new FileOutput("output."+inputFile.getName());
            CompositeState cs = MTSCompiler.getInstance().compileComposite(model, inputLTS, outputFile);
            new PrintTransitions(cs.getComposition()).print(file);
            file.close();
            outputFile.close();
        } catch (IOException e) {
            e.printStackTrace();
        }

    }

    private static void iterateDirectory(File inputDirectory, String model) {
        for (File fileEntry : inputDirectory.listFiles()) {
            String filename = fileEntry.getName();
            if (fileEntry.isFile() && fileEntry.exists() && FilenameUtils.isExtension(filename, "lts")) {
                buildControllerWithNWorkers(fileEntry, model);
            }
        }
    }

    private static void showUsage() {
        String usage = "Test Multi Core usage:\n\t" +
                "Log with results will be written to local Log Directory = \"/log/\"\n" +
                "TestMultiCore --worker NUMBER_OF_WORKERS --file LTSFile\n\n" +
                "Available options:\n\n" +
                "\t(--file | -f) LTSFile: Specify the file .lts\n" +
                "\t(--directory | -d) Specify a directory with some .lts files\n" +
                "\t(--worker | -w) <NUMBER_OF_WORKERS> : Specify number of Workers to calculate game rank, default 1.\n";
        System.out.print(usage);
    }

}



