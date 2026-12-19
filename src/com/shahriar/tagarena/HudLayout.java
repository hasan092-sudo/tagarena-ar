package com.shahriar.tagarena;
import java.util.*;

/** Persistent, normalized HUD control layout.
 * Coordinates are control centres as fractions of screen width/height.
 * Half-extents are in U units (U = min(screenW,screenH)/100), matching MainActivity drawing.
 * Pure Java so dragging, hit-testing, presets and overlap audits are JVM-testable. */
public final class HudLayout {
  public static final class Control {
    public final String action,label;
    public float cx,cy,scale,opacity;
    public final float halfWU,halfHU;
    public final boolean circle;
    Control(String a,String l,float x,float y,float hw,float hh,boolean c){
      action=a;label=l;cx=x;cy=y;halfWU=hw;halfHU=hh;circle=c;scale=1f;opacity=1f;}
    Control copy(){Control c=new Control(action,label,cx,cy,halfWU,halfHU,circle);c.scale=scale;c.opacity=opacity;return c;}
  }

  // Order is draw order; hit-testing walks in reverse (topmost first).
  private static final Object[][] DEFAULTS={
    {"joystick","DODGE",0.115f,0.750f,11f,11f,true},
    {"cover","COVER",0.255f,0.855f,5.4f,3.1f,false},
    {"crouch","CROUCH",0.350f,0.855f,5.4f,3.1f,false},
    {"shield","SHIELD",0.445f,0.855f,5.4f,3.1f,false},
    {"decoy","DECOY",0.540f,0.855f,5.4f,3.1f,false},
    {"ping_marker","PING",0.625f,0.855f,4.6f,3.1f,false},
    {"scan","SCAN FLOOR",0.475f,0.950f,13.5f,3.2f,false},
    {"grenade_type","GRENADE TYPE",0.775f,0.350f,8.2f,3.4f,false},
    {"grenade","GRENADE",0.775f,0.445f,8.2f,3.4f,false},
    {"wheel","WEAPONS",0.900f,0.445f,8.2f,3.4f,false},
    {"switch","SWITCH",0.775f,0.545f,8.2f,3.4f,false},
    {"reload","RELOAD",0.900f,0.545f,8.2f,3.4f,false},
    {"aim","AIM",0.760f,0.755f,7.0f,7.0f,true},
    {"fire","FIRE",0.900f,0.730f,10.5f,10.5f,true},
    {"chat","CHAT",0.075f,0.320f,6.5f,3.2f,false},
    {"pause","PAUSE",0.045f,0.050f,5.2f,3.4f,false},
    {"night","NIGHT",0.925f,0.200f,6.5f,3.2f,false},
  };

  private final LinkedHashMap<String,Control> controls=new LinkedHashMap<String,Control>();
  private HudLayout(){}
  public static HudLayout defaults(boolean fireRight){
    HudLayout h=new HudLayout();
    for(Object[] d:DEFAULTS){
      Control c=new Control((String)d[0],(String)d[1],(Float)d[2],(Float)d[3],(Float)d[4],(Float)d[5],(Boolean)d[6]);
      h.controls.put(c.action,c);
    }
    if(!fireRight)h.applyLeftHandedPreset();
    return h;
  }
  public List<Control> all(){return new ArrayList<Control>(controls.values());}
  public Control get(String action){return controls.get(action);}
  public int size(){return controls.size();}

  /** Mirror the gameplay cluster for left-handed play; scan stays centred. */
  public void applyLeftHandedPreset(){
    for(Control c:controls.values()){
      if(c.action.equals("scan"))continue;
      c.cx=1f-c.cx;
    }
  }
  public void reset(boolean fireRight){
    HudLayout d=defaults(fireRight);controls.clear();controls.putAll(d.controls);
  }

