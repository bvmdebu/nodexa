/*
 * Nodexa native bridge over c-toxcore (desktop JVM backend).
 *
 * Exposes a flat C API that Kotlin/JNA calls. Protocol logic (DHT, friends,
 * messages, files, ToxAV signalling) lives entirely in c-toxcore; this layer
 * only marshals buffers and queues callbacks for polling.
 */
#include <stdint.h>
#include <stdlib.h>
#include <string.h>
#include <pthread.h>
#include <stdio.h>

#include "tox.h"
#include "toxav.h"

#define NTOX_EVENT_CAP 256
#define NTOX_INSTANCE_CAP 16

enum NodexaEventType {
    NEV_FRIEND_REQUEST = 1,
    NEV_FRIEND_MESSAGE = 2,
    NEV_FRIEND_CONNECTION = 3,
    NEV_FRIEND_NAME = 4,
    NEV_FRIEND_STATUS = 5,
    NEV_SELF_CONNECTION = 6,
    NEV_READ_RECEIPT = 7,
    NEV_FILE_RECV = 8,
    NEV_FILE_RECV_CHUNK = 9,
    NEV_FILE_RECV_CONTROL = 10,
    NEV_CALL_INCOMING = 11,
    NEV_CALL_STATE = 12,
    NEV_FILE_SEND_PROGRESS = 13,
    NEV_GROUP_MESSAGE = 14,
    NEV_GROUP_INVITE = 15,
    NEV_GROUP_PEER_JOIN = 16,
    NEV_GROUP_PEER_EXIT = 17,
    NEV_GROUP_SELF_JOIN = 18,
    NEV_GROUP_PEER_NAME = 19,
    NEV_AUDIO_FRAME = 20,
    NEV_VIDEO_FRAME = 21,
    NEV_GROUP_CUSTOM_PACKET = 22,
};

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

#define NTOX_OUTGOING_FILE_CAP 64

typedef struct NodexaOutgoingFile {
    int friend_number;
    int file_number;
    uint8_t *data;
    uint64_t size;
    int used;
} NodexaOutgoingFile;

typedef struct NodexaTox {
    Tox *tox;
    ToxAV *av;
    NodexaEvent events[NTOX_EVENT_CAP];
    int head;
    int tail;
    int count;
    pthread_mutex_t lock;
    NodexaOutgoingFile outgoing[NTOX_OUTGOING_FILE_CAP];
} NodexaTox;

static NodexaTox *g_instances[NTOX_INSTANCE_CAP];
static pthread_mutex_t g_registry_lock = PTHREAD_MUTEX_INITIALIZER;

static void to_hex(const uint8_t *bytes, size_t len, char *out) {
    static const char digits[] = "0123456789ABCDEF";
    for (size_t i = 0; i < len; i++) {
        out[i * 2] = digits[bytes[i] >> 4];
        out[i * 2 + 1] = digits[bytes[i] & 0x0F];
    }
    out[len * 2] = '\0';
}

static int from_hex(const char *hex, uint8_t *out, size_t out_len) {
    size_t len = strlen(hex);
    if (len != out_len * 2) return -1;
    for (size_t i = 0; i < out_len; i++) {
        unsigned int v = 0;
        if (sscanf(hex + i * 2, "%2x", &v) != 1) return -1;
        out[i] = (uint8_t) v;
    }
    return 0;
}

static NodexaTox *find_by_tox(const Tox *tox) {
    NodexaTox *found = NULL;
    pthread_mutex_lock(&g_registry_lock);
    for (int i = 0; i < NTOX_INSTANCE_CAP; i++) {
        if (g_instances[i] && g_instances[i]->tox == tox) {
            found = g_instances[i];
            break;
        }
    }
    pthread_mutex_unlock(&g_registry_lock);
    return found;
}

static NodexaTox *find_by_av(const ToxAV *av) {
    NodexaTox *found = NULL;
    pthread_mutex_lock(&g_registry_lock);
    for (int i = 0; i < NTOX_INSTANCE_CAP; i++) {
        if (g_instances[i] && g_instances[i]->av == av) {
            found = g_instances[i];
            break;
        }
    }
    pthread_mutex_unlock(&g_registry_lock);
    return found;
}

static void enqueue(NodexaTox *inst, int32_t type, int32_t a, int32_t b, int32_t c, uint64_t u64,
                    const char *hex, const uint8_t *data, size_t length) {
    if (!inst) return;
    NodexaEvent ev;
    memset(&ev, 0, sizeof(ev));
    ev.type = type;
    ev.a = a;
    ev.b = b;
    ev.c = c;
    ev.u64 = u64;
    ev.length = (int32_t) length;
    if (hex) {
        strncpy(ev.hex, hex, sizeof(ev.hex) - 1);
    }
    if (data && length > 0) {
        ev.data = (uint8_t *) malloc(length);
        if (!ev.data) return;
        memcpy(ev.data, data, length);
    }
    pthread_mutex_lock(&inst->lock);
    if (inst->count < NTOX_EVENT_CAP) {
        inst->events[inst->tail] = ev;
        inst->tail = (inst->tail + 1) % NTOX_EVENT_CAP;
        inst->count++;
    } else if (ev.data) {
        free(ev.data);
    }
    pthread_mutex_unlock(&inst->lock);
}

/* ---- toxcore callbacks ---- */

static void cb_friend_request(Tox *tox, const uint8_t public_key[TOX_PUBLIC_KEY_SIZE],
                              const uint8_t message[], size_t length, void *user_data) {
    (void) user_data;
    char hex[TOX_PUBLIC_KEY_SIZE * 2 + 1];
    to_hex(public_key, TOX_PUBLIC_KEY_SIZE, hex);
    enqueue(find_by_tox(tox), NEV_FRIEND_REQUEST, 0, 0, 0, 0, hex, message, length);
}

static void cb_friend_message(Tox *tox, Tox_Friend_Number friend_number, Tox_Message_Type type,
                              const uint8_t message[], size_t length, void *user_data) {
    (void) user_data;
    enqueue(find_by_tox(tox), NEV_FRIEND_MESSAGE, (int32_t) friend_number, 0, (int32_t) type, 0, NULL, message, length);
}

