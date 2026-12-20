package com.shahriar.tagarena;
import android.content.Context;
import android.util.Base64;
import org.webrtc.*;
import java.nio.ByteBuffer;
import java.util.*;

/** v2.4 WebRTC live-room video: your back camera streams to your opponent,
 *  his streams to you. Video only (no microphone). Signalling is sent by the
 *  caller over the existing ephemeral relay/direct channel — no server stores
 *  anything. STUN only; if NAT blocks direct media we fail honestly and the
 *  game falls back to hologram mode (never a fake live room). */
public final class VideoCall {
  public interface Cb{
    void onSignal(String msg);          // send via net.send
    void onLive();                      // remote frames flowing
    void onFailed(String reason);
    void onPersonRatio(float skin,float head);
    void onMicLevel(float level);   // my speaking level 0..1
    void onPeerLevel(float level);  // opponent speaking level 0..1
  }
  private final Context ctx; private final Cb cb;
  private EglBase egl; private PeerConnectionFactory factory;
  private PeerConnection pc; private VideoCapturer capturer,frontCapturer;
  private SurfaceTextureHelper helper,frontHelper; private VideoSource source,frontSource;
  private VideoTrack localTrack,remoteTrack,frontTrack,remoteFrontTrack;
  private AudioSource audioSource; private AudioTrack localAudio;
  public boolean micAvailable=false,micOn=false;
  public volatile boolean iceConnected=false,remoteAudioOn=false;
  private boolean initiator=false;
  private RtpSender backSender,frontSender;
  public final SurfaceViewRenderer remoteRenderer;
  public final SurfaceViewRenderer remoteFrontRenderer; // opponent's face PiP
  public final SurfaceViewRenderer localFrontRenderer;  // my face PiP
  public boolean dualActive=false,wideUsed=false; private int remoteTrackCount=0;
  private BatteryLogic.Quality quality=BatteryLogic.Quality.LOW;
  private volatile boolean closed=false,gotFrame=false;
  private long lastAnalyze=0;

