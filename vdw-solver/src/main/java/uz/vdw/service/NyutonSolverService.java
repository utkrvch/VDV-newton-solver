package uz.vdw.service;
import uz.vdw.context.EquationContext;
import uz.vdw.exception.MaxIterationsExceededException;
import uz.vdw.model.GasInfo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
public class NyutonSolverService {
    private static final double TOLERANCE = 1e-12;
    private static final int MAX_ITERATIONS = 500;
    private static final double DERIVATIVE_GUARD = 1e-30;
    public record IterationStep(
            int    iteration,
            double volume,
            double fValue,
            double fPrime,
            double correction,
            double error
    ) {}
    public record SolverResult(
            double       volumeM3,
            double       volumeLiters,
            int          iterations,
            List<IterationStep> steps
    ) {
        public double volumeCm3() { return volumeM3 * 1e6; }
    }
    public SolverResult solve(GasInfo gas, EquationContext ctx) {
        final double a = gas.a();
        final double b = gas.b();
        final double P = ctx.getPressurePa();
        final double T = ctx.getTemperatureK();
        final double n = ctx.getMolCount();
        final double R = EquationContext.R;
        double V = (n * R * T) / P;
        List<IterationStep> steps = new ArrayList<>();
        for (int k = 0; k <= MAX_ITERATIONS; k++) {
            double fV  = computeF(V, a, b, n, P, T, R);
            double fPV = computeDerivative(V, a, b, n, P);
            double correction = fV / fPV;
            double error      = Math.abs(fV);
            steps.add(new IterationStep(k, V, fV, fPV, correction, error));
            if (error < TOLERANCE) {
                double vLiters = V * 1000.0;
                return new SolverResult(V, vLiters, k, Collections.unmodifiableList(steps));
            }
            if (Math.abs(fPV) < DERIVATIVE_GUARD) {
                throw new ArithmeticException(
                        ("Hosila nolga juda yaqin: f'(V) = %.3e. "
                         + "Newton qadami amalga oshmaydi. V = %.6e m³")
                                .formatted(fPV, V));
            }
            V = V - correction;
            double minVolume = n * b * 1.0001;
            if (V <= minVolume) {
                V = minVolume + Math.random() * minVolume * 0.1;
            }
        }
        double lastError = Math.abs(computeF(V, a, b, n, P, T, R));
        throw new MaxIterationsExceededException(MAX_ITERATIONS, V, lastError);
    }
    private double computeF(double V, double a, double b,
                             double n, double P, double T, double R) {
        double pressureCorrection = P + (a * n * n) / (V * V);
        double volumeCorrection   = V - n * b;
        return pressureCorrection * volumeCorrection - n * R * T;
    }
    private double computeDerivative(double V, double a, double b, double n, double P) {
        double V2 = V * V;
        double V3 = V2 * V;
        return P - (a * n * n) / V2 + (2.0 * a * n * n * n * b) / V3;
    }
    public double idealGasVolume(EquationContext ctx) {
        return (ctx.getMolCount() * EquationContext.R * ctx.getTemperatureK())
               / ctx.getPressurePa();
    }
    public List<double[]> computeTempVolumeProfile(
            GasInfo gas, EquationContext ctx,
            double tMin, double tMax, int points) {
        List<double[]> profile = new ArrayList<>(points);
        double step = (tMax - tMin) / (points - 1);
        for (int i = 0; i < points; i++) {
            double T = tMin + i * step;
            try {
                EquationContext tempCtx = new EquationContext(T, ctx.getPressurePa(), ctx.getMolCount());
                SolverResult result = solve(gas, tempCtx);
                profile.add(new double[]{ T, result.volumeLiters() });
            } catch (Exception ignored) {
            }
        }
        return profile;
    }
    public List<double[]> computePressureVolumeIsotherm(
            GasInfo gas, EquationContext ctx,
            double pMin, double pMax, int points) {
        List<double[]> profile = new ArrayList<>(points);
        double step = (pMax - pMin) / (points - 1);
        for (int i = 0; i < points; i++) {
            double P = pMin + i * step;
            if (P <= 0) continue;
            try {
                EquationContext pCtx = new EquationContext(ctx.getTemperatureK(), P, ctx.getMolCount());
                SolverResult result = solve(gas, pCtx);
                profile.add(new double[]{ P / 1e5, result.volumeLiters() });
            } catch (Exception ignored) {
            }
        }
        return profile;
    }
}