static void cb_friend_connection(Tox *tox, Tox_Friend_Number friend_number, Tox_Connection status, void *user_data) {
    (void) user_data;
    enqueue(find_by_tox(tox), NEV_FRIEND_CONNECTION, (int32_t) friend_number, (int32_t) status, 0, 0, NULL, NULL, 0);
}

static void cb_friend_name(Tox *tox, Tox_Friend_Number friend_number, const uint8_t name[], size_t length, void *user_data) {
    (void) user_data;
    enqueue(find_by_tox(tox), NEV_FRIEND_NAME, (int32_t) friend_number, 0, 0, 0, NULL, name, length);
}

static void cb_friend_status(Tox *tox, Tox_Friend_Number friend_number, const uint8_t message[], size_t length, void *user_data) {
    (void) user_data;
    enqueue(find_by_tox(tox), NEV_FRIEND_STATUS, (int32_t) friend_number, 0, 0, 0, NULL, message, length);
}

static void cb_self_connection(Tox *tox, Tox_Connection status, void *user_data) {
    (void) user_data;
    enqueue(find_by_tox(tox), NEV_SELF_CONNECTION, (int32_t) status, 0, 0, 0, NULL, NULL, 0);
}

static void cb_read_receipt(Tox *tox, Tox_Friend_Number friend_number, Tox_Friend_Message_Id message_id, void *user_data) {
    (void) user_data;
    enqueue(find_by_tox(tox), NEV_READ_RECEIPT, (int32_t) friend_number, (int32_t) message_id, 0, 0, NULL, NULL, 0);
}

static void cb_file_recv(Tox *tox, Tox_Friend_Number friend_number, Tox_File_Number file_number, uint32_t kind,
                         uint64_t file_size, const uint8_t filename[], size_t filename_length, void *user_data) {
    (void) user_data;
    enqueue(find_by_tox(tox), NEV_FILE_RECV, (int32_t) friend_number, (int32_t) file_number, (int32_t) kind,
            file_size, NULL, filename, filename_length);
}

static void cb_file_recv_chunk(Tox *tox, Tox_Friend_Number friend_number, Tox_File_Number file_number,
                               uint64_t position, const uint8_t data[], size_t length, void *user_data) {
    (void) user_data;
    enqueue(find_by_tox(tox), NEV_FILE_RECV_CHUNK, (int32_t) friend_number, (int32_t) file_number, 0, position, NULL, data, length);
}

static void clear_outgoing_file(NodexaTox *inst, int friend_number, int file_number) {
    if (!inst) return;
    pthread_mutex_lock(&inst->lock);
    for (int i = 0; i < NTOX_OUTGOING_FILE_CAP; i++) {
        if (inst->outgoing[i].used && inst->outgoing[i].friend_number == friend_number &&
            inst->outgoing[i].file_number == file_number) {
            free(inst->outgoing[i].data);
            memset(&inst->outgoing[i], 0, sizeof(NodexaOutgoingFile));
        }
    }
    pthread_mutex_unlock(&inst->lock);
}

static NodexaOutgoingFile *find_outgoing_file(NodexaTox *inst, int friend_number, int file_number) {
    NodexaOutgoingFile *found = NULL;
    if (!inst) return NULL;
    pthread_mutex_lock(&inst->lock);
    for (int i = 0; i < NTOX_OUTGOING_FILE_CAP; i++) {
        if (inst->outgoing[i].used && inst->outgoing[i].friend_number == friend_number &&
            inst->outgoing[i].file_number == file_number) {
            found = &inst->outgoing[i];
            break;
        }
    }
    pthread_mutex_unlock(&inst->lock);
    return found;
}

static void cb_file_recv_control(Tox *tox, Tox_Friend_Number friend_number, Tox_File_Number file_number,
                                 Tox_File_Control control, void *user_data) {
    (void) user_data;
    NodexaTox *inst = find_by_tox(tox);
    if (control == TOX_FILE_CONTROL_CANCEL) {
        clear_outgoing_file(inst, (int) friend_number, (int) file_number);
    }
    enqueue(inst, NEV_FILE_RECV_CONTROL, (int32_t) friend_number, (int32_t) file_number,
            (int32_t) control, 0, NULL, NULL, 0);
}

static void cb_file_chunk_request(Tox *tox, Tox_Friend_Number friend_number, Tox_File_Number file_number,
                                  uint64_t position, size_t length, void *user_data) {
    (void) user_data;
    NodexaTox *inst = find_by_tox(tox);
    enqueue(inst, 13, (int32_t) friend_number, (int32_t) file_number, length == 0 ? 1 : 0,
            position + length, NULL, NULL, 0);
    if (length == 0) {
        tox_file_send_chunk(tox, friend_number, file_number, position, NULL, 0, NULL);
        clear_outgoing_file(inst, (int) friend_number, (int) file_number);
        return;
    }
    uint8_t *buf = (uint8_t *) malloc(length);
    if (!buf) return;
    NodexaOutgoingFile *of = find_outgoing_file(inst, (int) friend_number, (int) file_number);
    if (of && of->data) {
        for (size_t i = 0; i < length; i++) {
            uint64_t pos = position + i;
            buf[i] = pos < of->size ? of->data[pos] : 0;
        }
    } else {
        for (size_t i = 0; i < length; i++) {
            buf[i] = (uint8_t) ((position + i) % 251);
        }
    }
    tox_file_send_chunk(tox, friend_number, file_number, position, buf, length, NULL);
    free(buf);
}

static void cb_call(ToxAV *av, uint32_t friend_number, bool audio_enabled, bool video_enabled, void *user_data) {
    (void) user_data;
    enqueue(find_by_av(av), NEV_CALL_INCOMING, (int32_t) friend_number, video_enabled ? 1 : 0,
            audio_enabled ? 1 : 0, 0, NULL, NULL, 0);
}

static void cb_call_state(ToxAV *av, uint32_t friend_number, uint32_t state, void *user_data) {
    (void) user_data;
    enqueue(find_by_av(av), NEV_CALL_STATE, (int32_t) friend_number, 0, (int32_t) state, 0, NULL, NULL, 0);
}

/* ---- NGC group callbacks ---- */

