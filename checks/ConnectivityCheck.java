package com.awasigogera.business;

import java.util.Scanner;
import java.util.concurrent.FutureTask;

public final class ConnectivityCheck {
    private static void check() throws Exception {
        java.net.URL endpoint = new java.net.URL("https://business-manager-pro-api.votingpostermaker.workers.dev/health");
        javax.net.ssl.HttpsURLConnection http = (javax.net.ssl.HttpsURLConnection) endpoint.openConnection();
        http.setInstanceFollowRedirects(false);
        http.setConnectTimeout(15000);
        http.setReadTimeout(15000);
        try (Scanner scanner = new Scanner(http.getInputStream(),"UTF-8")) {
            org.json.JSONObject health = new org.json.JSONObject(scanner.useDelimiter("\\A").next());
            if (!health.getBoolean("ok") || !"1.0.0".equals(health.getString("version")) ||
                !"business-manager-pro-api".equals(health.getString("service"))) throw new AssertionError("Unexpected API");
            System.out.println("Android HTTPS to Worker 1.0.0 passed");
        } finally { http.disconnect(); }
    }

    private static void checkWithDnsRetry() throws Exception {
        for (int attempt = 1; ; attempt++) {
            try {
                check();
                return;
            } catch (java.net.UnknownHostException failure) {
                if (attempt == 3) throw failure;
                System.out.println("Android DNS not ready, retrying the Worker HTTPS check");
                Thread.sleep(8000L * attempt);
            }
        }
    }

    public static void main(String[] args) {
        try {
            android.os.Looper.prepareMainLooper();
            FutureTask<Void> task = new FutureTask<>(()->{checkWithDnsRetry();return null;});
            new Thread(task).start();
            task.get(80, java.util.concurrent.TimeUnit.SECONDS);
        } catch(Throwable failure) {
            for(Throwable t=failure; t!=null; t=t.getCause()) {
                System.err.println(t.getClass().getName());
                StackTraceElement[] trace=t.getStackTrace();
                for(int i=0;i<Math.min(5,trace.length);i++) System.err.println(trace[i]);
            }
            System.exit(1);
        }
    }
}
