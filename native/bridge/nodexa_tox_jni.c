/* JNI bridge for Android exposing the flat nodexa_tox_bridge.c API. */
#include <jni.h>
#include <stdint.h>
#include <stdlib.h>
#include <string.h>

typedef struct NodexaTox NodexaTox;

typedef struct NodexaEvent {
    uint64_t u64;
    int32_t type;
    int32_t a;
    int32_t b;
    int32_t c;
    int32_t length;
    char hex[132];
    uint8_t *data;
} NodexaEvent;

extern NodexaTox *ntox_new(const char *data_dir, const uint8_t *savedata, size_t savedata_len,
                           int udp, int local_discovery, const char *proxy_host, int proxy_port, int proxy_type);
extern void ntox_kill(NodexaTox *inst);
extern void ntox_iterate(NodexaTox *inst);
extern uint32_t ntox_iteration_interval(NodexaTox *inst);
extern int ntox_poll_event(NodexaTox *inst, NodexaEvent *out);
extern void ntox_free_bytes(void *ptr);
extern size_t ntox_get_savedata(NodexaTox *inst, uint8_t *out, size_t capacity);
extern void ntox_self_address(NodexaTox *inst, char *out);
extern void ntox_self_set_nospam(NodexaTox *inst, uint32_t nospam);
extern int ntox_self_set_name(NodexaTox *inst, const char *name);
extern int ntox_self_set_status_message(NodexaTox *inst, const char *message);
extern int ntox_self_get_name(NodexaTox *inst, char *out, size_t cap);
extern int ntox_self_get_status_message(NodexaTox *inst, char *out, size_t cap);
extern int ntox_bootstrap(NodexaTox *inst, const char *host, int port, const char *key_hex);
extern int ntox_add_tcp_relay(NodexaTox *inst, const char *host, int port, const char *key_hex);
extern int ntox_add_friend(NodexaTox *inst, const char *address_hex, const char *message);
extern int ntox_add_friend_norequest(NodexaTox *inst, const char *pubkey_hex);
extern int ntox_friend_list(NodexaTox *inst, int *out, int cap);
extern int ntox_friend_public_key(NodexaTox *inst, int friend_number, char *out);
extern int ntox_friend_get_name(NodexaTox *inst, int friend_number, char *out, size_t cap);
extern int ntox_friend_get_status_message(NodexaTox *inst, int friend_number, char *out, size_t cap);
extern int ntox_friend_connection_status(NodexaTox *inst, int friend_number);
extern int ntox_friend_delete(NodexaTox *inst, int friend_number);
extern int ntox_friend_send_message(NodexaTox *inst, int friend_number, const char *text);
extern int ntox_file_send(NodexaTox *inst, int friend_number, int kind, uint64_t file_size, const char *name);
extern int ntox_file_send_data(NodexaTox *inst, int friend_number, int kind, const uint8_t *data, size_t length, const char *name);
extern int ntox_file_control(NodexaTox *inst, int friend_number, int file_number, int control);
extern int ntox_av_call(NodexaTox *inst, int friend_number, int audio_kbps, int video_kbps);
extern int ntox_av_answer(NodexaTox *inst, int friend_number, int audio_kbps, int video_kbps);
extern int ntox_av_call_control(NodexaTox *inst, int friend_number, int control);
extern int ntox_group_new(NodexaTox *inst, int privacy, const char *group_name, const char *my_name);
extern int ntox_group_join(NodexaTox *inst, const char *chat_id_hex, const char *my_name, const char *password);
extern int ntox_group_leave(NodexaTox *inst, int group_number);
extern int ntox_group_invite_friend(NodexaTox *inst, int group_number, int friend_number);
extern int ntox_group_invite_accept(NodexaTox *inst, int friend_number, const uint8_t *invite_data, size_t length, const char *my_name);
extern int ntox_group_send_message(NodexaTox *inst, int group_number, const char *text);
extern int ntox_group_get_chat_id(NodexaTox *inst, int group_number, char *out);
extern int ntox_group_get_name(NodexaTox *inst, int group_number, char *out, size_t cap);
extern int ntox_group_self_public_key(NodexaTox *inst, int group_number, char *out);
extern int ntox_group_self_peer_id(NodexaTox *inst, int group_number);
extern int ntox_group_get_peers(NodexaTox *inst, int group_number, int *out, int cap);
extern int ntox_group_peer_get_name(NodexaTox *inst, int group_number, int peer_id, char *out, size_t cap);
extern int ntox_group_peer_get_public_key(NodexaTox *inst, int group_number, int peer_id, char *out);
extern int ntox_group_peer_get_role(NodexaTox *inst, int group_number, int peer_id);
extern int ntox_group_peer_get_connection(NodexaTox *inst, int group_number, int peer_id);
extern int ntox_group_set_topic(NodexaTox *inst, int group_number, const char *topic);
extern int ntox_group_set_role(NodexaTox *inst, int group_number, int peer_id, int role);
extern int ntox_group_kick_peer(NodexaTox *inst, int group_number, int peer_id);
extern int ntox_av_audio_send_frame(NodexaTox *inst, int friend_number, const uint8_t *pcm_bytes, size_t byte_length, int sample_count, int channels, int sample_rate);
extern int ntox_av_video_send_frame(NodexaTox *inst, int friend_number, int width, int height, const uint8_t *y, const uint8_t *u, const uint8_t *v);
extern int ntox_group_send_custom_packet(NodexaTox *inst, int group_number, const uint8_t *data, size_t length);