static void cb_group_message(Tox *tox, Tox_Group_Number group_number, Tox_Group_Peer_Number peer_id,
                             Tox_Message_Type message_type, const uint8_t message[], size_t length,
                             Tox_Group_Message_Id message_id, void *user_data) {
    (void) user_data;
    NodexaTox *inst = find_by_tox(tox);
    char hex[TOX_GROUP_PEER_PUBLIC_KEY_SIZE * 2 + 1];
    hex[0] = '\0';
    uint8_t key[TOX_GROUP_PEER_PUBLIC_KEY_SIZE];
    Tox_Err_Group_Peer_Query qerr;
    if (tox_group_peer_get_public_key(tox, group_number, peer_id, key, &qerr)) {
        to_hex(key, sizeof(key), hex);
    }
    enqueue(inst, NEV_GROUP_MESSAGE, (int32_t) group_number, (int32_t) message_type, (int32_t) peer_id,
            (uint64_t) message_id, hex, message, length);
}

static void cb_group_invite(Tox *tox, Tox_Friend_Number friend_number, const uint8_t invite_data[],
                            size_t invite_data_length, const uint8_t group_name[], size_t group_name_length,
                            void *user_data) {
    (void) user_data;
    char name_hex[260];
    size_t n = group_name_length * 2;
    if (n > sizeof(name_hex) - 1) n = sizeof(name_hex) - 1;
    static const char digits[] = "0123456789ABCDEF";
    for (size_t i = 0; i < n / 2; i++) {
        name_hex[i * 2] = digits[group_name[i] >> 4];
        name_hex[i * 2 + 1] = digits[group_name[i] & 0x0F];
    }
    name_hex[n] = '\0';
    enqueue(find_by_tox(tox), NEV_GROUP_INVITE, (int32_t) friend_number, 0, 0, 0, name_hex,
            invite_data, invite_data_length);
}

static void cb_group_peer_join(Tox *tox, Tox_Group_Number group_number, Tox_Group_Peer_Number peer_id,
                               void *user_data) {
    (void) user_data;
    NodexaTox *inst = find_by_tox(tox);
    char hex[TOX_GROUP_PEER_PUBLIC_KEY_SIZE * 2 + 1];
    hex[0] = '\0';
    uint8_t key[TOX_GROUP_PEER_PUBLIC_KEY_SIZE];
    Tox_Err_Group_Peer_Query qerr;
    if (tox_group_peer_get_public_key(tox, group_number, peer_id, key, &qerr)) {
        to_hex(key, sizeof(key), hex);
    }
    enqueue(inst, NEV_GROUP_PEER_JOIN, (int32_t) group_number, (int32_t) peer_id, 0, 0, hex, NULL, 0);
}

static void cb_group_peer_exit(Tox *tox, Tox_Group_Number group_number, Tox_Group_Peer_Number peer_id,
                               Tox_Group_Exit_Type exit_type, const uint8_t name[], size_t name_length,
                               const uint8_t part_message[], size_t part_message_length, void *user_data) {
    (void) user_data;
    NodexaTox *inst = find_by_tox(tox);
    char hex[TOX_GROUP_PEER_PUBLIC_KEY_SIZE * 2 + 1];
    hex[0] = '\0';
    uint8_t key[TOX_GROUP_PEER_PUBLIC_KEY_SIZE];
    Tox_Err_Group_Peer_Query qerr;
    if (tox_group_peer_get_public_key(tox, group_number, peer_id, key, &qerr)) {
        to_hex(key, sizeof(key), hex);
    }
    enqueue(inst, NEV_GROUP_PEER_EXIT, (int32_t) group_number, (int32_t) peer_id, (int32_t) exit_type, 0, hex,
            name, name_length);
}

static void cb_group_self_join(Tox *tox, Tox_Group_Number group_number, void *user_data) {
    (void) user_data;
    char hex[TOX_GROUP_CHAT_ID_SIZE * 2 + 1];
    hex[0] = '\0';
    uint8_t chat_id[TOX_GROUP_CHAT_ID_SIZE];
    Tox_Err_Group_State_Query qerr;
    if (tox_group_get_chat_id(tox, group_number, chat_id, &qerr)) {
        to_hex(chat_id, sizeof(chat_id), hex);
    }
    enqueue(find_by_tox(tox), NEV_GROUP_SELF_JOIN, (int32_t) group_number, 0, 0, 0, hex, NULL, 0);
}

static void cb_group_peer_name(Tox *tox, Tox_Group_Number group_number, Tox_Group_Peer_Number peer_id,
                               const uint8_t name[], size_t name_length, void *user_data) {
    (void) user_data;
    NodexaTox *inst = find_by_tox(tox);
    char hex[TOX_GROUP_PEER_PUBLIC_KEY_SIZE * 2 + 1];
    hex[0] = '\0';
    uint8_t key[TOX_GROUP_PEER_PUBLIC_KEY_SIZE];
    Tox_Err_Group_Peer_Query qerr;
    if (tox_group_peer_get_public_key(tox, group_number, peer_id, key, &qerr)) {
        to_hex(key, sizeof(key), hex);
    }
    enqueue(inst, NEV_GROUP_PEER_NAME, (int32_t) group_number, (int32_t) peer_id, 0, 0, hex, name, name_length);
}

/* ---- ToxAV media frame callbacks ---- */

static void cb_audio_receive_frame(ToxAV *av, uint32_t friend_number, const int16_t pcm[],
                                   size_t sample_count, uint8_t channels, uint32_t sampling_rate,
                                   void *user_data) {
    (void) user_data;
    NodexaTox *inst = find_by_av(av);
    enqueue(inst, NEV_AUDIO_FRAME, (int32_t) friend_number, (int32_t) sample_count,
            (int32_t) channels, (uint64_t) sampling_rate, NULL,
            (const uint8_t *) pcm, sample_count * channels * sizeof(int16_t));
}

