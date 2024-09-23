package ltsa.ui;

public class EnvConfiguration {
    public String openFileName = null;

    private static EnvConfiguration instance = null;

    private EnvConfiguration() {
    }

    public static EnvConfiguration getInstance() {
        if (instance == null) {
            instance = new EnvConfiguration();
        }
        return instance;
    }
}
