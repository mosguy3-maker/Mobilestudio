package com.mobilestudio.app;
import android.app.Activity;
import android.media.*;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.*;
import java.util.Random;

public class MainActivity extends Activity {
  protected void onCreate(Bundle b){
    super.onCreate(b);
    LinearLayout root=new LinearLayout(this);
    root.setOrientation(LinearLayout.VERTICAL);
    root.setPadding(24,24,24,24);
    root.setBackgroundColor(0xFF101014);
    TextView title=new TextView(this);
    title.setText("MOBILE STUDIO");
    title.setTextSize(28); title.setTextColor(0xFFFFFFFF);
    title.setGravity(Gravity.CENTER);
    root.addView(title);
    TextView sub=new TextView(this);
    sub.setText("Piano + Drums - Version 1");
    sub.setTextColor(0xFFAAAAAA); sub.setGravity(Gravity.CENTER);
    root.addView(sub);
    LinearLayout drums=new LinearLayout(this);
    String[] dn={"KICK","SNARE","HAT","CLAP"};
    for(int i=0;i<4;i++){
      final int t=i;
      Button btn=new Button(this); btn.setText(dn[i]);
      btn.setLayoutParams(new LinearLayout.LayoutParams(0,180,1));
      btn.setOnClickListener(v->playDrum(t));
      drums.addView(btn);
    }
    root.addView(drums);
    LinearLayout piano=new LinearLayout(this);
    String[] notes={"C","D","E","F","G","A","B","C"};
    double[] freq={261.63,293.66,329.63,349.23,392,440,493.88,523.25};
    for(int i=0;i<8;i++){
      final double f=freq[i];
      Button key=new Button(this); key.setText(notes[i]);
      key.setLayoutParams(new LinearLayout.LayoutParams(0,500,1));
      key.setOnClickListener(v->playTone(f));
      piano.addView(key);
    }
    root.addView(piano);
    setContentView(root);
  }
  void playTone(double freq){
    new Thread(()->{
      int sr=44100, len=sr;
      short[] buf=new short[len];
      for(int i=0;i<len;i++){
        double env=Math.exp(-3.0*i/len);
        double s=Math.sin(2*Math.PI*freq*i/sr)+0.4*Math.sin(4*Math.PI*freq*i/sr);
        buf[i]=(short)(s*env*12000);
      }
      play(buf,sr);
    }).start();
  }
  void playDrum(int type){
    new Thread(()->{
      int sr=44100, len=sr/2;
      short[] buf=new short[len]; Random r=new Random();
      for(int i=0;i<len;i++){
        double t=(double)i/sr, env=Math.exp(-18*t), s=0;
        if(type==0) s=Math.sin(2*Math.PI*(120-70*t)*t)*Math.exp(-10*t);
        if(type==1) s=(r.nextDouble()*2-1)*env+Math.sin(2*Math.PI*190*t)*env*0.5;
        if(type==2) s=(r.nextDouble()*2-1)*Math.exp(-60*t);
        if(type==3) s=(r.nextDouble()*2-1)*env*(0.5+0.5*Math.sin(2*Math.PI*25*t));
        buf[i]=(short)(s*16000);
      }
      play(buf,sr);
    }).start();
  }
  void play(short[] buf,int sr){
    AudioTrack at=new AudioTrack(AudioManager.STREAM_MUSIC,sr,
      AudioFormat.CHANNEL_OUT_MONO,AudioFormat.ENCODING_PCM_16BIT,
      buf.length*2,AudioTrack.MODE_STATIC);
    at.write(buf,0,buf.length); at.play();    try{ Thread.sleep(buf.length*1000L/sr+150); }catch(Exception e){}
    at.stop(); at.release();
  }
}