static void cb_video_receive_frame(ToxAV *av, uint32_t friend_number, uint16_t width, uint16_t height,
                                   const uint8_t y[], const uint8_t u[], const uint8_t v[],
                                   int32_t ystride, int32_t ustride, int32_t vstride, void *user_data) {
    (void) user_data;
    NodexaTox *inst = find_by_av(av);
    size_t ysize = (size_t) width * height;
    size_t uvsize = (size_t) (width / 2) * (height / 2);
    uint8_t *packed = (uint8_t *) malloc(ysize + uvsize * 2);
    if (!packed) return;
    int32_t ys = ystride >= 0 ? ystride : -ystride;
    int32_t us = ustride >= 0 ? ustride : -ustride;
    int32_t vs = vstride >= 0 ? vstride : -vstride;
    for (uint16_t row = 0; row < height; row++) {
        const uint8_t *src = y + (ystride >= 0 ? (size_t) row * ys : (size_t) (height - 1 - row) * ys);
        memcpy(packed + (size_t) row * width, src, width);
    }
    uint8_t *dstU = packed + ysize;
    uint8_t *dstV = dstU + uvsize;
    for (uint16_t row = 0; row < height / 2; row++) {
        const uint8_t *su = u + (ustride >= 0 ? (size_t) row * us : (size_t) (height / 2 - 1 - row) * us);
        const uint8_t *sv = v + (vstride >= 0 ? (size_t) row * vs : (size_t) (height / 2 - 1 - row) * vs);
        memcpy(dstU + (size_t) row * (width / 2), su, width / 2);
        memcpy(dstV + (size_t) row * (width / 2), sv, width / 2);
    }
    char meta[64];
    snprintf(meta, sizeof(meta), "%d,%d,%d", (int) ystride, (int) ustride, (int) vstride);
    enqueue(inst, NEV_VIDEO_FRAME, (int32_t) friend_number, (int32_t) height, (int32_t) width,
            ((uint64_t) width << 16) | (uint64_t) height, meta, packed, ysize + uvsize * 2);
    free(packed);
}

static void cb_group_custom_packet(Tox *tox, Tox_Group_Number group_number, Tox_Group_Peer_Number peer_id,
                                   const uint8_t data[], size_t data_length, void *user_data) {
    (void) user_data;
    NodexaTox *inst = find_by_tox(tox);
    char hex[TOX_GROUP_PEER_PUBLIC_KEY_SIZE * 2 + 1];
    hex[0] = '\0';
    uint8_t key[TOX_GROUP_PEER_PUBLIC_KEY_SIZE];
    Tox_Err_Group_Peer_Query qerr;
    if (tox_group_peer_get_public_key(tox, group_number, peer_id, key, &qerr)) {
        to_hex(key, sizeof(key), hex);
    }
    enqueue(inst, NEV_GROUP_CUSTOM_PACKET, (int32_t) group_number, 0, (int32_t) peer_id, 0, hex, data, data_length);
}

/* ---- lifecycle ---- */

NodexaTox *ntox_new(const char *data_dir, const uint8_t *savedata, size_t savedata_len,
                    int udp, int local_discovery, const char *proxy_host, int proxy_port, int proxy_type) {
    (void) data_dir;
    Tox_Err_Options_New oerr = TOX_ERR_OPTIONS_NEW_OK;
    Tox_Options *opts = tox_options_new(&oerr);
    if (!opts) return NULL;
    tox_options_default(opts);
    tox_options_set_udp_enabled(opts, udp != 0);
    tox_options_set_local_discovery_enabled(opts, local_discovery != 0);
    if (proxy_host && proxy_host[0] && proxy_type > 0 && proxy_port > 0) {
        tox_options_set_proxy_type(opts, proxy_type == 1 ? TOX_PROXY_TYPE_SOCKS5 : TOX_PROXY_TYPE_HTTP);
        tox_options_set_proxy_host(opts, proxy_host);
        tox_options_set_proxy_port(opts, (uint16_t) proxy_port);
    }
    if (savedata && savedata_len > 0) {
        tox_options_set_savedata_type(opts, TOX_SAVEDATA_TYPE_TOX_SAVE);
        tox_options_set_savedata_data(opts, savedata, savedata_len);
    }
    Tox_Err_New err = TOX_ERR_NEW_OK;
    Tox *tox = tox_new(opts, &err);
    tox_options_free(opts);
    if (!tox) return NULL;

    NodexaTox *inst = (NodexaTox *) calloc(1, sizeof(NodexaTox));
    if (!inst) {
        tox_kill(tox);
        return NULL;
    }
    inst->tox = tox;
    pthread_mutex_init(&inst->lock, NULL);
    pthread_mutex_lock(&g_registry_lock);
    int slot = -1;
    for (int i = 0; i < NTOX_INSTANCE_CAP; i++) {
        if (!g_instances[i]) {
            g_instances[i] = inst;
            slot = i;
            break;
        }
    }
    pthread_mutex_unlock(&g_registry_lock);
    if (slot < 0) {
        tox_kill(tox);
        free(inst);
        return NULL;
    }

    tox_callback_friend_request(tox, cb_friend_request);
    tox_callback_friend_message(tox, cb_friend_message);
    tox_callback_friend_connection_status(tox, cb_friend_connection);
    tox_callback_friend_name(tox, cb_friend_name);
    tox_callback_friend_status_message(tox, cb_friend_status);
    tox_callback_self_connection_status(tox, cb_self_connection);
    tox_callback_friend_read_receipt(tox, cb_read_receipt);
    tox_callback_file_recv(tox, cb_file_recv);
    tox_callback_file_recv_chunk(tox, cb_file_recv_chunk);
    tox_callback_file_recv_control(tox, cb_file_recv_control);
    tox_callback_file_chunk_request(tox, cb_file_chunk_request);
    tox_callback_group_message(tox, cb_group_message);
    tox_callback_group_invite(tox, cb_group_invite);
    tox_callback_group_peer_join(tox, cb_group_peer_join);
    tox_callback_group_peer_exit(tox, cb_group_peer_exit);
    tox_callback_group_self_join(tox, cb_group_self_join);
    tox_callback_group_peer_name(tox, cb_group_peer_name);
    tox_callback_group_custom_packet(tox, cb_group_custom_packet);

    Toxav_Err_New av_err = TOXAV_ERR_NEW_OK;
    ToxAV *av = toxav_new(tox, &av_err);
    if (av) {
        inst->av = av;
        toxav_callback_call(av, cb_call, NULL);
        toxav_callback_call_state(av, cb_call_state, NULL);
        toxav_callback_audio_receive_frame(av, cb_audio_receive_frame, NULL);
        toxav_callback_video_receive_frame(av, cb_video_receive_frame, NULL);
    }
    return inst;
}

