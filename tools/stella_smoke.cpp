#include <dlfcn.h>
#include <fstream>
#include <iterator>
#include <vector>
#include <cstdint>
#include <cstdio>
#include <cstring>
#include <string>
#include "libretro.h"

using SetEnvironmentFn = void (*)(retro_environment_t);
using SetVideoFn = void (*)(retro_video_refresh_t);
using SetAudioFn = void (*)(retro_audio_sample_t);
using SetAudioBatchFn = void (*)(retro_audio_sample_batch_t);
using SetInputPollFn = void (*)(retro_input_poll_t);
using SetInputStateFn = void (*)(retro_input_state_t);
using InitFn = void (*)(void);
using DeinitFn = void (*)(void);
using LoadGameFn = bool (*)(const retro_game_info *);
using UnloadGameFn = void (*)(void);
using RunFn = void (*)(void);
using SetControllerFn = void (*)(unsigned, unsigned);
using GetAvInfoFn = void (*)(retro_system_av_info *);

static unsigned video_frames = 0;
static size_t audio_frames = 0;
static retro_pixel_format pixel_format = RETRO_PIXEL_FORMAT_XRGB8888;
static const char *variable_value = "standard";
static const char *system_dir = "/tmp";

static bool environment_cb(unsigned cmd, void *data) {
    switch (cmd) {
        case RETRO_ENVIRONMENT_SET_PIXEL_FORMAT:
            if (!data) return false;
            pixel_format = *static_cast<retro_pixel_format *>(data);
            return pixel_format == RETRO_PIXEL_FORMAT_0RGB1555 ||
                   pixel_format == RETRO_PIXEL_FORMAT_XRGB8888 ||
                   pixel_format == RETRO_PIXEL_FORMAT_RGB565;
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
            auto *v = static_cast<retro_variable *>(data);
            if (!v || !v->key) return false;
            if (std::strstr(v->key, "color_depth")) variable_value = "16bit";
            else if (std::strstr(v->key, "palette")) variable_value = "standard";
            else if (std::strstr(v->key, "mix_frames") || std::strstr(v->key, "low_pass_filter"))
                variable_value = "disabled";
            else if (std::strstr(v->key, "low_pass_range")) variable_value = "60";
            else if (std::strstr(v->key, "sensitivity") || std::strstr(v->key, "analog_center"))
                variable_value = "50";
            else if (std::strstr(v->key, "analog_response")) variable_value = "linear";
            else if (std::strstr(v->key, "deadzone")) variable_value = "15";
            else variable_value = "disabled";
            v->value = variable_value;
            return true;
        }
        case RETRO_ENVIRONMENT_GET_VARIABLE_UPDATE:
            if (data) *static_cast<bool *>(data) = false;
            return true;
        case RETRO_ENVIRONMENT_GET_SYSTEM_DIRECTORY:
        case RETRO_ENVIRONMENT_GET_CORE_ASSETS_DIRECTORY:
        case RETRO_ENVIRONMENT_GET_SAVE_DIRECTORY:
            if (data) *static_cast<const char **>(data) = system_dir;
            return true;
        case RETRO_ENVIRONMENT_GET_INPUT_BITMASKS:
            if (data) *static_cast<bool *>(data) = true;
            return true;
        default:
            return false;
    }
}

static void video_cb(const void *data, unsigned width, unsigned height, size_t) {
    if (data && width && height) ++video_frames;
}
static void audio_cb(int16_t, int16_t) { ++audio_frames; }
static size_t audio_batch_cb(const int16_t *data, size_t frames) {
    if (data) audio_frames += frames;
    return frames;
}
static void input_poll_cb() {}
static int16_t input_state_cb(unsigned, unsigned, unsigned, unsigned) { return 0; }

template <typename T>
static T load_symbol(void *handle, const char *name) {
    auto symbol = reinterpret_cast<T>(dlsym(handle, name));
    if (!symbol) std::fprintf(stderr, "Missing libretro symbol: %s\n", name);
    return symbol;
}

int main(int argc, char **argv) {
    if (argc != 3) {
        std::fprintf(stderr, "Usage: stella_smoke <core.so> <rom.bin>\n");
        return 2;
    }
    void *core = dlopen(argv[1], RTLD_NOW | RTLD_LOCAL);
    if (!core) {
        std::fprintf(stderr, "dlopen failed: %s\n", dlerror());
        return 3;
    }
    auto set_environment = load_symbol<SetEnvironmentFn>(core, "retro_set_environment");
    auto set_video = load_symbol<SetVideoFn>(core, "retro_set_video_refresh");
    auto set_audio = load_symbol<SetAudioFn>(core, "retro_set_audio_sample");
    auto set_audio_batch = load_symbol<SetAudioBatchFn>(core, "retro_set_audio_sample_batch");
    auto set_input_poll = load_symbol<SetInputPollFn>(core, "retro_set_input_poll");
    auto set_input_state = load_symbol<SetInputStateFn>(core, "retro_set_input_state");
    auto init = load_symbol<InitFn>(core, "retro_init");
    auto deinit = load_symbol<DeinitFn>(core, "retro_deinit");
    auto load_game = load_symbol<LoadGameFn>(core, "retro_load_game");
    auto unload_game = load_symbol<UnloadGameFn>(core, "retro_unload_game");
    auto run = load_symbol<RunFn>(core, "retro_run");
    auto set_controller = load_symbol<SetControllerFn>(core, "retro_set_controller_port_device");
    auto get_av_info = load_symbol<GetAvInfoFn>(core, "retro_get_system_av_info");
    if (!set_environment || !set_video || !set_audio || !set_audio_batch ||
        !set_input_poll || !set_input_state || !init || !deinit || !load_game ||
        !unload_game || !run || !set_controller || !get_av_info) {
        dlclose(core);
        return 4;
    }

    set_environment(environment_cb);
    set_video(video_cb);
    set_audio(audio_cb);
    set_audio_batch(audio_batch_cb);
    set_input_poll(input_poll_cb);
    set_input_state(input_state_cb);
    init();
    set_controller(0, RETRO_DEVICE_JOYPAD);
    std::ifstream rom_file(argv[2], std::ios::binary);
    std::vector<uint8_t> rom_data((std::istreambuf_iterator<char>(rom_file)),
                                  std::istreambuf_iterator<char>());
    if (rom_data.empty()) {
        std::fprintf(stderr, "Could not read ROM bytes.\\n");
        deinit();
        dlclose(core);
        return 5;
    }
    retro_game_info game{};
    game.path = argv[2];
    game.data = rom_data.data();
    game.size = rom_data.size();
    if (!load_game(&game)) {
        std::fprintf(stderr, "Stella rejected the generated ROM.\n");
        deinit();
        dlclose(core);
        return 5;
    }
    retro_system_av_info av{};
    get_av_info(&av);
    for (int i = 0; i < 12; ++i) run();
    unload_game();
    deinit();
    dlclose(core);

    std::printf("Stella ROM test: %u video frames, %zu audio frames, %.0f Hz.\n",
                video_frames, audio_frames, av.timing.sample_rate);
    if (video_frames == 0 || audio_frames == 0) return 6;
    return 0;
}
