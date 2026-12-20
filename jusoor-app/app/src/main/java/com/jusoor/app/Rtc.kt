package com.jusoor.app

import android.content.Context
import androidx.compose.runtime.*
import kotlinx.coroutines.*
import org.json.JSONObject
import org.webrtc.*

/** WebRTC audio/video for calls. Signaling goes through the database (see Cloud). */
object Rtc {
    val egl: EglBase by lazy { EglBase.create() }
    private var factory: PeerConnectionFactory? = null
    private var pc: PeerConnection? = null
    private var audio: AudioTrack? = null
    private var video: VideoTrack? = null
    private var capturer: CameraVideoCapturer? = null
    private var helper: SurfaceTextureHelper? = null
    private var vsrc: VideoSource? = null
    private var asrc: AudioSource? = null
    var localTrack by mutableStateOf<VideoTrack?>(null)
    var remoteTrack by mutableStateOf<VideoTrack?>(null)
    var frontCam by mutableStateOf(true)
    val outIce = ArrayList<String>()          // candidates produced locally, waiting to be published
    @Volatile var onIce: ((String) -> Unit)? = null
    private val seen = HashSet<String>()
    private var remoteSet = false
    private val pending = ArrayList<IceCandidate>()

    private fun ensure(ctx: Context) {
        if (factory != null) return
        PeerConnectionFactory.initialize(PeerConnectionFactory.InitializationOptions.builder(ctx.applicationContext).createInitializationOptions())
        factory = PeerConnectionFactory.builder()
            .setVideoEncoderFactory(DefaultVideoEncoderFactory(egl.eglBaseContext, true, true))
            .setVideoDecoderFactory(DefaultVideoDecoderFactory(egl.eglBaseContext)).createPeerConnectionFactory()
    }

    private fun build(ctx: Context, withVideo: Boolean): PeerConnection? {
        ensure(ctx); stop(false)
        val f = factory ?: return null
        val cfg = PeerConnection.RTCConfiguration(listOf(
            PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer(),
            PeerConnection.IceServer.builder("stun:stun1.l.google.com:19302").createIceServer(),
            PeerConnection.IceServer.builder("stun:stun.cloudflare.com:3478").createIceServer(),
        )).apply { sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN }
        val p = f.createPeerConnection(cfg, object : PeerConnection.Observer {
            override fun onIceCandidate(c: IceCandidate) {
                val j = JSONObject().put("m", c.sdpMid).put("i", c.sdpMLineIndex).put("s", c.sdp).toString()
                val cb = onIce; if (cb != null) cb(j) else synchronized(outIce) { outIce.add(j) }
            }
            override fun onTrack(t: RtpTransceiver) { (t.receiver.track() as? VideoTrack)?.let { v -> Store.scope.launch { remoteTrack = v } } }
            override fun onSignalingChange(s: PeerConnection.SignalingState) {}
            override fun onIceConnectionChange(s: PeerConnection.IceConnectionState) {}
            override fun onIceConnectionReceivingChange(b: Boolean) {}
            override fun onIceGatheringChange(s: PeerConnection.IceGatheringState) {}
            override fun onIceCandidatesRemoved(c: Array<out IceCandidate>) {}
            override fun onAddStream(s: MediaStream) {}
            override fun onRemoveStream(s: MediaStream) {}
            override fun onDataChannel(d: DataChannel) {}
            override fun onRenegotiationNeeded() {}
        }) ?: return null
        asrc = f.createAudioSource(MediaConstraints())
        audio = f.createAudioTrack("a0", asrc); p.addTrack(audio, listOf("s0"))
        if (withVideo) {
            val enumr = Camera2Enumerator(ctx)
            val name = enumr.deviceNames.firstOrNull { enumr.isFrontFacing(it) } ?: enumr.deviceNames.firstOrNull()
            if (name != null) {
                capturer = enumr.createCapturer(name, null)
                helper = SurfaceTextureHelper.create("cap", egl.eglBaseContext)
                vsrc = f.createVideoSource(false)
                capturer?.initialize(helper, ctx.applicationContext, vsrc?.capturerObserver)
                capturer?.startCapture(720, 1280, 24)
                video = f.createVideoTrack("v0", vsrc); p.addTrack(video, listOf("s0"))
                Store.scope.launch { localTrack = video; frontCam = true }
            }
        }
        pc = p; remoteSet = false; seen.clear(); pending.clear(); synchronized(outIce) { outIce.clear() }
        return p
    }

