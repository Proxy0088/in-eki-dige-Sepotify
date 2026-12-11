package mobile;

import go.Seq;

public abstract class Mobile {
    static {
        Seq.touch();
        _init();
    }

    private Mobile() {}

    private static native void _init();

    public static void touch() {}

    public static native void connect();

    public static native boolean connectPending();

    public static native String directApps();

    public static native String exitCountry();

    public static native boolean isOn();

    public static native String lastError();

    public static native void networkChanged(boolean connected);

    public static native String proxyAddress();

    public static native boolean running();

    public static native void setOn(boolean on);

    public static native String speed();

    public static native void start(String dataDir, boolean on) throws Exception;

    public static native void stop();

    public static native void stopTun();

    public static native String tunConfig(int fd) throws Exception;

    public static native int tunMTU();
}