static NodexaTox *h(jlong handle) {
    return (NodexaTox *) (intptr_t) handle;
}

static jlong to_handle(NodexaTox *inst) {
    return (jlong) (intptr_t) inst;
}

static void copy_jstr(JNIEnv *env, jstring value, char *out, size_t cap) {
    out[0] = '\0';
    if (!value) return;
    const char *chars = (*env)->GetStringUTFChars(env, value, NULL);
    if (!chars) return;
    strncpy(out, chars, cap - 1);
    out[cap - 1] = '\0';
    (*env)->ReleaseStringUTFChars(env, value, chars);
}

static jbyteArray bytes_out(JNIEnv *env, const uint8_t *data, jsize len) {
    if (!data || len <= 0) return NULL;
    jbyteArray arr = (*env)->NewByteArray(env, len);
    if (arr) (*env)->SetByteArrayRegion(env, arr, 0, len, (const jbyte *) data);
    return arr;
}

#define JNI_FN(name) Java_com_bvmdebu_nodexa_core_tox_JniToxBridge_##name

JNIEXPORT jlong JNICALL JNI_FN(nativeOpenRaw)(JNIEnv *env, jobject thiz, jstring data_dir, jbyteArray savedata,
                                           jint savedata_len, jint udp, jint local_discovery, jstring proxy_host,
                                           jint proxy_port, jint proxy_type) {
    (void) thiz;
    char dir[1024];
    char proxy[256];
    copy_jstr(env, data_dir, dir, sizeof(dir));
    copy_jstr(env, proxy_host, proxy, sizeof(proxy));
    uint8_t *saved = NULL;
    if (savedata && savedata_len > 0) {
        saved = (uint8_t *) malloc((size_t) savedata_len);
        if (!saved) return 0;
        (*env)->GetByteArrayRegion(env, savedata, 0, savedata_len, (jbyte *) saved);
    }
    NodexaTox *inst = ntox_new(dir[0] ? dir : NULL, saved, (size_t) savedata_len, udp, local_discovery,
                               proxy[0] ? proxy : NULL, proxy_port, proxy_type);
    free(saved);
    return to_handle(inst);
}

JNIEXPORT void JNICALL JNI_FN(nativeFreeRaw)(JNIEnv *env, jobject thiz, jlong handle) {
    (void) env; (void) thiz;
    ntox_kill(h(handle));
}

JNIEXPORT void JNICALL JNI_FN(nativeIterateRaw)(JNIEnv *env, jobject thiz, jlong handle) {
    (void) env; (void) thiz;
    ntox_iterate(h(handle));
}

