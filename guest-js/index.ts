import { addPluginListener, invoke, type PluginListener } from '@tauri-apps/api/core';
import { listen, type UnlistenFn } from '@tauri-apps/api/event';

export type NativeCallConnectionState =
  | 'idle'
  | 'connecting'
  | 'connected'
  | 'reconnecting'
  | 'failed';

export type NativeCallFailureCode =
  | 'invalid_request'
  | 'busy'
  | 'permission_denied'
  | 'connect_failed'
  | 'media_failed'
  | 'disconnected'
  | 'cancelled'
  | 'unavailable'
  | 'unexpected';

export type NativeCallCapabilities = {
  supported: boolean;
  microphone: boolean;
  backgroundAudio: boolean;
  nativeRoom: boolean;
  camera: boolean;
  nativeVideoOverlay: boolean;
  screenShare: boolean;
  pictureInPicture: boolean;
  callKit: boolean;
  systemCalls: boolean;
  audioRoutes: boolean;
  pushKit: boolean;
  screenShareAudio: boolean;
  systemScreenShare: boolean;
  speakingDetection: boolean;
};

export type NativeCallEncryptionState =
  | 'ok'
  | 'missing_key'
  | 'encryption_failed'
  | 'decryption_failed'
  | 'internal_error';

export type NativeCallEncryptionKeyPayload = {
  identity: string;
  keyIndex: number;
  key: string;
};

export type NativeCallRemoteCamera = {
  sid: string;
  muted: boolean;
  subscribed: boolean;
};

export type NativeCallRemoteParticipant = {
  identity: string;
  camera?: NativeCallRemoteCamera;
  screenShare?: NativeCallRemoteCamera;
  screenShareAudio?: NativeCallRemoteCamera;
  microphone?: NativeCallRemoteCamera;
  connectionQuality?: string;
  speaking?: boolean;
  encryptionState?: NativeCallEncryptionState;
};

export type NativeCallSnapshot = {
  revision: number;
  callId: string | null;
  connectionState: NativeCallConnectionState;
  microphoneEnabled: boolean;
  cameraEnabled: boolean;
  screenShareEnabled: boolean;
  participantCount: number;
  // Present on current native builds; optional so older payloads and test
  // fixtures without the field remain valid.
  remoteParticipants?: NativeCallRemoteParticipant[];
  lastError?: { code: NativeCallFailureCode; message: string };
  localConnectionQuality?: string;
  /** Ids of the subscribe-only backends that are currently connected. */
  subscriberBackends?: string[];
  localSpeaking?: boolean;
  localEncryptionState?: NativeCallEncryptionState;
  deafened?: boolean;
  screenShareAudioEnabled?: boolean;
};

/** Microphone processing the native capturer applies. Every field defaults to
    `true`, which is what both platform SDKs capture with. */
export type NativeCallAudioProcessing = {
  echoCancellation?: boolean;
  noiseSuppression?: boolean;
  autoGainControl?: boolean;
  microphoneGain?: number;
};

export type NativeCallVideoEncoding = {
  width?: number;
  height?: number;
  frameRate?: number;
  maxBitrate?: number;
  codec?: 'vp8' | 'vp9' | 'h264' | 'av1';
  simulcast?: boolean;
};

export type NativeCallVideoPreferences = {
  camera?: NativeCallVideoEncoding;
  screen?: NativeCallVideoEncoding;
};

export type ConnectNativeCallRequest = {
  callId: string;
  url: string;
  token: string;
  microphoneEnabled: boolean;
  encryptionKeys?: NativeCallEncryptionKeyPayload[];
  audioProcessing?: NativeCallAudioProcessing;
  callerName?: string;
  video?: NativeCallVideoPreferences;
};

export type SetNativeCallEncryptionKeyRequest = {
  callId: string;
  identity: string;
  keyIndex: number;
  key: string;
};

/**
 * Viewport-relative CSS rect that bounds what a native video view shows. The
 * view keeps the size and position of its slot, only the part inside the clip
 * stays visible, and an empty intersection hides the view.
 */
export type NativeCallVideoClip = {
  x: number;
  y: number;
  width: number;
  height: number;
};

/**
 * Pins a native-rendered view of one remote video track over a DOM tile. `x`,
 * `y`, `width`, `height` are the tile's viewport-relative CSS rect; the
 * native side maps them into view coordinates. Each track gets its own view;
 * a repeated call with the same track repositions it.
 */
export type SetNativeCallRemoteVideoOverlayRequest = {
  callId: string;
  participantIdentity: string;
  trackId: string;
  x: number;
  y: number;
  width: number;
  height: number;
  devicePixelRatio: number;
  clip?: NativeCallVideoClip | null;
};

export type ClearNativeCallRemoteVideoOverlayRequest = {
  callId: string;
  trackId?: string;
};

export type SetNativeCallLocalVideoOverlayRequest = {
  callId: string;
  x: number;
  y: number;
  width: number;
  height: number;
  devicePixelRatio: number;
  clip?: NativeCallVideoClip | null;
};

export type ClearNativeCallLocalVideoOverlayRequest = {
  callId: string;
};

