package uz.vdw.context;
public final class EquationContext {
    public static final double R = 8.314;
    private final double temperatureK;
    private final double pressurePa;
    private final double molCount;
    public EquationContext(double temperatureK, double pressurePa, double molCount) {
        if (temperatureK <= 0)
            throw new IllegalArgumentException(
                    "Harorat musbat bo'lishi kerak. Berilgan: T = %.2f K".formatted(temperatureK));
        if (pressurePa <= 0)
            throw new IllegalArgumentException(
                    "Bosim musbat bo'lishi kerak. Berilgan: P = %.2f Pa".formatted(pressurePa));
        if (molCount <= 0)
            throw new IllegalArgumentException(
                    "Mol miqdori musbat bo'lishi kerak. Berilgan: n = %.4f mol".formatted(molCount));
        this.temperatureK = temperatureK;
        this.pressurePa   = pressurePa;
        this.molCount     = molCount;
    }
    public static EquationContext fromCelsius(double celsius, double pressurePa, double molCount) {
        return new EquationContext(celsius + 273.15, pressurePa, molCount);
    }
    public static EquationContext fromAtm(double temperatureK, double pressureAtm, double molCount) {
        return new EquationContext(temperatureK, pressureAtm * 101_325.0, molCount);
    }
    public double getTemperatureK()  { return temperatureK; }
    public double getPressurePa()    { return pressurePa; }
    public double getMolCount()      { return molCount; }
    public double getTemperatureC()  { return temperatureK - 273.15; }
    public double getPressureAtm()   { return pressurePa / 101_325.0; }
    public double getPressureBar()   { return pressurePa / 1e5; }
    @Override
    public String toString() {
        return "EquationContext{T=%.2f K (%.2f °C), P=%.2f Pa (%.4f atm), n=%.4f mol}"
                .formatted(temperatureK, getTemperatureC(), pressurePa, getPressureAtm(), molCount);
    }
}