void ntox_kill(NodexaTox *inst) {
    if (!inst) return;
    pthread_mutex_lock(&g_registry_lock);
    for (int i = 0; i < NTOX_INSTANCE_CAP; i++) {
        if (g_instances[i] == inst) g_instances[i] = NULL;
    }
    pthread_mutex_unlock(&g_registry_lock);
    if (inst->av) toxav_kill(inst->av);
    if (inst->tox) tox_kill(inst->tox);
    pthread_mutex_lock(&inst->lock);
    for (int i = 0; i < inst->count; i++) {
        NodexaEvent *ev = &inst->events[(inst->head + i) % NTOX_EVENT_CAP];
        free(ev->data);
        ev->data = NULL;
    }
    pthread_mutex_unlock(&inst->lock);
    for (int i = 0; i < NTOX_OUTGOING_FILE_CAP; i++) {
        if (inst->outgoing[i].data) free(inst->outgoing[i].data);
    }
    pthread_mutex_destroy(&inst->lock);
    free(inst);
}

void ntox_iterate(NodexaTox *inst) {
    if (!inst || !inst->tox) return;
    tox_iterate(inst->tox, NULL);
    if (inst->av) toxav_iterate(inst->av);
}

uint32_t ntox_iteration_interval(NodexaTox *inst) {
    if (!inst || !inst->tox) return 50;
    uint32_t a = tox_iteration_interval(inst->tox);
    uint32_t b = inst->av ? toxav_iteration_interval(inst->av) : a;
    return a < b ? a : b;
}

int ntox_poll_event(NodexaTox *inst, NodexaEvent *out) {
    if (!inst || !out) return 0;
    pthread_mutex_lock(&inst->lock);
    int found = 0;
    if (inst->count > 0) {
        *out = inst->events[inst->head];
        inst->events[inst->head].data = NULL;
        inst->head = (inst->head + 1) % NTOX_EVENT_CAP;
        inst->count--;
        found = 1;
    }
    pthread_mutex_unlock(&inst->lock);
    return found;
}

void ntox_free_bytes(void *ptr) {
    free(ptr);
}

/* ---- identity & profile ---- */

size_t ntox_get_savedata(NodexaTox *inst, uint8_t *out, size_t capacity) {
    if (!inst || !inst->tox) return 0;
    size_t size = tox_get_savedata_size(inst->tox);
    if (out && capacity >= size) tox_get_savedata(inst->tox, out);
    return size;
}

void ntox_self_address(NodexaTox *inst, char *out) {
    if (!inst || !inst->tox) { out[0] = '\0'; return; }
    uint8_t addr[TOX_ADDRESS_SIZE];
    tox_self_get_address(inst->tox, addr);
    to_hex(addr, TOX_ADDRESS_SIZE, out);
}

void ntox_self_set_nospam(NodexaTox *inst, uint32_t nospam) {
    if (inst && inst->tox) tox_self_set_nospam(inst->tox, nospam);
}

uint32_t ntox_self_get_nospam(NodexaTox *inst) {
    return (inst && inst->tox) ? tox_self_get_nospam(inst->tox) : 0;
}

int ntox_self_set_name(NodexaTox *inst, const char *name) {
    if (!inst || !inst->tox) return -1;
    Tox_Err_Set_Info err;
    return tox_self_set_name(inst->tox, (const uint8_t *) name, strlen(name), &err) ? 0 : -1;
}

int ntox_self_set_status_message(NodexaTox *inst, const char *message) {
    if (!inst || !inst->tox) return -1;
    Tox_Err_Set_Info err;
    return tox_self_set_status_message(inst->tox, (const uint8_t *) message, strlen(message), &err) ? 0 : -1;
}

int ntox_self_get_name(NodexaTox *inst, char *out, size_t cap) {
    if (!inst || !inst->tox) { out[0] = '\0'; return 0; }
    size_t size = tox_self_get_name_size(inst->tox);
    if (size >= cap) size = cap - 1;
    tox_self_get_name(inst->tox, (uint8_t *) out);
    out[size] = '\0';
    return (int) size;
}

int ntox_self_get_status_message(NodexaTox *inst, char *out, size_t cap) {
    if (!inst || !inst->tox) { out[0] = '\0'; return 0; }
    size_t size = tox_self_get_status_message_size(inst->tox);
    if (size >= cap) size = cap - 1;
    tox_self_get_status_message(inst->tox, (uint8_t *) out);
    out[size] = '\0';
    return (int) size;
}

int ntox_self_connection_status(NodexaTox *inst) {
    return (inst && inst->tox) ? (int) tox_self_get_connection_status(inst->tox) : 0;
}

/* ---- DHT bootstrap ---- */

int ntox_bootstrap(NodexaTox *inst, const char *host, int port, const char *key_hex) {
    if (!inst || !inst->tox) return -1;
    uint8_t key[TOX_PUBLIC_KEY_SIZE];
    if (from_hex(key_hex, key, TOX_PUBLIC_KEY_SIZE) != 0) return -1;
    Tox_Err_Bootstrap err;
    return tox_bootstrap(inst->tox, host, (uint16_t) port, key, &err) ? 0 : -1;
}

int ntox_add_tcp_relay(NodexaTox *inst, const char *host, int port, const char *key_hex) {
    if (!inst || !inst->tox) return -1;
    uint8_t key[TOX_PUBLIC_KEY_SIZE];
    if (from_hex(key_hex, key, TOX_PUBLIC_KEY_SIZE) != 0) return -1;
    Tox_Err_Bootstrap err;
    return tox_add_tcp_relay(inst->tox, host, (uint16_t) port, key, &err) ? 0 : -1;
}

/* ---- friends ---- */

int ntox_add_friend(NodexaTox *inst, const char *address_hex, const char *message) {
    if (!inst || !inst->tox) return -1000;
    uint8_t addr[TOX_ADDRESS_SIZE];
    if (from_hex(address_hex, addr, TOX_ADDRESS_SIZE) != 0) return -1001;
    Tox_Err_Friend_Add err;
    Tox_Friend_Number n = tox_friend_add(inst->tox, addr, (const uint8_t *) message,
                                         strlen(message), &err);
    int32_t result = (int32_t) n;
    return (err == TOX_ERR_FRIEND_ADD_OK) ? result : -(1000 + (int32_t) err);
}

int ntox_add_friend_norequest(NodexaTox *inst, const char *pubkey_hex) {
    if (!inst || !inst->tox) return -1000;
    uint8_t key[TOX_PUBLIC_KEY_SIZE];
    if (from_hex(pubkey_hex, key, TOX_PUBLIC_KEY_SIZE) != 0) return -1001;
    Tox_Err_Friend_Add err;
    Tox_Friend_Number n = tox_friend_add_norequest(inst->tox, key, &err);
    return (err == TOX_ERR_FRIEND_ADD_OK) ? (int) n : -(1000 + (int) err);
}

