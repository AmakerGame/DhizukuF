package android.os;

/** Compile-time stub only (never packaged). */
public class Build {
    public static class VERSION {
        // Do not make this a constant variable: javac would inline 0 into the DEX.
        // At runtime the field is resolved against android.os.Build.VERSION.SDK_INT.
        public static int SDK_INT = 0;
    }
}
