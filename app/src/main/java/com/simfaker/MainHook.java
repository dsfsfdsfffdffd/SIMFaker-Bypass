package com.simfaker;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

import java.io.BufferedReader;
import java.io.FileReader;
import java.util.HashMap;
import java.util.Map;

public class MainHook implements IXposedHookLoadPackage {

    // डिफ़ॉल्ट वैल्यूज (अगर फाइल नहीं मिली तो)
    private static final String DEFAULT_NUMBER = "+919876543210";
    private static final String DEFAULT_OPERATOR = "Jio";
    private static final String DEFAULT_IMSI = "405840123456789";
    private static final String DEFAULT_IMEI = "354686987654321";

    // ग्लोबल वैरिएबल्स जो Config फाइल से भरेंगे
    private String fakeNumber = DEFAULT_NUMBER;
    private String fakeOperator = DEFAULT_OPERATOR;
    private String fakeImsi = DEFAULT_IMSI;
    private String fakeImei = DEFAULT_IMEI;

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {

        // === 1. केवल टारगेट ऐप्स पर ही हूक लगे ===
        String[] targets = {
            "com.phonepe.app",
            "net.one97.paytm",
            "in.org.npci.upiapp",
            "com.google.android.apps.nbu.paisa.user",
            "com.ybl"
        };

        boolean isTarget = false;
        for (String pkg : targets) {
            if (lpparam.packageName.equals(pkg)) {
                isTarget = true;
                break;
            }
        }
        if (!isTarget) return;

        XposedBridge.log("[SIMFaker] 🚀 Loading Module for: " + lpparam.packageName);

        // === 2. Config फाइल से डेटा पढ़ें ===
        loadConfigFromFile();

        ClassLoader cl = lpparam.classLoader;
        Class<?> tmClass = null;
        try {
            tmClass = cl.loadClass("android.telephony.TelephonyManager");
        } catch (Throwable t) {
            XposedBridge.log("[SIMFaker] ❌ TelephonyManager class not found");
            return;
        }

        // === 3. TelephonyManager Methods को Hook करें ===
        
        // getLine1Number
        hookStringMethod(tmClass, "getLine1Number", fakeNumber);
        
        // getSimOperator
        hookStringMethod(tmClass, "getSimOperator", fakeOperator);
        
        // getSimOperatorName
        hookStringMethod(tmClass, "getSimOperatorName", fakeOperator);
        
        // getNetworkOperator
        hookStringMethod(tmClass, "getNetworkOperator", fakeOperator);
        
        // getNetworkOperatorName
        hookStringMethod(tmClass, "getNetworkOperatorName", fakeOperator);
        
        // getSubscriberId (IMSI)
        hookStringMethod(tmClass, "getSubscriberId", fakeImsi);
        
        // getSimSerialNumber
        hookStringMethod(tmClass, "getSimSerialNumber", fakeImsi); // IMSI को ही Serial के रूप में देते हैं
        
        // getDeviceId (Old IMEI)
        hookStringMethod(tmClass, "getDeviceId", fakeImei);
        
        // getImei (New Android)
        hookStringMethod(tmClass, "getImei", fakeImei);
        
        // getMeid
        hookStringMethod(tmClass, "getMeid", fakeImei);

        XposedBridge.log("[SIMFaker] ✅ ACTIVE | Number: " + fakeNumber + " | Operator: " + fakeOperator);
    }

    // Helper Function: Config फाइल पढ़ना
    private void loadConfigFromFile() {
        try {
            java.io.File configFile = new java.io.File("/sdcard/SIMFaker/config.txt");
            if (configFile.exists()) {
                BufferedReader reader = new BufferedReader(new FileReader(configFile));
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.startsWith("NUMBER=")) {
                        fakeNumber = line.substring(7).trim();
                    } else if (line.startsWith("OPERATOR=")) {
                        fakeOperator = line.substring(9).trim();
                    } else if (line.startsWith("IMSI=")) {
                        fakeImsi = line.substring(5).trim();
                    } else if (line.startsWith("IMEI=")) {
                        fakeImei = line.substring(5).trim();
                    }
                }
                reader.close();
                XposedBridge.log("[SIMFaker] 📂 Config Loaded from File: " + fakeNumber);
            } else {
                XposedBridge.log("[SIMFaker] ⚠️ Config file not found. Using defaults.");
            }
        } catch (Exception e) {
            XposedBridge.log("[SIMFaker] ❌ Error reading config: " + e.getMessage());
        }
    }

    // Helper Function: किसी भी String Return करने वाले Method को Hook करना
    private void hookStringMethod(Class<?> clazz, String methodName, String returnValue) {
        try {
            XposedHelpers.findAndHookMethod(clazz, methodName, new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    param.setResult(returnValue);
                }
            });
        } catch (Throwable t) {
            XposedBridge.log("[SIMFaker] Method " + methodName + " not found or already hooked.");
        }
    }
}
