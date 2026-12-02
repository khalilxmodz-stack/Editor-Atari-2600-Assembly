#include <jni.h>
#include <dlfcn.h>
#include <fstream>
#include <iterator>
#include <cstdint>
#include <cstring>
#include <string>
#include <vector>
#include "libretro.h"

typedef void (*SetEnvironmentFn)(retro_environment_t);
typedef void (*SetVideoRefreshFn)(retro_video_refresh_t);
typedef void (*SetAudioSampleFn)(retro_audio_sample_t);
typedef void (*SetAudioSampleBatchFn)(retro_audio_sample_batch_t);
typedef void (*SetInputPollFn)(retro_input_poll_t);
typedef void (*SetInputStateFn)(retro_input_state_t);
typedef void (*InitFn)(void);
typedef void (*DeinitFn)(void);
typedef unsigned (*ApiVersionFn)(void);
typedef void (*GetSystemInfoFn)(struct retro_system_info *);
typedef void (*GetSystemAvInfoFn)(struct retro_system_av_info *);
typedef bool (*LoadGameFn)(const struct retro_game_info *);
typedef void (*UnloadGameFn)(void);
typedef void (*RunFn)(void);
typedef void (*ResetFn)(void);
typedef void (*SetControllerFn)(unsigned, unsigned);

static void *g_handle = nullptr;
static SetEnvironmentFn g_set_environment = nullptr;
static SetVideoRefreshFn g_set_video = nullptr;
static SetAudioSampleFn g_set_audio = nullptr;
static SetAudioSampleBatchFn g_set_audio_batch = nullptr;
static SetInputPollFn g_set_input_poll = nullptr;
static SetInputStateFn g_set_input_state = nullptr;
static InitFn g_init = nullptr;
static DeinitFn g_deinit = nullptr;
static ApiVersionFn g_api_version = nullptr;
static GetSystemInfoFn g_get_system_info = nullptr;
static GetSystemAvInfoFn g_get_av_info = nullptr;
static LoadGameFn g_load_game = nullptr;
static UnloadGameFn g_unload_game = nullptr;
static RunFn g_run = nullptr;
static ResetFn g_reset = nullptr;
static SetControllerFn g_set_controller = nullptr;

static std::vector<uint32_t> g_frame;
static std::vector<int16_t> g_audio;
static unsigned g_width = 0;
static unsigned g_height = 0;
static unsigned g_sample_rate = 31400;
static retro_pixel_format g_pixel_format = RETRO_PIXEL_FORMAT_XRGB8888;
static uint16_t g_buttons[2] = {0, 0};
static std::string g_system_dir;
static std::string g_save_dir;
static const char *g_variable_value = "standard";

static bool environment_cb(unsigned cmd, void *data) {
    switch (cmd) {
        case RETRO_ENVIRONMENT_SET_PIXEL_FORMAT: {
            if (!data) return false;
            const retro_pixel_format requested = *static_cast<retro_pixel_format *>(data);
            if (requested != RETRO_PIXEL_FORMAT_0RGB1555 &&
                requested != RETRO_PIXEL_FORMAT_XRGB8888 &&
                requested != RETRO_PIXEL_FORMAT_RGB565) return false;
            g_pixel_format = requested;
            return true;
        }
        case RETRO_ENVIRONMENT_GET_CAN_DUPE:
            if (data) *static_cast<bool *>(data) = true;
            return true;
        case RETRO_ENVIRONMENT_SET_SUPPORT_NO_GAME:
        case RETRO_ENVIRONMENT_SET_VARIABLES:
        case RETRO_ENVIRONMENT_SET_CORE_OPTIONS:
        case RETRO_ENVIRONMENT_SET_CORE_OPTIONS_INTL:
        case RETRO_ENVIRONMENT_SET_INPUT_DESCRIPTORS:
        case RETRO_ENVIRONMENT_SET_CONTROLLER_INFO:
        case RETRO_ENVIRONMENT_SET_GEOMETRY:
        case RETRO_ENVIRONMENT_SET_SYSTEM_AV_INFO:
        case RETRO_ENVIRONMENT_SET_MESSAGE:
            return true;
        case RETRO_ENVIRONMENT_GET_VARIABLE: {
            if (!data) return false;
            retro_variable *v = static_cast<retro_variable *>(data);
            if (!v->key) return false;
            if (std::strstr(v->key, "color_depth")) g_variable_value = "16bit";
            else if (std::strstr(v->key, "palette")) g_variable_value = "standard";
            else if (std::strstr(v->key, "mix_frames") || std::strstr(v->key, "low_pass_filter"))
                g_variable_value = "disabled";
            else if (std::strstr(v->key, "low_pass_range")) g_variable_value = "60";
            else if (std::strstr(v->key, "sensitivity") || std::strstr(v->key, "analog_center"))
                g_variable_value = "50";
            else if (std::strstr(v->key, "analog_response")) g_variable_value = "linear";
            else if (std::strstr(v->key, "deadzone")) g_variable_value = "15";
            else g_variable_value = "disabled";
            v->value = g_variable_value;
            return true;
        }
        case RETRO_ENVIRONMENT_GET_VARIABLE_UPDATE:
            if (data) *static_cast<bool *>(data) = false;
            return true;
        case RETRO_ENVIRONMENT_GET_SYSTEM_DIRECTORY:
        case RETRO_ENVIRONMENT_GET_CORE_ASSETS_DIRECTORY:
            if (data) *static_cast<const char **>(data) = g_system_dir.c_str();
            return true;
        case RETRO_ENVIRONMENT_GET_SAVE_DIRECTORY:
            if (data) *static_cast<const char **>(data) = g_save_dir.c_str();
            return true;
        case RETRO_ENVIRONMENT_GET_INPUT_BITMASKS:
            if (data) *static_cast<bool *>(data) = true;
            return true;
        default:
            return false;
    }
}