export type StartSystemCallRequest = {
  callId: string;
  uuid: string;
  callerName: string;
};

export type ReportIncomingCallRequest = {
  callId: string;
  uuid: string;
  callerName: string;
  hasVideo?: boolean;
  roomId?: string;
};

export type EndSystemCallRequest = {
  callId: string;
  remoteEnded?: boolean;
};

export type SetSystemCallMutedRequest = {
  callId: string;
  muted: boolean;
};

export type GetAudioRoutesRequest = {
  callId: string;
};

export type SetAudioRouteRequest = {
  callId: string;
  routeId: string;
};

export type SetAudioInputRequest = {
  callId: string;
  inputId: string;
};

export type UpdateCallDisplayRequest = {
  callId: string;
  callerName: string;
  hasVideo?: boolean;
};

export type NativeCallAudioRoute = {
  id: string;
  name: string;
  type: string;
  current: boolean;
};

export type NativeCallAudioInput = {
  id: string;
  name: string;
  type: string;
  current: boolean;
};

export type GetAudioRoutesResponse = {
  routes: NativeCallAudioRoute[];
  inputs?: NativeCallAudioInput[];
  receiver: NativeCallSnapshot;
};

export type SystemCallActionKind = 'answer' | 'end' | 'mute';

export type SystemCallAction = {
  action: SystemCallActionKind;
  uuid: string;
  muted?: boolean;
  roomId?: string;
  callerName?: string;
  notificationEventId?: string;
  hasVideo?: boolean;
};

const NATIVE_CALL_EVENT = 'plugin:livekit-mobile://native-call-event';

export const getNativeCallCapabilities = (): Promise<NativeCallCapabilities> =>
  invoke<NativeCallCapabilities>('plugin:livekit-mobile|get_native_call_capabilities');

export const connectNativeCall = (request: ConnectNativeCallRequest): Promise<NativeCallSnapshot> =>
  invoke<NativeCallSnapshot>('plugin:livekit-mobile|connect_native_call', { payload: request });

export const disconnectNativeCall = (request: { callId: string }): Promise<NativeCallSnapshot> =>
  invoke<NativeCallSnapshot>('plugin:livekit-mobile|disconnect_native_call', { payload: request });

export const setNativeCallMicrophoneEnabled = (request: {
  callId: string;
  enabled: boolean;
}): Promise<NativeCallSnapshot> =>
  invoke<NativeCallSnapshot>('plugin:livekit-mobile|set_native_call_microphone_enabled', {
    payload: request,
  });

export const setNativeCallCameraEnabled = (request: {
  callId: string;
  enabled: boolean;
}): Promise<NativeCallSnapshot> =>
  invoke<NativeCallSnapshot>('plugin:livekit-mobile|set_native_call_camera_enabled', {
    payload: request,
  });

export const setNativeCallAudioProcessing = (
  request: { callId: string } & NativeCallAudioProcessing
): Promise<NativeCallSnapshot> =>
  invoke<NativeCallSnapshot>('plugin:livekit-mobile|set_native_call_audio_processing', {
    payload: request,
  });

/** `volume` is a gain: `0` mutes, `1` is unity and the platforms clamp at `10`.
 * Screen-share audio starts muted and is controlled with `screenShare: true`. */
export const setNativeCallParticipantVolume = (request: {
  callId: string;
  identity: string;
  volume: number;
  screenShare?: boolean;
}): Promise<NativeCallSnapshot> =>
  invoke<NativeCallSnapshot>('plugin:livekit-mobile|set_native_call_participant_volume', {
    payload: request,
  });

export const setNativeCallScreenShareEnabled = (request: {
  callId: string;
  enabled: boolean;
  audio?: boolean;
}): Promise<NativeCallSnapshot> =>
  invoke<NativeCallSnapshot>('plugin:livekit-mobile|set_native_call_screen_share_enabled', {
    payload: request,
  });

export const setNativeCallPiPEnabled = (request: {
  callId: string;
  enabled: boolean;
}): Promise<NativeCallSnapshot> =>
  invoke<NativeCallSnapshot>('plugin:livekit-mobile|set_native_call_pip_enabled', {
    payload: request,
  });

export const setNativeCallDeafened = (request: {
  callId: string;
  deafened: boolean;
}): Promise<NativeCallSnapshot> =>
  invoke<NativeCallSnapshot>('plugin:livekit-mobile|set_native_call_deafened', {
    payload: request,
  });

export const switchNativeCallCamera = (request: { callId: string }): Promise<NativeCallSnapshot> =>
  invoke<NativeCallSnapshot>('plugin:livekit-mobile|switch_native_call_camera', {
    payload: request,
  });

export const setNativeCallEncryptionKey = (
  request: SetNativeCallEncryptionKeyRequest
): Promise<NativeCallSnapshot> =>
  invoke<NativeCallSnapshot>('plugin:livekit-mobile|set_native_call_encryption_key', {
    payload: request,
  });

export type NativeCallBackend = {
  id: string;
  url: string;
  token: string;
};

