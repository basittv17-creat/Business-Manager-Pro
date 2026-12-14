package com.awasigogera.business;

import android.print.PageRange;
import java.io.*;
import java.util.*;

public final class DocumentCheck {
    public static void main(String[] args) throws Exception {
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
        android.graphics.Typeface.class.getMethod("loadPreinstalledSystemFontMap").invoke(null);
        List<String> lines = new ArrayList<>();
        for (int i=0; i<120; i++) lines.add("Entry "+i);
        PageRange selected = new PageRange(1,1);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        PageRange[] result = ExportsKt.pdf(lines,bytes,new PageRange[]{selected});
        if (!Arrays.equals(result,new PageRange[]{selected}) ||
            !new String(bytes.toByteArray(),0,4,"US-ASCII").equals("%PDF"))
            throw new AssertionError("PDF page selection or signature failed");
        try (FileOutputStream out = new FileOutputStream(args[0])) {
            bytes.writeTo(out);
        }
        System.out.println("PDF signature and page range passed");
    }
}
