package com.aurora.hifi.classic;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;

public class CropEditorView extends View {
    private final Bitmap bitmap;
    private final Paint paint=new Paint(3);
    private final Paint shade=new Paint();
    private final Paint border=new Paint(3);
    private final ScaleGestureDetector scaleDetector;
    private float zoom=1f, offsetX=0f, offsetY=0f, lastX,lastY, baseScale=1f;
    private RectF crop=new RectF();
    public CropEditorView(Context context,Bitmap source){
        super(context);bitmap=source;
        shade.setColor(0x99000000);border.setColor(0xFFE3E8ED);border.setStyle(Paint.Style.STROKE);border.setStrokeWidth(2f);
        scaleDetector=new ScaleGestureDetector(context,new ScaleGestureDetector.SimpleOnScaleGestureListener(){
            public boolean onScale(ScaleGestureDetector detector){zoom=Math.max(1f,Math.min(5f,zoom*detector.getScaleFactor()));invalidate();return true;}
        });
    }
    protected void onDraw(Canvas canvas){
        super.onDraw(canvas);if(bitmap==null)return;
        float w=getWidth(),h=getHeight(),cw=w- dp(28),ch=Math.min(h-dp(32),cw*16f/9f);
        if(ch<=0)return;float left=(w-cw)/2f,top=(h-ch)/2f;crop.set(left,top,left+cw,top+ch);
        baseScale=Math.max(cw/bitmap.getWidth(),ch/bitmap.getHeight());
        float scale=baseScale*zoom,bw=bitmap.getWidth()*scale,bh=bitmap.getHeight()*scale;
        float cx=w/2f+offsetX,cy=h/2f+offsetY;
        float minX=crop.right-bw/2f,maxX=crop.left+bw/2f,minY=crop.bottom-bh/2f,maxY=crop.top+bh/2f;
        cx=Math.max(minX,Math.min(maxX,cx));cy=Math.max(minY,Math.min(maxY,cy));offsetX=cx-w/2f;offsetY=cy-h/2f;
        canvas.save();canvas.clipRect(crop);canvas.translate(cx,cy);canvas.scale(scale,scale);canvas.drawBitmap(bitmap,-bitmap.getWidth()/2f,-bitmap.getHeight()/2f,paint);canvas.restore();
        canvas.drawRect(0,0,w,crop.top,shade);canvas.drawRect(0,crop.bottom,w,h,shade);canvas.drawRect(0,crop.top,crop.left,crop.bottom,shade);canvas.drawRect(crop.right,crop.top,w,crop.bottom,shade);
        canvas.drawRect(crop,border);
        Paint grid=new Paint(3);grid.setColor(0x66FFFFFF);grid.setStrokeWidth(1f);
        canvas.drawLine(crop.left+crop.width()/3,crop.top,crop.left+crop.width()/3,crop.bottom,grid);
        canvas.drawLine(crop.left+crop.width()*2/3,crop.top,crop.left+crop.width()*2/3,crop.bottom,grid);
        canvas.drawLine(crop.left,crop.top+crop.height()/3,crop.right,crop.top+crop.height()/3,grid);
        canvas.drawLine(crop.left,crop.top+crop.height()*2/3,crop.right,crop.top+crop.height()*2/3,grid);
    }
    public boolean onTouchEvent(MotionEvent event){
        scaleDetector.onTouchEvent(event);
        if(event.getPointerCount()>1)return true;
        if(event.getAction()==MotionEvent.ACTION_DOWN){lastX=event.getX();lastY=event.getY();return true;}
        if(event.getAction()==MotionEvent.ACTION_MOVE){float dx=event.getX()-lastX,dy=event.getY()-lastY;offsetX+=dx;offsetY+=dy;lastX=event.getX();lastY=event.getY();invalidate();return true;}
        return true;
    }
    public Bitmap getCroppedBitmap(int outWidth,int outHeight){
        if(bitmap==null||crop.width()<=0)return null;
        float scale=baseScale*zoom,cx=getWidth()/2f+offsetX,cy=getHeight()/2f+offsetY;
        float left=(crop.left-cx)/scale+bitmap.getWidth()/2f,top=(crop.top-cy)/scale+bitmap.getHeight()/2f;
        float right=(crop.right-cx)/scale+bitmap.getWidth()/2f,bottom=(crop.bottom-cy)/scale+bitmap.getHeight()/2f;
        left=Math.max(0,left);top=Math.max(0,top);right=Math.min(bitmap.getWidth(),right);bottom=Math.min(bitmap.getHeight(),bottom);
        if(right<=left||bottom<=top)return null;
        Bitmap part=Bitmap.createBitmap(bitmap,(int)left,(int)top,Math.max(1,(int)(right-left)),Math.max(1,(int)(bottom-top)));
        Bitmap result=Bitmap.createScaledBitmap(part,outWidth,outHeight,true);if(part!=bitmap&&!part.isRecycled())part.recycle();return result;
    }
    private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+0.5f);}
}