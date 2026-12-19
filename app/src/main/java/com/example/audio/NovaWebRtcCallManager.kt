package com.example.audio

import android.content.Context
import android.util.Log
import com.example.data.model.NovaGroupCallMeshCoordinator
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentLinkedQueue
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.webrtc.AudioSource
import org.webrtc.AudioTrack
import org.webrtc.DataChannel
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.MediaStream
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.RtpReceiver
import org.webrtc.RtpTransceiver
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription

class NovaWebRtcCallManager(context: Context) {
  private val appContext = context.applicationContext

  private var factory: PeerConnectionFactory? = null
  private var peerConnection: PeerConnection? = null
  private var audioSource: AudioSource? = null
  private var localAudioTrack: AudioTrack? = null

  private data class MeshPeerSlot(
    val pc: PeerConnection,
    @Volatile var hasRemoteDesc: Boolean = false,
    val pendingIce: ConcurrentLinkedQueue<IceCandidate> = ConcurrentLinkedQueue(),
  )

  private val groupPeers = ConcurrentHashMap<String, MeshPeerSlot>()
  private val _peerStates = MutableStateFlow<Map<String, String>>(emptyMap())
  val peerStates: StateFlow<Map<String, String>> = _peerStates.asStateFlow()

  private val _isConnected = MutableStateFlow(false)
  val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

  private val _connectionStatus = MutableStateFlow("Подготовка аудио…")
  val connectionStatus: StateFlow<String> = _connectionStatus.asStateFlow()

  private val pendingRemoteCandidates = ConcurrentLinkedQueue<IceCandidate>()
  private var hasRemoteDescription = false
  private var currentCallId: String = ""
  private var localIceCallback: ((String, Int, String) -> Unit)? = null

  fun prewarmFactory() {
    runCatching { ensureInitialized() }
  }

  private fun ensureInitialized(): Boolean {
    if (factory != null) return true
    return try {
      PeerConnectionFactory.initialize(
        PeerConnectionFactory.InitializationOptions.builder(appContext)
          .setEnableInternalTracer(false)
          .createInitializationOptions(),
      )
      factory = PeerConnectionFactory.builder()
        .createPeerConnectionFactory()
      factory != null
    } catch (t: Throwable) {
      Log.w(TAG, "WebRTC initialization skipped or failed: ${t.message}")
      _connectionStatus.value = "Ожидание аудиоканала"
      false
    }
  }

  private fun buildRtcConfiguration(): PeerConnection.RTCConfiguration {
    val iceServers = listOf(
      PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer(),
      PeerConnection.IceServer.builder("stun:stun1.l.google.com:19302").createIceServer(),
      PeerConnection.IceServer.builder("stun:stun2.l.google.com:19302").createIceServer(),
      PeerConnection.IceServer.builder("stun:stun3.l.google.com:19302").createIceServer(),
      PeerConnection.IceServer.builder("stun:stun4.l.google.com:19302").createIceServer(),
    )
    return PeerConnection.RTCConfiguration(iceServers).apply {
      sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
      continualGatheringPolicy = PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY
      bundlePolicy = PeerConnection.BundlePolicy.MAXBUNDLE
      rtcpMuxPolicy = PeerConnection.RtcpMuxPolicy.REQUIRE
      iceCandidatePoolSize = 4
      tcpCandidatePolicy = PeerConnection.TcpCandidatePolicy.ENABLED
      keyType = PeerConnection.KeyType.ECDSA
    }
  }

  private fun ensureSharedLocalAudioTrack(pcFactory: PeerConnectionFactory): AudioTrack? {
    localAudioTrack?.let { return it }
    return runCatching {
      val aConstraints = MediaConstraints().apply {
        mandatory.add(MediaConstraints.KeyValuePair("googEchoCancellation", "true"))
        mandatory.add(MediaConstraints.KeyValuePair("googAutoGainControl", "true"))
        mandatory.add(MediaConstraints.KeyValuePair("googNoiseSuppression", "true"))
        mandatory.add(MediaConstraints.KeyValuePair("googHighpassFilter", "true"))
        mandatory.add(MediaConstraints.KeyValuePair("googTypingNoiseDetection", "false"))
        mandatory.add(MediaConstraints.KeyValuePair("googAudioMirroring", "false"))
      }
      val aSource = pcFactory.createAudioSource(aConstraints)
      val aTrack = pcFactory.createAudioTrack("nova_audio_0", aSource)
      aTrack.setEnabled(true)
      audioSource = aSource
      localAudioTrack = aTrack
      aTrack
    }.getOrNull()
  }

