// Android only: what the Java side of the app reads from the game. The frame
// rate counter is an Android view drawn above the game's surface by the
// system, so that showing it costs the game nothing; it gets its number here.

#if defined(__ANDROID__)

#include <cstdint>

#include <jni.h>

namespace fnc_fps {
bool SwapCount(uint64_t& count);  // src/fnc_fps_overlay.cpp
}

extern "C" JNIEXPORT jlong JNICALL
Java_io_github_fncreborn_android_GameActivity_nativeSwapCount(JNIEnv*, jclass) {
  // Frames the game has presented so far, or -1 before the GPU backend is up.
  uint64_t count = 0;
  return fnc_fps::SwapCount(count) ? jlong(count) : jlong(-1);
}

#endif
