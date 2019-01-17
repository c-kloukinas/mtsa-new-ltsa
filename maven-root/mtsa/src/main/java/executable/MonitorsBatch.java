package executable;

import MTSAClient.ac.ic.doc.mtsa.MTSCompiler;
import MTSSynthesis.ar.dc.uba.output.ChannelManager;
import MTSSynthesis.ar.dc.uba.output.MessageType;
import MTSSynthesis.ar.dc.uba.output.TextFile;
import MTSSynthesis.controller.gr.time.Mode;
import jargs.gnu.CmdLineParser;
import ltsa.ui.FileInput;

import java.io.File;
import java.io.IOException;
import java.net.URISyntaxException;
import java.text.SimpleDateFormat;
import java.util.Calendar;


/**
 * Created by ezecastellano on 7/6/17.
 * Inspired in TestMultiCore.java by Virginia Brassesco.
 */
public class MonitorsBatch {

    private static String NOT_EXIST = "The file or directory specified does not exist.";
    private static String OUTPUT_NOT_FOUND = "Warning: The output directory was not found. \n " +
                                            "The current directory will be used instead. ";


    public static void main(String[] args) {

        CmdLineParser cmdParser = new CmdLineParser();
        CmdLineParser.Option fileInput = cmdParser.addStringOption('i', "input");
        CmdLineParser.Option outputDirectory = cmdParser.addStringOption('o', "output");

        if (args.length > 0) {
            try {
                cmdParser.parse(args);

                File output = new File(String.valueOf(cmdParser.getOptionValue(outputDirectory)));
                String inputName = String.valueOf(cmdParser.getOptionValue(fileInput));
                File input = new File(inputName);
                String canonicalPath = "";

                ChannelManager myChanelManager = ChannelManager.getInstance();


                if(input == null)
                    return;
                else if(!input.exists()){
                        myChanelManager.outln(NOT_EXIST);
                        return;
                }

                if(output.exists()){
                    try {
                        canonicalPath = output.getCanonicalPath();
                    } catch (IOException e) {
                       myChanelManager.outln(OUTPUT_NOT_FOUND);
                    }
                }else{//Use the same directory as the input.
                    try {
                        canonicalPath = input.getCanonicalPath();
                        if (input.isFile()){
                            canonicalPath = canonicalPath.replaceAll(input.getName(),"");
                        }
                    } catch (IOException e) {
                        myChanelManager.outln("Cannot obtain output directory from input.");
                    }
                }

                //This is used later in Transition System Dispatcher to execute a particular method (not very elegant)
                myChanelManager.setMode(Mode.TRANSLATE_MONITOR);

                try {
                    if (input.isFile()){
                        processFile(canonicalPath, myChanelManager, input);
                    }else if (input.isDirectory()){
                        for (File fileEntry : input.listFiles()) {
                            processFile(canonicalPath, myChanelManager, fileEntry);
                        }
                    }
                } catch (IOException e) {
                    e.printStackTrace();
                }
                try {
                    myChanelManager.close();
                }catch(IOException e ){
                    e.printStackTrace();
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

    private static void processFile(String canonicalPath, ChannelManager myChanelManager, File fileEntry) throws IOException {
        String filename = fileEntry.getName();
        if (fileEntry.isFile() && fileEntry.exists() && isExtension(filename, "lts")) {
            initializeTranslateMonitorsChannels(myChanelManager, canonicalPath, filename.replace(".lts", ""));
            buildControllerWithNWorkers(fileEntry);
        }
    }

    private static void initializeTranslateMonitorsChannels(ChannelManager myChanelManager, String canonicalPath, String prefix) throws IOException {
        String prefixName = canonicalPath.replace("mtsa_models","state_machines") + "/" + prefix;
        TextFile transitions = new TextFile(prefixName + "_transitions.txt");
        TextFile states = new TextFile(prefixName + "_states.txt");
        myChanelManager.replaceOutput(MessageType.TRANSITIONS, transitions);
        myChanelManager.replaceOutput(MessageType.STATES,states);

    }


    private static void buildControllerWithNWorkers(File inputFile) {
        FileInput inputLTS;
        try {
            inputLTS = new FileInput(inputFile);
        } catch (IOException e) {
            e.printStackTrace();
            return;
        }
        ChannelManager.getInstance().outln(MessageType.REPORT, inputFile.getName() + ": ");
        ChannelManager.getInstance().out(MessageType.TIMELOG, inputFile.getName().replace(".lts","")+ "," );
        try {
            MTSCompiler.getInstance().compileComposite("C", inputLTS, ChannelManager.getInstance());
        } catch (IOException e) {
            e.printStackTrace();
        }
        ChannelManager.getInstance().outln(MessageType.TIMELOG, "");

    }


    private static boolean isExtension(String filename, String extension){
        String[] parts = filename.split("\\.");
        return parts.length > 1 && parts[parts.length-1].equals(extension);
    }

    private static void showUsage() {
        String usage = "MTSA - Monitors Batch usage:\n\t" +
                "Log with results will be written to the current directory or specified output directory.\n" +
                "BatchMode --input LTSFile|Directory\n\n" +
                "Available options:\n\n" +
                "\t(--input | -i) Input file or directory containing .lts files.\n" +
                "\t(--log | -l) Creates a file with more detailed logs during the execution. \n" +
                "\t(--output | -o) Output directory of the results and log files. By the default is the current location.\n";
        System.out.print(usage);
    }


}

