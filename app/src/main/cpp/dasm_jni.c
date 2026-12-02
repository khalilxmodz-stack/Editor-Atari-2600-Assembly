#include <jni.h>
#include <stdio.h>
#include <stdlib.h>

extern int dasm_main(int argc, char **argv);

JNIEXPORT jint JNICALL
Java_com_kix_atari_MainActivity_assembleNative(
    JNIEnv *env, jobject thiz, jstring input, jstring output,
    jstring listing, jstring include_dir) {
    (void)thiz;
    const char *in = (*env)->GetStringUTFChars(env, input, 0);
    const char *out = (*env)->GetStringUTFChars(env, output, 0);
    const char *lst = (*env)->GetStringUTFChars(env, listing, 0);
    const char *inc = (*env)->GetStringUTFChars(env, include_dir, 0);
    if (!in || !out || !lst || !inc) return -1;

    char out_arg[4096], list_arg[4096], include_arg[4096];
    snprintf(out_arg, sizeof(out_arg), "-o%s", out);
    snprintf(list_arg, sizeof(list_arg), "-l%s", lst);
    snprintf(include_arg, sizeof(include_arg), "-I%s", inc);
    char *argv[] = {"dasm", (char *)in, "-f3", out_arg, list_arg, include_arg, NULL};
    int result = dasm_main(6, argv);

    (*env)->ReleaseStringUTFChars(env, input, in);
    (*env)->ReleaseStringUTFChars(env, output, out);
    (*env)->ReleaseStringUTFChars(env, listing, lst);
    (*env)->ReleaseStringUTFChars(env, include_dir, inc);
    return result;
}
