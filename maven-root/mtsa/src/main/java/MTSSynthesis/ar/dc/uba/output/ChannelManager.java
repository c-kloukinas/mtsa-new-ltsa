package MTSSynthesis.ar.dc.uba.output;

import ltsa.lts.LTSOutput;
import ltsa.ui.StandardOutput;

import java.io.Closeable;
import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;

/**
 * Created by ezecastellano on 7/6/17.
 */
public class ChannelManager implements LTSOutput, Closeable{

    private static ChannelManager instance = null;

    private static  HashMap<MessageType, Set<LTSOutput>> channels;

    private static Set<LTSOutput> outputs;

    private ChannelManager(){}

    private static boolean batch = false;

    public void batchMode(){
        batch = true;
    }

    public boolean isBatch(){
        return batch;
    }

    public static ChannelManager getInstance() {
        if(instance == null) {
            instance = new ChannelManager();
            channels = new HashMap<>();
            outputs = new HashSet<>();
            for(MessageType type: MessageType.values()){
                channels.put(type, new HashSet<LTSOutput>());
            }
            instance.setUpOutput(MessageType.DEFAULT, new StandardOutput());
        }
        return instance;
    }

    @Override
    public void out(String str) {
        this.out(MessageType.DEFAULT, str);
    }

    @Override
    public void outln(String str) {
        this.outln(MessageType.DEFAULT, str);
    }

    @Override
    public void clearOutput() {
        this.clearOutput(MessageType.DEFAULT);

    }

    public void out(MessageType type, String str){
        for (LTSOutput output: channels.get(type)){
            output.out(str);
        }
    }

    public void outln(MessageType type, String str){
        for (LTSOutput output: channels.get(type)){
            output.outln(str);
        }
    }

    public void clearOutput(MessageType type){
        for (LTSOutput output: channels.get(type)){
            output.clearOutput();
        }
    }

    public void outlnAllChannels(String str){
        for(LTSOutput output: outputs){
            output.outln(str);
        }
    }

    public void setUpOutput(MessageType type, LTSOutput output){
        outputs.add(output);
        channels.get(type).add(output);
    }

    public void close() throws IOException{
        for(LTSOutput output: outputs){
            if (output instanceof Closeable){
                ((Closeable) output).close();
            }
        }

        channels.clear();
        outputs.clear();
        instance = null;
    }

}
