package com.mobilestudio.app;
import android.app.Activity;
import android.content.SharedPreferences;
import android.media.*;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.*;
import java.util.Random;

public class MainActivity extends Activity {
  static final int STEPS=16;
  boolean[][] grid=new boolean[4][STEPS];
  Button[][] cells=new Button[4][STEPS];
  Button[] melodyCells=new Button[STEPS];
  double[] melodyFreq=new double[STEPS];
  String[] melodyName=new String[STEPS];
  boolean playing=false, recording=false;
  int bpm=120, step=0, recPos=0, highlight=-1;
  TextView bpmText;

  protected void onCreate(Bundle b){
    super.onCreate(b);
    for(int i=0;i<STEPS;i++) melodyName[i]="-";
    load();
    LinearLayout root=new LinearLayout(this);
    root.setOrientation(LinearLayout.VERTICAL);
    root.setPadding(16,16,16,16);
    root.setBackgroundColor(0xFF101014);
    TextView title=new TextView(this);
    title.setText("MOBILE STUDIO");
    title.setTextSize(26); title.setTextColor(0xFFFFFFFF);
    title.setGravity(Gravity.CENTER); root.addView(title);

    String[] dn={"KICK","SNARE","HAT","CLAP"};
    for(int r=0;r<4;r++){
      LinearLayout row=new LinearLayout(this);
      TextView label=new TextView(this);
      label.setText(dn[r]); label.setTextColor(0xFFFFFFFF); label.setTextSize(11);
      label.setLayoutParams(new LinearLayout.LayoutParams(105,120));
      row.addView(label);
      for(int c=0;c<STEPS;c++){
        final int rr=r, cc=c;
        Button btn=new Button(this); btn.setTextSize(10); btn.setPadding(0,0,0,0);
        btn.setLayoutParams(new LinearLayout.LayoutParams(0,120,1));
        cells[r][c]=btn; paint(r,c);
        btn.setOnClickListener(v->{ grid[rr][cc]=!grid[rr][cc]; paint(rr,cc); save(); if(grid[rr][cc]) playDrum(rr); });
        row.addView(btn);
      }
      root.addView(row);
    }

    LinearLayout mrow=new LinearLayout(this);
    TextView mlabel=new TextView(this);
    mlabel.setText("MELODY"); mlabel.setTextColor(0xFFFFD54F); mlabel.setTextSize(11);
    mlabel.setLayoutParams(new LinearLayout.LayoutParams(105,120));
    mrow.addView(mlabel);
    for(int c=0;c<STEPS;c++){
      final int cc=c;
      Button btn=new Button(this); btn.setTextSize(11); btn.setPadding(0,0,0,0);
      btn.setLayoutParams(new LinearLayout.LayoutParams(0,120,1));
      melodyCells[c]=btn; paintMelody(c);
      btn.setOnClickListener(v->{ melodyFreq[cc]=0; melodyName[cc]="-"; paintMelody(cc); save(); });
      mrow.addView(btn);
    }
    root.addView(mrow);

    LinearLayout controls=new LinearLayout(this);
    Button playBtn=new Button(this); playBtn.setText("PLAY");
    playBtn.setLayoutParams(new LinearLayout.LayoutParams(0,150,1));
    playBtn.setOnClickListener(v->{
      playing=!playing;
      playBtn.setText(playing?"STOP":"PLAY");
      if(playing) startLoop();
    });
    controls.addView(playBtn);
    Button recBtn=new Button(this); recBtn.setText("REC");
    recBtn.setLayoutParams(new LinearLayout.LayoutParams(0,150,1));
    recBtn.setOnClickListener(v->{
      recording=!recording;
      if(recording) recPos=0;
      recBtn.setText(recording?"REC ●":"REC");
      recBtn.setBackgroundColor(recording?0xFFD32F2F:0xFF2A2A32);
      recBtn.setTextColor(0xFFFFFFFF);
    });
    controls.addView(recBtn);
    Button clearBtn=new Button(this); clearBtn.setText("CLEAR");
    clearBtn.setLayoutParams(new LinearLayout.LayoutParams(0,150,1));
    clearBtn.setOnClickListener(v->{
      for(int r=0;r<4;r++) for(int c=0;c<STEPS;c++){ grid[r][c]=false; paint(r,c); }
      for(int c=0;c<STEPS;c++){ melodyFreq[c]=0; melodyName[c]="-"; paintMelody(c); }
      save();
    });
    controls.addView(clearBtn);
    root.addView(controls);

    bpmText=new TextView(this);
    bpmText.setText("Tempo: "+bpm+" BPM"); bpmText.setTextColor(0xFFFFFFFF);
    bpmText.setGravity(Gravity.CENTER); root.addView(bpmText);
    SeekBar seek=new SeekBar(this);
    seek.setMax(100); seek.setProgress(bpm-60);
    seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
      public void onProgressChanged(SeekBar s,int p,boolean u){ bpm=60+p; bpmText.setText("Tempo: "+bpm+" BPM"); if(u) save(); }
      public void onStartTrackingTouch(SeekBar s){}
      public void onStopTrackingTouch(SeekBar s){ save(); }
    });
    root.addView(seek);

    LinearLayout piano=new LinearLayout(this);
    String[] notes={"C","D","E","F","G","A","B","C"};
    double[] freq={261.63,293.66,329.63,349.23,392,440,493.88,523.25};
    for(int i=0;i<8;i++){
      final double f=freq[i]; final String n=notes[i];
      Button key=new Button(this); key.setText(notes[i]);
      key.setLayoutParams(new LinearLayout.LayoutParams(0,380,1));
      key.setOnClickListener(v->{
        playTone(f);
        if(recording){
          melodyFreq[recPos]=f; melodyName[recPos]=n; paintMelody(recPos); save();
          recPos=(recPos+1)%STEPS;
        }
      });
      piano.addView(key);
    }
    root.addView(piano);
    setContentView(root);
  }

  void save(){
    SharedPreferences p=getSharedPreferences("studio",MODE_PRIVATE);
    StringBuilder g=new StringBuilder();
    for(int r=0;r<4;r++) for(int c=0;c<STEPS;c++) g.append(grid[r][c]?'1':'0');
    StringBuilder m=new StringBuilder(), n=new StringBuilder();
    for(int c=0;c<STEPS;c++){ m.append(melodyFreq[c]).append(","); n.append(melodyName[c]).append(","); }
    p.edit().putString("grid",g.toString()).putString("melody",m.toString())
      .putString("names",n.toString()).putInt("bpm",bpm).apply();
  }

  void load(){
    SharedPreferences p=getSharedPreferences("studio",MODE_PRIVATE);
    bpm=p.getInt("bpm",120);
    String g=p.getString("grid",null);
    if(g==null || g.length()<64){
      grid[0][0]=grid[0][8]=true;
      grid[1][4]=grid[1][12]=true;
      for(int i=0;i<STEPS;i+=2) grid[2][i]=true;
      return;
    }
    int k=0;
    for(int r=0;r<4;r++) for(int c=0;c<STEPS;c++) grid[r][c]=g.charAt(k++)=='1';
    String[] m=p.getString("melody","").split(",");
    String[] n=p.getString("names","").split(",");
    for(int c=0;c<STEPS && c<m.length;c++){
      try{ melodyFreq[c]=Double.parseDouble(m[c]); }catch(Exception e){}
      if(c<n.length && n[c].length()>0) melodyName[c]=n[c];
    }
  }

  void paint(int r,int c){
    cells[r][c].setText(grid[r][c]?"●":"○");
    int col=grid[r][c]?0xFF00C853:0xFF2A2A32;
    if(c==highlight) col=grid[r][c]?0xFFB9F6CA:0xFF757575;
    cells[r][c].setBackgroundColor(col);
    cells[r][c].setTextColor(0xFFFFFFFF);
  }
  void paintMelody(int c){
    melodyCells[c].setText(melodyName[c]);
    int col=melodyFreq[c]>0?0xFFFF8F00:0xFF2A2A32;
    if(c==highlight) col=melodyFreq[c]>0?0xFFFFE082:0xFF757575;
    melodyCells[c].setBackgroundColor(col);
    melodyCells[c].setTextColor(0xFFFFFFFF);
  }
  void paintColumn(int c){
    if(c<0) return;
    for(int r=0;r<4;r++) paint(r,c);
    paintMelody(c);
  }

  void startLoop(){
    new Thread(()->{
      while(playing){
        final int cur=step, prev=(step+STEPS-1)%STEPS;
        highlight=cur;
        runOnUiThread(()->{ paintColumn(prev); paintColumn(cur); });
        for(int r=0;r<4;r++) if(grid[r][step]) playDrum(r);
        if(melodyFreq[step]>0) playTone(melodyFreq[step]);
        step=(step+1)%STEPS;
        try{ Thread.sleep(60000L/bpm/4); }catch(Exception e){}
      }
      step=0; highlight=-1;
      runOnUiThread(()->{ for(int c=0;c<STEPS;c++) paintColumn(c); });
    }).start();
  }

  void playTone(double freq){
    new Thread(()->{
      int sr=44100, len=sr/2;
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
        if(type==0) s=Math.tanh(2.5*Math.sin(2*Math.PI*(170-120*t)*t)*Math.exp(-7*t))+(t<0.008?(1-t/0.008)*0.6:0);
        if(type==1) s=(r.nextDouble()*2-1)*env+Math.sin(2*Math.PI*190*t)*env*0.5;
        if(type==2) s=(r.nextDouble()*2-1)*Math.exp(-60*t);
        if(type==3) s=(r.nextDouble()*2-1)*env*(0.5+0.5*Math.sin(2*Math.PI*25*t));
        buf[i]=(short)(s*(type==0?29000:14000));
      }
      play(buf,sr);
    }).start();
  }

  void play(short[] buf,int sr){
    AudioTrack at=new AudioTrack(AudioManager.STREAM_MUSIC,sr,
      AudioFormat.CHANNEL_OUT_MONO,AudioFormat.ENCODING_PCM_16BIT,
      buf.length*2,AudioTrack.MODE_STATIC);
    at.write(buf,0,buf.length); at.play();
    try{ Thread.sleep(buf.length*1000L/sr+150); }catch(Exception e){}
    at.stop(); at.release();
  }
}
