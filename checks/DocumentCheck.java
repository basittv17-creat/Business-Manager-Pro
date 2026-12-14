package com.awasigogera.business;

import android.print.PageRange;
import java.io.*;
import java.util.*;

public final class DocumentCheck {
    public static void main(String[] args) throws Exception {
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
