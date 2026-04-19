package uz.vdw.model;
public record GasInfo(
        String name,
        String formula,
        double a,
        double b,
        double molarMass,
        String color
) {
    public static final GasInfo CO2 = new GasInfo(
            "Karbonat angidrid", "CO₂",
            0.3658,
            4.286e-5,
            44.01,
            "#E74C3C"
    );
    public static final GasInfo N2 = new GasInfo(
            "Azot", "N₂",
            0.1370,
            3.870e-5,
            28.014,
            "#3498DB"
    );
    public static final GasInfo H2O = new GasInfo(
            "Suv bug'i", "H₂O",
            0.5536,
            3.049e-5,
            18.015,
            "#1ABC9C"
    );
    public static final GasInfo CH4 = new GasInfo(
            "Metan", "CH₄",
            0.2283,
            4.278e-5,
            16.043,
            "#F39C12"
    );
    public static final GasInfo O2 = new GasInfo(
            "Kislorod", "O₂",
            0.1382,
            3.186e-5,
            31.999,
            "#9B59B6"
    );
    public static final GasInfo H2 = new GasInfo(
            "Vodorod", "H₂",
            0.02476,
            2.661e-5,
            2.016,
            "#2ECC71"
    );
    public static final GasInfo NH3 = new GasInfo(
            "Ammiak", "NH₃",
            0.4225,
            3.707e-5,
            17.031,
            "#E67E22"
    );
    public static final GasInfo HE = new GasInfo(
            "Geliy", "He",
            0.003457,
            2.370e-5,
            4.003,
            "#BDC3C7"
    );
    public static GasInfo[] allGases() {
        return new GasInfo[]{ CO2, N2, H2O, CH4, O2, H2, NH3, HE };
    }
    @Override
    public String toString() {
        return "%s (%s)".formatted(name, formula);
    }
}