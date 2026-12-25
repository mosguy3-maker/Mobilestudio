package com.mobilestudio.app;
import android.app.Activity;
import android.content.*;
import android.media.*;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.view.Gravity;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

public class MainActivity extends Activity {
  static final int STEPS=16;
  boolean[][] grid=new boolean[4][STEPS];
  Button[][] cells=new Button[4][STEPS];
  Button[] melodyCells=new Button[STEPS];
  Button[] bassCells=new Button[STEPS];
  double[] melodyFreq=new double[STEPS];
  double[] bassFreq=new double[STEPS];
  String[] melodyName=new String[STEPS];
  String[] bassName=new String[STEPS];
  boolean playing=false, recording=false, bassMode=false;
  int bpm=120, step=0, recMelody=0, recBass=0, highlight=-1, presetIndex=0;
  TextView bpmText;
  LinearLayout keyboardHolder;

  static class Voice{ float[] data; int pos=0; Voice(float[] d){data=d;} }
  CopyOnWriteArrayList<Voice> voices=new CopyOnWriteArrayList<>();
  HashMap<String,float[]> cache=new HashMap<>();

  void startAudioEngine(){
    new Thread(()->{
      int sr=44100;
      int min=AudioTrack.getMinBufferSize(sr,AudioFormat.CHANNEL_OUT_MONO,AudioFormat.ENCODING_PCM_16BIT);
      AudioTrack at=new AudioTrack(AudioManager.STREAM_MUSIC,sr,
        AudioFormat.CHANNEL_OUT_MONO,AudioFormat.ENCODING_PCM_16BIT,
        Math.max(min,8192),AudioTrack.MODE_STREAM);
      at.play();
      short[] out=new short[1024];
      while(true){
        for(int i=0;i<out.length;i++){
          double mix=0;
          for(Voice v:voices) if(v.pos<v.data.length) mix+=v.data[v.pos];
          out[i]=(short)(Math.tanh(mix)*28000);
          for(Voice v:voices) v.pos++;
        }
        for(Voice v:voices) if(v.pos>=v.data.length) voices.remove(v);
        at.write(out,0,out.length);
      }
    }).start();
  }
  float[] toneBuffer(double freq,boolean bass){
    String key="t"+freq+bass;
    if(cache.containsKey(key)) return cache.get(key);
    int sr=44100,len=sr/2; float[] buf=new float[len];
    for(int i=0;i<len;i++) buf[i]=(float)(toneSample(freq,(double)i/sr,bass)*0.45);
    cache.put(key,buf); return buf;
  }
  float[] drumBuffer(int type){
    String key="d"+type;
    if(cache.containsKey(key)) return cache.get(key);
    int sr=44100,len=sr/2; float[] buf=new float[len];
    for(int i=0;i<len;i++) buf[i]=(float)(drumSample(type,(double)i/sr)*0.55);
    cache.put(key,buf); return buf;
  }
  void playTone(double freq,boolean bass){ voices.add(new Voice(toneBuffer(freq,bass))); }
  void playDrum(int type){ voices.add(new Voice(drumBuffer(type))); }