  public VideoCall(Context ctx,Cb cb){
    this.ctx=ctx.getApplicationContext();this.cb=cb;
    remoteRenderer=new SurfaceViewRenderer(ctx);
    remoteRenderer.setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FILL);
    remoteRenderer.setMirror(false);
    remoteRenderer.setEnableHardwareScaler(true);
    remoteFrontRenderer=new SurfaceViewRenderer(ctx);
    remoteFrontRenderer.setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FILL);
    remoteFrontRenderer.setMirror(true);
    localFrontRenderer=new SurfaceViewRenderer(ctx);
    localFrontRenderer.setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FILL);
    localFrontRenderer.setMirror(true);
  }
  /** Concurrent front+back check (Camera2, API 30+). Honest single fallback. */
  public static boolean dualSupported(Context ctx){
    try{
      if(android.os.Build.VERSION.SDK_INT<30)return false;
      android.hardware.camera2.CameraManager cm=(android.hardware.camera2.CameraManager)
        ctx.getSystemService(Context.CAMERA_SERVICE);
      String back=null,front=null;
      for(String id:cm.getCameraIdList()){
        Integer f=cm.getCameraCharacteristics(id)
          .get(android.hardware.camera2.CameraCharacteristics.LENS_FACING);
        if(f!=null&&f==android.hardware.camera2.CameraCharacteristics.LENS_FACING_BACK&&back==null)back=id;
        if(f!=null&&f==android.hardware.camera2.CameraCharacteristics.LENS_FACING_FRONT&&front==null)front=id;}
      return BatteryLogic.concurrentSupported(cm.getConcurrentCameraIds(),back,front);
    }catch(Exception e){return false;}}
  public boolean isLive(){return gotFrame&&!closed;}

  public void start(final boolean initiator,final boolean dual){start(initiator,dual,false,false);}
  public void start(final boolean initiatorFlag,final boolean dual,
      final boolean micAllowed,final boolean micStartOn){
    try{
      PeerConnectionFactory.initialize(PeerConnectionFactory.InitializationOptions
        .builder(ctx).createInitializationOptions());
      egl=EglBase.create();
      remoteRenderer.init(egl.getEglBaseContext(),null);
      remoteFrontRenderer.init(egl.getEglBaseContext(),null);
      localFrontRenderer.init(egl.getEglBaseContext(),null);
      initiator=initiatorFlag;
      // v2.7.1 mic: VOICE_COMMUNICATION source + hardware echo canceller /
      // noise suppressor + level callbacks (was: defaults, no AEC/NS, silent)
      org.webrtc.audio.JavaAudioDeviceModule adm=
        org.webrtc.audio.JavaAudioDeviceModule.builder(ctx)
        .setAudioSource(android.media.MediaRecorder.AudioSource.VOICE_COMMUNICATION)
        .setUseHardwareAcousticEchoCanceler(true)
        .setUseHardwareNoiseSuppressor(true)
        .setSamplesReadyCallback(new org.webrtc.audio.JavaAudioDeviceModule.SamplesReadyCallback(){
          public void onWebRtcAudioRecordSamplesReady(
              org.webrtc.audio.JavaAudioDeviceModule.AudioSamples s){
            if(micOn)cb.onMicLevel(VoiceLogic.rmsLevel(s.getData(),s.getData().length));}})
        .setPlaybackSamplesReadyCallback(new org.webrtc.audio.JavaAudioDeviceModule.PlaybackSamplesReadyCallback(){
          public void onWebRtcAudioTrackSamplesReady(
              org.webrtc.audio.JavaAudioDeviceModule.AudioSamples s){
            cb.onPeerLevel(VoiceLogic.rmsLevel(s.getData(),s.getData().length));}})
        .createAudioDeviceModule();
      factory=PeerConnectionFactory.builder()
        .setAudioDeviceModule(adm)
        .setVideoEncoderFactory(new DefaultVideoEncoderFactory(egl.getEglBaseContext(),true,true))
        .setVideoDecoderFactory(new DefaultVideoDecoderFactory(egl.getEglBaseContext()))
        .createPeerConnectionFactory();
      // local camera (back) 1280x720@30
      Camera2Enumerator enumerator=new Camera2Enumerator(ctx);
      // Surround: widest back lens (ultrawide) sees more of his surroundings.
      String camId=null;
      try{
        android.hardware.camera2.CameraManager cm=(android.hardware.camera2.CameraManager)
          ctx.getSystemService(Context.CAMERA_SERVICE);
        java.util.List<String[]> cams=new java.util.ArrayList<String[]>();
        for(String id:cm.getCameraIdList()){
          android.hardware.camera2.CameraCharacteristics ch=cm.getCameraCharacteristics(id);
          Integer f=ch.get(android.hardware.camera2.CameraCharacteristics.LENS_FACING);
          float[] focals=ch.get(android.hardware.camera2.CameraCharacteristics
            .LENS_INFO_AVAILABLE_FOCAL_LENGTHS);
          float focal=focals!=null&&focals.length>0?focals[0]:4f;
          cams.add(new String[]{id,
            f!=null&&f==android.hardware.camera2.CameraCharacteristics.LENS_FACING_FRONT
              ?"front":"back",String.valueOf(focal)});}
        java.util.Set<java.util.Set<String>> sets=
          android.os.Build.VERSION.SDK_INT>=30?cm.getConcurrentCameraIds():null;
        String[] chosen=SurroundLogic.chooseLenses(cams,sets);
        if(chosen[0]!=null)camId=chosen[0];
        for(String[] c:cams)if(c[0].equals(camId))
          wideUsed=SurroundLogic.isWide(Float.parseFloat(c[2]));
      }catch(Exception e){}
      if(camId==null)for(String id:enumerator.getDeviceNames())
        if(enumerator.isBackFacing(id)){camId=id;break;}
      if(camId==null&&enumerator.getDeviceNames().length>0)camId=enumerator.getDeviceNames()[0];
      if(camId==null){cb.onFailed("no camera on this phone");return;}
      capturer=enumerator.createCapturer(camId,null);
      helper=SurfaceTextureHelper.create("TagArenaCapture",egl.getEglBaseContext());
      source=factory.createVideoSource(false);
      capturer.initialize(helper,ctx,source.getCapturerObserver());
      capturer.startCapture(BatteryLogic.width(quality),BatteryLogic.height(quality),BatteryLogic.fps(quality));
      localTrack=factory.createVideoTrack("tagarena-video",source);
      localTrack.setEnabled(true);
      if(dual){
        try{
          String frontId=null;
          for(String id:enumerator.getDeviceNames())
            if(enumerator.isFrontFacing(id)){frontId=id;break;}
          if(frontId!=null){
            frontCapturer=enumerator.createCapturer(frontId,null);
            frontHelper=SurfaceTextureHelper.create("TagArenaFront",egl.getEglBaseContext());
            frontSource=factory.createVideoSource(false);
            frontCapturer.initialize(frontHelper,ctx,frontSource.getCapturerObserver());
            frontCapturer.startCapture(640,360,15); // face PiP stays low = low drain
            frontTrack=factory.createVideoTrack("tagarena-front",frontSource);
            frontTrack.setEnabled(true);
            frontTrack.addSink(localFrontRenderer);
            dualActive=true;
          }
        }catch(Exception e){dualActive=false;frontTrack=null;}
      }
      List<PeerConnection.IceServer> ice=new ArrayList<PeerConnection.IceServer>();
      ice.add(PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer());
      ice.add(PeerConnection.IceServer.builder("stun:stun1.l.google.com:19302").createIceServer());
      ice.add(PeerConnection.IceServer.builder("stun:stun.cloudflare.com:3478").createIceServer());
      PeerConnection.RTCConfiguration cfg=new PeerConnection.RTCConfiguration(ice);
      cfg.sdpSemantics=PeerConnection.SdpSemantics.UNIFIED_PLAN;
      cfg.continualGatheringPolicy=PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY;
      pc=factory.createPeerConnection(cfg,new PeerConnection.Observer(){
        public void onIceCandidate(IceCandidate c){
          if(closed)return;
          cb.onSignal("RTCICE|"+c.sdpMid+"|"+c.sdpMLineIndex+"|"
            +Base64.encodeToString(c.sdp.getBytes(),Base64.URL_SAFE|Base64.NO_WRAP));}
        public void onIceConnectionChange(PeerConnection.IceConnectionState s){
          if(closed)return;
          iceConnected=s==PeerConnection.IceConnectionState.CONNECTED
            ||s==PeerConnection.IceConnectionState.COMPLETED;
          if(s==PeerConnection.IceConnectionState.FAILED)
            cb.onFailed("network/NAT blocked direct video");
          else if(s==PeerConnection.IceConnectionState.DISCONNECTED)
            cb.onFailed("video connection dropped");}
        public void onAddTrack(RtpReceiver r,MediaStream[] streams){
          if(r.track() instanceof AudioTrack){ // opponent voice: play it, full volume
            AudioTrack at=(AudioTrack)r.track();at.setEnabled(true);at.setVolume(1.0);
            remoteAudioOn=true;return;}
          if(r.track() instanceof VideoTrack){
            remoteTrackCount++;
            if(remoteTrackCount==1){ // first track = opponent back camera (his room)
              remoteTrack=(VideoTrack)r.track();
              remoteTrack.addSink(new VideoSink(){
                public void onFrame(VideoFrame f){
                  if(closed)return;
                  if(!gotFrame){gotFrame=true;cb.onLive();}
                  remoteRenderer.onFrame(f);
                  analyze(f);}});
            }else{ // second track = opponent front camera (his face PiP)
              remoteFrontTrack=(VideoTrack)r.track();
              remoteFrontTrack.addSink(remoteFrontRenderer);
            }}}
        public void onSignalingChange(PeerConnection.SignalingState s){}
        public void onIceConnectionReceivingChange(boolean b){}
        public void onIceGatheringChange(PeerConnection.IceGatheringState s){}
        public void onIceCandidatesRemoved(IceCandidate[] c){}
        public void onAddStream(MediaStream s){}
        public void onRemoveStream(MediaStream s){}
        public void onDataChannel(DataChannel d){}
        public void onRenegotiationNeeded(){}
        public void onTrack(RtpTransceiver t){}
      });
      if(pc==null){cb.onFailed("could not create peer connection");return;}
      if(micAllowed)addMicTrack(micStartOn);
      backSender=pc.addTrack(localTrack,Collections.singletonList("tagarena-stream"));
      if(frontTrack!=null)
        frontSender=pc.addTrack(frontTrack,Collections.singletonList("tagarena-stream"));
      applyBitrate();
      if(initiatorFlag)createOffer();
    }catch(Exception e){
      cb.onFailed(e.getMessage()==null?"video start failed":e.getMessage());}
  }
  private void createOffer(){
    MediaConstraints mc=new MediaConstraints();
    mc.mandatory.add(new MediaConstraints.KeyValuePair("OfferToReceiveVideo","true"));
    mc.mandatory.add(new MediaConstraints.KeyValuePair("OfferToReceiveAudio","true"));
    pc.createOffer(new SdpObserver(){
      public void onCreateSuccess(final SessionDescription sdp){
        pc.setLocalDescription(new SimpleSdpObserver(),sdp);
        sendSdp("OFFER",sdp.description);}
      public void onCreateFailure(String e){cb.onFailed("offer failed: "+e);}
      public void onSetSuccess(){}
      public void onSetFailure(String e){}
    },mc);
  }
  private void createAnswer(){
    MediaConstraints mc=new MediaConstraints();
    mc.mandatory.add(new MediaConstraints.KeyValuePair("OfferToReceiveVideo","true"));
    mc.mandatory.add(new MediaConstraints.KeyValuePair("OfferToReceiveAudio","true"));
    pc.createAnswer(new SdpObserver(){
      public void onCreateSuccess(final SessionDescription sdp){
        pc.setLocalDescription(new SimpleSdpObserver(),sdp);
        sendSdp("ANSWER",sdp.description);}
      public void onCreateFailure(String e){cb.onFailed("answer failed: "+e);}
      public void onSetSuccess(){}
      public void onSetFailure(String e){}
    },mc);
  }
  private void sendSdp(String type,String sdp){
    String b64=Base64.encodeToString(sdp.getBytes(),Base64.URL_SAFE|Base64.NO_WRAP);
    for(String m:LiveRoomLogic.chunkMessages(type,b64))cb.onSignal(m);
  }
  /** Feed a reassembled "OFFER|base64" / "ANSWER|base64" or raw RTCICE message. */
  public void onRemoteSignal(String msg){
    if(closed||pc==null)return;
    try{
      if(msg.startsWith("RTCICE|")){
        String[] p=msg.split("\\|",4);if(p.length<4)return;
        String cand=new String(Base64.decode(p[3],Base64.URL_SAFE));
        pc.addIceCandidate(new IceCandidate(p[1],Integer.parseInt(p[2]),cand));
        return;}
      int bar=msg.indexOf('|');if(bar<0)return;
      String type=msg.substring(0,bar);
      String sdp=new String(Base64.decode(msg.substring(bar+1),Base64.URL_SAFE));
      if(type.equals("OFFER")){
        pc.setRemoteDescription(new SdpObserver(){
          public void onSetSuccess(){createAnswer();}
          public void onSetFailure(String e){cb.onFailed("remote offer rejected: "+e);}
          public void onCreateSuccess(SessionDescription s){}
          public void onCreateFailure(String e){}
        },new SessionDescription(SessionDescription.Type.OFFER,sdp));
      }else if(type.equals("ANSWER")){
        pc.setRemoteDescription(new SimpleSdpObserver(),
          new SessionDescription(SessionDescription.Type.ANSWER,sdp));
      }
    }catch(Exception e){cb.onFailed("signalling error: "+e.getMessage());}
  }
  /** Skin-tone person heuristic on the opponent's feed (same idea as LAN mode). */
  private void analyze(VideoFrame f){
    long now=System.currentTimeMillis();
    if(now-lastAnalyze<160)return;lastAnalyze=now;
    try{
      VideoFrame.I420Buffer buf=f.getBuffer().toI420();
      if(buf==null)return;
      int w=buf.getWidth(),h=buf.getHeight();
      ByteBuffer y=buf.getDataY(),u=buf.getDataU(),v=buf.getDataV();
      int sy=buf.getStrideY(),su=buf.getStrideU(),sv=buf.getStrideV();
      int skin=0,tot=0,skinH=0,totH=0;
      int x0=w/3,x1=2*w/3,y0=h/6,y1=5*h/6;
      for(int yy=y0;yy<y1;yy+=6)for(int xx=x0;xx<x1;xx+=6){
        int Y=y.get(yy*sy+xx)&0xFF;
        int U=u.get((yy/2)*su+xx/2)&0xFF;
        int V=v.get((yy/2)*sv+xx/2)&0xFF;
        boolean s=Y>70&&U>77&&U<140&&V>130&&V<180;
        tot++;if(s)skin++;
        if(yy<h*0.45f){totH++;if(s)skinH++;}}
      buf.release();
      cb.onPersonRatio(tot>0?(float)skin/tot:0,totH>0?(float)skinH/totH:0);
    }catch(Exception e){}
  }
  private MediaConstraints audioConstraints(){
    MediaConstraints mc=new MediaConstraints();
    for(String[] kv:VoiceLogic.CONSTRAINTS)
      mc.optional.add(new MediaConstraints.KeyValuePair(kv[0],kv[1]));
    return mc;}
  private boolean addMicTrack(boolean startOn){
    try{audioSource=factory.createAudioSource(audioConstraints());
      localAudio=factory.createAudioTrack("tagarena-voice",audioSource);
      localAudio.setEnabled(startOn);micOn=startOn;micAvailable=true;
      pc.addTrack(localAudio,Collections.singletonList("tagarena-stream"));
      return true;
    }catch(Exception e){micAvailable=false;return false;}}
  /** v2.7.1: permission granted AFTER call start used to leave mic dead
      forever ("toggle live room off/on"). Now add the track + renegotiate. */
  public boolean ensureMic(boolean on){
    if(closed||pc==null||factory==null)return false;
    if(localAudio!=null)return setMic(on);
    if(!addMicTrack(on))return false;
    createOffer(); // renegotiate; peer answers via existing signalling
    return true;}
  /** Voice chat toggle: mic only ever on by explicit toggle (consent). */
  public boolean setMic(boolean on){
    if(localAudio==null){micAvailable=false;return false;}
    localAudio.setEnabled(on);micOn=on;return true;}
  public void setLocalEnabled(boolean on){
    if(localTrack!=null)localTrack.setEnabled(on);
    if(frontTrack!=null)frontTrack.setEnabled(on);}
  /** Adaptive quality: capture format + sender bitrate cap (hardware encoder). */
  public void setQuality(BatteryLogic.Quality q){
    if(q==quality||closed)return;quality=q;
    try{if(capturer!=null)capturer.changeCaptureFormat(
      BatteryLogic.width(q),BatteryLogic.height(q),BatteryLogic.fps(q));}catch(Exception e){}
    applyBitrate();}
  public BatteryLogic.Quality quality(){return quality;}
  private void applyBitrate(){
    applySenderBitrate(backSender,BatteryLogic.maxBitrateKbps(quality)*1000);
    applySenderBitrate(frontSender,250000);}
  private void applySenderBitrate(RtpSender sender,int bps){
    if(sender==null)return;
    try{RtpParameters params=sender.getParameters();
      for(RtpParameters.Encoding e:params.encodings)e.maxBitrateBps=bps;
      sender.setParameters(params);}catch(Exception e){}}
  public void close(){
    closed=true;gotFrame=false;
    try{if(capturer!=null)capturer.stopCapture();}catch(Exception e){}
    try{if(frontCapturer!=null)frontCapturer.stopCapture();}catch(Exception e){}
    try{if(capturer!=null)capturer.dispose();}catch(Exception e){}
    try{if(frontCapturer!=null)frontCapturer.dispose();}catch(Exception e){}
    try{if(localAudio!=null)localAudio.dispose();}catch(Exception e){}
    try{if(audioSource!=null)audioSource.dispose();}catch(Exception e){}
    try{if(source!=null)source.dispose();}catch(Exception e){}
    try{if(frontSource!=null)frontSource.dispose();}catch(Exception e){}
    try{if(pc!=null)pc.close();}catch(Exception e){}
    try{remoteRenderer.release();}catch(Exception e){}
    try{remoteFrontRenderer.release();}catch(Exception e){}
    try{localFrontRenderer.release();}catch(Exception e){}
    try{if(helper!=null)helper.dispose();}catch(Exception e){}
    try{if(frontHelper!=null)frontHelper.dispose();}catch(Exception e){}
    try{if(factory!=null)factory.dispose();}catch(Exception e){}
    try{if(egl!=null)egl.release();}catch(Exception e){}
  }
  private static class SimpleSdpObserver implements SdpObserver{
    public void onCreateSuccess(SessionDescription s){}
    public void onCreateFailure(String e){}
    public void onSetSuccess(){}
    public void onSetFailure(String e){}
  }
}