JNIEXPORT jint JNICALL JNI_FN(nativeIntervalRaw)(JNIEnv *env, jobject thiz, jlong handle) {
    (void) env; (void) thiz;
    return (jint) ntox_iteration_interval(h(handle));
}

JNIEXPORT jbyteArray JNICALL JNI_FN(nativePollEventRaw)(JNIEnv *env, jobject thiz, jlong handle,
                                                     jlongArray out, jbyteArray hex_out) {
    (void) thiz;
    NodexaEvent ev;
    memset(&ev, 0, sizeof(ev));
    jlong values[6];
    if (!ntox_poll_event(h(handle), &ev)) {
        values[0] = -1; values[1] = 0; values[2] = 0; values[3] = 0; values[4] = 0; values[5] = 0;
        (*env)->SetLongArrayRegion(env, out, 0, 6, values);
        return NULL;
    }
    values[0] = ev.type;
    values[1] = ev.a;
    values[2] = ev.b;
    values[3] = ev.c;
    values[4] = ev.length;
    values[5] = (jlong) ev.u64;
    (*env)->SetLongArrayRegion(env, out, 0, 6, values);
    if (hex_out) {
        jsize hex_len = (jsize) strlen(ev.hex);
        if (hex_len > 131) hex_len = 131;
        (*env)->SetByteArrayRegion(env, hex_out, 0, hex_len, (const jbyte *) ev.hex);
        if (hex_len < 132) {
            jbyte zero = 0;
            (*env)->SetByteArrayRegion(env, hex_out, hex_len, 1, &zero);
        }
    }
    jbyteArray payload = bytes_out(env, ev.data, ev.length);
    if (ev.data) ntox_free_bytes(ev.data);
    return payload;
}

JNIEXPORT jbyteArray JNICALL JNI_FN(nativeSavedataRaw)(JNIEnv *env, jobject thiz, jlong handle) {
    (void) thiz;
    size_t size = ntox_get_savedata(h(handle), NULL, 0);
    if (size == 0) return NULL;
    uint8_t *buf = (uint8_t *) malloc(size);
    if (!buf) return NULL;
    size_t written = ntox_get_savedata(h(handle), buf, size);
    jbyteArray out = bytes_out(env, buf, (jsize) written);
    free(buf);
    return out;
}

JNIEXPORT jstring JNICALL JNI_FN(nativeSelfAddressRaw)(JNIEnv *env, jobject thiz, jlong handle) {
    (void) thiz;
    char addr[80];
    ntox_self_address(h(handle), addr);
    if (strlen(addr) != 76) return NULL;
    return (*env)->NewStringUTF(env, addr);
}

JNIEXPORT void JNICALL JNI_FN(nativeSetNospamRaw)(JNIEnv *env, jobject thiz, jlong handle, jint nospam) {
    (void) env; (void) thiz;
    ntox_self_set_nospam(h(handle), (uint32_t) nospam);
}

