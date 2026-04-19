package uz.vdw.exception;
public class MaxIterationsExceededException extends RuntimeException {
    private final int maxIterations;
    private final double lastValue;
    private final double lastError;
    public MaxIterationsExceededException(int maxIterations, double lastValue, double lastError) {
        super(("Newton-Raphson yaqinlashmadi: %d iteratsiyadan so'ng |f(V)| = %.6e > ε. "
               + "Oxirgi taxmin: V = %.6e m³. "
               + "Boshqacha boshlang'ich qiymat yoki parametrlarni tekshiring.")
                .formatted(maxIterations, lastError, lastValue));
        this.maxIterations = maxIterations;
        this.lastValue     = lastValue;
        this.lastError     = lastError;
    }
    public int getMaxIterations() { return maxIterations; }
    public double getLastValue()  { return lastValue; }
    public double getLastError()  { return lastError; }
}