  private fun createAudioPeerConnection(): PeerConnection? {
    val pcFactory = factory ?: return null
    val pc = pcFactory.createPeerConnection(
      buildRtcConfiguration(),
      object : PeerConnection.Observer {
        override fun onSignalingChange(state: PeerConnection.SignalingState?) = Unit

        override fun onIceConnectionChange(state: PeerConnection.IceConnectionState?) {
          when (state) {
            PeerConnection.IceConnectionState.CONNECTED,
            PeerConnection.IceConnectionState.COMPLETED,
            -> {
              _isConnected.value = true
              _connectionStatus.value = "Аудиосвязь установлена"
            }
            PeerConnection.IceConnectionState.CHECKING -> {
              _isConnected.value = false
              _connectionStatus.value = "ICE-соединение…"
            }
            PeerConnection.IceConnectionState.DISCONNECTED -> {
              _isConnected.value = false
              _connectionStatus.value = "Переподключение…"
            }
            PeerConnection.IceConnectionState.FAILED -> {
              _isConnected.value = false
              _connectionStatus.value = "Сбой соединения"
            }
            PeerConnection.IceConnectionState.CLOSED -> {
              _isConnected.value = false
              _connectionStatus.value = "Звонок завершён"
            }
            else -> Unit
          }
        }

        override fun onIceConnectionReceivingChange(receiving: Boolean) = Unit
        override fun onIceGatheringChange(state: PeerConnection.IceGatheringState?) = Unit

        override fun onIceCandidate(candidate: IceCandidate?) {
          if (candidate != null) {
            localIceCallback?.invoke(
              candidate.sdpMid.orEmpty(),
              candidate.sdpMLineIndex,
              candidate.sdp.orEmpty(),
            )
          }
        }

        override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>?) = Unit
        override fun onAddStream(stream: MediaStream?) = Unit
        override fun onRemoveStream(stream: MediaStream?) = Unit
        override fun onDataChannel(channel: DataChannel?) = Unit
        override fun onRenegotiationNeeded() = Unit
        override fun onAddTrack(receiver: RtpReceiver?, streams: Array<out MediaStream>?) {
          val track = receiver?.track()
          if (track is AudioTrack) {
            runCatching { track.setEnabled(true) }
          }
        }
        override fun onTrack(transceiver: RtpTransceiver?) {
          val track = transceiver?.receiver?.track()
          if (track is AudioTrack) {
            runCatching { track.setEnabled(true) }
          }
        }
      },
    ) ?: return null

    ensureSharedLocalAudioTrack(pcFactory)?.let { track ->
      runCatching { pc.addTrack(track, listOf("nova_audio_stream")) }
    }