export type ReconcileNativeCallBackendsRequest = {
  callId: string;
  publisherId: string;
  backends: NativeCallBackend[];
};

/**
 * Sets the LiveKit servers of a multi-server call. The room connected by
 * `connectNativeCall` publishes on `publisherId`; every other backend is joined
 * subscribe-only and its participants are merged into the snapshot. A backend
 * that fails to connect or drops is left out of `subscriberBackends`; call this
 * again to retry it.
 */
export const reconcileNativeCallBackends = (
  request: ReconcileNativeCallBackendsRequest
): Promise<NativeCallSnapshot> =>
  invoke<NativeCallSnapshot>('plugin:livekit-mobile|reconcile_native_call_backends', {
    payload: request,
  });

export const setNativeCallRemoteVideoOverlay = (
  request: SetNativeCallRemoteVideoOverlayRequest
): Promise<NativeCallSnapshot> =>
  invoke<NativeCallSnapshot>('plugin:livekit-mobile|set_native_call_remote_video_overlay', {
    payload: request,
  });

export const clearNativeCallRemoteVideoOverlay = (
  request: ClearNativeCallRemoteVideoOverlayRequest
): Promise<NativeCallSnapshot> =>
  invoke<NativeCallSnapshot>('plugin:livekit-mobile|clear_native_call_remote_video_overlay', {
    payload: request,
  });

export const setNativeCallLocalVideoOverlay = (
  request: SetNativeCallLocalVideoOverlayRequest
): Promise<NativeCallSnapshot> =>
  invoke<NativeCallSnapshot>('plugin:livekit-mobile|set_native_call_local_video_overlay', {
    payload: request,
  });

export const clearNativeCallLocalVideoOverlay = (
  request: ClearNativeCallLocalVideoOverlayRequest
): Promise<NativeCallSnapshot> =>
  invoke<NativeCallSnapshot>('plugin:livekit-mobile|clear_native_call_local_video_overlay', {
    payload: request,
  });

export const getNativeCallState = (): Promise<NativeCallSnapshot> =>
  invoke<NativeCallSnapshot>('plugin:livekit-mobile|get_native_call_state');

export const listenNativeCallSnapshot = (
  handler: (snapshot: NativeCallSnapshot) => void
): Promise<UnlistenFn> =>
  listen<NativeCallSnapshot>(NATIVE_CALL_EVENT, ({ payload }) => handler(payload));

export const startSystemCall = (request: StartSystemCallRequest): Promise<void> =>
  invoke<void>('plugin:livekit-mobile|start_system_call', { payload: request });

export const reportIncomingCall = (request: ReportIncomingCallRequest): Promise<void> =>
  invoke<void>('plugin:livekit-mobile|report_incoming_call', { payload: request });

export const endSystemCall = (request: EndSystemCallRequest): Promise<void> =>
  invoke<void>('plugin:livekit-mobile|end_system_call', { payload: request });

export const setSystemCallMuted = (request: SetSystemCallMutedRequest): Promise<void> =>
  invoke<void>('plugin:livekit-mobile|set_system_call_muted', { payload: request });

export const drainPendingSystemCallActions = (): Promise<SystemCallAction[]> =>
  invoke<SystemCallAction[]>('plugin:livekit-mobile|drain_pending_system_call_actions');

export const getVoipToken = (): Promise<string | null> =>
  invoke<string | null>('plugin:livekit-mobile|get_voip_token');

export const onVoipTokenUpdated = (
  handler: (event: { token: string }) => void
): Promise<PluginListener> => addPluginListener('livekit-mobile', 'voipTokenUpdated', handler);

export const fulfillAnswerCall = (uuid: string): Promise<void> =>
  invoke<void>('plugin:livekit-mobile|fulfill_answer_call', { payload: { uuid } });

export const fulfillEndCall = (uuid: string): Promise<void> =>
  invoke<void>('plugin:livekit-mobile|fulfill_end_call', { payload: { uuid } });

export const reportSystemCallConnected = (uuid: string): Promise<void> =>
  invoke<void>('plugin:livekit-mobile|report_system_call_connected', { payload: { uuid } });

export const getAudioRoutes = (request: GetAudioRoutesRequest): Promise<GetAudioRoutesResponse> =>
  invoke<GetAudioRoutesResponse>('plugin:livekit-mobile|get_audio_routes', { payload: request });

export const setAudioRoute = (request: SetAudioRouteRequest): Promise<NativeCallSnapshot> =>
  invoke<NativeCallSnapshot>('plugin:livekit-mobile|set_audio_route', { payload: request });

export const setAudioInput = (request: SetAudioInputRequest): Promise<NativeCallSnapshot> =>
  invoke<NativeCallSnapshot>('plugin:livekit-mobile|set_audio_input', { payload: request });

export const updateCallDisplay = (request: UpdateCallDisplayRequest): Promise<NativeCallSnapshot> =>
  invoke<NativeCallSnapshot>('plugin:livekit-mobile|update_call_display', { payload: request });

export const onSystemCallAction = (
  handler: (action: SystemCallAction) => void
): Promise<PluginListener> => addPluginListener('livekit-mobile', 'callkit_event', handler);
