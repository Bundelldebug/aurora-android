<div align="center">

<img src="docs/images/icon.png" width="96" alt="오로라 아이콘">

# 오로라 (Aurora)

**우측 플로팅 레일 · 공간감 탭 개요 · 확장 프로그램 · 웹페이지 번역을 갖춘 리퀴드 글래스 Chromium WebView 브라우저**

Java · Android 8.0+ · Chromium WebView · AGSL Liquid Glass · 확장 프로그램

[![최신 버전](https://img.shields.io/github/v/release/Bundelldebug/aurora-android?label=%EC%B5%9C%EC%8B%A0%20%EB%B2%84%EC%A0%84)](https://github.com/Bundelldebug/aurora-android/releases/latest)
[![다운로드 수](https://img.shields.io/github/downloads/Bundelldebug/aurora-android/total?label=%EB%8B%A4%EC%9A%B4%EB%A1%9C%EB%93%9C)](https://github.com/Bundelldebug/aurora-android/releases)
[![라이선스](https://img.shields.io/github/license/Bundelldebug/aurora-android?label=%EB%9D%BC%EC%9D%B4%EC%84%A0%EC%8A%A4)](LICENSE)

[**APK 다운로드**](https://github.com/Bundelldebug/aurora-android/releases/latest) · [모든 릴리스](https://github.com/Bundelldebug/aurora-android/releases) · [English](README.md)

<table>
<tr>
<td width="30%"><img src="docs/images/phone-start-light.png" alt="오로라 모바일 시작 화면"></td>
<td width="70%"><img src="docs/images/tablet-wide-library.png" alt="오로라 태블릿 와이드 캐러셀"></td>
</tr>
<tr>
<td align="center">모바일 사이드 레일 UI</td>
<td align="center">태블릿 툴바 및 캐러셀 팝오버</td>
</tr>
</table>

</div>

> 위 이미지는 Robolectric UI 테스트(`AuroraUiTest`) 환경에서 렌더링한 캡처입니다. 실제 웹페이지 렌더링, 확장 프로그램 동작 및 홈 화면 위젯 배치는 실기기에서 확인하지 못했습니다.

## 차례

[주요 기능](#주요-기능) · [홈 화면 위젯](#홈-화면-위젯) · [설치](#설치) · [개인정보와 네트워크](#개인정보와-네트워크) · [알려진 제한](#알려진-제한) · [빌드](#빌드)

## 주요 기능

### 사이드 레일 · 검색 드롭다운 · 페이지 메뉴

<table>
<tr>
<td width="33%"><img src="docs/images/phone-search-dropdown.png" alt="검색 자동완성 드롭다운"></td>
<td width="33%"><img src="docs/images/phone-menu.png" alt="페이지 메뉴 및 확대/축소"></td>
<td width="33%"><img src="docs/images/phone-library.png" alt="캐러셀 보관함 시트"></td>
</tr>
<tr>
<td align="center">글래스 검색 드롭다운</td>
<td align="center">확대/축소 및 메뉴</td>
<td align="center">캐러셀 보관함</td>
</tr>
</table>

- **플로팅 사이드 레일 (`9.5 A1A1` 전면 개편)**: 세로 화면 우측 상단(뒤로/리더), 우측 하단(새 탭/탭 개요) 플로팅 알약과 하단 주소창을 제공합니다. 태블릿/넓은 화면에서는 상단 통합 툴바와 실시간 멀티 탭 스트립으로 전환됩니다.
- **탭 개요 화면**: 1개 탭일 때 중앙 히어로 카드, 2개 이상일 때 공간감 격자 배치를 제공하며 좌우 스와이프로 일반/시크릿 모드를 전환합니다 ([미리보기](docs/images/phone-tabs.png)).
- **페이지 확대/축소 & 번역 & 보관함**: `%` 단위 페이지 배율, 방해 요소 가리기, 사이트별 번역 제외 관리, 캐러셀 보관함 팝오버([와이드 팝오버](docs/images/tablet-wide-popover.png))를 지원합니다.
- **보안 및 확장 기능**: 도메인별 WebView 권한 확인 시트, 안전한 `intent://` 검증, 확장 프로그램 세션 논스 격리, CRX ZIP-bomb 차단, 보안 실드 및 SAF 동기화를 제공합니다.

## 홈 화면 위젯

<table>
<tr>
<td width="50%"><img src="docs/images/widget-aurora-light.png" alt="오로라 클리어 글래스 위젯 라이트"></td>
<td width="50%"><img src="docs/images/widget-aurora-dark.png" alt="오로라 클리어 글래스 위젯 다크"></td>
</tr>
<tr>
<td align="center">클리어 리퀴드 글래스 위젯 (라이트)</td>
<td align="center">클리어 리퀴드 글래스 위젯 (다크)</td>
</tr>
</table>

검색 바 및 검색·시크릿·새 탭·보안 실드 바로가기 4버튼 위젯을 홈 화면에서 바로 사용할 수 있습니다.

## 설치

**요구 사양:** Android 8.0 (API 26) 이상

1. [최신 릴리스](https://github.com/Bundelldebug/aurora-android/releases/latest)에서 `Aurora_Android.apk`를 받아 설치합니다(또는 **스테이트** 앱에서 업데이트).
2. 알 수 없는 출처 앱 설치 안내가 나오면 허용합니다.

> **자체 서명 APK입니다.** Play 프로텍트 확인 창이 뜰 수 있습니다. 앱 내 업데이터는 GitHub Releases HTTPS URL(`Bundelldebug/aurora-android`)을 검증합니다.

## 개인정보와 네트워크

- **기기 중심 브라우징**: 열려 있는 탭, 북마크, 읽기 목록, 사용자 지정 배경은 기기 내부에만 저장됩니다(선택적 SAF 동기화 제외).
- **강화된 보안 정책**: 권한 자동 허용 제거, 리더 모드 HTML 새니타이저, `allowBackup=false`, 외부 스킴 검증이 적용되어 있습니다.

## 알려진 제한

- Robolectric 테스트(`OK (7 tests)`)를 통과했으나 **실제 라이브 웹페이지 로딩, 확장 프로그램 설치, 번역 요청 및 실기기 위젯 배치는 확인하지 못했습니다.**
- 문제는 [Issues](https://github.com/Bundelldebug/aurora-android/issues)에 Android 버전과 함께 남겨 주세요.

## 빌드

JDK 21 및 Android SDK Build-Tools 35(`aapt2`, `d8`, `zipalign`, `apksigner`)가 필요합니다.

```powershell
powershell -ExecutionPolicy Bypass -File build.ps1
```

빌드 후 `dist/Aurora_Android.apk`가 생성됩니다.

## 라이선스

[MIT License](LICENSE)

삼성전자, Apple Inc., Google LLC와 무관한 개인 오픈소스 프로젝트입니다.