static void video_cb(const void *data, unsigned width, unsigned height, size_t pitch) {
    if (!data || width == 0 || height == 0 || width > 640 || height > 400) return;
    g_width = width;
    g_height = height;
    g_frame.resize(static_cast<size_t>(width) * height);
    const auto *bytes = static_cast<const uint8_t *>(data);
    for (unsigned y = 0; y < height; ++y) {
        for (unsigned x = 0; x < width; ++x) {
            uint32_t color = 0xff000000u;
            if (g_pixel_format == RETRO_PIXEL_FORMAT_XRGB8888) {
                const auto *row = reinterpret_cast<const uint32_t *>(bytes + y * pitch);
                color |= row[x] & 0x00ffffffu;
            } else {
                const auto *row = reinterpret_cast<const uint16_t *>(bytes + y * pitch);
                const uint16_t value = row[x];
                if (g_pixel_format == RETRO_PIXEL_FORMAT_RGB565) {
                    const uint32_t red = ((value >> 11) & 0x1f) * 255 / 31;
                    const uint32_t green = ((value >> 5) & 0x3f) * 255 / 63;
                    const uint32_t blue = (value & 0x1f) * 255 / 31;
                    color |= (red << 16) | (green << 8) | blue;
                } else {
                    const uint32_t red = ((value >> 10) & 0x1f) * 255 / 31;
                    const uint32_t green = ((value >> 5) & 0x1f) * 255 / 31;
                    const uint32_t blue = (value & 0x1f) * 255 / 31;
                    color |= (red << 16) | (green << 8) | blue;
                }
            }
            g_frame[static_cast<size_t>(y) * width + x] = color;
        }
    }
}

static void audio_cb(int16_t left, int16_t right) {
    g_audio.push_back(left);
    g_audio.push_back(right);
}

static size_t audio_batch_cb(const int16_t *data, size_t frames) {
    if (data && frames) g_audio.insert(g_audio.end(), data, data + frames * 2);
    return frames;
}

static void input_poll_cb() {}
static int16_t input_state_cb(unsigned port, unsigned device, unsigned index, unsigned id) {
    (void)index;
    if (port > 1 || device != RETRO_DEVICE_JOYPAD || id >= 16) return 0;
    return (g_buttons[port] & (1u << id)) ? 1 : 0;
}

