package MTSSynthesis.controller.gr.time;
import MTSAClient.ac.ic.doc.mtsa.MTSCompiler;
import MTSSynthesis.ar.dc.uba.output.ChannelManager;
import MTSSynthesis.ar.dc.uba.output.TextFile;
import MTSSynthesis.ar.dc.uba.output.MessageType;
import com.google.zxing.common.StringUtils;
import jargs.gnu.CmdLineParser;
import ltsa.ui.FileInput;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Calendar;


/**
 * Created by ezecastellano on 7/6/17.
 * Inspired in TestMultiCore.java by Virginia Brassesco.
 */
public class BatchMode {

    private static String NOT_EXIST = "The file or directory specified does not exist.";
    private static String OUTPUT_NOT_FOUND = "Warning: The output directory was not found. \n " +
                                            "The current directory will be used instead. ";


    public static void main(String[] args) {

        CmdLineParser cmdParser = new CmdLineParser();
        CmdLineParser.Option fileInput = cmdParser.addStringOption('i', "input");
        CmdLineParser.Option outputDirectory = cmdParser.addStringOption('o', "output");
        CmdLineParser.Option logFile = cmdParser.addBooleanOption('l', "log");
        CmdLineParser.Option debugFile = cmdParser.addBooleanOption('d', "debug");


        if (args.length > 0) {
            try {
                cmdParser.parse(args);

                File output = new File(String.valueOf(cmdParser.getOptionValue(outputDirectory)));
                File input = new File(String.valueOf(cmdParser.getOptionValue(fileInput)));
                Boolean log = cmdParser.getOptionValue(logFile) != null;
                Boolean debug = cmdParser.getOptionValue(debugFile) != null;
                String canonicalPath = "";

                ChannelManager myChanelManager = ChannelManager.getInstance();

                if(input == null)
                    return;
                else if(!input.exists()){
                    myChanelManager.outln(NOT_EXIST);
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
                    } catch (IOException e) {
                        myChanelManager.outln(NOT_EXIST);
                    }
                }

                myChanelManager.setMode(Mode.TRANSLATE_PYTHON);

                try {
                    String prefixName = canonicalPath + "/";

                    if (myChanelManager.getMode().equals(Mode.TRANSLATE_MONITOR)) {
                        for (File fileEntry : input.listFiles()) {
                            String filename = fileEntry.getName();
                            if (fileEntry.isFile() && fileEntry.exists() && isExtension(filename, "lts")) {
                                initializeTranslateMonitorsChannels(myChanelManager, canonicalPath, filename.replace(".lts", ""));
                                buildControllerWithNWorkers(fileEntry);
                            }
                        }
                    } else if (myChanelManager.getMode().equals(Mode.TRANSLATE_PYTHON)){
                        for (File fileEntry : input.listFiles()) {
                            String filename = fileEntry.getName();
                            if (fileEntry.isFile() && fileEntry.exists() && isExtension(filename, "lts")) {
                                initializeTranslatePythonChannels(myChanelManager, canonicalPath, filename.replace(".lts", ""));
                                buildControllerWithNWorkers(fileEntry);
                            }
                        }
                    }else{
                        initializeEvaluationChannels(log, debug, myChanelManager, prefixName);
                        if (input.isDirectory()) {
                            iterateDirectory(input);
                        } else{
                            buildControllerWithNWorkers(input);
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

    private static void initializeEvaluationChannels(Boolean log, Boolean debug, ChannelManager myChanelManager, String canonicalPath) throws IOException {
        String prefixName = canonicalPath + new SimpleDateFormat("yyyyMMdd_HHmmss").format(Calendar.getInstance().getTime());

        TextFile report = new TextFile(prefixName + "_RESULT.TXT");
        myChanelManager.setUpOutput(MessageType.REPORT, report);
        if(log){
            TextFile logs = new TextFile(prefixName + "_LOGS.TXT");
            myChanelManager.setUpOutput(MessageType.LOG, logs);
        }
        if(debug){
            TextFile logs = new TextFile(prefixName + "_DEBUG.TXT");
            myChanelManager.setUpOutput(MessageType.DEBUG, logs);
        }
        TextFile logs = new TextFile(prefixName + "_TEMP.TXT");
        myChanelManager.setUpOutput(MessageType.TEMPORAL, logs);

        TextFile statelogs = new TextFile(prefixName + "_STATES.TXT");
        myChanelManager.setUpOutput(MessageType.STATESLOG, statelogs);

        TextFile timelogs = new TextFile(prefixName + "_TIME.csv");
        myChanelManager.setUpOutput(MessageType.TIMELOG, timelogs);
        myChanelManager.outln(MessageType.TIMELOG, ",Embed Fluents, Game, Game States , GR Strategy, GR States, Universal Strategy, Universal States,#Starts,#Ends,#Controllable, #Uncontrollable ,GR to MTS, Universal to MTS, MinNT on GR, MinNT on Universal, #NonDom Controllers ,  Explore All NonDom,  " +
                "Transitions Removed, Best on Universal States, Best on Universal, All Universal Schedules, #Controllers, All Universal Schedules 1c, #Controllers 1c, All Best Schedules, #Best Controllers, Evaluation (all controllers) Time, ");
    }

    private static void initializeTranslateMonitorsChannels(ChannelManager myChanelManager, String canonicalPath, String prefix) throws IOException {
        String prefixName = canonicalPath.replace("mtsa_models","state_machines") + "/" + prefix;
        TextFile transitions = new TextFile(prefixName + "_transitions.txt");
        TextFile states = new TextFile(prefixName + "_states.txt");
        myChanelManager.replaceOutput(MessageType.TRANSITIONS, transitions);
        myChanelManager.replaceOutput(MessageType.STATES,states);

    }

    private static void initializeTranslatePythonChannels(ChannelManager myChanelManager, String canonicalPath, String prefix) throws IOException {
        String prefixName = canonicalPath.replace("mtsa_models","python_models") + "/" + prefix;
        TextFile output_py = new TextFile(prefixName + ".py");
        myChanelManager.replaceOutput(MessageType.PYTHON, output_py);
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


    private static void iterateDirectory(File inputDirectory) {
        for (File fileEntry : inputDirectory.listFiles()) {
            String filename = fileEntry.getName();
            if (fileEntry.isFile() && fileEntry.exists() && isExtension(filename, "lts")) {
                buildControllerWithNWorkers(fileEntry);
            }
        }
    }


    private static boolean isExtension(String filename, String extension){
        String[] parts = filename.split("\\.");
        return parts.length > 1 && parts[parts.length-1].equals(extension);
    }


    private static void showUsage() {
        String usage = "Latency Evaluation usage:\n\t" +
                "Log with results will be written to the current directory or specified output directory.\n" +
                "BatchMode --input LTSFile|Directory\n\n" +
                "Available options:\n\n" +
                "\t(--input | -i) Input file or directory containing .lts files.\n" +
                "\t(--log | -l) Creates a file with more detailed logs during the execution. \n" +
                "\t(--output | -o) Output directory of the results and log files. By the default is the current location.\n";
        System.out.print(usage);
    }


}

