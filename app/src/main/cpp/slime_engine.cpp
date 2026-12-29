#include <jni.h>
#include <string>

namespace slime {

constexpr const char* kEngineName = "Slime Native Engine";
constexpr const char* kEngineVersion = "0.1.0";
constexpr int kEngineApiVersion = 1;

std::string status_json() {
    return std::string("{")
        + "\"engine\":\"" + kEngineName + "\","
        + "\"version\":\"" + kEngineVersion + "\","
        + "\"apiVersion\":" + std::to_string(kEngineApiVersion) + ","
        + "\"state\":\"BOOTSTRAP_ONLY\","
        + "\"terrariaAdapter\":false,"
        + "\"modExecution\":false"
        + "}";
}

}  // namespace slime

extern "C" JNIEXPORT jstring JNICALL
Java_com_slimeloader_app_runtime_NativeEngine_getStatus(JNIEnv* env, jobject /* thiz */) {
    const std::string status = slime::status_json();
    return env->NewStringUTF(status.c_str());
}