int ntox_friend_list(NodexaTox *inst, int *out, int cap) {
    if (!inst || !inst->tox) return 0;
    size_t size = tox_self_get_friend_list_size(inst->tox);
    if (size > (size_t) cap) size = (size_t) cap;
    tox_self_get_friend_list(inst->tox, (Tox_Friend_Number *) out);
    return (int) size;
}

int ntox_friend_public_key(NodexaTox *inst, int friend_number, char *out) {
    if (!inst || !inst->tox) return -1;
    uint8_t key[TOX_PUBLIC_KEY_SIZE];
    Tox_Err_Friend_Get_Public_Key err;
    if (!tox_friend_get_public_key(inst->tox, (Tox_Friend_Number) friend_number, key, &err)) return -1;
    to_hex(key, TOX_PUBLIC_KEY_SIZE, out);
    return 0;
}

int ntox_friend_get_name(NodexaTox *inst, int friend_number, char *out, size_t cap) {
    if (!inst || !inst->tox) { out[0] = '\0'; return 0; }
    Tox_Err_Friend_Query err;
    size_t size = tox_friend_get_name_size(inst->tox, (Tox_Friend_Number) friend_number, &err);
    if (err != TOX_ERR_FRIEND_QUERY_OK || size >= cap) size = size >= cap ? cap - 1 : 0;
    if (size > 0) {
        tox_friend_get_name(inst->tox, (Tox_Friend_Number) friend_number, (uint8_t *) out, &err);
    }
    out[size] = '\0';
    return (int) size;
}

int ntox_friend_get_status_message(NodexaTox *inst, int friend_number, char *out, size_t cap) {
    if (!inst || !inst->tox) { out[0] = '\0'; return 0; }
    Tox_Err_Friend_Query err;
    size_t size = tox_friend_get_status_message_size(inst->tox, (Tox_Friend_Number) friend_number, &err);
    if (err != TOX_ERR_FRIEND_QUERY_OK || size >= cap) size = size >= cap ? cap - 1 : 0;
    if (size > 0) {
        tox_friend_get_status_message(inst->tox, (Tox_Friend_Number) friend_number, (uint8_t *) out, &err);
    }
    out[size] = '\0';
    return (int) size;
}

int ntox_friend_connection_status(NodexaTox *inst, int friend_number) {
    if (!inst || !inst->tox) return 0;
    return (int) tox_friend_get_connection_status(inst->tox, (Tox_Friend_Number) friend_number, NULL);
}

int ntox_friend_delete(NodexaTox *inst, int friend_number) {
    if (!inst || !inst->tox) return -1;
    Tox_Err_Friend_Delete err;
    return tox_friend_delete(inst->tox, (Tox_Friend_Number) friend_number, &err) ? 0 : -1;
}

/* ---- messages ---- */

int ntox_friend_send_message(NodexaTox *inst, int friend_number, const char *text) {
    if (!inst || !inst->tox) return -1;
    Tox_Err_Friend_Send_Message err;
    uint32_t id = tox_friend_send_message(inst->tox, (Tox_Friend_Number) friend_number,
                                          TOX_MESSAGE_TYPE_NORMAL, (const uint8_t *) text,
                                          strlen(text), &err);
    return (err == TOX_ERR_FRIEND_SEND_MESSAGE_OK) ? (int) id : -(int) err - 1;
}

/* ---- files ---- */

int ntox_file_send(NodexaTox *inst, int friend_number, int kind, uint64_t file_size, const char *name) {
    if (!inst || !inst->tox) return -1;
    uint8_t file_id[TOX_FILE_ID_LENGTH];
    memset(file_id, 0, sizeof(file_id));
    size_t n = strlen(name);
    if (n > sizeof(file_id)) n = sizeof(file_id);
    memcpy(file_id, name, n);
    Tox_Err_File_Send err;
    Tox_File_Number f = tox_file_send(inst->tox, (Tox_Friend_Number) friend_number,
                                      kind == 1 ? TOX_FILE_KIND_AVATAR : TOX_FILE_KIND_DATA,
                                      file_size, file_id, (const uint8_t *) name, strlen(name), &err);
    return (err == TOX_ERR_FILE_SEND_OK) ? (int) f : -(int) err - 1;
}

int ntox_file_send_data(NodexaTox *inst, int friend_number, int kind, const uint8_t *data, size_t length, const char *name) {
    if (!inst || !inst->tox || !name) return -1;
    uint8_t file_id[TOX_FILE_ID_LENGTH];
    memset(file_id, 0, sizeof(file_id));
    size_t n = strlen(name);
    if (n > sizeof(file_id)) n = sizeof(file_id);
    memcpy(file_id, name, n);
    Tox_Err_File_Send err;
    Tox_File_Number f = tox_file_send(inst->tox, (Tox_Friend_Number) friend_number,
                                      kind == 1 ? TOX_FILE_KIND_AVATAR : TOX_FILE_KIND_DATA,
                                      (uint64_t) length, file_id, (const uint8_t *) name, strlen(name), &err);
    if (err != TOX_ERR_FILE_SEND_OK) return -(int) err - 1;
    clear_outgoing_file(inst, friend_number, (int) f);
    pthread_mutex_lock(&inst->lock);
    for (int i = 0; i < NTOX_OUTGOING_FILE_CAP; i++) {
        if (!inst->outgoing[i].used) {
            uint8_t *copy = NULL;
            if (data && length > 0) {
                copy = (uint8_t *) malloc(length);
                if (!copy) break;
                memcpy(copy, data, length);
            }
            inst->outgoing[i].used = 1;
            inst->outgoing[i].friend_number = friend_number;
            inst->outgoing[i].file_number = (int) f;
            inst->outgoing[i].data = copy;
            inst->outgoing[i].size = (uint64_t) length;
            break;
        }
    }
    pthread_mutex_unlock(&inst->lock);
    return (int) f;
}