  protected void onCreate(Bundle b){
    super.onCreate(b);
    startAudioEngine();
    for(int i=0;i<STEPS;i++){ melodyName[i]="-"; bassName[i]="-"; }
    load();
    ScrollView scroll=new ScrollView(this);
    LinearLayout root=new LinearLayout(this);
    root.setOrientation(LinearLayout.VERTICAL);
    root.setPadding(16,16,16,16);
    root.setBackgroundColor(0xFF101014);
    scroll.addView(root);
    TextView title=new TextView(this);
    title.setText("MOBILE STUDIO");
    title.setTextSize(24); title.setTextColor(0xFFFFFFFF);
    title.setGravity(Gravity.CENTER); root.addView(title);

    String[] dn={"KICK","SNARE","HAT","CLAP"};
    for(int r=0;r<4;r++){
      LinearLayout row=new LinearLayout(this);
      TextView label=new TextView(this);
      label.setText(dn[r]); label.setTextColor(0xFFFFFFFF); label.setTextSize(11);
      label.setLayoutParams(new LinearLayout.LayoutParams(105,85));
      row.addView(label);
      for(int c=0;c<STEPS;c++){
        final int rr=r, cc=c;
        Button btn=new Button(this); btn.setTextSize(10); btn.setPadding(0,0,0,0);
        btn.setLayoutParams(new LinearLayout.LayoutParams(0,85,1));
        cells[r][c]=btn; paint(r,c);
        btn.setOnClickListener(v->{ grid[rr][cc]=!grid[rr][cc]; paint(rr,cc); save(); if(grid[rr][cc]) playDrum(rr); });
        row.addView(btn);
      }
      root.addView(row);
    }

    root.addView(makeNoteRow("MELODY",0xFFFFD54F,melodyCells,melodyFreq,melodyName));
    root.addView(makeNoteRow("BASS",0xFF80DEEA,bassCells,bassFreq,bassName));

    LinearLayout controls=new LinearLayout(this);
    Button playBtn=new Button(this); playBtn.setText("PLAY"); playBtn.setTextSize(12);
    playBtn.setLayoutParams(new LinearLayout.LayoutParams(0,110,1));
    playBtn.setOnClickListener(v->{ playing=!playing; playBtn.setText(playing?"STOP":"PLAY"); if(playing) startLoop(); });
    controls.addView(playBtn);
    Button recBtn=new Button(this); recBtn.setText("REC"); recBtn.setTextSize(12);
    recBtn.setLayoutParams(new LinearLayout.LayoutParams(0,110,1));
    recBtn.setOnClickListener(v->{
      recording=!recording; if(recording){ recMelody=0; recBass=0; }
      recBtn.setText(recording?"REC ●":"REC");
      recBtn.setBackgroundColor(recording?0xFFD32F2F:0xFF2A2A32);
      recBtn.setTextColor(0xFFFFFFFF);
    });
    controls.addView(recBtn);
    Button clearBtn=new Button(this); clearBtn.setText("CLEAR"); clearBtn.setTextSize(12);
    clearBtn.setLayoutParams(new LinearLayout.LayoutParams(0,110,1));
    clearBtn.setOnClickListener(v->{
      for(int r=0;r<4;r++) for(int c=0;c<STEPS;c++){ grid[r][c]=false; paint(r,c); }
      for(int c=0;c<STEPS;c++){
        melodyFreq[c]=0; melodyName[c]="-"; paintNote(melodyCells,melodyFreq,melodyName,c,0xFFFF8F00);
        bassFreq[c]=0; bassName[c]="-"; paintNote(bassCells,bassFreq,bassName,c,0xFF00838F);
      }
      save();
    });
    controls.addView(clearBtn);
    Button exportBtn=new Button(this); exportBtn.setText("EXPORT"); exportBtn.setTextSize(12);
    exportBtn.setLayoutParams(new LinearLayout.LayoutParams(0,110,1));
    exportBtn.setOnClickListener(v->exportWav());
    controls.addView(exportBtn);
    Button presetBtn=new Button(this); presetBtn.setText("PRESET"); presetBtn.setTextSize(12);
    presetBtn.setLayoutParams(new LinearLayout.LayoutParams(0,110,1));
    presetBtn.setOnClickListener(v->{
      applyPreset(presetIndex);
      String[] names={"Afrobeat","Hip-Hop","House","Empty"};
      Toast.makeText(this,names[presetIndex],Toast.LENGTH_SHORT).show();
      presetIndex=(presetIndex+1)%4;
    });
    controls.addView(presetBtn);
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

    Button modeBtn=new Button(this); modeBtn.setText("INSTRUMENT: PIANO");
    modeBtn.setOnClickListener(v->{
      bassMode=!bassMode;
      modeBtn.setText(bassMode?"INSTRUMENT: BASS":"INSTRUMENT: PIANO");
      showKeyboard();
    });
    root.addView(modeBtn);

    keyboardHolder=new LinearLayout(this);
    keyboardHolder.setOrientation(LinearLayout.VERTICAL);
    root.addView(keyboardHolder);
    showKeyboard();

    setContentView(scroll);
  }