JNIEXPORT jboolean JNICALL JNI_FN(nativeSetSelfNameRaw)(JNIEnv *env, jobject thiz, jlong handle, jstring name) {
    (void) thiz;
    char buf[512];
    copy_jstr(env, name, buf, sizeof(buf));
    return ntox_self_set_name(h(handle), buf) == 0 ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jboolean JNICALL JNI_FN(nativeSetSelfStatusRaw)(JNIEnv *env, jobject thiz, jlong handle, jstring message) {
    (void) thiz;
    char buf[2048];
    copy_jstr(env, message, buf, sizeof(buf));
    return ntox_self_set_status_message(h(handle), buf) == 0 ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jstring JNICALL JNI_FN(nativeSelfNameRaw)(JNIEnv *env, jobject thiz, jlong handle) {
    (void) thiz;
    char buf[1024];
    ntox_self_get_name(h(handle), buf, sizeof(buf));
    return (*env)->NewStringUTF(env, buf);
}

JNIEXPORT jstring JNICALL JNI_FN(nativeSelfStatusRaw)(JNIEnv *env, jobject thiz, jlong handle) {
    (void) thiz;
    char buf[2048];
    ntox_self_get_status_message(h(handle), buf, sizeof(buf));
    return (*env)->NewStringUTF(env, buf);
}

JNIEXPORT jboolean JNICALL JNI_FN(nativeBootstrapRaw)(JNIEnv *env, jobject thiz, jlong handle, jstring host, jint port, jstring key) {
    (void) thiz;
    char hbuf[256], kbuf[128];
    copy_jstr(env, host, hbuf, sizeof(hbuf));
    copy_jstr(env, key, kbuf, sizeof(kbuf));
    return ntox_bootstrap(h(handle), hbuf, port, kbuf) == 0 ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jboolean JNICALL JNI_FN(nativeAddTcpRelayRaw)(JNIEnv *env, jobject thiz, jlong handle, jstring host, jint port, jstring key) {
    (void) thiz;
    char hbuf[256], kbuf[128];
    copy_jstr(env, host, hbuf, sizeof(hbuf));
    copy_jstr(env, key, kbuf, sizeof(kbuf));
    return ntox_add_tcp_relay(h(handle), hbuf, port, kbuf) == 0 ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jint JNICALL JNI_FN(nativeAddFriendRaw)(JNIEnv *env, jobject thiz, jlong handle, jstring address, jstring message) {
    (void) thiz;
    char addr[128], msg[2048];
    copy_jstr(env, address, addr, sizeof(addr));
    copy_jstr(env, message, msg, sizeof(msg));
    return ntox_add_friend(h(handle), addr, msg);
}

JNIEXPORT jint JNICALL JNI_FN(nativeAddFriendNoRequestRaw)(JNIEnv *env, jobject thiz, jlong handle, jstring pubkey) {
    (void) thiz;
    char key[128];
    copy_jstr(env, pubkey, key, sizeof(key));
    return ntox_add_friend_norequest(h(handle), key);
}

JNIEXPORT jintArray JNICALL JNI_FN(nativeFriendListRaw)(JNIEnv *env, jobject thiz, jlong handle) {
    (void) thiz;
    int list[512];
    int count = ntox_friend_list(h(handle), list, 512);
    if (count < 0) count = 0;
    jintArray out = (*env)->NewIntArray(env, count);
    if (out && count > 0) (*env)->SetIntArrayRegion(env, out, 0, count, (const jint *) list);
    return out;
}

JNIEXPORT jstring JNICALL JNI_FN(nativeFriendPublicKeyRaw)(JNIEnv *env, jobject thiz, jlong handle, jint friend_number) {
    (void) thiz;
    char key[80];
    if (ntox_friend_public_key(h(handle), friend_number, key) != 0 || strlen(key) != 64) return NULL;
    return (*env)->NewStringUTF(env, key);
}

JNIEXPORT jstring JNICALL JNI_FN(nativeFriendNameRaw)(JNIEnv *env, jobject thiz, jlong handle, jint friend_number) {
    (void) thiz;
    char buf[1024];
    ntox_friend_get_name(h(handle), friend_number, buf, sizeof(buf));
    return (*env)->NewStringUTF(env, buf);
}

JNIEXPORT jstring JNICALL JNI_FN(nativeFriendStatusRaw)(JNIEnv *env, jobject thiz, jlong handle, jint friend_number) {
    (void) thiz;
    char buf[2048];
    ntox_friend_get_status_message(h(handle), friend_number, buf, sizeof(buf));
    return (*env)->NewStringUTF(env, buf);
}

JNIEXPORT jint JNICALL JNI_FN(nativeFriendConnectionRaw)(JNIEnv *env, jobject thiz, jlong handle, jint friend_number) {
    (void) env; (void) thiz;
    return ntox_friend_connection_status(h(handle), friend_number);
}

JNIEXPORT jboolean JNICALL JNI_FN(nativeDeleteFriendRaw)(JNIEnv *env, jobject thiz, jlong handle, jint friend_number) {
    (void) env; (void) thiz;
    return ntox_friend_delete(h(handle), friend_number) == 0 ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jint JNICALL JNI_FN(nativeSendMessageRaw)(JNIEnv *env, jobject thiz, jlong handle, jint friend_number, jstring text) {
    (void) thiz;
    char buf[8192];
    copy_jstr(env, text, buf, sizeof(buf));
    return ntox_friend_send_message(h(handle), friend_number, buf);
}

JNIEXPORT jint JNICALL JNI_FN(nativeSendFileRaw)(JNIEnv *env, jobject thiz, jlong handle, jint friend_number, jint kind, jlong size, jstring name) {
    (void) thiz;
    char buf[512];
    copy_jstr(env, name, buf, sizeof(buf));
    return ntox_file_send(h(handle), friend_number, kind, (uint64_t) size, buf);
}

JNIEXPORT jint JNICALL JNI_FN(nativeSendFileDataRaw)(JNIEnv *env, jobject thiz, jlong handle, jint friend_number, jint kind, jbyteArray data, jint length, jstring name) {
    (void) thiz;
    char buf[512];
    copy_jstr(env, name, buf, sizeof(buf));
    uint8_t *bytes = NULL;
    if (data && length > 0) {
        bytes = (uint8_t *) malloc((size_t) length);
        if (!bytes) return -1;
        (*env)->GetByteArrayRegion(env, data, 0, length, (jbyte *) bytes);
    }
    int result = ntox_file_send_data(h(handle), friend_number, kind, bytes, (size_t) length, buf);
    free(bytes);
    return result;
}

JNIEXPORT jboolean JNICALL JNI_FN(nativeFileControlRaw)(JNIEnv *env, jobject thiz, jlong handle, jint friend_number, jint file_number, jint control) {
    (void) env; (void) thiz;
    return ntox_file_control(h(handle), friend_number, file_number, control) == 0 ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jint JNICALL JNI_FN(nativeAvCallRaw)(JNIEnv *env, jobject thiz, jlong handle, jint friend_number, jint audio_kbps, jint video_kbps) {
    (void) env; (void) thiz;
    return ntox_av_call(h(handle), friend_number, audio_kbps, video_kbps);
}

JNIEXPORT jint JNICALL JNI_FN(nativeAvAnswerRaw)(JNIEnv *env, jobject thiz, jlong handle, jint friend_number, jint audio_kbps, jint video_kbps) {
    (void) env; (void) thiz;
    return ntox_av_answer(h(handle), friend_number, audio_kbps, video_kbps);
}

JNIEXPORT jint JNICALL JNI_FN(nativeAvCallControlRaw)(JNIEnv *env, jobject thiz, jlong handle, jint friend_number, jint control) {
    (void) env; (void) thiz;
    return ntox_av_call_control(h(handle), friend_number, control);
}

JNIEXPORT jint JNICALL JNI_FN(nativeGroupNewRaw)(JNIEnv *env, jobject thiz, jlong handle, jint privacy, jstring group_name, jstring my_name) {
    (void) thiz; char g[512], m[256];
    copy_jstr(env, group_name, g, sizeof(g)); copy_jstr(env, my_name, m, sizeof(m));
    return ntox_group_new(h(handle), privacy, g, m);
}
JNIEXPORT jint JNICALL JNI_FN(nativeGroupJoinRaw)(JNIEnv *env, jobject thiz, jlong handle, jstring chat_id, jstring my_name, jstring password) {
    (void) thiz; char id[128], m[256], p[256];
    copy_jstr(env, chat_id, id, sizeof(id)); copy_jstr(env, my_name, m, sizeof(m)); copy_jstr(env, password, p, sizeof(p));
    return ntox_group_join(h(handle), id, m, p);
}
JNIEXPORT jboolean JNICALL JNI_FN(nativeGroupLeaveRaw)(JNIEnv *env, jobject thiz, jlong handle, jint group_number) {
    (void) env; (void) thiz; return ntox_group_leave(h(handle), group_number) == 0 ? JNI_TRUE : JNI_FALSE;
}
JNIEXPORT jboolean JNICALL JNI_FN(nativeGroupInviteFriendRaw)(JNIEnv *env, jobject thiz, jlong handle, jint group_number, jint friend_number) {
    (void) env; (void) thiz; return ntox_group_invite_friend(h(handle), group_number, friend_number) == 0 ? JNI_TRUE : JNI_FALSE;
}
JNIEXPORT jint JNICALL JNI_FN(nativeGroupInviteAcceptRaw)(JNIEnv *env, jobject thiz, jlong handle, jint friend_number, jbyteArray data, jint length, jstring my_name) {
    (void) thiz; char m[256]; copy_jstr(env, my_name, m, sizeof(m));
    uint8_t *bytes = NULL;
    if (data && length > 0) { bytes = (uint8_t *) malloc((size_t) length); if (!bytes) return -1; (*env)->GetByteArrayRegion(env, data, 0, length, (jbyte *) bytes); }
    int r = ntox_group_invite_accept(h(handle), friend_number, bytes, (size_t) length, m);
    free(bytes); return r;
}
JNIEXPORT jint JNICALL JNI_FN(nativeGroupSendMessageRaw)(JNIEnv *env, jobject thiz, jlong handle, jint group_number, jstring text) {
    (void) thiz; char buf[8192]; copy_jstr(env, text, buf, sizeof(buf));
    return ntox_group_send_message(h(handle), group_number, buf);
}
JNIEXPORT jstring JNICALL JNI_FN(nativeGroupChatIdRaw)(JNIEnv *env, jobject thiz, jlong handle, jint group_number) {
    (void) thiz; char out[80]; out[0] = 0;
    if (ntox_group_get_chat_id(h(handle), group_number, out) != 0) return NULL;
    return (*env)->NewStringUTF(env, out);
}
JNIEXPORT jstring JNICALL JNI_FN(nativeGroupNameRaw)(JNIEnv *env, jobject thiz, jlong handle, jint group_number) {
    (void) thiz; char out[1024]; out[0] = 0;
    ntox_group_get_name(h(handle), group_number, out, sizeof(out));
    return (*env)->NewStringUTF(env, out);
}
JNIEXPORT jstring JNICALL JNI_FN(nativeGroupSelfPublicKeyRaw)(JNIEnv *env, jobject thiz, jlong handle, jint group_number) {
    (void) thiz; char out[80]; out[0] = 0;
    if (ntox_group_self_public_key(h(handle), group_number, out) != 0) return NULL;
    return (*env)->NewStringUTF(env, out);
}
JNIEXPORT jint JNICALL JNI_FN(nativeGroupSelfPeerIdRaw)(JNIEnv *env, jobject thiz, jlong handle, jint group_number) {
    (void) env; (void) thiz; return ntox_group_self_peer_id(h(handle), group_number);
}
JNIEXPORT jintArray JNICALL JNI_FN(nativeGroupPeersRaw)(JNIEnv *env, jobject thiz, jlong handle, jint group_number) {
    (void) thiz; int list[1024];
    int count = ntox_group_get_peers(h(handle), group_number, list, 1024);
    if (count <= 0) return NULL;
    jintArray out = (*env)->NewIntArray(env, count);
    if (out) (*env)->SetIntArrayRegion(env, out, 0, count, (const jint *) list);
    return out;
}
JNIEXPORT jstring JNICALL JNI_FN(nativeGroupPeerNameRaw)(JNIEnv *env, jobject thiz, jlong handle, jint group_number, jint peer_id) {
    (void) thiz; char out[1024]; out[0] = 0;
    ntox_group_peer_get_name(h(handle), group_number, peer_id, out, sizeof(out));
    return (*env)->NewStringUTF(env, out);
}
JNIEXPORT jstring JNICALL JNI_FN(nativeGroupPeerPublicKeyRaw)(JNIEnv *env, jobject thiz, jlong handle, jint group_number, jint peer_id) {
    (void) thiz; char out[80]; out[0] = 0;
    if (ntox_group_peer_get_public_key(h(handle), group_number, peer_id, out) != 0) return NULL;
    return (*env)->NewStringUTF(env, out);
}
JNIEXPORT jint JNICALL JNI_FN(nativeGroupPeerRoleRaw)(JNIEnv *env, jobject thiz, jlong handle, jint group_number, jint peer_id) {
    (void) env; (void) thiz; return ntox_group_peer_get_role(h(handle), group_number, peer_id);
}
JNIEXPORT jint JNICALL JNI_FN(nativeGroupPeerConnectionRaw)(JNIEnv *env, jobject thiz, jlong handle, jint group_number, jint peer_id) {
    (void) env; (void) thiz; return ntox_group_peer_get_connection(h(handle), group_number, peer_id);
}
JNIEXPORT jboolean JNICALL JNI_FN(nativeGroupSetTopicRaw)(JNIEnv *env, jobject thiz, jlong handle, jint group_number, jstring topic) {
    (void) thiz; char buf[2048]; copy_jstr(env, topic, buf, sizeof(buf));
    return ntox_group_set_topic(h(handle), group_number, buf) == 0 ? JNI_TRUE : JNI_FALSE;
}
JNIEXPORT jboolean JNICALL JNI_FN(nativeGroupSetRoleRaw)(JNIEnv *env, jobject thiz, jlong handle, jint group_number, jint peer_id, jint role) {
    (void) env; (void) thiz; return ntox_group_set_role(h(handle), group_number, peer_id, role) == 0 ? JNI_TRUE : JNI_FALSE;
}
JNIEXPORT jboolean JNICALL JNI_FN(nativeGroupKickPeerRaw)(JNIEnv *env, jobject thiz, jlong handle, jint group_number, jint peer_id) {
    (void) env; (void) thiz; return ntox_group_kick_peer(h(handle), group_number, peer_id) == 0 ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jint JNICALL JNI_FN(nativeAvAudioSendFrameRaw)(JNIEnv *env, jobject thiz, jlong handle, jint friend_number, jbyteArray pcm, jint length, jint sample_count, jint channels, jint sample_rate) {
    (void) thiz;
    if (!pcm || length <= 0) return -1;
    uint8_t *bytes = (uint8_t *) malloc((size_t) length);
    if (!bytes) return -1;
    (*env)->GetByteArrayRegion(env, pcm, 0, length, (jbyte *) bytes);
    int r = ntox_av_audio_send_frame(h(handle), friend_number, bytes, (size_t) length, sample_count, channels, sample_rate);
    free(bytes);
    return r;
}

JNIEXPORT jint JNICALL JNI_FN(nativeAvVideoSendFrameRaw)(JNIEnv *env, jobject thiz, jlong handle, jint friend_number, jint width, jint height, jbyteArray y, jbyteArray u, jbyteArray v) {
    (void) thiz;
    if (!y || !u || !v || width <= 0 || height <= 0) return -1;
    jsize ylen = (*env)->GetArrayLength(env, y);
    jsize ulen = (*env)->GetArrayLength(env, u);
    jsize vlen = (*env)->GetArrayLength(env, v);
    uint8_t *yb = (uint8_t *) malloc((size_t) ylen), *ub = (uint8_t *) malloc((size_t) ulen), *vb = (uint8_t *) malloc((size_t) vlen);
    if (!yb || !ub || !vb) { free(yb); free(ub); free(vb); return -1; }
    (*env)->GetByteArrayRegion(env, y, 0, ylen, (jbyte *) yb);
    (*env)->GetByteArrayRegion(env, u, 0, ulen, (jbyte *) ub);
    (*env)->GetByteArrayRegion(env, v, 0, vlen, (jbyte *) vb);
    int r = ntox_av_video_send_frame(h(handle), friend_number, width, height, yb, ub, vb);
    free(yb); free(ub); free(vb);
    return r;
}

JNIEXPORT jint JNICALL JNI_FN(nativeGroupSendCustomPacketRaw)(JNIEnv *env, jobject thiz, jlong handle, jint group_number, jbyteArray data, jint length) {
    (void) thiz;
    if (!data || length <= 0) return -1;
    uint8_t *bytes = (uint8_t *) malloc((size_t) length);
    if (!bytes) return -1;
    (*env)->GetByteArrayRegion(env, data, 0, length, (jbyte *) bytes);
    int r = ntox_group_send_custom_packet(h(handle), group_number, bytes, (size_t) length);
    free(bytes);
    return r;
}
