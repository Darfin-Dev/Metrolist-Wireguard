# Metrolist WireGuard

Metrolist에 WireGuard 연결 기능을 통합한 프로젝트입니다.

> **중요:** 이 기능은 기기 전체의 트래픽을 VPN으로 전환하는 일반적인 시스템 VPN이 아닙니다. 앱 설명에 따르면 Metrolist의 HTTP(S) 요청을 앱 내부 WireGuard 프록시로 전달합니다. 다른 앱의 트래픽은 이 기능의 적용 대상이 아닙니다.

## WireGuard 사용 방법

### 1. 설정에서 VPN 메뉴 열기

Metrolist를 실행한 뒤 **설정(Settings) → Network → VPN**으로 이동합니다.

![설정의 VPN 메뉴](docs/images/metrolist-settings-vpn.png)

`VPN` 항목을 눌러 WireGuard 설정 화면을 엽니다.

### 2. WireGuard 설정 파일 등록

VPN 화면에서 **Replace WireGuard configuration**을 눌러 기기에 저장된 WireGuard 설정 파일을 선택합니다.

![WireGuard VPN 설정 화면](docs/images/wireguard-vpn-settings.png)

- 사용할 설정 파일은 WireGuard 형식의 유효한 설정이어야 합니다.
- `Replace`는 현재 저장된 WireGuard 구성을 새 파일의 구성으로 교체하는 기능입니다.
- 화면에는 프로필이 Android Keystore로 암호화된다고 표시됩니다.
- 등록된 구성을 삭제하려면 **Remove configuration**을 사용합니다.

### 3. VPN 켜기

설정 파일을 등록한 다음 **Enable VPN** 스위치를 켭니다.

화면의 상태가 `Disabled`에서 변경되는지 확인합니다. 연결 상태나 네트워크 접근이 정상인지도 실제 사용 환경에서 확인하세요.

### 4. VPN 끄기

VPN을 사용하지 않을 때는 같은 화면에서 **Enable VPN** 스위치를 끕니다.

## 동작 범위 및 주의사항

- 이 기능은 **Metrolist 앱 내부의 HTTP(S) 요청**을 앱 로컬 WireGuard 프록시로 라우팅하도록 설명되어 있습니다.
- 기기의 다른 앱까지 VPN으로 보호하는 기능은 아닙니다.
- UDP 기반 통신이나 별도로 구성된 네트워크 스택은 이 경로를 사용하지 않을 수 있습니다.
- 개인정보 보호 목적으로 사용하기 전에는 실제 터널 연결과 공인 IP가 기대한 대로 변경되는지 기기에서 직접 확인하세요.
- 설정 파일은 발급한 VPN 서비스 또는 서버에서 제공한 최신 값을 사용하세요. 개인 키와 인증 정보가 포함될 수 있으므로 다른 사람과 공유하지 마세요.

## 문제 해결

**VPN 스위치를 켰는데 연결되지 않는 경우**
- WireGuard 설정 파일이 올바른지 확인합니다.
- 설정 파일의 서버 주소, 키 및 피어 정보가 유효한지 확인합니다.
- 네트워크 연결과 VPN 서버 상태를 확인합니다.

**VPN 메뉴 또는 설정 항목이 보이지 않는 경우**
- 사용 중인 빌드가 WireGuard 기능을 포함하는 버전인지 확인합니다.
- 앱을 최신 빌드로 업데이트한 뒤 다시 확인합니다.

**일부 요청이 VPN을 통과하지 않는 경우**
- 이 기능은 앱 내부 HTTP(S) 요청을 대상으로 합니다. UDP 기반 통신이나 별도 네트워크 스택은 이 라우팅을 사용하지 않을 수 있습니다.

## 프로젝트 및 라이선스

- 저장소: https://github.com/Darfin-Dev/Metrolist-Wireguard
- 이 프로젝트는 Metrolist를 기반으로 합니다. 원본 프로젝트 및 각 구성 요소의 저작권과 라이선스 조건을 확인하세요.
- 이 프로젝트는 YouTube, Google 또는 관련 회사의 공식 제품이 아니며, YouTube Music 이용에는 해당 서비스의 약관이 적용될 수 있습니다.