  void showKeyboard(){
    keyboardHolder.removeAllViews();
    TextView label=new TextView(this);
    label.setText(bassMode?"BASS KEYS":"PIANO KEYS");
    label.setTextColor(bassMode?0xFF80DEEA:0xFFFFD54F);
    label.setGravity(Gravity.CENTER);
    keyboardHolder.addView(label);
    LinearLayout row=new LinearLayout(this);
    String[] notes={"C","D","E","F","G","A","B","C"};
    double[] freq={261.63,293.66,329.63,349.23,392,440,493.88,523.25};
    for(int i=0;i<8;i++){
      final double f=freq[i]; final String n=notes[i];
      Button key=new Button(this); key.setText(notes[i]);
      if(bassMode){
        key.setBackgroundColor(0xFF263238);
        key.setTextColor(0xFF80DEEA);
      }
      // piano keys keep old grey style from first versions
      key.setLayoutParams(new LinearLayout.LayoutParams(0,420,1));
      key.setOnClickListener(v->notePressed(f,n,bassMode));
      row.addView(key);
    }
    keyboardHolder.addView(row);
  }

  void applyPreset(int p){
    String[][] presets={
      {"1001001010010010","0000100000001000","1010101010101010","0000000000000000"},
      {"1000001010000000","0000100000001000","1010101010101010","0000000000000000"},
      {"1000100010001000","0000000000000000","0010001000100010","0000100000001000"},
      {"0000000000000000","0000000000000000","0000000000000000","0000000000000000"}
    };
    for(int r=0;r<4;r++) for(int c=0;c<STEPS;c++){
      grid[r][c]=presets[p][r].charAt(c)=='1'; paint(r,c);
    }
    save();
  }

  LinearLayout makeNoteRow(String label,int labelColor,Button[] rowCells,double[] freqs,String[] names){
    LinearLayout row=new LinearLayout(this);
    TextView tv=new TextView(this);
    tv.setText(label); tv.setTextColor(labelColor); tv.setTextSize(11);
    tv.setLayoutParams(new LinearLayout.LayoutParams(105,85));
    row.addView(tv);
    int col=label.equals("BASS")?0xFF00838F:0xFFFF8F00;
    for(int c=0;c<STEPS;c++){
      final int cc=c;
      Button btn=new Button(this); btn.setTextSize(10); btn.setPadding(0,0,0,0);
      btn.setLayoutParams(new LinearLayout.LayoutParams(0,85,1));
      rowCells[c]=btn; paintNote(rowCells,freqs,names,c,col);
      btn.setOnClickListener(v->{ freqs[cc]=0; names[cc]="-"; paintNote(rowCells,freqs,names,cc,col); save(); });
      row.addView(btn);
    }
    return row;
  }

  void notePressed(double f,String n,boolean bass){
    double useF=bass?f/2:f;
    playTone(useF,bass);
    if(recording){
      if(bass){
        bassFreq[recBass]=useF; bassName[recBass]=n;
        paintNote(bassCells,bassFreq,bassName,recBass,0xFF00838F);
        recBass=(recBass+1)%STEPS;
      }else{
        melodyFreq[recMelody]=useF; melodyName[recMelody]=n;
        paintNote(melodyCells,melodyFreq,melodyName,recMelody,0xFFFF8F00);
        recMelody=(recMelody+1)%STEPS;
      }
      save();
    }
  }

