package MTSSynthesis.ar.dc.uba.output;

import MTSSynthesis.controller.gr.time.Mode;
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

    private static Mode mode = Mode.NORMAL;

    public void setMode(Mode mode){
        this.mode = mode;
    }

    public Mode getMode(){
        return mode;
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

    public void replaceOutput(MessageType type, LTSOutput output) throws IOException{
        this.removeAll(type);
        this.setUpOutput(type,output);
    }
    private void removeAll(MessageType type) throws IOException {
        for(LTSOutput old_output: channels.get(type)){
            if (old_output instanceof Closeable){
                ((Closeable) old_output).close();
            }
            outputs.remove(old_output);
        }
        channels.get(type).clear();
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
