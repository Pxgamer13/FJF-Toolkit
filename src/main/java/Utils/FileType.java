package Utils;

public enum FileType {

    FJF("fjf"),
    CMPS("cmps"),
    TIM2("tim2"),
    TIM3("tim3"),
    TEXT("txt"),
    BIN("bin");
    

    private final String extension;

    FileType(String extension) {
        this.extension = extension;
    }

    public String getExtension() {
        return extension;
    }
}