  void save(){
    StringBuilder g=new StringBuilder();
    for(int r=0;r<4;r++) for(int c=0;c<STEPS;c++) g.append(grid[r][c]?'1':'0');
    getSharedPreferences("studio",MODE_PRIVATE).edit()
      .putString("grid",g.toString())
      .putString("melody",joinD(melodyFreq)).putString("names",joinS(melodyName))
      .putString("bass",joinD(bassFreq)).putString("bassNames",joinS(bassName))
      .putInt("bpm",bpm).apply();
  }
  String joinD(double[] a){ StringBuilder s=new StringBuilder(); for(double v:a) s.append(v).append(","); return s.toString(); }
  String joinS(String[] a){ StringBuilder s=new StringBuilder(); for(String v:a) s.append(v).append(","); return s.toString(); }

  void load(){
    SharedPreferences p=getSharedPreferences("studio",MODE_PRIVATE);
    bpm=p.getInt("bpm",120);
    String g=p.getString("grid",null);
    if(g==null || g.length()<64){
      grid[0][0]=grid[0][8]=true; grid[1][4]=grid[1][12]=true;
      for(int i=0;i<STEPS;i+=2) grid[2][i]=true;
      return;
    }
    int k=0;
    for(int r=0;r<4;r++) for(int c=0;c<STEPS;c++) grid[r][c]=g.charAt(k++)=='1';
    loadNotes(p.getString("melody",""),p.getString("names",""),melodyFreq,melodyName);
    loadNotes(p.getString("bass",""),p.getString("bassNames",""),bassFreq,bassName);
  }
  void loadNotes(String ms,String ns,double[] freqs,String[] names){
    String[] m=ms.split(","), n=ns.split(",");
    for(int c=0;c<STEPS && c<m.length;c++){
      try{ freqs[c]=Double.parseDouble(m[c]); }catch(Exception e){}
      if(c<n.length && n[c].length()>0) names[c]=n[c];
    }
  }

  void paint(int r,int c){
    cells[r][c].setText(grid[r][c]?"●":"○");
    int col=grid[r][c]?0xFF00C853:0xFF2A2A32;
    if(c==highlight) col=grid[r][c]?0xFFB9F6CA:0xFF757575;
    cells[r][c].setBackgroundColor(col); cells[r][c].setTextColor(0xFFFFFFFF);
  }
  void paintNote(Button[] rowCells,double[] freqs,String[] names,int c,int activeCol){
    if(rowCells[c]==null) return;
    rowCells[c].setText(names[c]);
    int col=freqs[c]>0?activeCol:0xFF2A2A32;
    if(c==highlight) col=freqs[c]>0?0xFFFFE082:0xFF757575;
    rowCells[c].setBackgroundColor(col); rowCells[c].setTextColor(0xFFFFFFFF);
  }
  void paintColumn(int c){
    if(c<0) return;
    for(int r=0;r<4;r++) paint(r,c);
    paintNote(melodyCells,melodyFreq,melodyName,c,0xFFFF8F00);
    paintNote(bassCells,bassFreq,bassName,c,0xFF00838F);
  }

  void startLoop(){
    new Thread(()->{
      while(playing){
        final int cur=step, prev=(step+STEPS-1)%STEPS;
        highlight=cur;
        runOnUiThread(()->{ paintColumn(prev); paintColumn(cur); });
        for(int r=0;r<4;r++) if(grid[r][step]) playDrum(r);
        if(melodyFreq[step]>0) playTone(melodyFreq[step],false);
        if(bassFreq[step]>0) playTone(bassFreq[step],true);
        step=(step+1)%STEPS;
        try{ Thread.sleep(60000L/bpm/4); }catch(Exception e){}
      }
      step=0; highlight=-1;
      runOnUiThread(()->{ for(int c=0;c<STEPS;c++) paintColumn(c); });
    }).start();
  }

