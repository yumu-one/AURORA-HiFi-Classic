package com.aurora.hifi.classic;

import android.content.Context;
import android.net.Uri;
import java.io.*;
import java.nio.*;
import java.nio.charset.*;
import java.util.Arrays;

public final class LyricReader {
    private LyricReader(){}
    public static String read(Context context,Uri uri)throws Exception{
        InputStream stream=context.getContentResolver().openInputStream(uri);
        if(stream==null)throw new IllegalStateException("无法打开歌词文件");
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        try{
            byte[] buffer=new byte[8192];int n;
            while((n=stream.read(buffer))!=-1)out.write(buffer,0,n);
        }finally{try{stream.close();}catch(Exception ignored){}}
        byte[] data=out.toByteArray();
        int offset=0;Charset charset=Charset.forName("UTF-8");
        if(data.length>=3&&(data[0]&255)==0xEF&&(data[1]&255)==0xBB&&(data[2]&255)==0xBF)offset=3;
        else if(data.length>=2&&(data[0]&255)==0xFF&&(data[1]&255)==0xFE){charset=Charset.forName("UTF-16LE");offset=2;}
        else if(data.length>=2&&(data[0]&255)==0xFE&&(data[1]&255)==0xFF){charset=Charset.forName("UTF-16BE");offset=2;}
        if(offset>0)return new String(data,offset,data.length-offset,charset);
        try{
            CharsetDecoder decoder=Charset.forName("UTF-8").newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT);
            return decoder.decode(ByteBuffer.wrap(data)).toString();
        }catch(CharacterCodingException badUtf8){
            try{return new String(data,"GB18030");}
            catch(Exception ignored){return new String(data,Charset.defaultCharset());}
        }
    }
}
