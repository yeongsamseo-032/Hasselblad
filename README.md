# Hasselblad Style Camera (갤럭시 S26 울트라 고화소 & HNCS 감성 카메라)

갤럭시 S26 울트라 등 최신 갤럭시 스마트폰의 최대 가용 해상도(`HIGHEST_AVAILABLE_STRATEGY`)를 활용해 촬영하고, 핫셀블라드(Hasselblad)의 **HNCS (Hasselblad Natural Colour Solution)** 색 재현 철학을 바탕으로 튜닝된 룩을 적용하는 Android(Kotlin + Jetpack Compose + CameraX) 카메라 앱입니다.

## 주요 기능

- **고화소 최대 해상도 캡처 (`MAX` 모드)**: CameraX `ResolutionStrategy.HIGHEST_AVAILABLE_STRATEGY` + `CAPTURE_MODE_MAXIMIZE_QUALITY` 적용으로 기기 Camera2 API가 허용하는 최대 JPEG 해상도로 촬영 (빠른 촬영용 `12MP` 모드 전환 가능)
- **핫셀블라드 HNCS 기반 프리셋 5종**
  - **HNCS Natural**: 과장 없는 실물 색감, 피부톤 보호, 넓은 중간톤 계조, 부드러운 하이라이트 롤오프
  - **HNCS HDR**: 암부 디테일을 살리면서도 밝은 하늘이 날아가지 않는 중형 포맷 다이나믹 레인지 톤
  - **XPan Film**: 아날로그 필름 질감과 중후한 색 분리 (상단 `XPAN` 비율 토글로 65:24 파노라마 촬영 지원)
  - **B&W Medium**: 16비트 중형 흑백 느낌의 풍부한 중간 회색톤과 부드러운 그라데이션
  - **Original**: 필터 미적용 최대 해상도 원본
- **촬영 편의 기능**: 사진/동영상 전환, 플래시(AUTO/ON/OFF), 초광각~최대 50배 줌 & 수동 줌 슬라이더, 3분할 그리드, 최근 설정 자동 유지
- **고정 서명 키스토어 포함**: GitHub Actions에서 매번 동일한 서명으로 빌드되어 업데이트 시 덮어쓰기 설치 가능

## GitHub 업로드 및 자동 빌드

1. 압축을 푼 폴더 안의 모든 파일(`.github` 폴더 포함)을 새 GitHub 저장소 루트에 업로드합니다.
2. 저장소의 **Actions** 탭에서 **Build Hasselblad Style APK** 완료 후 **Artifacts**의 `hasselblad-style-camera-debug-apk`를 내려받아 설치합니다.