    peerConnection = pc
    return pc
  }

  private fun createMeshPeerConnection(
    remoteUid: String,
    onLocalIce: (targetUid: String, sdpMid: String, sdpMLineIndex: Int, candidate: String) -> Unit,
  ): MeshPeerSlot? {
    val pcFactory = factory ?: return null
    val pc = pcFactory.createPeerConnection(
      buildRtcConfiguration(),
      object : PeerConnection.Observer {
        override fun onSignalingChange(state: PeerConnection.SignalingState?) = Unit

        override fun onIceConnectionChange(state: PeerConnection.IceConnectionState?) {
          val stateLabel = when (state) {
            PeerConnection.IceConnectionState.CONNECTED,
            PeerConnection.IceConnectionState.COMPLETED,
            -> "Подключён"
            PeerConnection.IceConnectionState.CHECKING -> "ICE…"
            PeerConnection.IceConnectionState.DISCONNECTED -> "Переподкл…"
            PeerConnection.IceConnectionState.FAILED -> "Сбой ICE"
            PeerConnection.IceConnectionState.CLOSED -> "Отключён"
            else -> "Ожидание…"
          }
          _peerStates.value = _peerStates.value + (remoteUid to stateLabel)
          recomputeGroupAggregateStatus()
        }

        override fun onIceConnectionReceivingChange(receiving: Boolean) = Unit
        override fun onIceGatheringChange(state: PeerConnection.IceGatheringState?) = Unit

        override fun onIceCandidate(candidate: IceCandidate?) {
          if (candidate != null) {
            onLocalIce(
              remoteUid,
              candidate.sdpMid.orEmpty(),
              candidate.sdpMLineIndex,
              candidate.sdp.orEmpty(),
            )
          }
        }

        override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>?) = Unit
        override fun onAddStream(stream: MediaStream?) = Unit
        override fun onRemoveStream(stream: MediaStream?) = Unit
        override fun onDataChannel(channel: DataChannel?) = Unit
        override fun onRenegotiationNeeded() = Unit
        override fun onAddTrack(receiver: RtpReceiver?, streams: Array<out MediaStream>?) {
          val track = receiver?.track()
          if (track is AudioTrack) {
            runCatching { track.setEnabled(true) }
          }
        }
        override fun onTrack(transceiver: RtpTransceiver?) {
          val track = transceiver?.receiver?.track()
          if (track is AudioTrack) {
            runCatching { track.setEnabled(true) }
          }
        }
      },
    ) ?: return null

    ensureSharedLocalAudioTrack(pcFactory)?.let { track ->
      runCatching { pc.addTrack(track, listOf("nova_audio_stream")) }
    }

    return MeshPeerSlot(pc = pc)
  }

  private fun recomputeGroupAggregateStatus() {
    val states = _peerStates.value
    if (states.isEmpty()) {
      _isConnected.value = false
      _connectionStatus.value = "Ожидание участников группы…"
      return
    }
    val connectedCount = states.values.count { it == "Подключён" }
    if (connectedCount > 0) {
      _isConnected.value = true
      _connectionStatus.value = "Групповое аудио ($connectedCount/${states.size})"
    } else if (states.values.any { it == "ICE…" }) {
      _isConnected.value = false
      _connectionStatus.value = "ICE-подключение участников…"
    } else {
      _isConnected.value = false
      _connectionStatus.value = "Согласование WebRTC…"
    }
  }

  fun syncGroupMeshParticipants(
    callId: String,
    localUid: String,
    remoteUids: List<String>,
    onSendOffer: (targetUid: String, sdp: String) -> Unit,
    onLocalIce: (targetUid: String, sdpMid: String, sdpMLineIndex: Int, candidate: String) -> Unit,
  ) {
    if (callId.isBlank() || localUid.isBlank()) return
    if (currentCallId != callId) {
      disposeSessionOnly()
      currentCallId = callId
    }
    if (!ensureInitialized()) return
    val factoryRef = factory ?: return
    ensureSharedLocalAudioTrack(factoryRef)

    val activeSet = remoteUids.toSet()
    val toRemove = groupPeers.keys.filter { it !in activeSet }
    toRemove.forEach { uid ->
      groupPeers.remove(uid)?.let { slot ->
        slot.pendingIce.clear()
        runCatching { slot.pc.close() }
        runCatching { slot.pc.dispose() }
      }
      _peerStates.value = _peerStates.value - uid
    }

    if (activeSet.isEmpty()) {
      recomputeGroupAggregateStatus()
      return
    }

    val constraints = MediaConstraints().apply {
      mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
      mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", "false"))
    }

    for (remoteUid in remoteUids) {
      if (remoteUid == localUid || groupPeers.containsKey(remoteUid)) continue
      if (NovaGroupCallMeshCoordinator.shouldInitiateOffer(localUid, remoteUid)) {
        val slot = createMeshPeerConnection(remoteUid, onLocalIce) ?: continue
        groupPeers[remoteUid] = slot
        _peerStates.value = _peerStates.value + (remoteUid to "Оффер…")
        slot.pc.createOffer(
          object : SimpleSdpObserver() {
            override fun onCreateSuccess(sdp: SessionDescription?) {
              if (sdp == null) return
              slot.pc.setLocalDescription(
                object : SimpleSdpObserver() {
                  override fun onSetSuccess() {
                    onSendOffer(remoteUid, sdp.description)
                  }
                },
                sdp,
              )
            }
          },
          constraints,
        )
      } else {
        _peerStates.value = _peerStates.value + (remoteUid to "Ожидание…")
      }
    }
    recomputeGroupAggregateStatus()
  }

  fun handleGroupRemoteOffer(
    callId: String,
    fromUid: String,
    sdpOffer: String,
    onSendAnswer: (targetUid: String, sdp: String) -> Unit,
    onLocalIce: (targetUid: String, sdpMid: String, sdpMLineIndex: Int, candidate: String) -> Unit,
  ) {
    if (callId.isBlank() || fromUid.isBlank() || sdpOffer.isBlank()) return
    if (currentCallId != callId) {
      disposeSessionOnly()
      currentCallId = callId
    }
    if (!ensureInitialized()) return

    val existing = groupPeers.remove(fromUid)
    val bufferedIce = existing?.pendingIce?.toList().orEmpty()
    existing?.let {
      runCatching { it.pc.close() }
      runCatching { it.pc.dispose() }
    }

    val slot = createMeshPeerConnection(fromUid, onLocalIce) ?: return
    bufferedIce.forEach { slot.pendingIce.add(it) }
    groupPeers[fromUid] = slot
    _peerStates.value = _peerStates.value + (fromUid to "Ответ…")
    recomputeGroupAggregateStatus()

    val remoteDesc = SessionDescription(SessionDescription.Type.OFFER, sdpOffer)
    slot.pc.setRemoteDescription(
      object : SimpleSdpObserver() {
        override fun onSetSuccess() {
          slot.hasRemoteDesc = true
          drainSlotPendingIce(slot)
          val constraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", "false"))
          }
          slot.pc.createAnswer(
            object : SimpleSdpObserver() {
              override fun onCreateSuccess(answer: SessionDescription?) {
                if (answer == null) return
                slot.pc.setLocalDescription(
                  object : SimpleSdpObserver() {
                    override fun onSetSuccess() {
                      onSendAnswer(fromUid, answer.description)
                    }
                  },
                  answer,
                )
              }
            },
            constraints,
          )
        }
      },
      remoteDesc,
    )
  }

  fun handleGroupRemoteAnswer(fromUid: String, sdpAnswer: String) {
    if (fromUid.isBlank() || sdpAnswer.isBlank()) return
    val slot = groupPeers[fromUid] ?: return
    if (slot.hasRemoteDesc) return
    val remoteDesc = SessionDescription(SessionDescription.Type.ANSWER, sdpAnswer)
    slot.pc.setRemoteDescription(
      object : SimpleSdpObserver() {
        override fun onSetSuccess() {
          slot.hasRemoteDesc = true
          _peerStates.value = _peerStates.value + (fromUid to "ICE…")
          drainSlotPendingIce(slot)
          recomputeGroupAggregateStatus()
        }
      },
      remoteDesc,
    )
  }

  fun addGroupRemoteIceCandidate(
    fromUid: String,
    sdpMid: String,
    sdpMLineIndex: Int,
    candidate: String,
  ) {
    if (fromUid.isBlank() || candidate.isBlank()) return
    val slot = groupPeers[fromUid] ?: return
    val ice = IceCandidate(sdpMid.ifBlank { "0" }, sdpMLineIndex, candidate)
    if (slot.hasRemoteDesc) {
      runCatching { slot.pc.addIceCandidate(ice) }
    } else {
      slot.pendingIce.add(ice)
    }
  }

  private fun drainSlotPendingIce(slot: MeshPeerSlot) {
    while (true) {
      val next = slot.pendingIce.poll() ?: break
      runCatching { slot.pc.addIceCandidate(next) }
    }
  }

  fun startCallerSession(
    callId: String,
    @Suppress("UNUSED_PARAMETER") isVideo: Boolean = false,
    onOfferReady: (String) -> Unit,
    onLocalIce: (String, Int, String) -> Unit,
  ) {
    disposeSessionOnly()
    currentCallId = callId
    localIceCallback = onLocalIce
    _connectionStatus.value = "Инициализация аудио…"
    if (!ensureInitialized()) return
    val pc = createAudioPeerConnection() ?: return

    val constraints = MediaConstraints().apply {
      mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
      mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", "false"))
    }
    pc.createOffer(
      object : SimpleSdpObserver() {
        override fun onCreateSuccess(sdp: SessionDescription?) {
          if (sdp == null) return
          pc.setLocalDescription(
            object : SimpleSdpObserver() {
              override fun onSetSuccess() {
                _connectionStatus.value = "Ожидание ответа…"
                onOfferReady(sdp.description)
              }
            },
            sdp,
          )
        }
      },
      constraints,
    )
  }

  fun joinAsCallee(
    callId: String,
    @Suppress("UNUSED_PARAMETER") isVideo: Boolean = false,
    remoteOfferSdp: String,
    onAnswerReady: (String) -> Unit,
    onLocalIce: (String, Int, String) -> Unit,
  ) {
    if (remoteOfferSdp.isBlank()) return
    disposeSessionOnly()
    currentCallId = callId
    localIceCallback = onLocalIce
    _connectionStatus.value = "Подключение аудио…"
    if (!ensureInitialized()) return
    val pc = createAudioPeerConnection() ?: return

    val remoteDesc = SessionDescription(SessionDescription.Type.OFFER, remoteOfferSdp)
    pc.setRemoteDescription(
      object : SimpleSdpObserver() {
        override fun onSetSuccess() {
          hasRemoteDescription = true
          drainPendingIceCandidates()
          val constraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", "false"))
          }
          pc.createAnswer(
            object : SimpleSdpObserver() {
              override fun onCreateSuccess(answer: SessionDescription?) {
                if (answer == null) return
                pc.setLocalDescription(
                  object : SimpleSdpObserver() {
                    override fun onSetSuccess() {
                      _connectionStatus.value = "ICE-соединение…"
                      onAnswerReady(answer.description)
                    }
                  },
                  answer,
                )
              }
            },
            constraints,
          )
        }
      },
      remoteDesc,
    )
  }

  fun applyRemoteAnswer(sdpAnswer: String) {
    if (sdpAnswer.isBlank()) return
    val pc = peerConnection ?: return
    if (hasRemoteDescription) return
    val remoteDesc = SessionDescription(SessionDescription.Type.ANSWER, sdpAnswer)
    pc.setRemoteDescription(
      object : SimpleSdpObserver() {
        override fun onSetSuccess() {
          hasRemoteDescription = true
          _connectionStatus.value = "ICE-соединение…"
          drainPendingIceCandidates()
        }
      },
      remoteDesc,
    )
  }

  fun addRemoteIceCandidate(sdpMid: String, sdpMLineIndex: Int, candidate: String) {
    if (candidate.isBlank()) return
    val ice = IceCandidate(sdpMid.ifBlank { "0" }, sdpMLineIndex, candidate)
    val pc = peerConnection
    if (pc != null && hasRemoteDescription) {
      runCatching { pc.addIceCandidate(ice) }
    } else {
      pendingRemoteCandidates.add(ice)
    }
  }

  private fun drainPendingIceCandidates() {
    val pc = peerConnection ?: return
    while (true) {
      val next = pendingRemoteCandidates.poll() ?: break
      runCatching { pc.addIceCandidate(next) }
    }
  }

  fun setMicEnabled(enabled: Boolean) {
    runCatching { localAudioTrack?.setEnabled(enabled) }
  }

  fun activeCallId(): String = currentCallId

  private fun disposeSessionOnly() {
    hasRemoteDescription = false
    pendingRemoteCandidates.clear()
    groupPeers.values.forEach { slot ->
      slot.pendingIce.clear()
      runCatching { slot.pc.close() }
      runCatching { slot.pc.dispose() }
    }
    groupPeers.clear()
    _peerStates.value = emptyMap()
    _isConnected.value = false
    _connectionStatus.value = "Подготовка аудио…"
    runCatching { localAudioTrack?.dispose() }
    localAudioTrack = null
    runCatching { audioSource?.dispose() }
    audioSource = null
    runCatching { peerConnection?.close() }
    runCatching { peerConnection?.dispose() }
    peerConnection = null
  }

  fun endCallSession() {
    disposeSessionOnly()
    localIceCallback = null
    currentCallId = ""
  }

  fun dispose() {
    endCallSession()
    runCatching { factory?.dispose() }
    factory = null
  }

  private open class SimpleSdpObserver : SdpObserver {
    override fun onCreateSuccess(sdp: SessionDescription?) = Unit
    override fun onSetSuccess() = Unit
    override fun onCreateFailure(error: String?) {
      Log.w(TAG, "SDP create failure: $error")
    }
    override fun onSetFailure(error: String?) {
      Log.w(TAG, "SDP set failure: $error")
    }
  }

  companion object {
    private const val TAG = "NovaWebRtcCallMgr"
  }
}
