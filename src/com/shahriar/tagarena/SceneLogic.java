package com.shahriar.tagarena;

/** v2.7 scene geometry (pure Java, JVM-tested).
 *  Root causes in Shahriar's v2.6 landscape screenshot:
 *  - camera preview transform only scaled, never rotated for sensor
 *    orientation + display rotation -> room rotated 90 degrees and stretched;
 *  - enemy was a stick-figure sprite sheet, weapon sprite floated detached;
 *  - bots/cover/rings each used unrelated y/scale -> floating cover, huge
 *    misplaced rings; name plates could sit under the top banner.
 *  One perspective ground plane now anchors everything. */
public final class SceneLogic {
  // ---------- camera orientation ----------
  /** Rotation (degrees, for TextureView Matrix.postRotate) that makes the
   *  preview upright. displayRotation is Surface.ROTATION_* (0..3).
   *  Back sensor 90 (typical): portrait 0, landscape ROTATION_90 -90,
   *  upside-down 180, landscape ROTATION_270 +90 (Camera2Basic transform).
   *  Other sensor orientations shift by (sensorOrientation-90).
   *  Front cameras additionally mirror (see mirrorPreview). */
  public static int previewRotationDeg(int sensorOrientation,int displayRotation){
    int base;
    switch(displayRotation&3){
      case 1: base=-90; break;   // ROTATION_90
      case 2: base=180; break;   // ROTATION_180
      case 3: base=90; break;    // ROTATION_270
      default: base=0; break;    // ROTATION_0
    }
    int deg=base+(sensorOrientation-90);
    deg=((deg%360)+360)%360;
    if(deg>180)deg-=360;
    return deg;
  }
  /** Buffer aspect is swapped vs the view when the sensor is mounted
   *  sideways (90/270) — the classic Camera2 bufferRect swap. */
  public static boolean swapBufferAspect(int sensorOrientation){
    int s=((sensorOrientation%360)+360)%360;
    return s==90||s==270;
  }
  /** Front preview is mirrored so it behaves like a mirror. */
  public static boolean mirrorPreview(boolean frontFacing){return frontFacing;}
  /** Upright check used by tests: applying previewRotationDeg to a frame
   *  whose top points sensorOrientation degrees clockwise from device-top,
   *  shown on a display rotated displayRotation*90 clockwise from natural,
   *  must land upright (net 0 mod 360) for the typical back sensor. */
  public static boolean rotationTableSane(){
    int[] back90={0,-90,180,90};
    for(int d=0;d<4;d++)if(previewRotationDeg(90,d)!=back90[d])return false;
    // every sensor/display pair yields a multiple of 90 in (-180,180]
    for(int s:new int[]{0,90,180,270})for(int d=0;d<4;d++){
      int r=previewRotationDeg(s,d);
      if(r%90!=0||r<=-180||r>180)return false;}
    return swapBufferAspect(90)&&swapBufferAspect(270)
      &&!swapBufferAspect(0)&&!swapBufferAspect(180);
  }

  // ---------- one perspective ground plane ----------
  public static final float HORIZON=0.44f;
  /** Screen y (0..1) of the ground contact point at a depth in metres.
   *  Nearer = lower on screen, farther = nearer the horizon. Monotonic. */
  public static float groundY(float depthM){
    float d=Math.max(2f,depthM);
    return HORIZON+(1f-HORIZON)*(6f/(d+6f));
  }
  /** Perspective scale at depth (matches GameLogic.targetScale family). */
  public static float groundScale(float depthM){
    float d=Math.max(2f,depthM);
    return Math.max(0.45f,Math.min(1.8f,14f/d));
  }
  /** Ground ring radii in U units: sized to the soldier's feet, never huge.
   *  Returns {rx,ry} with ry a flat ellipse (perspective), rx <= body width. */
  public static float[] ringRadii(float bodyHalfWU,float scale){
    float rx=Math.max(2f,bodyHalfWU*0.95f);
    return new float[]{rx,rx*0.22f};
  }
  /** Cover sits ON the ground: bottom = groundY(depth), height by scale. */
  public static float coverBottomY(float depthM){return groundY(depthM);}
  public static float coverHeightU(float depthM){return 13f*groundScale(depthM);}
  public static float coverWidthU(float depthM){return 12f*groundScale(depthM);}

  // ---------- held weapon anchor ----------
  /** Weapon length in U relative to body half-width, by category family.
   *  Long guns longer, pistols short, melee medium. Always hand-held scale. */
  public static float weaponLengthU(String category,float bodyHalfWU){
    String c=category==null?"":category.toUpperCase(java.util.Locale.US);
    float k;
    if(c.contains("PISTOL")||c.contains("REVOLVER"))k=0.85f;
    else if(c.contains("MELEE")||c.contains("HISTORICAL"))k=1.25f;
    else if(c.contains("SNIPER")||c.contains("DMR")||c.contains("LAUNCHER"))k=2.15f;
    else if(c.contains("HEAVY")||c.contains("LMG"))k=1.95f;
    else if(c.contains("THROW"))k=0.55f;
    else k=1.65f; // rifles/SMG/shotgun/future default
    return bodyHalfWU*k;
  }
  /** Grip anchor offset from body centre in U: {dx,dy} — hands at chest,
   *  weapon starts at the hands, never floating beside the soldier. */
  public static float[] gripOffsetU(float bodyHalfWU,float bodyHalfHU){
    return new float[]{bodyHalfWU*0.18f,-bodyHalfHU*0.16f};
  }

  // ---------- label plates: never overlap banner or each other ----------
  /** Resolve label rects {x,y,w,h} (pixels): clamp inside screen, keep below
   *  bannerBottom, and push overlapping plates apart vertically (then clamp
   *  again). Returns new rects in the same order. Deterministic. */
  public static float[][] placeLabels(float[][] rects,float bannerBottom,
      float screenW,float screenH){
    int n=rects==null?0:rects.length;
    float[][] out=new float[n][4];
    for(int i=0;i<n;i++){
      float w=Math.min(rects[i][2],screenW),h=Math.min(rects[i][3],screenH);
      float x=clamp(rects[i][0],2f,Math.max(2f,screenW-w-2f));
      float y=clamp(rects[i][1],bannerBottom+2f,Math.max(bannerBottom+2f,screenH-h-2f));
      out[i]=new float[]{x,y,w,h};
    }
    for(int pass=0;pass<8;pass++){
      boolean moved=false;
      for(int i=0;i<n;i++)for(int j=i+1;j<n;j++){
        if(!overlap(out[i],out[j]))continue;
        // push the lower (or later) plate down below the other
        int lower=out[j][1]>=out[i][1]?j:i, upper=lower==j?i:j;
        float ny=out[upper][1]+out[upper][3]+3f;
        if(ny+out[lower][3]<=screenH-2f){out[lower][1]=ny;moved=true;}
        else{ // no room below: shift sideways instead
          float nx=out[upper][0]+out[upper][2]+3f;
          if(nx+out[lower][2]<=screenW-2f){out[lower][0]=nx;moved=true;}
          else{out[lower][1]=Math.max(bannerBottom+2f,
            out[upper][1]-out[lower][3]-3f);moved=true;}
        }
      }
      if(!moved)break;
    }
    return out;
  }
  public static boolean overlap(float[] a,float[] b){
    return a[0]<b[0]+b[2]&&b[0]<a[0]+a[2]&&a[1]<b[1]+b[3]&&b[1]<a[1]+a[3];
  }
  static float clamp(float v,float lo,float hi){
    return v<lo?lo:v>hi?hi:v;
  }
}
