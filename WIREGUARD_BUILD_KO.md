# MetroList 14.1.0 + WireGuard 통합본

## 적용 방식
- 기존 MetroList 14.1.0 전체 소스에 WireGuard 기능을 반영한 **전체 소스 통파일**입니다.
- Rust/BoringTun 엔진 JNI 연결, 앱 시작 시 활성 설정 복원, Android Keystore AES-GCM 설정 암호화, 앱 프로세스 내 HTTP(S) ProxySelector 라우팅을 포함합니다.
- 기존의 SIGKILL + PendingIntent 재실행 방식은 제거했습니다. VPN 설정을 바꾸면 앱을 종료하지 않고 엔진을 시작/중지합니다.

## 중요 제한
이 구현은 Android 시스템 `VpnService`가 아니라 SimpMusic 참조와 같은 **앱 내부 HTTP 프록시 방식**입니다. 다른 앱 트래픽은 터널링하지 않습니다. HTTP(S) 요청 중 JVM 기본 ProxySelector를 사용하는 경로가 대상이며, UDP, 별도 네트워크 스택, 명시적 프록시를 쓰는 경로까지 모두 터널링한다고 보장하지 않습니다. 실제 기기에서 핸드셰이크와 외부 IP를 확인하기 전에는 개인정보 보호용 VPN으로 간주하지 마세요.

## Ubuntu 빌드 명령
압축 파일을 `~/Downloads`에 저장했다고 가정합니다.

```bash
cd ~/Downloads
unzip -o MetroList-14.1.0-WireGuard-Full-Source.zip
cd Metrolist-14.1.0

# 이전 작업에서 사용한 metroproto 고정 커밋 복원
./scripts/prepare_metroproto.sh

# SDK 경로 (사용자 환경에 맞게 수정)
export ANDROID_HOME="$HOME/Android/Sdk"
export ANDROID_SDK_ROOT="$ANDROID_HOME"

# 전체 Debug 빌드: preBuild가 Rust JNI 라이브러리도 자동 빌드
./gradlew clean :androidApp:assembleDebug --no-daemon

# APK 존재 여부 및 크기 확인
ls -lh androidApp/build/outputs/apk/debug/androidApp-debug.apk

# JNI 라이브러리 포함 여부 확인
unzip -l androidApp/build/outputs/apk/debug/androidApp-debug.apk | grep 'lib/.*libmetrolist_wireguard.so'

# 설치 (USB 디버깅 기기 연결 후)
adb install -r androidApp/build/outputs/apk/debug/androidApp-debug.apk

# 앱 실행
adb shell monkey -p com.metrolist.music.debug 1

# 관련 로그 확인
adb logcat -c
adb logcat | grep -iE 'wireguard|boringtun|metrolist|AndroidRuntime'
```

첫 빌드에는 Rust stable, cargo-ndk, NDK `30.0.16248370`, Cargo 의존성을 내려받을 수 있는 네트워크가 필요합니다. 스크립트가 Rust/cargo-ndk 및 NDK 설치를 시도합니다. `metroproto`는 별도 저장소이므로 준비 스크립트에서 고정 커밋을 내려받습니다.

## 빌드 후 실제 동작 확인
1. 앱 설정 → Network → VPN에서 `.conf` 가져오기.
2. VPN 활성화 후 오류 없이 로컬 엔진이 시작되는지 로그 확인.
3. 실제 WireGuard 서버에서 최신 핸드셰이크와 RX/TX 증가 여부 확인.
4. MetroList에서 검색/앨범아트/재생 요청을 발생시켜 요청이 터널 경로로 가는지 확인.
5. 기기 외부 IP 확인 사이트에서 터널의 출구 IP가 표시되는지 확인.
6. 비활성화하면 앱 HTTP(S) 요청이 일반 연결로 돌아오는지 확인.

현재 제공 환경에는 Android SDK/NDK와 Rust/Cargo가 설치되어 있지 않아 이 통파일의 Gradle 컴파일, 네이티브 `.so` 생성, 기기 핸드셰이크를 실행 검증하지 못했습니다. 따라서 위 단계는 사용자의 Ubuntu 환경에서 반드시 확인해야 합니다.

## Gradle 9.9.x 네이티브 출력 경로 수정

Rust JNI 라이브러리는 더 이상 `androidApp/src/main/jniLibs`에 생성하지 않습니다.
`androidApp/build/generated/wireguardJniLibs`에 생성되며 Android `main` source set에
JNI 라이브러리 디렉터리로 등록됩니다. 따라서 `generateAndroidStrings`가 `androidApp/src`
전체를 스캔하는 동안 네이티브 빌드가 같은 소스 디렉터리를 변경해 발생하던 Gradle의
implicit dependency 오류를 피합니다.

빌드:

```bash
./gradlew clean :androidApp:assembleDebug --no-daemon
```

APK 확인:

```bash
APK=$(find androidApp/build/outputs/apk/debug -name '*.apk' -type f | head -n 1)
test -n "$APK" && echo "APK: $APK"
unzip -l "$APK" | grep 'libmetrolist_wireguard.so'
```
