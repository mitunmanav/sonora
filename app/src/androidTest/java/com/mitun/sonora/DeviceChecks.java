package com.mitun.sonora;

import android.app.Instrumentation;
import android.os.Bundle;

/** One explicit entry point; each feature owns its checks and unknown names fail. */
public final class DeviceChecks extends Instrumentation {
    private Bundle arguments;

    @Override public void onCreate(Bundle arguments) {
        super.onCreate(arguments);
        this.arguments = arguments == null ? new Bundle() : arguments;
        start();
    }

    @Override public void onStart() {
        String suite = arguments.getString("check", "screensaver");
        switch (suite) {
            case "screensaver": com.mitun.sonora.ui.ScreensaverChecks.run(this); break;
            case "sound": com.mitun.sonora.tools.SoundChecks.run(this); break;
            case "inputs": com.mitun.sonora.tools.InputsChecks.run(this, arguments.getString("tv")); break;
            case "apps": AppChecks.run(this); break;
            case "screens": ScreenCaptures.run(this, arguments.getString("capture", "audit")); break;
            default:
                Bundle result = new Bundle();
                result.putString("stream", "\nFAIL: Unknown check '" + suite
                        + "'. Choose screensaver, sound, inputs, apps or screens.\n");
                finish(0, result);
        }
    }

    /** Assertions return to the suite reporter instead of crashing the main Looper. */
    public static void onMain(Instrumentation instrumentation, Runnable work) {
        Throwable[] error = {null};
        instrumentation.runOnMainSync(() -> {
            try { work.run(); } catch (Throwable failure) { error[0] = failure; }
        });
        if (error[0] != null) throw new AssertionError("UI check failed: " + error[0], error[0]);
    }
}
