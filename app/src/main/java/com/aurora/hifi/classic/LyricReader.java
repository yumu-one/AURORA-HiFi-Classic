package com.aurora.hifi.classic;

import android.content.Context;
import android.net.Uri;
import java.io.*;
import java.nio.charset.Charset;

public final class LyricReader {
    private LyricReader() {}
    public static String read(Context context, Uri uri) throws Exception {
        InputStream in=context.getContentResolver().openInputStream(uri);
        if(in==null) throw new IllegalStateException("无法打开歌词文件");
        try {
            BufferedReader r=new BufferedReader(new InputStreamReader(in, Charset.forName("UTF-8")));
            StringBuilder b=new StringBuilder(); String line;
            while((line=r.readLine())!=null) b.append(line).append('\n');
            r.close(); return b.toString();
        } finally { try { in.close(); } catch(Exception ignored) {} }
    }
}