  /** Rect as {left,top,right,bottom} in normalized screen fractions. */
  public float[] rect(String action,float aspect,float globalScale){
    Control c=get(action);if(c==null)return new float[]{0,0,0,0};
    float a=Math.max(0.5f,aspect);
    float hw=c.halfWU*c.scale*globalScale/(100f*a);
    float hh=c.halfHU*c.scale*globalScale/100f;
    return new float[]{c.cx-hw,c.cy-hh,c.cx+hw,c.cy+hh};
  }
  public boolean hit(String action,float nx,float ny,float aspect,float globalScale){
    float[] r=rect(action,aspect,globalScale);
    return nx>=r[0]&&nx<=r[2]&&ny>=r[1]&&ny<=r[3];
  }
  public Control hitTest(float nx,float ny,float aspect,float globalScale){
    List<Control> list=all();
    for(int i=list.size()-1;i>=0;i--)if(hit(list.get(i).action,nx,ny,aspect,globalScale))return list.get(i);
    return null;
  }
  /** Move a control, clamped fully inside the safe rectangle {l,t,r,b}. */
  public void move(String action,float nx,float ny,float aspect,float globalScale,float[] safe){
    Control c=get(action);if(c==null)return;
    float a=Math.max(0.5f,aspect);
    float hw=c.halfWU*c.scale*globalScale/(100f*a);
    float hh=c.halfHU*c.scale*globalScale/100f;
    float l=safe==null?0.008f:safe[0],t=safe==null?0.008f:safe[1];
    float r=safe==null?0.992f:safe[2],b=safe==null?0.992f:safe[3];
    c.cx=clamp(nx,l+hw,Math.max(l+hw,r-hw));
    c.cy=clamp(ny,t+hh,Math.max(t+hh,b-hh));
  }
  public void setScale(String action,float scale){Control c=get(action);if(c!=null)c.scale=clamp(scale,0.65f,1.55f);}
  public void setOpacity(String action,float opacity){Control c=get(action);if(c!=null)c.opacity=clamp(opacity,0.35f,1f);}

  public String serialize(){
    StringBuilder s=new StringBuilder("TAHUD1");
    for(Control c:controls.values()){
      s.append(';').append(c.action).append(',')
       .append(fmt(c.cx)).append(',').append(fmt(c.cy)).append(',')
       .append(fmt(c.scale)).append(',').append(fmt(c.opacity));
    }
    return s.toString();
  }
  /** Tolerant parse: unknown/malformed entries are ignored, missing controls keep defaults. */
  public static HudLayout parse(String raw,boolean fireRight){
    HudLayout h=defaults(fireRight);
    if(raw==null||!raw.startsWith("TAHUD1"))return h;
    String[] parts=raw.split(";");
    for(int i=1;i<parts.length;i++){
      String[] f=parts[i].split(",");
      if(f.length!=5)continue;
      Control c=h.get(f[0]);if(c==null)continue;
      try{
        c.cx=clamp(Float.parseFloat(f[1]),0.01f,0.99f);
        c.cy=clamp(Float.parseFloat(f[2]),0.01f,0.99f);
        c.scale=clamp(Float.parseFloat(f[3]),0.65f,1.55f);
        c.opacity=clamp(Float.parseFloat(f[4]),0.35f,1f);
      }catch(Exception ignored){}
    }
    return h;
  }
  /** Pairwise overlap area in normalized units; used to audit the shipped defaults. */
  public float overlapArea(String a,String b,float aspect,float globalScale){
    float[] x=rect(a,aspect,globalScale),y=rect(b,aspect,globalScale);
    float w=Math.min(x[2],y[2])-Math.max(x[0],y[0]);
    float h=Math.min(x[3],y[3])-Math.max(x[1],y[1]);
    return (w>0&&h>0)?w*h:0f;
  }
  public List<String> overlappingPairs(float aspect,float globalScale){
    List<String> out=new ArrayList<String>();List<Control> list=all();
    for(int i=0;i<list.size();i++)for(int j=i+1;j<list.size();j++)
      if(overlapArea(list.get(i).action,list.get(j).action,aspect,globalScale)>0.000001f)
        out.add(list.get(i).action+"~"+list.get(j).action);
    return out;
  }
  private static String fmt(float v){return String.format(Locale.US,"%.6f",v);}
  private static float clamp(float v,float a,float b){return Math.max(a,Math.min(b,v));}
}