    /** caller: returns the offer sdp */
    suspend fun createOffer(ctx: Context, withVideo: Boolean): String? = withContext(Dispatchers.Main) {
        val p = build(ctx, withVideo) ?: return@withContext null
        val cs = CompletableDeferred<String?>()
        val mc = MediaConstraints().apply { mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true")); mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", withVideo.toString())) }
        p.createOffer(object : SdpObserver {
            override fun onCreateSuccess(d: SessionDescription) { p.setLocalDescription(object : SdpObserver { override fun onSetSuccess() { cs.complete(d.description) }; override fun onSetFailure(e: String?) { cs.complete(null) }; override fun onCreateSuccess(x: SessionDescription?) {}; override fun onCreateFailure(e: String?) {} }, d) }
            override fun onCreateFailure(e: String?) { cs.complete(null) }
            override fun onSetSuccess() {}; override fun onSetFailure(e: String?) {}
        }, mc)
        cs.await()
    }

    /** callee: takes the offer and returns the answer sdp */
    suspend fun createAnswer(ctx: Context, offer: String, withVideo: Boolean): String? = withContext(Dispatchers.Main) {
        val p = build(ctx, withVideo) ?: return@withContext null
        val cs = CompletableDeferred<String?>()
        p.setRemoteDescription(object : SdpObserver {
            override fun onSetSuccess() {
                remoteSet = true; flushPending()
                p.createAnswer(object : SdpObserver {
                    override fun onCreateSuccess(d: SessionDescription) { p.setLocalDescription(object : SdpObserver { override fun onSetSuccess() { cs.complete(d.description) }; override fun onSetFailure(e: String?) { cs.complete(null) }; override fun onCreateSuccess(x: SessionDescription?) {}; override fun onCreateFailure(e: String?) {} }, d) }
                    override fun onCreateFailure(e: String?) { cs.complete(null) }
                    override fun onSetSuccess() {}; override fun onSetFailure(e: String?) {}
                }, MediaConstraints())
            }
            override fun onSetFailure(e: String?) { cs.complete(null) }
            override fun onCreateSuccess(d: SessionDescription?) {}; override fun onCreateFailure(e: String?) {}
        }, SessionDescription(SessionDescription.Type.OFFER, offer))
        cs.await()
    }

    /** caller: applies the answer */
    suspend fun applyAnswer(answer: String) = withContext(Dispatchers.Main) {
        val p = pc ?: return@withContext
        if (remoteSet) return@withContext
        remoteSet = true
        p.setRemoteDescription(object : SdpObserver {
            override fun onSetSuccess() { flushPending() }
            override fun onSetFailure(e: String?) {}; override fun onCreateSuccess(d: SessionDescription?) {}; override fun onCreateFailure(e: String?) {}
        }, SessionDescription(SessionDescription.Type.ANSWER, answer))
    }

    private fun flushPending() { val p = pc ?: return; pending.forEach { p.addIceCandidate(it) }; pending.clear() }

    suspend fun addRemoteIce(key: String, json: String) = withContext(Dispatchers.Main) {
        if (!seen.add(key)) return@withContext
        try { val j = JSONObject(json); val c = IceCandidate(j.getString("m"), j.getInt("i"), j.getString("s")); if (remoteSet) pc?.addIceCandidate(c) else pending.add(c) } catch (_: Exception) {}
    }

    fun setMuted(m: Boolean) { audio?.setEnabled(!m) }
    fun setCamOff(off: Boolean) { video?.setEnabled(!off) }
    fun switchCamera() { capturer?.switchCamera(object : CameraVideoCapturer.CameraSwitchHandler { override fun onCameraSwitchDone(front: Boolean) { frontCam = front }; override fun onCameraSwitchError(e: String?) {} }) }
    val active get() = pc != null

    fun stop(clearUi: Boolean = true) {
        try { capturer?.stopCapture() } catch (_: Throwable) {}
        try { capturer?.dispose() } catch (_: Throwable) {}
        capturer = null
        try { pc?.close(); pc?.dispose() } catch (_: Throwable) {}
        pc = null
        try { video?.dispose(); audio?.dispose(); vsrc?.dispose(); asrc?.dispose(); helper?.dispose() } catch (_: Throwable) {}
        video = null; audio = null; vsrc = null; asrc = null; helper = null
        onIce = null; synchronized(outIce) { outIce.clear() }; pending.clear(); seen.clear(); remoteSet = false
        if (clearUi) { localTrack = null; remoteTrack = null }
    }
}