int ntox_file_control(NodexaTox *inst, int friend_number, int file_number, int control) {
    if (!inst || !inst->tox) return -1;
    Tox_Err_File_Control err;
    Tox_File_Control c = control == 0 ? TOX_FILE_CONTROL_RESUME
                       : control == 1 ? TOX_FILE_CONTROL_PAUSE
                                      : TOX_FILE_CONTROL_CANCEL;
    return tox_file_control(inst->tox, (Tox_Friend_Number) friend_number, (Tox_File_Number) file_number, c, &err)
           ? 0 : -1;
}

/* ---- ToxAV signalling ---- */

int ntox_av_call(NodexaTox *inst, int friend_number, int audio_kbps, int video_kbps) {
    if (!inst || !inst->av) return -1;
    Toxav_Err_Call err;
    uint32_t video_rate = video_kbps > 0 ? (uint32_t) video_kbps : 0;
    bool ok = toxav_call(inst->av, (uint32_t) friend_number, (uint32_t) audio_kbps, video_rate, &err);
    return ok ? 0 : -(int) err - 1;
}

int ntox_av_answer(NodexaTox *inst, int friend_number, int audio_kbps, int video_kbps) {
    if (!inst || !inst->av) return -1;
    Toxav_Err_Answer err;
    uint32_t video_rate = video_kbps > 0 ? (uint32_t) video_kbps : 0;
    bool ok = toxav_answer(inst->av, (uint32_t) friend_number, (uint32_t) audio_kbps, video_rate, &err);
    return ok ? 0 : -(int) err - 1;
}

int ntox_av_call_control(NodexaTox *inst, int friend_number, int control) {
    if (!inst || !inst->av) return -1;
    Toxav_Err_Call_Control err;
    Toxav_Call_Control c = control == 0 ? TOXAV_CALL_CONTROL_RESUME
                         : control == 1 ? TOXAV_CALL_CONTROL_PAUSE
                                        : TOXAV_CALL_CONTROL_CANCEL;
    bool ok = toxav_call_control(inst->av, (uint32_t) friend_number, c, &err);
    return ok ? 0 : -(int) err - 1;
}

/* ---- NGC groups (tox_group_*) ---- */

int ntox_group_new(NodexaTox *inst, int privacy, const char *group_name, const char *my_name) {
    if (!inst || !inst->tox || !group_name || !my_name) return -1;
    Tox_Err_Group_New err;
    Tox_Group_Number g = tox_group_new(inst->tox,
        privacy == 0 ? TOX_GROUP_PRIVACY_STATE_PUBLIC : TOX_GROUP_PRIVACY_STATE_PRIVATE,
        (const uint8_t *) group_name, strlen(group_name),
        (const uint8_t *) my_name, strlen(my_name), &err);
    return err == TOX_ERR_GROUP_NEW_OK ? (int) g : -(int) err - 1;
}

int ntox_group_join(NodexaTox *inst, const char *chat_id_hex, const char *my_name, const char *password) {
    if (!inst || !inst->tox || !chat_id_hex || !my_name) return -1;
    uint8_t chat_id[TOX_GROUP_CHAT_ID_SIZE];
    if (from_hex(chat_id_hex, chat_id, sizeof(chat_id)) != 0) return -1;
    Tox_Err_Group_Join err;
    Tox_Group_Number g = tox_group_join(inst->tox, chat_id,
        (const uint8_t *) my_name, strlen(my_name),
        password && password[0] ? (const uint8_t *) password : NULL,
        password && password[0] ? strlen(password) : 0, &err);
    return err == TOX_ERR_GROUP_JOIN_OK ? (int) g : -(int) err - 1;
}

int ntox_group_leave(NodexaTox *inst, int group_number) {
    if (!inst || !inst->tox) return -1;
    Tox_Err_Group_Leave err;
    return tox_group_leave(inst->tox, (Tox_Group_Number) group_number, NULL, 0, &err) ? 0 : -1;
}

int ntox_group_invite_friend(NodexaTox *inst, int group_number, int friend_number) {
    if (!inst || !inst->tox) return -1;
    Tox_Err_Group_Invite_Friend err;
    return tox_group_invite_friend(inst->tox, (Tox_Group_Number) group_number,
                                   (Tox_Friend_Number) friend_number, &err) ? 0 : -1;
}

int ntox_group_invite_accept(NodexaTox *inst, int friend_number, const uint8_t *invite_data, size_t length,
                             const char *my_name) {
    if (!inst || !inst->tox || !invite_data || !my_name) return -1;
    Tox_Err_Group_Invite_Accept err;
    Tox_Group_Number g = tox_group_invite_accept(inst->tox, (Tox_Friend_Number) friend_number,
        invite_data, length, (const uint8_t *) my_name, strlen(my_name), NULL, 0, &err);
    return err == TOX_ERR_GROUP_INVITE_ACCEPT_OK ? (int) g : -(int) err - 1;
}

int ntox_group_send_message(NodexaTox *inst, int group_number, const char *text) {
    if (!inst || !inst->tox || !text) return -1;
    Tox_Err_Group_Send_Message err;
    Tox_Group_Message_Id id = tox_group_send_message(inst->tox, (Tox_Group_Number) group_number,
        TOX_MESSAGE_TYPE_NORMAL, (const uint8_t *) text, strlen(text), &err);
    return err == TOX_ERR_GROUP_SEND_MESSAGE_OK ? (int) id : -(int) err - 1;
}

int ntox_group_get_chat_id(NodexaTox *inst, int group_number, char *out) {
    if (!inst || !inst->tox || !out) return -1;
    uint8_t chat_id[TOX_GROUP_CHAT_ID_SIZE];
    Tox_Err_Group_State_Query err;
    if (!tox_group_get_chat_id(inst->tox, (Tox_Group_Number) group_number, chat_id, &err)) return -1;
    to_hex(chat_id, sizeof(chat_id), out);
    return 0;
}

int ntox_group_get_name(NodexaTox *inst, int group_number, char *out, size_t cap) {
    if (!inst || !inst->tox || !out || cap == 0) return -1;
    Tox_Err_Group_State_Query err;
    size_t len = tox_group_get_name_size(inst->tox, (Tox_Group_Number) group_number, &err);
    if (err != TOX_ERR_GROUP_STATE_QUERY_OK || len >= cap) return -1;
    if (!tox_group_get_name(inst->tox, (Tox_Group_Number) group_number, (uint8_t *) out, &err)) return -1;
    out[len] = '\0';
    return (int) len;
}

