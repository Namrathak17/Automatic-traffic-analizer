import java.util.HashMap;
import java.util.Map;

public class SignalController {
    private String lane1 = "RED";
    private String lane2 = "GREEN";
    private int vehicleCount = 0;
    private int northCount = 0;
    private int eastCount = 0;
    private int southCount = 0;
    private int westCount = 0;
    private String mode = "Automatic east-west flow";
    private String activeAxis = "EW";
    private String nextAxis = "EW";
    private int yellowTicks = 0;

    public synchronized void updateAutomaticTraffic(int northCount, int eastCount, int southCount, int westCount) {
        this.northCount = northCount;
        this.eastCount = eastCount;
        this.southCount = southCount;
        this.westCount = westCount;
        this.vehicleCount = northCount + eastCount + southCount + westCount;

        int northSouthLoad = northCount + southCount;
        int eastWestLoad = eastCount + westCount;
        String desiredAxis = northSouthLoad > eastWestLoad + 1 ? "NS" : "EW";

        if (yellowTicks > 0) {
            yellowTicks--;
            lane1 = "YELLOW";
            lane2 = "YELLOW";
            mode = "Automatic phase switching";
            if (yellowTicks == 0) {
                applyAxis(nextAxis, northSouthLoad, eastWestLoad);
            }
            return;
        }

        if (!desiredAxis.equals(activeAxis)) {
            nextAxis = desiredAxis;
            yellowTicks = 2;
            lane1 = "YELLOW";
            lane2 = "YELLOW";
            mode = "Automatic phase switching";
        } else {
            applyAxis(activeAxis, northSouthLoad, eastWestLoad);
        }
    }

    private void applyAxis(String axis, int northSouthLoad, int eastWestLoad) {
        activeAxis = axis;
        if ("NS".equals(axis)) {
            lane1 = "GREEN";
            lane2 = "RED";
            mode = "Automatic north-south flow";
        } else {
            lane1 = "RED";
            lane2 = "GREEN";
            mode = "Automatic east-west flow";
        }

        if (Math.abs(northSouthLoad - eastWestLoad) <= 1) {
            mode = mode + " (balanced)";
        }
    }

    public synchronized Map<String, String> getCurrentSignalState() {
        Map<String, String> state = new HashMap<>();
        state.put("lane1", lane1);
        state.put("lane2", lane2);
        state.put("mode", mode);
        state.put("vehicleCount", String.valueOf(vehicleCount));
        state.put("northCount", String.valueOf(northCount));
        state.put("eastCount", String.valueOf(eastCount));
        state.put("southCount", String.valueOf(southCount));
        state.put("westCount", String.valueOf(westCount));
        state.put("activeAxis", activeAxis);
        return state;
    }

    public synchronized String getSignalStateJSON() {
        return "{"
            + "\"lane1\":\"" + lane1 + "\","
            + "\"lane2\":\"" + lane2 + "\","
            + "\"mode\":\"" + mode + "\","
            + "\"vehicleCount\":" + vehicleCount + ","
            + "\"northCount\":" + northCount + ","
            + "\"eastCount\":" + eastCount + ","
            + "\"southCount\":" + southCount + ","
            + "\"westCount\":" + westCount + ","
            + "\"activeAxis\":\"" + activeAxis + "\""
            + "}";
    }

    public synchronized String getLane1State() {
        return lane1;
    }

    public synchronized String getLane2State() {
        return lane2;
    }

    public synchronized String getMode() {
        return mode;
    }
}
