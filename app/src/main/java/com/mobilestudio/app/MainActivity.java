package com.mobilestudio.app;
import android.app.Activity;
import android.media.*;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.*;
import java.util.Random;

public class MainActivity extends Activity {
  boolean[][] grid=new boolean[4][8];
  Button[][] cells=new Button[4][8];
  Button[] melodyCells=new Button[8];
  double[] melodyFreq=new double[8];
  String[] melodyName={"-","-","-","-","-","-","-","-"};
  boolean playing=false, recording=false;
  int bpm=120, step=0, recPos=0;
  TextView bpmText;

  protected void onCreate(Bundle b){
    super.onCreate(b);
    LinearLayout root=new LinearLayout(this);
    root.setOrientation(LinearLayout.VERTICAL);
    root.setPadding(24,24,24,24);
    root.setBackgroundColor(0xFF101014);
    TextView title=new TextView(this);
    title.setText("MOBILE STUDIO");
    title.setTextSize(28); title.setTextColor(0xFFFFFFFF);
    title.setGravity(Gravity.CENTER); root.addView(title);

    String[] dn={"KICK","SNARE","HAT","CLAP"};
    grid[0][0]=grid[0][4]=true;
    grid[1][2]=grid[1][6]=true;
    grid[2][0]=grid[2][2]=grid[2][4]=grid[2][6]=true;

    for(int r=0;r<4;r++){
      LinearLayout row=new LinearLayout(this);
      TextView label=new TextView(this);
      label.setText(dn[r]); label.setTextColor(0xFFFFFFFF);
      label.setLayoutParams(new LinearLayout.LayoutParams(150,130));
      row.addView(label);
      for(int c=0;c<8;c++){
        final int rr=r, cc=c;
        Button btn=new Button(this);
        btn.setLayoutParams(new LinearLayout.LayoutParams(0,130,1));
        cells[r][c]=btn; paint(r,c);
        btn.setOnClickListener(v->{ grid[rr][cc]=!grid[rr][cc]; paint(rr,cc); if(grid[rr][cc]) playDrum(rr); });
        row.addView(btn);
      }
      root.addView(row);
    }

    LinearLayout mrow=new LinearLayout(this);
    TextView mlabel=new TextView(this);
    mlabel.setText("MELODY"); mlabel.setTextColor(0xFFFFD54F);
    mlabel.setLayoutParams(new LinearLayout.LayoutParams(150,130));
    mrow.addView(mlabel);
    for(int c=0;c<8;c++){
      final int cc=c;
      Button btn=new Button(this);
      btn.setLayoutParams(new LinearLayout.LayoutParams(0,130,1));
      melodyCells[c]=btn; paintMelody(c);
      btn.setOnClickListener(v->{ melodyFreq[cc]=0; melodyName[cc]="-"; paintMelody(cc); });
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
      for(int r=0;r<4;r++) for(int c=0;c<8;c++){ grid[r][c]=false; paint(r,c); }
      for(int c=0;c<8;c++){ melodyFreq[c]=0; melodyName[c]="-"; paintMelody(c); }
    });
    controls.addView(clearBtn);
    root.addView(controls);

    bpmText=new TextView(this);
    bpmText.setText("Tempo: 120 BPM"); bpmText.setTextColor(0xFFFFFFFF);
    bpmText.setGravity(Gravity.CENTER); root.addView(bpmText);
    SeekBar seek=new SeekBar(this);
    seek.setMax(100); seek.setProgress(60);
    seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
      public void onProgressChanged(SeekBar s,int p,boolean u){ bpm=60+p; bpmText.setText("Tempo: "+bpm+" BPM"); }
      public void onStartTrackingTouch(SeekBar s){}
      public void onStopTrackingTouch(SeekBar s){}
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
          melodyFreq[recPos]=f; melodyName[recPos]=n; paintMelody(recPos);
          recPos=(recPos+1)%8;
        }
      });
      piano.addView(key);
    }
    root.addView(piano);
    setContentView(root);
  }

  void paint(int r,int c){
    cells[r][c].setText(grid[r][c]?"●":"○");
    cells[r][c].setBackgroundColor(grid[r][c]?0xFF00C853:0xFF2A2A32);
    cells[r][c].setTextColor(0xFFFFFFFF);
  }
  void paintMelody(int c){
    melodyCells[c].setText(melodyName[c]);
    melodyCells[c].setBackgroundColor(melodyFreq[c]>0?0xFFFF8F00:0xFF2A2A32);
    melodyCells[c].setTextColor(0xFFFFFFFF);
  }

  void startLoop(){
    new Thread(()->{
      while(playing){
        for(int r=0;r<4;r++) if(grid[r][step]) playDrum(r);
        if(melodyFreq[step]>0) playTone(melodyFreq[step]);
        step=(step+1)%8;
        try{ Thread.sleep(60000L/bpm/2); }catch(Exception e){}
      }
      step=0;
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
    at.write(buf,0,buf.length); at.play();
    try{ Thread.sleep(buf.length*1000L/sr+150); }catch(Exception e){}
    at.stop(); at.release();
  }
}