int ntox_group_self_public_key(NodexaTox *inst, int group_number, char *out) {
    if (!inst || !inst->tox || !out) return -1;
    uint8_t key[TOX_PUBLIC_KEY_SIZE];
    Tox_Err_Group_Self_Query err;
    if (!tox_group_self_get_public_key(inst->tox, (Tox_Group_Number) group_number, key, &err)) return -1;
    to_hex(key, sizeof(key), out);
    return 0;
}

int ntox_group_self_peer_id(NodexaTox *inst, int group_number) {
    if (!inst || !inst->tox) return -1;
    Tox_Err_Group_Self_Query err;
    return (int) tox_group_self_get_peer_id(inst->tox, (Tox_Group_Number) group_number, &err);
}

int ntox_group_get_peers(NodexaTox *inst, int group_number, int *out, int cap) {
    if (!inst || !inst->tox || !out || cap <= 0) return 0;
    int count = 0;
    for (int i = 0; i < 1024 && count < cap; i++) {
        Tox_Err_Group_Peer_Query err;
        Tox_Connection c = tox_group_peer_get_connection_status(inst->tox, (Tox_Group_Number) group_number,
                                                                (Tox_Group_Peer_Number) i, &err);
        if (err == TOX_ERR_GROUP_PEER_QUERY_OK) out[count++] = i;
        (void) c;
    }
    return count;
}

int ntox_group_peer_get_name(NodexaTox *inst, int group_number, int peer_id, char *out, size_t cap) {
    if (!inst || !inst->tox || !out || cap == 0) return -1;
    Tox_Err_Group_Peer_Query err;
    size_t len = tox_group_peer_get_name_size(inst->tox, (Tox_Group_Number) group_number,
                                              (Tox_Group_Peer_Number) peer_id, &err);
    if (err != TOX_ERR_GROUP_PEER_QUERY_OK || len >= cap) return -1;
    if (!tox_group_peer_get_name(inst->tox, (Tox_Group_Number) group_number,
                                 (Tox_Group_Peer_Number) peer_id, (uint8_t *) out, &err)) return -1;
    out[len] = '\0';
    return (int) len;
}

int ntox_group_peer_get_public_key(NodexaTox *inst, int group_number, int peer_id, char *out) {
    if (!inst || !inst->tox || !out) return -1;
    uint8_t key[TOX_GROUP_PEER_PUBLIC_KEY_SIZE];
    Tox_Err_Group_Peer_Query err;
    if (!tox_group_peer_get_public_key(inst->tox, (Tox_Group_Number) group_number,
                                       (Tox_Group_Peer_Number) peer_id, key, &err)) return -1;
    to_hex(key, sizeof(key), out);
    return 0;
}

int ntox_group_peer_get_role(NodexaTox *inst, int group_number, int peer_id) {
    if (!inst || !inst->tox) return -1;
    Tox_Err_Group_Peer_Query err;
    return (int) tox_group_peer_get_role(inst->tox, (Tox_Group_Number) group_number,
                                         (Tox_Group_Peer_Number) peer_id, &err);
}

int ntox_group_peer_get_connection(NodexaTox *inst, int group_number, int peer_id) {
    if (!inst || !inst->tox) return -1;
    Tox_Err_Group_Peer_Query err;
    return (int) tox_group_peer_get_connection_status(inst->tox, (Tox_Group_Number) group_number,
                                                      (Tox_Group_Peer_Number) peer_id, &err);
}

int ntox_group_set_topic(NodexaTox *inst, int group_number, const char *topic) {
    if (!inst || !inst->tox) return -1;
    Tox_Err_Group_Topic_Set err;
    const uint8_t *data = topic ? (const uint8_t *) topic : NULL;
    size_t len = topic ? strlen(topic) : 0;
    return tox_group_set_topic(inst->tox, (Tox_Group_Number) group_number, data, len, &err) ? 0 : -1;
}

int ntox_group_set_role(NodexaTox *inst, int group_number, int peer_id, int role) {
    if (!inst || !inst->tox) return -1;
    Tox_Err_Group_Set_Role err;
    return tox_group_set_role(inst->tox, (Tox_Group_Number) group_number,
                              (Tox_Group_Peer_Number) peer_id, (Tox_Group_Role) role, &err) ? 0 : -1;
}

int ntox_group_kick_peer(NodexaTox *inst, int group_number, int peer_id) {
    if (!inst || !inst->tox) return -1;
    Tox_Err_Group_Kick_Peer err;
    return tox_group_kick_peer(inst->tox, (Tox_Group_Number) group_number,
                               (Tox_Group_Peer_Number) peer_id, &err) ? 0 : -1;
}

/* ---- ToxAV media send ---- */

int ntox_av_audio_send_frame(NodexaTox *inst, int friend_number, const uint8_t *pcm_bytes, size_t byte_length,
                             int sample_count, int channels, int sample_rate) {
    if (!inst || !inst->av || !pcm_bytes) return -1;
    if (channels != 1 && channels != 2) return -1;
    if (byte_length < (size_t) sample_count * (size_t) channels * 2) return -1;
    Toxav_Err_Send_Frame err;
    bool ok = toxav_audio_send_frame(inst->av, (uint32_t) friend_number, (const int16_t *) pcm_bytes,
                                     (size_t) sample_count, (uint8_t) channels, (uint32_t) sample_rate, &err);
    return ok ? 0 : -(int) err - 1;
}

int ntox_av_video_send_frame(NodexaTox *inst, int friend_number, int width, int height,
                             const uint8_t *y, const uint8_t *u, const uint8_t *v) {
    if (!inst || !inst->av || !y || !u || !v || width <= 0 || height <= 0) return -1;
    Toxav_Err_Send_Frame err;
    bool ok = toxav_video_send_frame(inst->av, (uint32_t) friend_number, (uint16_t) width, (uint16_t) height,
                                     y, u, v, &err);
    return ok ? 0 : -(int) err - 1;
}

int ntox_group_send_custom_packet(NodexaTox *inst, int group_number, const uint8_t *data, size_t length) {
    if (!inst || !inst->tox || !data || length == 0) return -1;
    Tox_Err_Group_Send_Custom_Packet err;
    bool ok = tox_group_send_custom_packet(inst->tox, (Tox_Group_Number) group_number, true, data, length, &err);
    return ok ? 0 : -(int) err - 1;
}