  double toneSample(double freq,double t,boolean bass){
    double env=Math.exp(-3.0*t/0.5);
    double s=Math.sin(2*Math.PI*freq*t)+0.4*Math.sin(4*Math.PI*freq*t);
    if(bass){ env=Math.exp(-1.5*t/0.5); s=Math.tanh(2.2*Math.sin(2*Math.PI*freq*t)+0.8*Math.sin(4*Math.PI*freq*t))*1.4; }
    return s*env;
  }
  double drumSample(int type,double t){
    double env=Math.exp(-18*t), s=0;
    if(type==0) s=Math.tanh(2.5*Math.sin(2*Math.PI*(170-120*t)*t)*Math.exp(-7*t))+(t<0.008?(1-t/0.008)*0.6:0);
    if(type==1) s=(Math.random()*2-1)*env+Math.sin(2*Math.PI*190*t)*env*0.5;
    if(type==2) s=(Math.random()*2-1)*Math.exp(-60*t);
    if(type==3) s=(Math.random()*2-1)*env*(0.5+0.5*Math.sin(2*Math.PI*25*t));
    return s*(type==0?1.8:0.9);
  }

  void exportWav(){
    new Thread(()->{
      try{
        int sr=44100, loops=2;
        double stepDur=60.0/bpm/4;
        int total=(int)(sr*stepDur*STEPS*loops)+sr/2;
        double[] mix=new double[total];
        for(int loop=0;loop<loops;loop++){
          for(int s=0;s<STEPS;s++){
            int start=(int)(sr*stepDur*(loop*STEPS+s));
            for(int r=0;r<4;r++) if(grid[r][s])
              for(int i=0;i<sr/2 && start+i<total;i++) mix[start+i]+=drumSample(r,(double)i/sr)*0.55;
            if(melodyFreq[s]>0)
              for(int i=0;i<sr/2 && start+i<total;i++) mix[start+i]+=toneSample(melodyFreq[s],(double)i/sr,false)*0.45;
            if(bassFreq[s]>0)
              for(int i=0;i<sr/2 && start+i<total;i++) mix[start+i]+=toneSample(bassFreq[s],(double)i/sr,true)*0.5;
          }
        }
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        writeWavHeader(out,sr,total);
        for(double v:mix){
          short s=(short)(Math.tanh(v)*30000);
          out.write(s&0xff); out.write((s>>8)&0xff);
        }
        File file=new File(getExternalFilesDir(Environment.DIRECTORY_MUSIC),"mobilestudio.wav");
        FileOutputStream fos=new FileOutputStream(file);
        fos.write(out.toByteArray()); fos.close();
        if(Build.VERSION.SDK_INT>=29){
          ContentValues cv=new ContentValues();
          cv.put(MediaStore.Downloads.DISPLAY_NAME,"mobilestudio.wav");
          cv.put(MediaStore.Downloads.MIME_TYPE,"audio/wav");
          cv.put(MediaStore.Downloads.RELATIVE_PATH,Environment.DIRECTORY_DOWNLOADS);
          Uri uri=getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,cv);
          if(uri!=null){
            OutputStream os=getContentResolver().openOutputStream(uri);
            os.write(out.toByteArray()); os.close();
          }
        }
        runOnUiThread(()->Toast.makeText(this,"Exported: "+file.getAbsolutePath(),Toast.LENGTH_LONG).show());
      }catch(Throwable e){
        runOnUiThread(()->Toast.makeText(this,"Export failed: "+e.getMessage(),Toast.LENGTH_LONG).show());
      }
    }).start();
  }

  void writeWavHeader(ByteArrayOutputStream o,int sr,int samples) throws Exception{
    int data=samples*2;
    o.write("RIFF".getBytes()); writeInt(o,36+data); o.write("WAVE".getBytes());
    o.write("fmt ".getBytes()); writeInt(o,16); writeShort(o,1); writeShort(o,1);
    writeInt(o,sr); writeInt(o,sr*2); writeShort(o,2); writeShort(o,16);
    o.write("data".getBytes()); writeInt(o,data);
  }
  void writeInt(ByteArrayOutputStream o,int v){ o.write(v&0xff); o.write((v>>8)&0xff); o.write((v>>16)&0xff); o.write((v>>24)&0xff); }
  void writeShort(ByteArrayOutputStream o,int v){ o.write(v&0xff); o.write((v>>8)&0xff); }
}
