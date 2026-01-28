package ltsa.ui;

import MTSSynthesis.controller.MonolithicFeatureCalculator;

public class EnvConfiguration {
    private String openFileName = null;
    private boolean outputFeatureData = true;

    private MonolithicFeatureCalculator<?, ?> featureCalculator = null;

    private static EnvConfiguration instance = null;

    private EnvConfiguration() {
    }

    public static EnvConfiguration getInstance() {
        if (instance == null) {
            instance = new EnvConfiguration();
        }
        return instance;
    }

    @SuppressWarnings("unchecked")
    public <S, A> MonolithicFeatureCalculator<S, A> getFeatureCalculator() {
        return (MonolithicFeatureCalculator<S, A>) featureCalculator;
    }

    @SuppressWarnings("unchecked")
    public <S, A> void setFeatureCalculator(MonolithicFeatureCalculator<S, A> featureCalculator) {
        this.featureCalculator = featureCalculator;
    }

    public String getOpenFileName() {
        return openFileName;
    }

    public EnvConfiguration setOpenFileName(String openFileName) {
        this.openFileName = openFileName;
        return this;
    }

    public boolean outputFeatureData() {
        return outputFeatureData;
    }

    public EnvConfiguration setOutputFeatureData(boolean outputFeatureData) {
        this.outputFeatureData = outputFeatureData;
        return this;
    }
}