#define LOAD_CORE_FN(member, symbol) \
    g_##member = reinterpret_cast<decltype(g_##member)>(dlsym(g_handle, symbol)); \
    if (!g_##member) { dlclose(g_handle); g_handle = nullptr; return JNI_FALSE; }

extern "C" JNIEXPORT jboolean JNICALL
Java_com_kix_atari_MainActivity_stellaStart(JNIEnv *env, jobject, jstring core_path,
                                            jstring rom_path, jstring system_path) {
    if (g_handle) return JNI_FALSE;
    const char *core = env->GetStringUTFChars(core_path, nullptr);
    const char *rom = env->GetStringUTFChars(rom_path, nullptr);
    const char *system = env->GetStringUTFChars(system_path, nullptr);
    g_system_dir = system ? system : "";
    g_save_dir = g_system_dir;
    g_handle = dlopen(core, RTLD_NOW | RTLD_LOCAL);
    env->ReleaseStringUTFChars(core_path, core);
    if (!g_handle) {
        env->ReleaseStringUTFChars(rom_path, rom);
        env->ReleaseStringUTFChars(system_path, system);
        return JNI_FALSE;
    }
    LOAD_CORE_FN(set_environment, "retro_set_environment");
    LOAD_CORE_FN(set_video, "retro_set_video_refresh");
    LOAD_CORE_FN(set_audio, "retro_set_audio_sample");
    LOAD_CORE_FN(set_audio_batch, "retro_set_audio_sample_batch");
    LOAD_CORE_FN(set_input_poll, "retro_set_input_poll");
    LOAD_CORE_FN(set_input_state, "retro_set_input_state");
    LOAD_CORE_FN(init, "retro_init");
    LOAD_CORE_FN(deinit, "retro_deinit");
    LOAD_CORE_FN(api_version, "retro_api_version");
    LOAD_CORE_FN(get_system_info, "retro_get_system_info");
    LOAD_CORE_FN(get_av_info, "retro_get_system_av_info");
    LOAD_CORE_FN(load_game, "retro_load_game");
    LOAD_CORE_FN(unload_game, "retro_unload_game");
    LOAD_CORE_FN(run, "retro_run");
    LOAD_CORE_FN(reset, "retro_reset");
    LOAD_CORE_FN(set_controller, "retro_set_controller_port_device");

    if (g_api_version() != RETRO_API_VERSION) {
        dlclose(g_handle); g_handle = nullptr;
        env->ReleaseStringUTFChars(rom_path, rom);
        env->ReleaseStringUTFChars(system_path, system);
        return JNI_FALSE;
    }
    g_set_environment(environment_cb);
    g_set_video(video_cb);
    g_set_audio(audio_cb);
    g_set_audio_batch(audio_batch_cb);
    g_set_input_poll(input_poll_cb);
    g_set_input_state(input_state_cb);
    g_init();
    retro_system_info info{};
    g_get_system_info(&info);
    std::vector<uint8_t> rom_data;
    if (!info.need_fullpath) {
        std::ifstream input_file(rom, std::ios::binary);
        if (!input_file) {
            env->ReleaseStringUTFChars(rom_path, rom);
            env->ReleaseStringUTFChars(system_path, system);
            g_deinit();
            dlclose(g_handle); g_handle = nullptr;
            return JNI_FALSE;
        }
        rom_data.assign(std::istreambuf_iterator<char>(input_file), std::istreambuf_iterator<char>());
        if (rom_data.empty()) {
            env->ReleaseStringUTFChars(rom_path, rom);
            env->ReleaseStringUTFChars(system_path, system);
            g_deinit();
            dlclose(g_handle); g_handle = nullptr;
            return JNI_FALSE;
        }
    }
    g_set_controller(0, RETRO_DEVICE_JOYPAD);
    g_set_controller(1, RETRO_DEVICE_JOYPAD);
    retro_game_info game{};
    game.path = rom;
    game.data = rom_data.empty() ? nullptr : rom_data.data();
    game.size = rom_data.size();
    const bool loaded = g_load_game(&game);
    env->ReleaseStringUTFChars(rom_path, rom);
    env->ReleaseStringUTFChars(system_path, system);
    if (!loaded) {
        g_deinit();
        dlclose(g_handle); g_handle = nullptr;
        return JNI_FALSE;
    }
    retro_system_av_info av{};
    g_get_av_info(&av);
    g_sample_rate = static_cast<unsigned>(av.timing.sample_rate);
    return JNI_TRUE;
}

extern "C" JNIEXPORT jintArray JNICALL
Java_com_kix_atari_MainActivity_stellaFrame(JNIEnv *env, jobject) {
    if (!g_handle || !g_run) return nullptr;
    g_run();
    if (g_frame.empty()) return nullptr;
    const jsize count = static_cast<jsize>(g_frame.size() + 2);
    jintArray result = env->NewIntArray(count);
    if (!result) return nullptr;
    std::vector<jint> packed(g_frame.size() + 2);
    packed[0] = static_cast<jint>(g_width);
    packed[1] = static_cast<jint>(g_height);
    for (size_t i = 0; i < g_frame.size(); ++i) packed[i + 2] = static_cast<jint>(g_frame[i]);
    env->SetIntArrayRegion(result, 0, count, packed.data());
    return result;
}

extern "C" JNIEXPORT jshortArray JNICALL
Java_com_kix_atari_MainActivity_stellaAudio(JNIEnv *env, jobject) {
    if (g_audio.empty()) return env->NewShortArray(0);
    jshortArray result = env->NewShortArray(static_cast<jsize>(g_audio.size()));
    if (result) env->SetShortArrayRegion(result, 0, static_cast<jsize>(g_audio.size()), g_audio.data());
    g_audio.clear();
    return result;
}

extern "C" JNIEXPORT jint JNICALL
Java_com_kix_atari_MainActivity_stellaAudioRate(JNIEnv *, jobject) {
    return static_cast<jint>(g_sample_rate);
}

extern "C" JNIEXPORT void JNICALL
Java_com_kix_atari_MainActivity_stellaSetInput(JNIEnv *, jobject, jint id, jboolean pressed) {
    if (id < 0 || id >= 16) return;
    if (pressed) g_buttons[0] |= static_cast<uint16_t>(1u << id);
    else g_buttons[0] &= static_cast<uint16_t>(~(1u << id));
}

extern "C" JNIEXPORT void JNICALL
Java_com_kix_atari_MainActivity_stellaReset(JNIEnv *, jobject) {
    if (g_handle && g_reset) g_reset();
}

extern "C" JNIEXPORT void JNICALL
Java_com_kix_atari_MainActivity_stellaStop(JNIEnv *, jobject) {
    if (!g_handle) return;
    if (g_unload_game) g_unload_game();
    if (g_deinit) g_deinit();
    dlclose(g_handle);
    g_handle = nullptr;
    g_frame.clear();
    g_audio.clear();
    g_buttons[0] = g_buttons[1] = 0;
}
